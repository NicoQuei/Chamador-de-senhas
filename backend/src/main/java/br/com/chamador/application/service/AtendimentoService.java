package br.com.chamador.application.service;

import br.com.chamador.application.dto.SenhaResponse;
import br.com.chamador.application.event.EventoFila;
import br.com.chamador.application.exception.RecursoNaoEncontradoException;
import br.com.chamador.application.exception.RegraDeNegocioException;
import br.com.chamador.application.mapper.SenhaMapper;
import br.com.chamador.application.port.PublicadorDeEventos;
import br.com.chamador.domain.model.Guiche;
import br.com.chamador.domain.model.Senha;
import br.com.chamador.domain.model.StatusSenha;
import br.com.chamador.domain.repository.GuicheRepository;
import br.com.chamador.domain.repository.SenhaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Casos de uso do guichê.
 *
 * <p>Todas as ações são transacionais e publicam eventos; as três telas se atualizam
 * a partir daí, sem polling agressivo.</p>
 */
@Service
public class AtendimentoService {

    private static final Logger log = LoggerFactory.getLogger(AtendimentoService.class);
    private static final List<StatusSenha> OCUPANDO_GUICHE =
            List.of(StatusSenha.CHAMADA, StatusSenha.EM_ATENDIMENTO);

    private final SenhaRepository senhaRepository;
    private final GuicheRepository guicheRepository;
    private final FilaService filaService;
    private final SenhaMapper mapper;
    private final PublicadorDeEventos publicador;

    public AtendimentoService(SenhaRepository senhaRepository,
                              GuicheRepository guicheRepository,
                              FilaService filaService,
                              SenhaMapper mapper,
                              PublicadorDeEventos publicador) {
        this.senhaRepository = senhaRepository;
        this.guicheRepository = guicheRepository;
        this.filaService = filaService;
        this.mapper = mapper;
        this.publicador = publicador;
    }

    /**
     * Chama a próxima senha da fila para o guichê.
     *
     * <p>Se o guichê ainda tinha uma senha aberta, ela é finalizada automaticamente —
     * na prática o atendente clica em "próxima" quando terminou o anterior, e exigir
     * dois cliques só produz senhas penduradas.</p>
     */
    @Transactional
    public SenhaResponse chamarProxima(Long guicheId, String atendente) {
        Guiche guiche = guicheAtivo(guicheId);
        encerrarSenhaAberta(guiche, atendente);

        Senha proxima = filaService.espiarProxima()
                .orElseThrow(() -> new RegraDeNegocioException("Não há senhas aguardando na fila"));

        return executarChamada(proxima, guiche, atendente);
    }

    /** Chama uma senha específica escolhida pelo atendente na lista de espera. */
    @Transactional
    public SenhaResponse chamarEspecifica(Long guicheId, Long senhaId, String atendente) {
        Guiche guiche = guicheAtivo(guicheId);
        Senha senha = buscarSenha(senhaId);
        if (senha.getStatus() != StatusSenha.AGUARDANDO) {
            throw new RegraDeNegocioException(
                    "Senha %s não está aguardando (situação atual: %s)"
                            .formatted(senha.getCodigo(), senha.getStatus().getDescricao()));
        }
        encerrarSenhaAberta(guiche, atendente);
        return executarChamada(senha, guiche, atendente);
    }

    /** Repete o anúncio da senha que já está no guichê. */
    @Transactional
    public SenhaResponse rechamar(Long guicheId) {
        Guiche guiche = guicheAtivo(guicheId);
        Senha senha = senhaAtualEntidade(guiche.getId())
                .orElseThrow(() -> new RegraDeNegocioException(
                        "Nenhuma senha em atendimento no %s".formatted(guiche.getNome())));
        try {
            senha.rechamar(LocalDateTime.now());
        } catch (IllegalStateException e) {
            throw new RegraDeNegocioException(e.getMessage(), e);
        }
        senhaRepository.save(senha);

        SenhaResponse response = mapper.paraResponse(senha);
        publicador.publicar(EventoFila.chamada(mapper.paraPainel(senha), "rechamada"));
        log.info("Senha {} rechamada no {} ({}ª vez)",
                senha.getCodigo(), guiche.getNome(), senha.getVezesChamada());
        return response;
    }

    @Transactional
    public SenhaResponse iniciarAtendimento(Long senhaId) {
        return aplicar(senhaId, "atendimento-iniciado",
                (senha, agora) -> senha.iniciarAtendimento(agora));
    }

    @Transactional
    public SenhaResponse finalizar(Long senhaId) {
        return aplicar(senhaId, "senha-finalizada", Senha::finalizar);
    }

    @Transactional
    public SenhaResponse marcarAusente(Long senhaId) {
        return aplicar(senhaId, "senha-nao-compareceu", Senha::marcarAusente);
    }

    /** Devolve a senha para a fila (atendente chamou por engano). */
    @Transactional
    public SenhaResponse devolverParaFila(Long senhaId) {
        return aplicar(senhaId, "senha-devolvida", (senha, agora) -> senha.devolverParaFila());
    }

    @Transactional(readOnly = true)
    public SenhaResponse senhaAtualDoGuiche(Long guicheId) {
        return senhaAtualEntidade(guicheId).map(mapper::paraResponse).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<SenhaResponse> historicoDoGuiche(Long guicheId, int limite) {
        List<Senha> senhas = senhaRepository
                .findByDataReferenciaAndGuicheIdAndChamadoEmNotNullOrderByChamadoEmDesc(
                        LocalDate.now(), guicheId, PageRequest.of(0, Math.max(1, limite)));
        return mapper.paraResponse(senhas);
    }

    // ------------------------------------------------------------------
    // Apoio
    // ------------------------------------------------------------------

    private SenhaResponse executarChamada(Senha senha, Guiche guiche, String atendente) {
        try {
            senha.chamar(guiche, atendente, LocalDateTime.now());
        } catch (IllegalStateException e) {
            throw new RegraDeNegocioException(e.getMessage(), e);
        }
        senhaRepository.save(senha);

        SenhaResponse response = mapper.paraResponse(senha);
        publicador.publicar(EventoFila.chamada(mapper.paraPainel(senha), "chamada"));
        log.info("Senha {} chamada no {}", senha.getCodigo(), guiche.getNome());
        return response;
    }

    private void encerrarSenhaAberta(Guiche guiche, String atendente) {
        senhaAtualEntidade(guiche.getId()).ifPresent(aberta -> {
            aberta.finalizar(LocalDateTime.now());
            senhaRepository.save(aberta);
            log.debug("Senha {} finalizada automaticamente ao chamar a próxima", aberta.getCodigo());
        });
    }

    private Optional<Senha> senhaAtualEntidade(Long guicheId) {
        return senhaRepository.findFirstByGuicheIdAndStatusInOrderByChamadoEmDesc(
                guicheId, OCUPANDO_GUICHE);
    }

    private SenhaResponse aplicar(Long senhaId, String motivo, AcaoSenha acao) {
        Senha senha = buscarSenha(senhaId);
        try {
            acao.executar(senha, LocalDateTime.now());
        } catch (IllegalStateException e) {
            throw new RegraDeNegocioException(e.getMessage(), e);
        }
        senhaRepository.save(senha);

        SenhaResponse response = mapper.paraResponse(senha);
        publicador.publicar(EventoFila.atualizacao(motivo, mapper.paraPainel(senha)));
        log.info("Senha {}: {}", senha.getCodigo(), motivo);
        return response;
    }

    private Senha buscarSenha(Long id) {
        return senhaRepository.findById(id)
                .orElseThrow(() -> RecursoNaoEncontradoException.senha(id));
    }

    private Guiche guicheAtivo(Long guicheId) {
        Guiche guiche = guicheRepository.findById(guicheId)
                .orElseThrow(() -> RecursoNaoEncontradoException.guiche(guicheId));
        if (!guiche.isAtivo()) {
            throw new RegraDeNegocioException("%s está inativo".formatted(guiche.getNome()));
        }
        return guiche;
    }

    @FunctionalInterface
    private interface AcaoSenha {
        void executar(Senha senha, LocalDateTime momento);
    }
}
