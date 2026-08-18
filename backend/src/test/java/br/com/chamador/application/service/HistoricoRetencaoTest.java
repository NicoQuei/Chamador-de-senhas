package br.com.chamador.application.service;

import br.com.chamador.application.dto.AtendimentoHistoricoResponse;
import br.com.chamador.application.dto.FiltroHistorico;
import br.com.chamador.application.dto.HistoricoResponse;
import br.com.chamador.domain.model.Guiche;
import br.com.chamador.domain.model.Senha;
import br.com.chamador.domain.model.StatusSenha;
import br.com.chamador.domain.model.TipoSenha;
import br.com.chamador.domain.repository.GuicheRepository;
import br.com.chamador.domain.repository.SenhaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class HistoricoRetencaoTest {

    @Autowired
    private HistoricoService historicoService;

    @Autowired
    private RetencaoService retencaoService;

    @Autowired
    private RetencaoExecutor retencaoExecutor;

    @Autowired
    private SenhaRepository senhaRepository;

    @Autowired
    private GuicheRepository guicheRepository;

    private Guiche guiche;

    @BeforeEach
    void limpar() {
        senhaRepository.deleteAll();
        guicheRepository.deleteAll();
        guiche = guicheRepository.save(new Guiche("Guichê Teste", null));
    }

    @Test
    @DisplayName("histórico devolve página e totais de todo o recorte, não só da página")
    void paginaETotais() {
        for (int i = 1; i <= 30; i++) {
            criarAtendida(TipoSenha.NORMAL, i, "INSS", LocalDate.now());
        }

        HistoricoResponse resposta = historicoService.consultar(filtroVazio(), 0, 10);

        assertThat(resposta.pagina().conteudo()).hasSize(10);
        assertThat(resposta.pagina().totalDeItens()).isEqualTo(30);
        assertThat(resposta.pagina().totalDePaginas()).isEqualTo(3);
        assertThat(resposta.pagina().primeira()).isTrue();
        assertThat(resposta.pagina().ultima()).isFalse();
        // O resumo cobre as 30, não as 10 exibidas.
        assertThat(resposta.resumo().total()).isEqualTo(30);
        assertThat(resposta.resumo().finalizadas()).isEqualTo(30);
    }

    @Test
    @DisplayName("o tamanho da página é limitado no servidor")
    void tamanhoLimitado() {
        criarAtendida(TipoSenha.NORMAL, 1, "MEI", LocalDate.now());

        HistoricoResponse resposta = historicoService.consultar(filtroVazio(), 0, 100_000);

        assertThat(resposta.pagina().tamanho()).isEqualTo(FiltroHistorico.TAMANHO_MAXIMO);
    }

    @Test
    @DisplayName("filtra por tipo, serviço e faixa de datas")
    void filtros() {
        LocalDate hoje = LocalDate.now();
        LocalDate semanaPassada = hoje.minusDays(7);
        criarAtendida(TipoSenha.PRIORIDADE, 1, "SPS", hoje);
        criarAtendida(TipoSenha.NORMAL, 1, "SPS", hoje);
        criarAtendida(TipoSenha.NORMAL, 2, "ETUFOR", hoje);
        criarAtendida(TipoSenha.NORMAL, 3, "SPS", semanaPassada);

        assertThat(consultar(new FiltroHistorico(null, null, TipoSenha.PRIORIDADE, null, null, null, null)))
                .isEqualTo(1);
        assertThat(consultar(new FiltroHistorico(null, null, null, null, null, "SPS", null)))
                .isEqualTo(3);
        assertThat(consultar(new FiltroHistorico(hoje, hoje, null, null, null, null, null)))
                .isEqualTo(3);
        assertThat(consultar(new FiltroHistorico(hoje, hoje, null, null, null, "SPS", null)))
                .isEqualTo(2);
    }

    @Test
    @DisplayName("busca aceita CPF pontuado e trecho de nome")
    void busca() {
        criarAtendida(TipoSenha.NORMAL, 1, "MEI", LocalDate.now());

        assertThat(consultar(comBusca("529.982.247-25"))).isEqualTo(1);
        assertThat(consultar(comBusca("52998224725"))).isEqualTo(1);
        assertThat(consultar(comBusca("cliente"))).isEqualTo(1);
        assertThat(consultar(comBusca("CLIENTE"))).isEqualTo(1);
        assertThat(consultar(comBusca("inexistente"))).isZero();
    }

    @Test
    @DisplayName("médias do resumo saem das durações gravadas na senha")
    void mediasAgregadas() {
        criarAtendida(TipoSenha.NORMAL, 1, "INSS", LocalDate.now());
        criarAtendida(TipoSenha.NORMAL, 2, "INSS", LocalDate.now());

        HistoricoResponse resposta = historicoService.consultar(filtroVazio(), 0, 25);

        // Cada senha esperou 120s e foi atendida em 300s (ver criarAtendida).
        assertThat(resposta.resumo().tempoMedioEsperaSegundos()).isEqualTo(120);
        assertThat(resposta.resumo().tempoMedioAtendimentoSegundos()).isEqualTo(300);
    }

    @Test
    @DisplayName("anonimização apaga o dado pessoal e preserva a linha para relatório")
    void anonimizacaoPreservaRelatorio() {
        LocalDate antiga = LocalDate.now().minusDays(200);
        criarAtendida(TipoSenha.PRIORIDADE, 1, "ETUFOR", antiga);

        int afetadas = retencaoExecutor.anonimizarLote(LocalDate.now().minusDays(90), 500);
        assertThat(afetadas).isEqualTo(1);

        HistoricoResponse resposta = historicoService.consultar(filtroVazio(), 0, 25);
        AtendimentoHistoricoResponse linha = resposta.pagina().conteudo().get(0);

        // Some o que identifica a pessoa...
        assertThat(linha.anonimizada()).isTrue();
        assertThat(linha.cliente()).isNull();
        assertThat(linha.cpfMascarado()).isNull();
        assertThat(linha.telefone()).isNull();

        // ...e permanece tudo que o relatório usa.
        assertThat(linha.codigo()).isEqualTo("P001");
        assertThat(linha.servico()).isEqualTo("ETUFOR");
        assertThat(linha.guicheNome()).isEqualTo("Guichê Teste");
        assertThat(linha.status()).isEqualTo(StatusSenha.FINALIZADA);
        assertThat(linha.esperaSegundos()).isEqualTo(120);
        assertThat(linha.atendimentoSegundos()).isEqualTo(300);
        assertThat(resposta.resumo().total()).isEqualTo(1);
        assertThat(resposta.resumo().tempoMedioAtendimentoSegundos()).isEqualTo(300);
    }

    @Test
    @DisplayName("senha recente não é tocada pela retenção")
    void recenteNaoEhAnonimizada() {
        criarAtendida(TipoSenha.NORMAL, 1, "SPS", LocalDate.now());

        int afetadas = retencaoExecutor.anonimizarLote(LocalDate.now().minusDays(90), 500);

        assertThat(afetadas).isZero();
        assertThat(senhaRepository.findAll().get(0).anonimizada()).isFalse();
    }

    @Test
    @DisplayName("anonimizar duas vezes não muda nada nem reconta")
    void anonimizacaoEhIdempotente() {
        criarAtendida(TipoSenha.NORMAL, 1, "MEI", LocalDate.now().minusDays(200));
        LocalDate limite = LocalDate.now().minusDays(90);

        assertThat(retencaoExecutor.anonimizarLote(limite, 500)).isEqualTo(1);
        assertThat(retencaoExecutor.anonimizarLote(limite, 500)).isZero();
        assertThat(retencaoExecutor.contarPendentes(limite)).isZero();
    }

    @Test
    @DisplayName("exclusão vem desligada por padrão")
    void exclusaoDesligadaPorPadrao() {
        criarAtendida(TipoSenha.NORMAL, 1, "INSS", LocalDate.now().minusDays(5000));

        RetencaoService.Resultado resultado = retencaoService.executar();

        assertThat(resultado.excluidas()).isZero();
        assertThat(senhaRepository.count()).isEqualTo(1);
    }

    // ------------------------------------------------------------------

    private FiltroHistorico filtroVazio() {
        return new FiltroHistorico(null, null, null, null, null, null, null);
    }

    private FiltroHistorico comBusca(String termo) {
        return new FiltroHistorico(null, null, null, null, null, null, termo);
    }

    private long consultar(FiltroHistorico filtro) {
        return historicoService.consultar(filtro, 0, 25).pagina().totalDeItens();
    }

    /** Cria uma senha já atendida: 120s de espera e 300s de atendimento. */
    private void criarAtendida(TipoSenha tipo, int numero, String servico, LocalDate data) {
        LocalDateTime criacao = data.atTime(9, 0);
        Senha senha = new Senha(tipo, numero, data, "Cliente Teste " + numero,
                "52998224725", "11988887777", servico, null, criacao);
        senha.chamar(guiche, "Ana", criacao.plusSeconds(120));
        senha.finalizar(criacao.plusSeconds(420));
        senhaRepository.save(senha);
    }
}
