package br.com.chamador.application.service;

import br.com.chamador.application.dto.CriarSenhaRequest;
import br.com.chamador.application.dto.SenhaEmitidaResponse;
import br.com.chamador.application.dto.SenhaResponse;
import br.com.chamador.application.event.EventoFila;
import br.com.chamador.application.exception.RecursoNaoEncontradoException;
import br.com.chamador.application.exception.RegraDeNegocioException;
import br.com.chamador.application.mapper.SenhaMapper;
import br.com.chamador.application.port.PublicadorDeEventos;
import br.com.chamador.domain.model.ContadorSenha;
import br.com.chamador.domain.model.Senha;
import br.com.chamador.domain.model.TipoSenha;
import br.com.chamador.domain.repository.ContadorSenhaRepository;
import br.com.chamador.domain.repository.SenhaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Casos de uso da recepção: emitir, consultar e cancelar senhas. */
@Service
public class SenhaService {

    private static final Logger log = LoggerFactory.getLogger(SenhaService.class);

    private final SenhaRepository senhaRepository;
    private final ContadorSenhaRepository contadorRepository;
    private final FilaService filaService;
    private final EstatisticaService estatisticaService;
    private final SenhaMapper mapper;
    private final PublicadorDeEventos publicador;

    public SenhaService(SenhaRepository senhaRepository,
                        ContadorSenhaRepository contadorRepository,
                        FilaService filaService,
                        EstatisticaService estatisticaService,
                        SenhaMapper mapper,
                        PublicadorDeEventos publicador) {
        this.senhaRepository = senhaRepository;
        this.contadorRepository = contadorRepository;
        this.filaService = filaService;
        this.estatisticaService = estatisticaService;
        this.mapper = mapper;
        this.publicador = publicador;
    }

    @Transactional
    public SenhaEmitidaResponse emitir(CriarSenhaRequest request) {
        LocalDate hoje = LocalDate.now();
        ContadorSenha contador = obterContador(request.tipo(), hoje);

        Senha senha = new Senha(
                request.tipo(),
                contador.proximoNumero(),
                hoje,
                normalizar(request.cliente()),
                request.cpf(),
                request.telefone(),
                normalizar(request.servico()),
                normalizar(request.observacao()),
                LocalDateTime.now()
        );
        senhaRepository.save(senha);
        senhaRepository.flush();

        SenhaResponse response = mapper.paraResponse(senha);
        publicador.publicar(EventoFila.atualizacao("senha-emitida", mapper.paraPainel(senha)));
        log.info("Senha {} emitida ({})", senha.getCodigo(), senha.getTipo());

        int posicao = filaService.posicaoNaFila(senha.getId());
        int pessoasNaFrente = Math.max(posicao, 0);
        return new SenhaEmitidaResponse(
                response,
                pessoasNaFrente,
                estatisticaService.previsaoEsperaMinutos(pessoasNaFrente)
        );
    }

    @Transactional(readOnly = true)
    public SenhaResponse buscar(Long id) {
        return mapper.paraResponse(buscarEntidade(id));
    }

    @Transactional
    public SenhaResponse cancelar(Long id) {
        Senha senha = buscarEntidade(id);
        try {
            senha.cancelar(LocalDateTime.now());
        } catch (IllegalStateException e) {
            throw new RegraDeNegocioException(e.getMessage(), e);
        }
        senhaRepository.save(senha);

        SenhaResponse response = mapper.paraResponse(senha);
        publicador.publicar(EventoFila.atualizacao("senha-cancelada", mapper.paraPainel(senha)));
        log.info("Senha {} cancelada", senha.getCodigo());
        return response;
    }

    Senha buscarEntidade(Long id) {
        return senhaRepository.findById(id)
                .orElseThrow(() -> RecursoNaoEncontradoException.senha(id));
    }

    /**
     * Obtém (ou cria) o contador do dia com lock pessimista.
     *
     * <p>Se duas requisições simultâneas tentarem criar o mesmo contador, uma perde na
     * constraint única; nesse caso relemos o registro que a outra acabou de gravar.</p>
     */
    private ContadorSenha obterContador(TipoSenha tipo, LocalDate data) {
        return contadorRepository.findByTipoAndDataReferencia(tipo, data)
                .orElseGet(() -> criarContador(tipo, data));
    }

    private ContadorSenha criarContador(TipoSenha tipo, LocalDate data) {
        try {
            return contadorRepository.saveAndFlush(new ContadorSenha(tipo, data));
        } catch (DataIntegrityViolationException e) {
            return contadorRepository.findByTipoAndDataReferencia(tipo, data)
                    .orElseThrow(() -> new RegraDeNegocioException(
                            "Não foi possível gerar o número da senha. Tente novamente.", e));
        }
    }

    private String normalizar(String valor) {
        if (valor == null) {
            return null;
        }
        String limpo = valor.trim();
        return limpo.isEmpty() ? null : limpo;
    }
}
