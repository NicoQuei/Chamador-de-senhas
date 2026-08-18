package br.com.chamador.application.service;

import br.com.chamador.config.ChamadorProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * Política de retenção de dados pessoais.
 *
 * <p>O histórico em si é barato de guardar — um posto movimentado gera cerca de 20 MB
 * por ano, e a tela de histórico é paginada no banco. O que não pode ficar indefinidamente
 * é o dado pessoal. Esta rotina apaga nome, CPF, telefone e observação das senhas antigas,
 * preservando a linha inteira para relatório: tipo, serviço, guichê, horários e durações
 * continuam lá.</p>
 *
 * <p>A exclusão definitiva existe, mas vem desligada: apagar registro é decisão da
 * operação. Ligue em {@code chamador.retencao.excluir-apos-dias} se precisar.</p>
 */
@Service
public class RetencaoService {

    private static final Logger log = LoggerFactory.getLogger(RetencaoService.class);

    /** Processa em blocos para não abrir uma transação gigante sobre a base inteira. */
    private static final int TAMANHO_DO_LOTE = 500;
    private static final int LOTES_POR_EXECUCAO = 40;

    private final RetencaoExecutor executor;
    private final ChamadorProperties properties;

    public RetencaoService(RetencaoExecutor executor, ChamadorProperties properties) {
        this.executor = executor;
        this.properties = properties;
    }

    /** Roda uma vez por dia, no horário configurado (padrão: 3h da manhã). */
    @Scheduled(cron = "0 0 ${chamador.retencao.hora-da-limpeza:3} * * *")
    public void rotinaDiaria() {
        Resultado resultado = executar();
        if (resultado.anonimizadas() > 0 || resultado.excluidas() > 0) {
            log.info("Retenção: {} senha(s) anonimizada(s), {} excluída(s), {} pendente(s)",
                    resultado.anonimizadas(), resultado.excluidas(), resultado.pendentes());
        }
    }

    public Resultado executar() {
        long anonimizadas = anonimizarAntigas();
        long excluidas = excluirAntigas();
        return new Resultado(anonimizadas, excluidas, pendentesDeAnonimizacao());
    }

    private long anonimizarAntigas() {
        ChamadorProperties.Retencao regra = properties.retencao();
        if (!regra.anonimizacaoAtiva()) {
            return 0;
        }
        LocalDate limite = LocalDate.now().minusDays(regra.anonimizarAposDias());

        long total = 0;
        for (int lote = 0; lote < LOTES_POR_EXECUCAO; lote++) {
            int processadas = executor.anonimizarLote(limite, TAMANHO_DO_LOTE);
            total += processadas;
            if (processadas < TAMANHO_DO_LOTE) {
                break; // acabou o que havia para fazer
            }
        }
        return total;
    }

    private long excluirAntigas() {
        ChamadorProperties.Retencao regra = properties.retencao();
        if (!regra.exclusaoAtiva()) {
            return 0;
        }
        return executor.excluirAnterioresA(LocalDate.now().minusDays(regra.excluirAposDias()));
    }

    /** Política vigente, para a tela informar o que de fato acontece com os dados. */
    public Politica politica() {
        ChamadorProperties.Retencao regra = properties.retencao();
        return new Politica(
                regra.anonimizarAposDias(),
                regra.excluirAposDias(),
                pendentesDeAnonimizacao());
    }

    public long pendentesDeAnonimizacao() {
        ChamadorProperties.Retencao regra = properties.retencao();
        if (!regra.anonimizacaoAtiva()) {
            return 0;
        }
        return executor.contarPendentes(LocalDate.now().minusDays(regra.anonimizarAposDias()));
    }

    /**
     * @param anonimizadas quantas tiveram os dados pessoais apagados agora
     * @param excluidas    quantas linhas foram removidas
     * @param pendentes    quantas ainda restam para a próxima execução
     */
    public record Resultado(long anonimizadas, long excluidas, long pendentes) {
    }

    /**
     * Política de retenção vigente. Zero significa desligado.
     *
     * @param pendentesDeAnonimizacao quantos registros já venceram o prazo e aguardam a
     *                                próxima execução (sempre 0 com anonimização desligada)
     */
    public record Politica(int anonimizarAposDias, int excluirAposDias, long pendentesDeAnonimizacao) {

        /** Verdadeiro quando nada é apagado nem anonimizado — o histórico é permanente. */
        public boolean guardaPermanente() {
            return anonimizarAposDias <= 0 && excluirAposDias <= 0;
        }
    }
}
