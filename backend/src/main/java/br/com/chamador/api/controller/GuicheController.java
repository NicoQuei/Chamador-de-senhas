package br.com.chamador.api.controller;

import br.com.chamador.application.dto.ChamadaRequest;
import br.com.chamador.application.dto.GuicheRequest;
import br.com.chamador.application.dto.GuicheResponse;
import br.com.chamador.application.dto.SenhaResponse;
import br.com.chamador.application.service.AtendimentoService;
import br.com.chamador.application.service.GuicheService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoints do console do guichê. */
@RestController
@RequestMapping("/api/guiches")
public class GuicheController {

    private final GuicheService guicheService;
    private final AtendimentoService atendimentoService;

    public GuicheController(GuicheService guicheService, AtendimentoService atendimentoService) {
        this.guicheService = guicheService;
        this.atendimentoService = atendimentoService;
    }

    @GetMapping
    public List<GuicheResponse> listar(
            @RequestParam(name = "somenteAtivos", defaultValue = "false") boolean somenteAtivos) {
        return guicheService.listar(somenteAtivos);
    }

    @GetMapping("/{id}")
    public GuicheResponse buscar(@PathVariable Long id) {
        return guicheService.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GuicheResponse criar(@Valid @RequestBody GuicheRequest request) {
        return guicheService.criar(request);
    }

    @PutMapping("/{id}")
    public GuicheResponse atualizar(@PathVariable Long id, @Valid @RequestBody GuicheRequest request) {
        return guicheService.atualizar(id, request);
    }

    @GetMapping("/{id}/senha-atual")
    public SenhaResponse senhaAtual(@PathVariable Long id) {
        return atendimentoService.senhaAtualDoGuiche(id);
    }

    @GetMapping("/{id}/historico")
    public List<SenhaResponse> historico(@PathVariable Long id,
                                         @RequestParam(defaultValue = "10") int limite) {
        return atendimentoService.historicoDoGuiche(id, limite);
    }

    @PostMapping("/{id}/chamar-proxima")
    public SenhaResponse chamarProxima(@PathVariable Long id,
                                       @Valid @RequestBody(required = false) ChamadaRequest request) {
        ChamadaRequest corpo = request != null ? request : ChamadaRequest.vazio();
        return atendimentoService.chamarProxima(id, corpo.atendenteOuNulo());
    }

    @PostMapping("/{id}/chamar/{senhaId}")
    public SenhaResponse chamarEspecifica(@PathVariable Long id,
                                          @PathVariable Long senhaId,
                                          @Valid @RequestBody(required = false) ChamadaRequest request) {
        ChamadaRequest corpo = request != null ? request : ChamadaRequest.vazio();
        return atendimentoService.chamarEspecifica(id, senhaId, corpo.atendenteOuNulo());
    }

    @PostMapping("/{id}/rechamar")
    public SenhaResponse rechamar(@PathVariable Long id) {
        return atendimentoService.rechamar(id);
    }
}
