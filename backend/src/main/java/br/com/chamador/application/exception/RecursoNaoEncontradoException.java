package br.com.chamador.application.exception;

/** Recurso inexistente — vira HTTP 404. */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }

    public static RecursoNaoEncontradoException senha(Long id) {
        return new RecursoNaoEncontradoException("Senha %d não encontrada".formatted(id));
    }

    public static RecursoNaoEncontradoException guiche(Long id) {
        return new RecursoNaoEncontradoException("Guichê %d não encontrado".formatted(id));
    }
}
