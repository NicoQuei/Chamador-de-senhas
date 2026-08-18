package br.com.chamador.api.controller;

import br.com.chamador.application.dto.EstatisticasResponse;
import br.com.chamador.application.dto.PainelResponse;
import br.com.chamador.application.service.EstatisticaService;
import br.com.chamador.application.service.PainelService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de leitura do painel da TV e dos indicadores. */
@RestController
@RequestMapping("/api")
public class PainelController {

    private final PainelService painelService;
    private final EstatisticaService estatisticaService;

    public PainelController(PainelService painelService, EstatisticaService estatisticaService) {
        this.painelService = painelService;
        this.estatisticaService = estatisticaService;
    }

    @GetMapping("/painel")
    public PainelResponse painel() {
        return painelService.montar();
    }

    @GetMapping("/estatisticas")
    public EstatisticasResponse estatisticas() {
        return estatisticaService.doDia();
    }
}
