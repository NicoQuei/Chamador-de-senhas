package br.com.chamador.api.controller;

import br.com.chamador.application.dto.SenhaResponse;
import br.com.chamador.application.service.AtendimentoService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Transições de estado de uma senha já chamada. */
@RestController
@RequestMapping("/api/atendimentos")
public class AtendimentoController {

    private final AtendimentoService atendimentoService;

    public AtendimentoController(AtendimentoService atendimentoService) {
        this.atendimentoService = atendimentoService;
    }

    @PostMapping("/{senhaId}/iniciar")
    public SenhaResponse iniciar(@PathVariable Long senhaId) {
        return atendimentoService.iniciarAtendimento(senhaId);
    }

    @PostMapping("/{senhaId}/finalizar")
    public SenhaResponse finalizar(@PathVariable Long senhaId) {
        return atendimentoService.finalizar(senhaId);
    }

    @PostMapping("/{senhaId}/ausente")
    public SenhaResponse ausente(@PathVariable Long senhaId) {
        return atendimentoService.marcarAusente(senhaId);
    }

    @PostMapping("/{senhaId}/devolver")
    public SenhaResponse devolver(@PathVariable Long senhaId) {
        return atendimentoService.devolverParaFila(senhaId);
    }
}
