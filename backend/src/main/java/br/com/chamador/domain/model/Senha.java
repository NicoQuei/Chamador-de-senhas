package br.com.chamador.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Senha emitida na recepção.
 *
 * <p>As transições de estado ficam na própria entidade: quem chama, chama
 * {@code senha.chamar(guiche, atendente)} e a entidade garante que a transição é válida.
 * Isso evita que a regra vaze para vários serviços.</p>
 */
@Entity
@Table(name = "senha", indexes = {
        @Index(name = "idx_senha_fila", columnList = "data_referencia, status, tipo, criado_em"),
        @Index(name = "idx_senha_chamada", columnList = "data_referencia, chamado_em"),
        // Histórico: ordena por criado_em e filtra por faixa de datas.
        @Index(name = "idx_senha_historico", columnList = "criado_em"),
        // Busca por documento na tela de histórico.
        @Index(name = "idx_senha_cpf", columnList = "cpf"),
        // Varredura da rotina de retenção.
        @Index(name = "idx_senha_retencao", columnList = "data_referencia, anonimizado_em")
})
public class Senha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Código exibido ao cliente, ex.: {@code P007}. */
    @Column(nullable = false, length = 10)
    private String codigo;

    /** Sequencial do dia dentro do tipo. */
    @Column(nullable = false)
    private int numero;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoSenha tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusSenha status;

    @Column(name = "data_referencia", nullable = false)
    private LocalDate dataReferencia;

    /**
     * Nome completo informado no cadastro da recepção.
     *
     * <p>Os três campos pessoais abaixo são obrigatórios na criação (o construtor exige),
     * mas ficam anuláveis no banco porque {@link #anonimizar} os apaga quando o prazo de
     * retenção vence. É o único caminho que os deixa nulos.</p>
     */
    @Column(length = 120)
    private String cliente;

    /** Somente dígitos. Nunca sai completo da aplicação — ver {@link Documentos#mascararCpf}. */
    @Column(length = 11)
    private String cpf;

    /** Somente dígitos, com DDD. */
    @Column(length = 11)
    private String telefone;

    @Column(nullable = false, length = 80)
    private String servico;

    @Column(length = 200)
    private String observacao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "guiche_id")
    private Guiche guiche;

    @Column(length = 120)
    private String atendente;

    @Column(name = "vezes_chamada", nullable = false)
    private int vezesChamada;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "chamado_em")
    private LocalDateTime chamadoEm;

    @Column(name = "iniciado_em")
    private LocalDateTime iniciadoEm;

    @Column(name = "encerrado_em")
    private LocalDateTime encerradoEm;

    /**
     * Durações gravadas no momento em que acontecem.
     *
     * <p>Poderiam ser calculadas na consulta, mas aí toda média do relatório exigiria
     * aritmética de data no SQL — que muda de dialeto em dialeto — ou carregar as linhas
     * na memória para somar em Java. Com a duração em coluna, {@code avg()} resolve, o
     * banco usa índice e o histórico pagina sem custo.</p>
     */
    @Column(name = "espera_segundos")
    private Long esperaSegundos;

    @Column(name = "atendimento_segundos")
    private Long atendimentoSegundos;

    /** Preenchido quando os dados pessoais foram descartados pela política de retenção. */
    @Column(name = "anonimizado_em")
    private LocalDateTime anonimizadoEm;

    protected Senha() {
        // JPA
    }

    public Senha(TipoSenha tipo, int numero, LocalDate dataReferencia, String cliente,
                 String cpf, String telefone, String servico, String observacao,
                 LocalDateTime criadoEm) {
        this.tipo = Objects.requireNonNull(tipo, "tipo é obrigatório");
        this.numero = numero;
        this.dataReferencia = Objects.requireNonNull(dataReferencia, "dataReferencia é obrigatória");
        this.codigo = montarCodigo(tipo, numero);
        this.status = StatusSenha.AGUARDANDO;
        this.cliente = exigir(cliente, "nome do cliente");
        this.cpf = Documentos.somenteDigitos(exigir(cpf, "CPF"));
        this.telefone = Documentos.somenteDigitos(exigir(telefone, "telefone"));
        this.servico = exigir(servico, "serviço");
        this.observacao = observacao;
        this.criadoEm = Objects.requireNonNull(criadoEm, "criadoEm é obrigatório");
        this.vezesChamada = 0;
    }

    private static String exigir(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("%s é obrigatório".formatted(campo));
        }
        return valor.trim();
    }

    public static String montarCodigo(TipoSenha tipo, int numero) {
        return "%s%03d".formatted(tipo.getPrefixo(), numero);
    }

    // ------------------------------------------------------------------
    // Transições de estado
    // ------------------------------------------------------------------

    public void chamar(Guiche guiche, String atendente, LocalDateTime momento) {
        if (status != StatusSenha.AGUARDANDO) {
            throw new IllegalStateException(
                    "Senha %s não pode ser chamada porque está %s".formatted(codigo, status.getDescricao()));
        }
        this.guiche = Objects.requireNonNull(guiche, "guichê é obrigatório");
        this.atendente = atendente;
        this.status = StatusSenha.CHAMADA;
        this.chamadoEm = momento;
        this.vezesChamada = 1;
        this.esperaSegundos = Duration.between(criadoEm, momento).toSeconds();
    }

    /** Repete a chamada da mesma senha (cliente não ouviu / não apareceu ainda). */
    public void rechamar(LocalDateTime momento) {
        if (!status.ocupaGuiche()) {
            throw new IllegalStateException(
                    "Só é possível rechamar uma senha em atendimento. Senha %s está %s"
                            .formatted(codigo, status.getDescricao()));
        }
        this.status = StatusSenha.CHAMADA;
        this.chamadoEm = momento;
        this.vezesChamada++;
    }

    public void iniciarAtendimento(LocalDateTime momento) {
        if (status != StatusSenha.CHAMADA) {
            throw new IllegalStateException(
                    "Senha %s não está aguardando o cliente no guichê".formatted(codigo));
        }
        this.status = StatusSenha.EM_ATENDIMENTO;
        this.iniciadoEm = momento;
    }

    public void finalizar(LocalDateTime momento) {
        if (!status.ocupaGuiche()) {
            throw new IllegalStateException(
                    "Senha %s não está em atendimento".formatted(codigo));
        }
        if (iniciadoEm == null) {
            this.iniciadoEm = momento;
        }
        this.status = StatusSenha.FINALIZADA;
        this.encerradoEm = momento;
        this.atendimentoSegundos = Duration.between(chamadoEm, momento).toSeconds();
    }

    public void marcarAusente(LocalDateTime momento) {
        if (!status.ocupaGuiche()) {
            throw new IllegalStateException(
                    "Senha %s não está em atendimento".formatted(codigo));
        }
        this.status = StatusSenha.NAO_COMPARECEU;
        this.encerradoEm = momento;
    }

    public void cancelar(LocalDateTime momento) {
        if (status.encerrada()) {
            throw new IllegalStateException("Senha %s já está encerrada".formatted(codigo));
        }
        this.status = StatusSenha.CANCELADA;
        this.encerradoEm = momento;
    }

    /** Devolve a senha para o fim da triagem — usada quando o guichê é liberado sem atendimento. */
    public void devolverParaFila() {
        if (!status.ocupaGuiche()) {
            throw new IllegalStateException("Senha %s não está em um guichê".formatted(codigo));
        }
        this.status = StatusSenha.AGUARDANDO;
        this.guiche = null;
        this.atendente = null;
        this.chamadoEm = null;
        this.esperaSegundos = null;
    }

    /**
     * Descarta os dados pessoais mantendo o registro do atendimento.
     *
     * <p>Chamado pela política de retenção. Depois disso a senha continua contando em
     * todos os relatórios — tipo, serviço, guichê, horários e durações permanecem —
     * mas não há mais como identificar a pessoa.</p>
     *
     * @return {@code true} se havia algo a anonimizar
     */
    public boolean anonimizar(LocalDateTime momento) {
        if (anonimizadoEm != null) {
            return false;
        }
        this.cliente = null;
        this.cpf = null;
        this.telefone = null;
        this.observacao = null;
        this.anonimizadoEm = momento;
        return true;
    }

    public boolean anonimizada() {
        return anonimizadoEm != null;
    }

    // ------------------------------------------------------------------
    // Consultas de domínio
    // ------------------------------------------------------------------

    public boolean prioritaria() {
        return tipo == TipoSenha.PRIORIDADE;
    }

    /** Tempo entre a emissão e a chamada (ou até agora, se ainda aguarda). */
    public Duration tempoDeEspera(LocalDateTime agora) {
        return Duration.between(criadoEm, chamadoEm != null ? chamadoEm : agora);
    }

    /** Tempo do atendimento propriamente dito. */
    public Duration tempoDeAtendimento() {
        if (chamadoEm == null || encerradoEm == null) {
            return Duration.ZERO;
        }
        return Duration.between(chamadoEm, encerradoEm);
    }

    // ------------------------------------------------------------------
    // Getters
    // ------------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public int getNumero() {
        return numero;
    }

    public TipoSenha getTipo() {
        return tipo;
    }

    public StatusSenha getStatus() {
        return status;
    }

    public LocalDate getDataReferencia() {
        return dataReferencia;
    }

    public String getCliente() {
        return cliente;
    }

    /** CPF completo (só dígitos). Use {@link Documentos#mascararCpf} antes de exibir. */
    public String getCpf() {
        return cpf;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getServico() {
        return servico;
    }

    public String getObservacao() {
        return observacao;
    }

    public Guiche getGuiche() {
        return guiche;
    }

    public String getAtendente() {
        return atendente;
    }

    public int getVezesChamada() {
        return vezesChamada;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getChamadoEm() {
        return chamadoEm;
    }

    public LocalDateTime getIniciadoEm() {
        return iniciadoEm;
    }

    public LocalDateTime getEncerradoEm() {
        return encerradoEm;
    }

    public Long getEsperaSegundos() {
        return esperaSegundos;
    }

    public Long getAtendimentoSegundos() {
        return atendimentoSegundos;
    }

    public LocalDateTime getAnonimizadoEm() {
        return anonimizadoEm;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Senha outra)) {
            return false;
        }
        return id != null && id.equals(outra.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "Senha[%s %s]".formatted(codigo, status);
    }
}
