package br.com.chamador.domain.service;

import br.com.chamador.domain.model.Senha;
import br.com.chamador.domain.model.TipoSenha;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class PoliticaChamadaTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 8, 12);
    private static final LocalDateTime BASE = LocalDateTime.of(2026, 8, 12, 9, 0);

    private final PoliticaChamada politica = new PoliticaChamada(2);

    @Test
    @DisplayName("fila vazia não devolve senha")
    void filaVazia() {
        assertThat(politica.escolherProxima(null, null, 0)).isEmpty();
    }

    @Test
    @DisplayName("com apenas um tipo aguardando, chama esse tipo mesmo estourando a cota")
    void apenasUmTipo() {
        Senha prioridade = senha(TipoSenha.PRIORIDADE, 1, 0);
        assertThat(politica.escolherProxima(prioridade, null, 99)).contains(prioridade);

        Senha normal = senha(TipoSenha.NORMAL, 1, 0);
        assertThat(politica.escolherProxima(null, normal, 0)).contains(normal);
    }

    @Test
    @DisplayName("prioridade tem preferência enquanto a cota não estourou")
    void prioridadeAntesDaCota() {
        Senha prioridade = senha(TipoSenha.PRIORIDADE, 1, 10);
        Senha normal = senha(TipoSenha.NORMAL, 1, 0); // chegou antes

        assertThat(politica.escolherProxima(prioridade, normal, 0)).contains(prioridade);
        assertThat(politica.escolherProxima(prioridade, normal, 1)).contains(prioridade);
    }

    @Test
    @DisplayName("estourada a cota de prioridades seguidas, a vez é da fila normal")
    void cotaEstouradaLiberaNormal() {
        Senha prioridade = senha(TipoSenha.PRIORIDADE, 1, 10);
        Senha normal = senha(TipoSenha.NORMAL, 1, 20);

        assertThat(politica.escolherProxima(prioridade, normal, 2)).contains(normal);
        assertThat(politica.escolherProxima(prioridade, normal, 5)).contains(normal);
    }

    @Test
    @DisplayName("proporção zero atende por ordem de chegada pura")
    void proporcaoZeroEhFifo() {
        PoliticaChamada fifo = new PoliticaChamada(0);
        Senha prioridade = senha(TipoSenha.PRIORIDADE, 1, 30);
        Senha normal = senha(TipoSenha.NORMAL, 1, 10);

        assertThat(fifo.escolherProxima(prioridade, normal, 0)).contains(normal);
    }

    @Test
    @DisplayName("ordem projetada intercala 2 prioridades para cada 1 normal")
    void ordemProjetadaIntercala() {
        List<Senha> prioridade = List.of(
                senha(TipoSenha.PRIORIDADE, 1, 0),
                senha(TipoSenha.PRIORIDADE, 2, 1),
                senha(TipoSenha.PRIORIDADE, 3, 2),
                senha(TipoSenha.PRIORIDADE, 4, 3));
        List<Senha> normal = List.of(
                senha(TipoSenha.NORMAL, 1, 0),
                senha(TipoSenha.NORMAL, 2, 1),
                senha(TipoSenha.NORMAL, 3, 2));

        List<String> codigos = politica.simularOrdemDeChamada(prioridade, normal, 0)
                .stream().map(Senha::getCodigo).toList();

        assertThat(codigos).containsExactly(
                "P001", "P002", "N001",
                "P003", "P004", "N002",
                "N003");
    }

    @Test
    @DisplayName("ordem projetada considera as prioridades já chamadas antes dela")
    void ordemProjetadaRespeitaHistorico() {
        List<Senha> prioridade = List.of(senha(TipoSenha.PRIORIDADE, 1, 0));
        List<Senha> normal = List.of(senha(TipoSenha.NORMAL, 1, 0));

        List<String> codigos = politica.simularOrdemDeChamada(prioridade, normal, 2)
                .stream().map(Senha::getCodigo).toList();

        assertThat(codigos).containsExactly("N001", "P001");
    }

    @Test
    @DisplayName("nenhuma senha normal fica presa indefinidamente com fluxo contínuo de prioridade")
    void normalNuncaMorreDeFome() {
        List<Senha> prioridade = new ArrayList<>();
        for (int i = 1; i <= 30; i++) {
            prioridade.add(senha(TipoSenha.PRIORIDADE, i, i));
        }
        List<Senha> normal = List.of(senha(TipoSenha.NORMAL, 1, 0));

        List<Senha> ordem = politica.simularOrdemDeChamada(prioridade, normal, 0);
        int posicaoDaNormal = ordem.indexOf(normal.get(0));

        assertThat(posicaoDaNormal).isEqualTo(2);
    }

    @Test
    @DisplayName("simulação devolve todas as senhas aguardando, sem perder nenhuma")
    void simulacaoNaoPerdeSenhas() {
        List<Senha> prioridade = List.of(senha(TipoSenha.PRIORIDADE, 1, 0), senha(TipoSenha.PRIORIDADE, 2, 1));
        List<Senha> normal = List.of(senha(TipoSenha.NORMAL, 1, 0), senha(TipoSenha.NORMAL, 2, 1));

        Optional<Senha> primeira = politica.escolherProxima(prioridade.get(0), normal.get(0), 0);

        assertThat(politica.simularOrdemDeChamada(prioridade, normal, 0)).hasSize(4);
        assertThat(primeira).contains(prioridade.get(0));
    }

    private Senha senha(TipoSenha tipo, int numero, int minutosDepoisDaBase) {
        return new Senha(tipo, numero, HOJE, "Cliente Teste", "52998224725", "11988887777",
                "Atendimento geral", null, BASE.plusMinutes(minutosDepoisDaBase));
    }
}
