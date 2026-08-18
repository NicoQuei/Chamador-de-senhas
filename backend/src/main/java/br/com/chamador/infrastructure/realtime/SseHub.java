package br.com.chamador.infrastructure.realtime;

import br.com.chamador.application.event.EventoFila;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Distribui os eventos da fila para as telas conectadas via Server-Sent Events.
 *
 * <p>SSE (e não WebSocket) porque o tráfego é unidirecional servidor → tela, o
 * navegador reconecta sozinho e uma TV atrás de proxy corporativo passa em HTTP comum.</p>
 */
@Component
public class SseHub {

    private static final Logger log = LoggerFactory.getLogger(SseHub.class);
    private static final long TIMEOUT_MS = Duration.ofHours(2).toMillis();
    private static final long INTERVALO_HEARTBEAT_MS = 25_000L;

    private final Set<SseEmitter> conexoes = ConcurrentHashMap.newKeySet();
    private final AtomicLong sequencia = new AtomicLong();

    /** Registra uma nova tela e já envia o handshake para destravar o buffer do proxy. */
    public SseEmitter inscrever() {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        conexoes.add(emitter);

        emitter.onCompletion(() -> conexoes.remove(emitter));
        emitter.onTimeout(() -> {
            conexoes.remove(emitter);
            emitter.complete();
        });
        emitter.onError(erro -> conexoes.remove(emitter));

        try {
            emitter.send(SseEmitter.event()
                    .name("conectado")
                    .data("{\"conexoes\":%d}".formatted(conexoes.size()), MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            conexoes.remove(emitter);
            emitter.completeWithError(e);
        }
        log.debug("Nova conexão SSE. Total: {}", conexoes.size());
        return emitter;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void aoReceberEvento(EventoFila evento) {
        transmitir(evento);
    }

    private void transmitir(EventoFila evento) {
        if (conexoes.isEmpty()) {
            return;
        }
        String id = String.valueOf(sequencia.incrementAndGet());
        conexoes.forEach(emitter -> {
            try {
                emitter.send(SseEmitter.event()
                        .id(id)
                        .name(evento.nomeSse())
                        .data(evento, MediaType.APPLICATION_JSON));
            } catch (Exception e) {
                // Cliente saiu: descarta a conexão sem derrubar o broadcast dos demais.
                conexoes.remove(emitter);
                emitter.complete();
            }
        });
    }

    /** Mantém a conexão viva através de proxies que derrubam sockets ociosos. */
    @Scheduled(fixedRate = INTERVALO_HEARTBEAT_MS)
    public void heartbeat() {
        conexoes.forEach(emitter -> {
            try {
                emitter.send(SseEmitter.event().comment("keep-alive"));
            } catch (Exception e) {
                conexoes.remove(emitter);
                emitter.complete();
            }
        });
    }

    public int conexoesAtivas() {
        return conexoes.size();
    }
}
