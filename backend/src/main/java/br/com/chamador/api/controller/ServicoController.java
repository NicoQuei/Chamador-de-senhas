package br.com.chamador.api.controller;

import br.com.chamador.config.ChamadorProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Serviços oferecidos, para a recepção montar a lista sem hard-code no frontend. */
@RestController
@RequestMapping("/api/servicos")
public class ServicoController {

    private final ChamadorProperties properties;

    public ServicoController(ChamadorProperties properties) {
        this.properties = properties;
    }

    @GetMapping
    public List<String> listar() {
        return properties.servicos();
    }
}
