package br.com.chamador.application.dto;

/** Página do histórico acompanhada dos totais de todo o recorte filtrado. */
public record HistoricoResponse(
        PaginaResponse<AtendimentoHistoricoResponse> pagina,
        ResumoHistoricoResponse resumo
) {
}
