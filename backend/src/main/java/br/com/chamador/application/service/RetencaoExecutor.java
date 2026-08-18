package br.com.chamador.application.service;

import br.com.chamador.domain.model.Senha;
import br.com.chamador.domain.repository.SenhaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Operações transacionais da retenção.
 *
 * <p>Bean separado de propósito: {@code @Transactional} só vale quando a chamada passa
 * pelo proxy do Spring. Se estes métodos vivessem dentro do {@link RetencaoService} e
 * fossem chamados pelo laço interno dele, rodariam sem transação nenhuma.</p>
 */
@Component
public class RetencaoExecutor {

    private final SenhaRepository senhaRepository;

    public RetencaoExecutor(SenhaRepository senhaRepository) {
        this.senhaRepository = senhaRepository;
    }

    /** Uma transação curta por lote: se algo falhar, o que já passou permanece gravado. */
    @Transactional
    public int anonimizarLote(LocalDate limite, int tamanhoDoLote) {
        List<Senha> senhas = senhaRepository.buscarParaAnonimizar(
                limite, PageRequest.of(0, tamanhoDoLote));
        if (senhas.isEmpty()) {
            return 0;
        }
        LocalDateTime agora = LocalDateTime.now();
        senhas.forEach(senha -> senha.anonimizar(agora));
        senhaRepository.saveAll(senhas);
        return senhas.size();
    }

    @Transactional
    public int excluirAnterioresA(LocalDate limite) {
        return senhaRepository.excluirAnterioresA(limite);
    }

    @Transactional(readOnly = true)
    public long contarPendentes(LocalDate limite) {
        return senhaRepository.countByDataReferenciaLessThanAndAnonimizadoEmIsNull(limite);
    }
}
