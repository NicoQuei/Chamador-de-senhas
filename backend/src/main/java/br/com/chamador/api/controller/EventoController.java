package br.com.chamador.api.controller;

import br.com.chamador.infrastructure.realtime.SseHub;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

/** Canal de tempo real consumido pelas três telas. */
@RestController
@RequestMapping("/api/eventos")
public class EventoController {

    private final SseHub sseHub;

    public EventoController(SseHub sseHub) {
        this.sseHub = sseHub;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return sseHub.inscrever();
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return Map.of("conexoesAtivas", sseHub.conexoesAtivas());
    }
}
