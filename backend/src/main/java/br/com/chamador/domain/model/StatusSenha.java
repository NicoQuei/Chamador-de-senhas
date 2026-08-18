package br.com.chamador.domain.model;

/**
 * Ciclo de vida da senha.
 *
 * <pre>
 * AGUARDANDO ──chamar──▶ CHAMADA ──iniciar──▶ EM_ATENDIMENTO ──finalizar──▶ FINALIZADA
 *      │                   │                        │
 *      │                   ├──ausente──▶ NAO_COMPARECEU
 *      └──cancelar────────────────────▶ CANCELADA
 * </pre>
 */
public enum StatusSenha {

    AGUARDANDO("Aguardando"),
    CHAMADA("Chamada"),
    EM_ATENDIMENTO("Em atendimento"),
    FINALIZADA("Finalizada"),
    NAO_COMPARECEU("Não compareceu"),
    CANCELADA("Cancelada");

    private final String descricao;

    StatusSenha(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    /** Senha que ainda ocupa o guichê — impede que ele chame outra sem encerrar esta. */
    public boolean ocupaGuiche() {
        return this == CHAMADA || this == EM_ATENDIMENTO;
    }

    /** Estado terminal: a senha saiu da operação. */
    public boolean encerrada() {
        return this == FINALIZADA || this == NAO_COMPARECEU || this == CANCELADA;
    }
}
