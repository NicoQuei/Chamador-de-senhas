package br.com.chamador.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GuicheRequest(

        @NotBlank(message = "Informe o nome do guichê")
        @Size(max = 60, message = "Nome do guichê deve ter no máximo 60 caracteres")
        String nome,

        @Size(max = 80, message = "Setor deve ter no máximo 80 caracteres")
        String setor,

        Boolean ativo
) {
}
