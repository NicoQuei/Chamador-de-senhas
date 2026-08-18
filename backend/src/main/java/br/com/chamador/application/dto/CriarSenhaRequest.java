package br.com.chamador.application.dto;

import br.com.chamador.application.validation.Cpf;
import br.com.chamador.application.validation.Telefone;
import br.com.chamador.domain.model.TipoSenha;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cadastro feito na recepção. Todos os campos de identificação são obrigatórios. */
public record CriarSenhaRequest(

        @NotNull(message = "Informe o tipo da senha (NORMAL ou PRIORIDADE)")
        TipoSenha tipo,

        @NotBlank(message = "Informe o nome completo")
        @Size(min = 3, max = 120, message = "Nome deve ter entre 3 e 120 caracteres")
        String cliente,

        @NotBlank(message = "Informe o CPF")
        @Cpf
        String cpf,

        @NotBlank(message = "Informe o telefone")
        @Telefone
        String telefone,

        @NotBlank(message = "Informe o serviço desejado")
        @Size(max = 80, message = "Serviço deve ter no máximo 80 caracteres")
        String servico,

        @Size(max = 200, message = "Observação deve ter no máximo 200 caracteres")
        String observacao
) {
}
