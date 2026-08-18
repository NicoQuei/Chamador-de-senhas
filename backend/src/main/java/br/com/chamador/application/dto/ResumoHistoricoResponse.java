package br.com.chamador.application.dto;

/**
 * Totais do recorte filtrado no histórico.
 *
 * <p>Construído diretamente pela consulta JPQL (projeção), então vale para toda a base
 * filtrada e não apenas para a página exibida.</p>
 */
public record ResumoHistoricoResponse(
        long total,
        long finalizadas,
        long naoCompareceram,
        long canceladas,
        long prioridade,
        long normal,
        long tempoMedioEsperaSegundos,
        long tempoMedioAtendimentoSegundos
) {

    /** Assinatura usada pelo JPQL: as somas vêm como Long e as médias como Double. */
    public ResumoHistoricoResponse(Long total, Long finalizadas, Long naoCompareceram,
                                   Long canceladas, Long prioridade, Long normal,
                                   Double mediaEspera, Double mediaAtendimento) {
        this(
                valor(total),
                valor(finalizadas),
                valor(naoCompareceram),
                valor(canceladas),
                valor(prioridade),
                valor(normal),
                (long) (mediaEspera == null ? 0d : mediaEspera.doubleValue()),
                (long) (mediaAtendimento == null ? 0d : mediaAtendimento.doubleValue())
        );
    }

    private static long valor(Long numero) {
        return numero == null ? 0L : numero;
    }
}
