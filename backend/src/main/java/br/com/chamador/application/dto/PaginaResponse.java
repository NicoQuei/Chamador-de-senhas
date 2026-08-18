package br.com.chamador.application.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Envelope de paginação próprio.
 *
 * <p>O {@code Page} do Spring Data serializa uma estrutura instável e cheia de detalhes
 * internos. Expor um envelope enxuto mantém o contrato da API sob nosso controle.</p>
 */
public record PaginaResponse<T>(
        List<T> conteudo,
        int pagina,
        int tamanho,
        long totalDeItens,
        int totalDePaginas,
        boolean primeira,
        boolean ultima
) {

    public static <E, T> PaginaResponse<T> de(Page<E> pagina, Function<E, T> conversor) {
        return new PaginaResponse<>(
                pagina.getContent().stream().map(conversor).toList(),
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages(),
                pagina.isFirst(),
                pagina.isLast()
        );
    }
}
