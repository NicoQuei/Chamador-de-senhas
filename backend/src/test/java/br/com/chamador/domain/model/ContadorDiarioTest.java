package br.com.chamador.domain.model;

import br.com.chamador.domain.repository.ContadorSenhaRepository;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Numeração diária.
 *
 * <p>O sequencial é uma linha em {@code contador_senha} com chave única
 * (tipo + data_referencia). Virou o dia, a chave muda, não existe contador para ela
 * e um novo nasce em zero. Estes testes fixam esse contrato com datas explícitas —
 * a emissão real usa {@code LocalDate.now()} e não daria para verificar sem esperar
 * a meia-noite.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ContadorDiarioTest {

    @Autowired
    private ContadorSenhaRepository contadorRepository;

    @Autowired
    private SenhaRepository senhaRepository;

    /**
     * Dois dias consecutivos quaisquer, deliberadamente no passado.
     *
     * <p>Datas fixas iguais à de hoje colidiriam com os contadores que os outros testes
     * criam via {@code LocalDate.now()} — a constraint (tipo + data) é justamente o que
     * este teste verifica, então ela estoura de verdade.</p>
     */
    private static final LocalDate DIA_1 = LocalDate.of(2019, 5, 6);
    private static final LocalDate DIA_2 = LocalDate.of(2019, 5, 7);

    @BeforeEach
    void limpar() {
        senhaRepository.deleteAll();
        contadorRepository.deleteAll();
    }

    @Test
    @DisplayName("o contador de cada dia é independente: vira o dia, volta a 001")
    void contadorReiniciaNoDiaSeguinte() {
        ContadorSenha ontem = contadorRepository.save(new ContadorSenha(TipoSenha.NORMAL, DIA_1));
        for (int i = 0; i < 10; i++) {
            ontem.proximoNumero();
        }
        contadorRepository.saveAndFlush(ontem);
        assertThat(ontem.getUltimoNumero()).isEqualTo(10);

        // Não existe contador para a nova data — nasce um, do zero.
        assertThat(contadorRepository.findByTipoAndDataReferencia(TipoSenha.NORMAL, DIA_2))
                .isEmpty();

        ContadorSenha hoje = contadorRepository.save(new ContadorSenha(TipoSenha.NORMAL, DIA_2));
        assertThat(hoje.proximoNumero()).isEqualTo(1);

        // E o de ontem permanece onde estava.
        assertThat(contadorRepository.findByTipoAndDataReferencia(TipoSenha.NORMAL, DIA_1))
                .get()
                .extracting(ContadorSenha::getUltimoNumero)
                .isEqualTo(10);
    }

    @Test
    @DisplayName("normal e prioridade têm contadores separados no mesmo dia")
    void contadoresSeparadosPorTipo() {
        ContadorSenha normal = contadorRepository.save(new ContadorSenha(TipoSenha.NORMAL, DIA_2));
        ContadorSenha prioridade =
                contadorRepository.save(new ContadorSenha(TipoSenha.PRIORIDADE, DIA_2));

        normal.proximoNumero();
        normal.proximoNumero();
        normal.proximoNumero();
        prioridade.proximoNumero();

        assertThat(Senha.montarCodigo(TipoSenha.NORMAL, normal.getUltimoNumero()))
                .isEqualTo("N003");
        assertThat(Senha.montarCodigo(TipoSenha.PRIORIDADE, prioridade.getUltimoNumero()))
                .isEqualTo("P001");
    }

    @Test
    @DisplayName("dois dias podem ter o mesmo código sem colidir — a data os separa")
    void mesmoCodigoEmDiasDiferentes() {
        senhaRepository.save(senha(TipoSenha.NORMAL, 1, DIA_1));
        senhaRepository.saveAndFlush(senha(TipoSenha.NORMAL, 1, DIA_2));

        List<Senha> todas = senhaRepository.findAll();
        assertThat(todas).hasSize(2);
        assertThat(todas).allMatch(s -> s.getCodigo().equals("N001"));

        // A fila e o painel filtram por data, então cada dia enxerga só a sua.
        assertThat(senhaRepository.findByDataReferencia(DIA_2)).hasSize(1);
        assertThat(senhaRepository.findByDataReferencia(DIA_1)).hasSize(1);
    }

    @Test
    @DisplayName("senha não chamada de ontem some da fila de hoje")
    void senhaDeOntemNaoApareceHoje() {
        senhaRepository.saveAndFlush(senha(TipoSenha.NORMAL, 7, DIA_1));

        List<Senha> filaDeHoje = senhaRepository
                .findByDataReferenciaAndStatusOrderByCriadoEmAsc(DIA_2, StatusSenha.AGUARDANDO);

        assertThat(filaDeHoje).isEmpty();
        // Continua no banco, visível apenas no histórico.
        assertThat(senhaRepository.findByDataReferencia(DIA_1)).hasSize(1);
    }

    private Senha senha(TipoSenha tipo, int numero, LocalDate data) {
        return new Senha(tipo, numero, data, "Cidadão Teste", "52998224725",
                "11988887777", "SPS", null, data.atTime(9, 0));
    }
}
