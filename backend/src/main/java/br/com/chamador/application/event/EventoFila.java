package br.com.chamador.application.event;

import br.com.chamador.application.dto.SenhaPainelResponse;

import java.time.LocalDateTime;

/**
 * Evento de domínio publicado pela camada de aplicação e entregue às telas em tempo real.
 *
 * <p>São só dois tipos porque as telas mantêm o estado no servidor: {@code CHAMADA} carrega a
 * senha (o painel precisa dela para anunciar imediatamente) e {@code ATUALIZACAO} apenas avisa
 * que algo mudou, levando os clientes a recarregar o que exibem. Isso evita sincronizar
 * incrementos de estado entre três telas diferentes.</p>
 *
 * <p>O payload é o recorte de painel — a TV escuta este canal, então CPF e telefone não podem
 * trafegar por aqui. Recepção e guichê recarregam os dados completos por REST.</p>
 */
public record EventoFila(
        Tipo tipo,
        String motivo,
        SenhaPainelResponse senha,
        LocalDateTime momento
) {

    public enum Tipo {
        /** Uma senha acabou de ser chamada ou rechamada — dispara o anúncio no painel. */
        CHAMADA,
        /** A fila mudou (emissão, finalização, ausência, cancelamento, guichês). */
        ATUALIZACAO
    }

    public static EventoFila chamada(SenhaPainelResponse senha, String motivo) {
        return new EventoFila(Tipo.CHAMADA, motivo, senha, LocalDateTime.now());
    }

    public static EventoFila atualizacao(String motivo) {
        return new EventoFila(Tipo.ATUALIZACAO, motivo, null, LocalDateTime.now());
    }

    public static EventoFila atualizacao(String motivo, SenhaPainelResponse senha) {
        return new EventoFila(Tipo.ATUALIZACAO, motivo, senha, LocalDateTime.now());
    }

    /** Nome do evento no protocolo SSE. */
    public String nomeSse() {
        return tipo == Tipo.CHAMADA ? "chamada" : "atualizacao";
    }
}
