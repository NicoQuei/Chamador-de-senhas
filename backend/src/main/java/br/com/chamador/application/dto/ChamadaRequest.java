package br.com.chamador.application.dto;

import jakarta.validation.constraints.Size;

/** Corpo opcional das ações do guichê — identifica quem está atendendo. */
public record ChamadaRequest(

        @Size(max = 120, message = "Nome do atendente deve ter no máximo 120 caracteres")
        String atendente
) {

    public static ChamadaRequest vazio() {
        return new ChamadaRequest(null);
    }

    public String atendenteOuNulo() {
        return atendente == null || atendente.isBlank() ? null : atendente.trim();
    }
}
