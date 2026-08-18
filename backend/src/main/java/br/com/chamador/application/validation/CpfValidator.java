package br.com.chamador.application.validation;

import br.com.chamador.domain.model.Documentos;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CpfValidator implements ConstraintValidator<Cpf, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        // Campo vazio é responsabilidade do @NotBlank; aqui só validamos o formato.
        if (valor == null || valor.isBlank()) {
            return true;
        }
        return Documentos.cpfValido(valor);
    }
}
