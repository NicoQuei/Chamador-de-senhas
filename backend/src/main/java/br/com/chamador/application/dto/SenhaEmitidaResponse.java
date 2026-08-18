package br.com.chamador.application.dto;

/**
 * Retorno da emissão: além da senha, o que o atendente da recepção precisa dizer
 * ao cliente — quantas pessoas estão na frente e a previsão de espera.
 */
public record SenhaEmitidaResponse(
        SenhaResponse senha,
        int pessoasNaFrente,
        int previsaoEsperaMinutos
) {
}
