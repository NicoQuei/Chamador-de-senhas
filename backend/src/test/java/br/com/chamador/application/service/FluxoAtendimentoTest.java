package br.com.chamador.application.service;

import br.com.chamador.application.dto.CriarSenhaRequest;
import br.com.chamador.application.dto.FilaResponse;
import br.com.chamador.application.dto.GuicheRequest;
import br.com.chamador.application.dto.PainelResponse;
import br.com.chamador.application.dto.SenhaEmitidaResponse;
import br.com.chamador.application.dto.SenhaPainelResponse;
import br.com.chamador.application.dto.SenhaResponse;
import br.com.chamador.application.exception.RegraDeNegocioException;
import br.com.chamador.domain.model.StatusSenha;
import br.com.chamador.domain.model.TipoSenha;
import br.com.chamador.domain.repository.ContadorSenhaRepository;
import br.com.chamador.domain.repository.GuicheRepository;
import br.com.chamador.domain.repository.SenhaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class FluxoAtendimentoTest {

    @Autowired
    private SenhaService senhaService;
    @Autowired
    private AtendimentoService atendimentoService;
    @Autowired
    private GuicheService guicheService;
    @Autowired
    private FilaService filaService;
    @Autowired
    private PainelService painelService;
    @Autowired
    private SenhaRepository senhaRepository;
    @Autowired
    private GuicheRepository guicheRepository;
    @Autowired
    private ContadorSenhaRepository contadorRepository;

    private Long guiche1;
    private Long guiche2;

    @BeforeEach
    void limpar() {
        senhaRepository.deleteAll();
        contadorRepository.deleteAll();
        guicheRepository.deleteAll();
        guiche1 = guicheService.criar(new GuicheRequest("Guichê 01", "Recepção", true)).id();
        guiche2 = guicheService.criar(new GuicheRequest("Guichê 02", "Recepção", true)).id();
    }

    @Test
    @DisplayName("senhas são numeradas por tipo, com prefixo e sequência independente")
    void numeracaoPorTipo() {
        assertThat(emitir(TipoSenha.NORMAL).senha().codigo()).isEqualTo("N001");
        assertThat(emitir(TipoSenha.NORMAL).senha().codigo()).isEqualTo("N002");
        assertThat(emitir(TipoSenha.PRIORIDADE).senha().codigo()).isEqualTo("P001");
        assertThat(emitir(TipoSenha.NORMAL).senha().codigo()).isEqualTo("N003");
        assertThat(emitir(TipoSenha.PRIORIDADE).senha().codigo()).isEqualTo("P002");
    }

    @Test
    @DisplayName("a emissão informa quantas pessoas estão realmente na frente")
    void posicaoNaFilaConsideraIntercalacao() {
        emitir(TipoSenha.NORMAL);   // N001
        emitir(TipoSenha.PRIORIDADE); // P001
        SenhaEmitidaResponse normal2 = emitir(TipoSenha.NORMAL); // N002

        // Ordem projetada: P001, N001, N002 -> duas pessoas na frente.
        assertThat(normal2.pessoasNaFrente()).isEqualTo(2);
        assertThat(normal2.previsaoEsperaMinutos()).isPositive();
    }

    @Test
    @DisplayName("a fila é chamada na proporção 2 prioridades para 1 normal")
    void ordemDeChamadaRespeitaProporcao() {
        emitir(TipoSenha.NORMAL);      // N001
        emitir(TipoSenha.NORMAL);      // N002
        emitir(TipoSenha.PRIORIDADE);  // P001
        emitir(TipoSenha.PRIORIDADE);  // P002
        emitir(TipoSenha.PRIORIDADE);  // P003

        List<String> chamadas = List.of(
                chamar(guiche1), chamar(guiche2), chamar(guiche1),
                chamar(guiche2), chamar(guiche1));

        assertThat(chamadas).containsExactly("P001", "P002", "N001", "P003", "N002");
    }

    @Test
    @DisplayName("chamar a próxima finaliza automaticamente a senha anterior do guichê")
    void chamarProximaEncerraAnterior() {
        emitir(TipoSenha.NORMAL);
        emitir(TipoSenha.NORMAL);

        SenhaResponse primeira = atendimentoService.chamarProxima(guiche1, "Ana");
        atendimentoService.chamarProxima(guiche1, "Ana");

        SenhaResponse anterior = senhaService.buscar(primeira.id());
        assertThat(anterior.status()).isEqualTo(StatusSenha.FINALIZADA);
    }

    @Test
    @DisplayName("fila vazia recusa a chamada com mensagem clara")
    void filaVaziaRecusaChamada() {
        assertThatThrownBy(() -> atendimentoService.chamarProxima(guiche1, null))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Não há senhas aguardando");
    }

    @Test
    @DisplayName("rechamar mantém a senha e incrementa o contador de chamadas")
    void rechamarIncrementaContador() {
        emitir(TipoSenha.PRIORIDADE);
        SenhaResponse chamada = atendimentoService.chamarProxima(guiche1, "Ana");

        SenhaResponse rechamada = atendimentoService.rechamar(guiche1);

        assertThat(rechamada.id()).isEqualTo(chamada.id());
        assertThat(rechamada.vezesChamada()).isEqualTo(2);
        assertThat(rechamada.status()).isEqualTo(StatusSenha.CHAMADA);
    }

    @Test
    @DisplayName("rechamada não conta duas vezes na cota de prioridade")
    void rechamadaNaoDistorceProporcao() {
        emitir(TipoSenha.PRIORIDADE);  // P001
        emitir(TipoSenha.PRIORIDADE);  // P002
        emitir(TipoSenha.NORMAL);      // N001

        atendimentoService.chamarProxima(guiche1, null); // P001
        atendimentoService.rechamar(guiche1);            // P001 de novo
        atendimentoService.rechamar(guiche1);            // P001 de novo

        assertThat(chamar(guiche2)).isEqualTo("P002");
        assertThat(chamar(guiche1)).isEqualTo("N001");
    }

    @Test
    @DisplayName("ausência libera o guichê e não devolve a senha para a fila")
    void ausenciaEncerraSenha() {
        emitir(TipoSenha.NORMAL);
        SenhaResponse chamada = atendimentoService.chamarProxima(guiche1, null);

        SenhaResponse ausente = atendimentoService.marcarAusente(chamada.id());

        assertThat(ausente.status()).isEqualTo(StatusSenha.NAO_COMPARECEU);
        assertThat(filaService.aguardando()).isEmpty();
        assertThat(atendimentoService.senhaAtualDoGuiche(guiche1)).isNull();
    }

    @Test
    @DisplayName("devolver recoloca a senha no início da fila")
    void devolverVoltaParaFila() {
        emitir(TipoSenha.NORMAL);
        SenhaResponse chamada = atendimentoService.chamarProxima(guiche1, null);

        atendimentoService.devolverParaFila(chamada.id());

        assertThat(filaService.aguardando()).hasSize(1);
        assertThat(atendimentoService.senhaAtualDoGuiche(guiche1)).isNull();
    }

    @Test
    @DisplayName("senha cancelada sai da fila e não pode ser chamada")
    void cancelamentoRemoveDaFila() {
        SenhaEmitidaResponse emitida = emitir(TipoSenha.NORMAL);

        senhaService.cancelar(emitida.senha().id());

        assertThat(filaService.aguardando()).isEmpty();
        assertThatThrownBy(() -> atendimentoService.chamarProxima(guiche1, null))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("chamar uma senha específica ignora a ordem sugerida")
    void chamadaEspecifica() {
        emitir(TipoSenha.PRIORIDADE);
        SenhaEmitidaResponse normal = emitir(TipoSenha.NORMAL);

        SenhaResponse chamada = atendimentoService.chamarEspecifica(
                guiche1, normal.senha().id(), "Ana");

        assertThat(chamada.codigo()).isEqualTo("N001");
    }

    @Test
    @DisplayName("o painel mostra a última chamada em destaque e as anteriores em ordem")
    void painelOrdenaChamadas() {
        emitir(TipoSenha.NORMAL);
        emitir(TipoSenha.NORMAL);
        emitir(TipoSenha.PRIORIDADE);

        chamar(guiche1); // P001
        chamar(guiche2); // N001
        chamar(guiche1); // N002

        PainelResponse painel = painelService.montar();

        assertThat(painel.atual().codigo()).isEqualTo("N002");
        assertThat(painel.anteriores()).extracting(SenhaPainelResponse::codigo)
                .containsExactly("N001", "P001");
        assertThat(painel.guiches()).hasSize(2);
    }

    @Test
    @DisplayName("o painel expõe nome e serviço, mas nunca CPF nem telefone")
    void painelNaoVazaDadosPessoais() {
        emitir(TipoSenha.NORMAL);
        chamar(guiche1);

        SenhaPainelResponse atual = painelService.montar().atual();

        assertThat(atual.servico()).isEqualTo("Atendimento geral");
        // Nome abreviado por padrão: a TV é vista pela sala inteira.
        assertThat(atual.cliente()).isEqualTo("Cliente T.");
        assertThat(atual.getClass().getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("cpf", "cpfMascarado", "telefone", "observacao");
    }

    @Test
    @DisplayName("recepção e guichê recebem o CPF mascarado e o telefone formatado")
    void dadosDoCadastroChegamMascarados() {
        SenhaResponse senha = emitir(TipoSenha.NORMAL).senha();

        assertThat(senha.cliente()).isEqualTo("Cliente Teste");
        assertThat(senha.cpfMascarado()).isEqualTo("***.982.247-**");
        assertThat(senha.telefone()).isEqualTo("(11) 98888-7777");
        assertThat(senha.servico()).isEqualTo("Atendimento geral");
    }

    @Test
    @DisplayName("cadastro incompleto é recusado antes de gerar número de senha")
    void cadastroIncompletoNaoGeraSenha() {
        assertThatThrownBy(() -> senhaService.emitir(new CriarSenhaRequest(
                TipoSenha.NORMAL, "  ", "529.982.247-25", "11988887777", "Cadastro", null)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(filaService.aguardando()).isEmpty();
    }

    @Test
    @DisplayName("a fila expõe a próxima sugerida separada por tipo")
    void filaSeparaTipos() {
        emitir(TipoSenha.NORMAL);
        emitir(TipoSenha.PRIORIDADE);

        FilaResponse fila = filaService.montarFila();

        assertThat(fila.normal()).hasSize(1);
        assertThat(fila.prioridade()).hasSize(1);
        assertThat(fila.proximaSugerida().codigo()).isEqualTo("P001");
        assertThat(fila.proporcaoPrioridade()).isEqualTo(2);
    }

    private SenhaEmitidaResponse emitir(TipoSenha tipo) {
        return senhaService.emitir(new CriarSenhaRequest(
                tipo, "Cliente Teste", "529.982.247-25", "(11) 98888-7777",
                "Atendimento geral", null));
    }

    private String chamar(Long guicheId) {
        return atendimentoService.chamarProxima(guicheId, null).codigo();
    }
}
