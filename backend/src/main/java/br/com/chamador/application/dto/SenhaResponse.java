package br.com.chamador.application.dto;

import br.com.chamador.domain.model.StatusSenha;
import br.com.chamador.domain.model.TipoSenha;

import java.time.LocalDateTime;

/**
 * Senha com os dados do cadastro, usada na recepção e no console do guichê.
 *
 * @param cpfMascarado CPF parcial ({@code ***.456.789-**}). O CPF completo não trafega
 *                     na API — os dígitos do meio bastam para conferir a identidade.
 */
public record SenhaResponse(
        Long id,
        String codigo,
        TipoSenha tipo,
        String tipoDescricao,
        boolean prioritaria,
        StatusSenha status,
        String statusDescricao,
        String cliente,
        String cpfMascarado,
        String telefone,
        String servico,
        String observacao,
        Long guicheId,
        String guicheNome,
        String atendente,
        int vezesChamada,
        LocalDateTime criadoEm,
        LocalDateTime chamadoEm,
        LocalDateTime encerradoEm,
        long esperaSegundos
) {
}
