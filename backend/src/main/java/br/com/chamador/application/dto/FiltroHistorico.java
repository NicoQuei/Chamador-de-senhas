package br.com.chamador.application.dto;

import br.com.chamador.domain.model.Documentos;
import br.com.chamador.domain.model.StatusSenha;
import br.com.chamador.domain.model.TipoSenha;

import java.time.LocalDate;

/**
 * Filtros da tela de histórico. Todo campo nulo significa "não filtra por isso".
 *
 * @param busca texto livre: se tiver 11 dígitos vira busca exata por CPF, senão busca
 *              por trecho do nome
 */
public record FiltroHistorico(
        LocalDate de,
        LocalDate ate,
        TipoSenha tipo,
        StatusSenha status,
        Long guicheId,
        String servico,
        String busca
) {

    /** Limite de página: impede que alguém peça 100 mil linhas de uma vez pela URL. */
    public static final int TAMANHO_MAXIMO = 100;
    public static final int TAMANHO_PADRAO = 25;

    /**
     * Normaliza o termo de busca para o formato que a consulta espera.
     *
     * <p>CPF é comparado por igualdade em coluna indexada; nome usa {@code like}, que
     * varre — por isso a tela sempre mantém uma faixa de datas junto.</p>
     */
    public String buscaNormalizada() {
        if (busca == null || busca.isBlank()) {
            return null;
        }
        String termo = busca.trim();
        String digitos = Documentos.somenteDigitos(termo);
        if (digitos != null && digitos.length() == 11) {
            return digitos;
        }
        return termo;
    }

    public String servicoNormalizado() {
        return servico == null || servico.isBlank() ? null : servico.trim();
    }

    public static int tamanhoValido(int tamanho) {
        if (tamanho <= 0) {
            return TAMANHO_PADRAO;
        }
        return Math.min(tamanho, TAMANHO_MAXIMO);
    }
}
