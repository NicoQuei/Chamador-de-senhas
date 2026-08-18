package br.com.chamador.application.dto;

import java.time.LocalDate;

/** Indicadores do dia, exibidos na recepção e no console do guichê. */
public record EstatisticasResponse(
        LocalDate data,
        long emitidas,
        long aguardando,
        long aguardandoPrioridade,
        long aguardandoNormal,
        long emAtendimento,
        long finalizadas,
        long naoCompareceram,
        long canceladas,
        long tempoMedioEsperaSegundos,
        long tempoMedioAtendimentoSegundos
) {
}
