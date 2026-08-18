package br.com.chamador.application.dto;

import br.com.chamador.domain.model.TipoSenha;

import java.time.LocalDateTime;

/**
 * Recorte da senha exibido na TV: código, nome e serviço.
 *
 * <p>DTO separado de propósito. O painel é uma tela pública — CPF, telefone e observações
 * não podem sair por esse endpoint nem pelo canal de eventos, que a TV também escuta.</p>
 *
 * @param cliente nome como deve aparecer no painel (abreviado, conforme configuração)
 */
public record SenhaPainelResponse(
        Long id,
        String codigo,
        TipoSenha tipo,
        boolean prioritaria,
        String cliente,
        String servico,
        String guicheNome,
        int vezesChamada,
        LocalDateTime chamadoEm
) {
}
