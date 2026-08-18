package br.com.chamador.application.service;

import br.com.chamador.application.dto.GuicheRequest;
import br.com.chamador.application.dto.GuicheResponse;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Cadastro e situação das posições de atendimento. */
@Service
public class GuicheService {

    private static final List<StatusSenha> OCUPANDO_GUICHE =
            List.of(StatusSenha.CHAMADA, StatusSenha.EM_ATENDIMENTO);

    private final GuicheRepository guicheRepository;
    private final SenhaRepository senhaRepository;
    private final SenhaMapper mapper;
    private final PublicadorDeEventos publicador;

    public GuicheService(GuicheRepository guicheRepository,
                         SenhaRepository senhaRepository,
                         SenhaMapper mapper,
                         PublicadorDeEventos publicador) {
        this.guicheRepository = guicheRepository;
        this.senhaRepository = senhaRepository;
        this.mapper = mapper;
        this.publicador = publicador;
    }

    @Transactional(readOnly = true)
    public List<GuicheResponse> listar(boolean somenteAtivos) {
        List<Guiche> guiches = somenteAtivos
                ? guicheRepository.findByAtivoTrueOrderByNomeAsc()
                : guicheRepository.findAllByOrderByNomeAsc();
        return guiches.stream().map(this::comSenhaAtual).toList();
    }

    @Transactional(readOnly = true)
    public GuicheResponse buscar(Long id) {
        return comSenhaAtual(buscarEntidade(id));
    }

    @Transactional
    public GuicheResponse criar(GuicheRequest request) {
        String nome = request.nome().trim();
        if (guicheRepository.existsByNomeIgnoreCase(nome)) {
            throw new RegraDeNegocioException("Já existe um guichê chamado \"%s\"".formatted(nome));
        }
        Guiche guiche = new Guiche(nome, request.setor());
        if (request.ativo() != null) {
            guiche.setAtivo(request.ativo());
        }
        guicheRepository.save(guiche);
        publicador.publicar(EventoFila.atualizacao("guiche-criado"));
        return comSenhaAtual(guiche);
    }

    @Transactional
    public GuicheResponse atualizar(Long id, GuicheRequest request) {
        Guiche guiche = buscarEntidade(id);
        String nome = request.nome().trim();
        guicheRepository.findByNomeIgnoreCase(nome)
                .filter(outro -> !outro.getId().equals(id))
                .ifPresent(outro -> {
                    throw new RegraDeNegocioException(
                            "Já existe um guichê chamado \"%s\"".formatted(nome));
                });
        guiche.setNome(nome);
        guiche.setSetor(request.setor());
        if (request.ativo() != null) {
            guiche.setAtivo(request.ativo());
        }
        guicheRepository.save(guiche);
        publicador.publicar(EventoFila.atualizacao("guiche-atualizado"));
        return comSenhaAtual(guiche);
    }

    private GuicheResponse comSenhaAtual(Guiche guiche) {
        Senha atual = senhaRepository
                .findFirstByGuicheIdAndStatusInOrderByChamadoEmDesc(guiche.getId(), OCUPANDO_GUICHE)
                .orElse(null);
        return mapper.paraResponse(guiche, atual);
    }

    private Guiche buscarEntidade(Long id) {
        return guicheRepository.findById(id)
                .orElseThrow(() -> RecursoNaoEncontradoException.guiche(id));
    }
}
