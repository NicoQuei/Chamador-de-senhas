package br.com.chamador.domain.model;

/**
 * Tipo da senha emitida na recepção.
 *
 * <p>O prefixo compõe o código exibido ao cliente (ex.: {@code P001}, {@code N014}).</p>
 */
public enum TipoSenha {

    NORMAL("N", "Normal"),
    PRIORIDADE("P", "Prioridade");

    private final String prefixo;
    private final String descricao;

    TipoSenha(String prefixo, String descricao) {
        this.prefixo = prefixo;
        this.descricao = descricao;
    }

    public String getPrefixo() {
        return prefixo;
    }

    public String getDescricao() {
        return descricao;
    }
}
