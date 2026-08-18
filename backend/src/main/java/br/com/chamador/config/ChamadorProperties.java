package br.com.chamador.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Parâmetros operacionais do chamador (prefixo {@code chamador} no application.yml).
 *
 * @param proporcaoPrioridade          prioritárias consecutivas antes de obrigar uma normal (0 = FIFO puro)
 * @param tamanhoHistoricoPainel       quantas chamadas anteriores a TV exibe
 * @param previsaoPadraoMinutos        tempo de atendimento assumido enquanto não há histórico do dia
 * @param exibirNomeCompletoNoPainel   {@code false} mostra "Maria A." na TV; {@code true} mostra o nome inteiro
 * @param servicos                     opções de serviço oferecidas na recepção
 * @param origensPermitidas            origens liberadas no CORS para o frontend
 * @param guichesIniciais              guichês criados na primeira execução
 * @param retencao                     política de descarte de dados pessoais
 * @param whatsapp                     mensagem de contato disparada pelo histórico
 */
@ConfigurationProperties(prefix = "chamador")
public record ChamadorProperties(
        int proporcaoPrioridade,
        int tamanhoHistoricoPainel,
        int previsaoPadraoMinutos,
        boolean exibirNomeCompletoNoPainel,
        List<String> servicos,
        List<String> origensPermitidas,
        List<String> guichesIniciais,
        Retencao retencao,
        Whatsapp whatsapp
) {

    /**
     * Mensagem pré-definida do botão de WhatsApp no histórico.
     *
     * @param ativo    liga o botão na tela
     * @param ddi      código do país prefixado ao telefone (Brasil = 55)
     * @param mensagem texto com os marcadores {@code {nome}}, {@code {senha}},
     *                 {@code {servico}} e {@code {data}}, substituídos por linha
     */
    public record Whatsapp(boolean ativo, String ddi, String mensagem) {

        private static final String PADRAO =
                "Olá, {nome}! Aqui é a Central da Cidadania da Câmara Municipal de "
                        + "Fortaleza. Entramos em contato sobre o seu atendimento de "
                        + "{servico} (senha {senha}) do dia {data}. Ficamos à disposição.";

        public Whatsapp {
            if (ddi == null || ddi.isBlank()) {
                ddi = "55";
            }
            if (mensagem == null || mensagem.isBlank()) {
                mensagem = PADRAO;
            }
        }
    }

    /**
     * Retenção de dados pessoais.
     *
     * @param anonimizarAposDias dias até apagar nome/CPF/telefone mantendo a linha (0 = desligado)
     * @param excluirAposDias    dias até remover a linha (0 = desligado)
     * @param horaDaLimpeza      hora do dia (0-23) em que a rotina roda
     */
    public record Retencao(int anonimizarAposDias, int excluirAposDias, int horaDaLimpeza) {

        public Retencao {
            if (horaDaLimpeza < 0 || horaDaLimpeza > 23) {
                horaDaLimpeza = 3;
            }
        }

        public boolean anonimizacaoAtiva() {
            return anonimizarAposDias > 0;
        }

        public boolean exclusaoAtiva() {
            return excluirAposDias > 0;
        }
    }

    public ChamadorProperties {
        // Sem configuração explícita, nada é descartado. Perder registro por omissão
        // é irreversível; guardar de mais, não.
        if (retencao == null) {
            retencao = new Retencao(0, 0, 3);
        }
        if (whatsapp == null) {
            whatsapp = new Whatsapp(true, "55", null);
        }
        if (tamanhoHistoricoPainel <= 0) {
            tamanhoHistoricoPainel = 4;
        }
        if (previsaoPadraoMinutos <= 0) {
            previsaoPadraoMinutos = 5;
        }
        if (servicos == null || servicos.isEmpty()) {
            servicos = List.of("Atendimento geral");
        }
        if (origensPermitidas == null || origensPermitidas.isEmpty()) {
            origensPermitidas = List.of("http://localhost:5173", "http://127.0.0.1:5173");
        }
        if (guichesIniciais == null) {
            guichesIniciais = List.of();
        }
    }
}
