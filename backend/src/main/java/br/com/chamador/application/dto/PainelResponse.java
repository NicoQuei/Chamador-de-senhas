package br.com.chamador.application.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Estado completo do painel da TV.
 *
 * @param atual      última senha chamada em toda a operação (o destaque da tela)
 * @param anteriores chamadas imediatamente anteriores, da mais recente para a mais antiga
 * @param guiches    situação de cada posição de atendimento
 */
public record PainelResponse(
        SenhaPainelResponse atual,
        List<SenhaPainelResponse> anteriores,
        List<GuichePainelResponse> guiches,
        long aguardando,
        LocalDateTime atualizadoEm
) {

    /** Guichê como a TV precisa conhecer: nome e a senha que está atendendo. */
    public record GuichePainelResponse(
            Long id,
            String nome,
            SenhaPainelResponse senhaAtual
    ) {
    }
}
