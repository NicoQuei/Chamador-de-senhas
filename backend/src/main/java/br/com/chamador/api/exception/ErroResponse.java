package br.com.chamador.api.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;

/** Corpo padrão de erro — o frontend mostra {@code mensagem} direto ao operador. */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErroResponse(
        int status,
        String erro,
        String mensagem,
        List<CampoInvalido> campos,
        LocalDateTime momento
) {

    public static ErroResponse de(int status, String erro, String mensagem) {
        return new ErroResponse(status, erro, mensagem, List.of(), LocalDateTime.now());
    }

    public record CampoInvalido(String campo, String mensagem) {
    }
}
