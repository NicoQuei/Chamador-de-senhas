package br.com.chamador.application.dto;

import java.util.List;

/**
 * Fila de espera separada por tipo.
 *
 * @param proximaSugerida senha que o próximo "chamar" entregaria, segundo a política de proporção
 */
public record FilaResponse(
        List<SenhaResponse> prioridade,
        List<SenhaResponse> normal,
        List<SenhaResponse> emAtendimento,
        SenhaResponse proximaSugerida,
        int proporcaoPrioridade
) {
}
