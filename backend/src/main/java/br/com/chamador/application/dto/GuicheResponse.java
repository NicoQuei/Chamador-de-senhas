package br.com.chamador.application.dto;

/** Guichê com a senha que está ocupando a posição, se houver. */
public record GuicheResponse(
        Long id,
        String nome,
        String setor,
        boolean ativo,
        SenhaResponse senhaAtual
) {
}
