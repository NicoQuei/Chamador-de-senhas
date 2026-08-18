package br.com.chamador.infrastructure.realtime;

import br.com.chamador.application.event.EventoFila;
import br.com.chamador.application.port.PublicadorDeEventos;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Adaptador da porta de eventos para o mecanismo do Spring.
 *
 * <p>Publicar aqui não envia nada imediatamente: quem entrega é o {@link SseHub},
 * depois do commit da transação. Assim nenhuma tela é avisada de uma mudança que
 * ainda poderia sofrer rollback.</p>
 */
@Component
public class SpringPublicadorDeEventos implements PublicadorDeEventos {

    private final ApplicationEventPublisher publisher;

    public SpringPublicadorDeEventos(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publicar(EventoFila evento) {
        publisher.publishEvent(evento);
    }
}
