package br.com.chamador.api.controller;

import br.com.chamador.application.dto.CriarSenhaRequest;
import br.com.chamador.application.dto.FilaResponse;
import br.com.chamador.application.dto.SenhaEmitidaResponse;
import br.com.chamador.application.dto.SenhaResponse;
import br.com.chamador.application.service.FilaService;
import br.com.chamador.application.service.SenhaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/** Endpoints da recepção. */
@RestController
@RequestMapping("/api/senhas")
public class SenhaController {

    private final SenhaService senhaService;
    private final FilaService filaService;

    public SenhaController(SenhaService senhaService, FilaService filaService) {
        this.senhaService = senhaService;
        this.filaService = filaService;
    }

    @PostMapping
    public ResponseEntity<SenhaEmitidaResponse> emitir(@Valid @RequestBody CriarSenhaRequest request,
                                                       UriComponentsBuilder uriBuilder) {
        SenhaEmitidaResponse emitida = senhaService.emitir(request);
        URI uri = uriBuilder.path("/api/senhas/{id}")
                .buildAndExpand(emitida.senha().id())
                .toUri();
        return ResponseEntity.created(uri).body(emitida);
    }

    @GetMapping("/fila")
    public FilaResponse fila() {
        return filaService.montarFila();
    }

    @GetMapping("/{id}")
    public SenhaResponse buscar(@PathVariable Long id) {
        return senhaService.buscar(id);
    }

    @PostMapping("/{id}/cancelar")
    public SenhaResponse cancelar(@PathVariable Long id) {
        return senhaService.cancelar(id);
    }
}
