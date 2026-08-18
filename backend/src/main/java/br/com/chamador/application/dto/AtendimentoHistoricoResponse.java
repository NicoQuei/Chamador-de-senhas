package br.com.chamador.application.dto;

import br.com.chamador.domain.model.StatusSenha;
import br.com.chamador.domain.model.TipoSenha;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Uma linha do histórico de atendimentos.
 *
 * @param anonimizada       quando verdadeiro, os campos pessoais vêm nulos porque o prazo
 *                          de retenção venceu — a linha continua válida para relatório
 * @param telefoneWhatsapp  só dígitos com DDI ({@code 5585988887777}), pronto para o link
 *                          do WhatsApp; nulo quando não há telefone utilizável
 */
public record AtendimentoHistoricoResponse(
        Long id,
        LocalDate data,
        String codigo,
        TipoSenha tipo,
        boolean prioritaria,
        StatusSenha status,
        String statusDescricao,
        String cliente,
        String cpfMascarado,
        String telefone,
        String telefoneWhatsapp,
        String servico,
        String guicheNome,
        String atendente,
        int vezesChamada,
        LocalDateTime criadoEm,
        LocalDateTime chamadoEm,
        LocalDateTime encerradoEm,
        Long esperaSegundos,
        Long atendimentoSegundos,
        boolean anonimizada
) {
}
