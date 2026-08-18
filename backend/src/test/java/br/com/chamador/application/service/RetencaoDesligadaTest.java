package br.com.chamador.application.service;

import br.com.chamador.domain.model.Guiche;
import br.com.chamador.domain.model.Senha;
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

/**
 * Configuração desta instalação: guarda permanente.
 *
 * <p>A Central da Cidadania é órgão da Câmara Municipal e o histórico de atendimento ao
 * cidadão é documento público. Estes testes travam esse comportamento: se alguém ligar a
 * retenção sem querer, ou se o padrão do código mudar, eles quebram.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RetencaoDesligadaTest {

    @Autowired
    private RetencaoService retencaoService;

    @Autowired
    private SenhaRepository senhaRepository;

    @Autowired
    private GuicheRepository guicheRepository;

    private Guiche guiche;

    @BeforeEach
    void preparar() {
        senhaRepository.deleteAll();
        guicheRepository.deleteAll();
        guiche = guicheRepository.save(new Guiche("Guichê Teste", null));
    }

    @Test
    @DisplayName("a política vigente é de guarda permanente")
    void politicaEhPermanente() {
        RetencaoService.Politica politica = retencaoService.politica();

        assertThat(politica.anonimizarAposDias()).isZero();
        assertThat(politica.excluirAposDias()).isZero();
        assertThat(politica.guardaPermanente()).isTrue();
        assertThat(politica.pendentesDeAnonimizacao()).isZero();
    }

    @Test
    @DisplayName("atendimento de 10 anos atrás continua íntegro depois da rotina rodar")
    void registroAntigoPermaneceIntacto() {
        LocalDate antiga = LocalDate.now().minusYears(10);
        criarAtendida(antiga);

        RetencaoService.Resultado resultado = retencaoService.executar();

        assertThat(resultado.anonimizadas()).isZero();
        assertThat(resultado.excluidas()).isZero();

        Senha senha = senhaRepository.findAll().get(0);
        assertThat(senha.anonimizada()).isFalse();
        assertThat(senha.getCliente()).isEqualTo("Cidadão Teste");
        assertThat(senha.getCpf()).isEqualTo("52998224725");
        assertThat(senha.getTelefone()).isEqualTo("11988887777");
        assertThat(senhaRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("rodar a rotina várias vezes não apaga nada")
    void execucoesRepetidasNaoApagam() {
        criarAtendida(LocalDate.now().minusYears(3));
        criarAtendida(LocalDate.now().minusYears(5));

        for (int i = 0; i < 3; i++) {
            retencaoService.executar();
        }

        assertThat(senhaRepository.count()).isEqualTo(2);
        assertThat(senhaRepository.findAll()).noneMatch(Senha::anonimizada);
    }

    private void criarAtendida(LocalDate data) {
        LocalDateTime criacao = data.atTime(9, 0);
        Senha senha = new Senha(TipoSenha.NORMAL, (int) (senhaRepository.count() + 1), data,
                "Cidadão Teste", "52998224725", "11988887777", "SPS", null, criacao);
        senha.chamar(guiche, "Ana", criacao.plusSeconds(120));
        senha.finalizar(criacao.plusSeconds(420));
        senhaRepository.save(senha);
    }
}
