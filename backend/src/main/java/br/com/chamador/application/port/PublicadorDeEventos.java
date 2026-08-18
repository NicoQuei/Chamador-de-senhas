package br.com.chamador.application.port;

import br.com.chamador.application.event.EventoFila;

/**
 * Porta de saída: a camada de aplicação anuncia o que aconteceu sem saber que
 * do outro lado existe SSE, WebSocket ou uma fila de mensagens.
 */
public interface PublicadorDeEventos {

    void publicar(EventoFila evento);
}
