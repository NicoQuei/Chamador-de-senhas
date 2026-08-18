package br.com.chamador.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;

/**
 * Sequencial diário por tipo de senha.
 *
 * <p>Existe como tabela (e não como {@code max(numero) + 1}) para que a emissão simultânea
 * de duas senhas seja serializada por um lock pessimista, sem risco de código duplicado.</p>
 */
@Entity
@Table(name = "contador_senha", uniqueConstraints =
        @UniqueConstraint(name = "uk_contador_tipo_data", columnNames = {"tipo", "data_referencia"}))
public class ContadorSenha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoSenha tipo;

    @Column(name = "data_referencia", nullable = false)
    private LocalDate dataReferencia;

    @Column(name = "ultimo_numero", nullable = false)
    private int ultimoNumero;

    protected ContadorSenha() {
        // JPA
    }

    public ContadorSenha(TipoSenha tipo, LocalDate dataReferencia) {
        this.tipo = tipo;
        this.dataReferencia = dataReferencia;
        this.ultimoNumero = 0;
    }

    public int proximoNumero() {
        return ++ultimoNumero;
    }

    public Long getId() {
        return id;
    }

    public TipoSenha getTipo() {
        return tipo;
    }

    public LocalDate getDataReferencia() {
        return dataReferencia;
    }

    public int getUltimoNumero() {
        return ultimoNumero;
    }
}
