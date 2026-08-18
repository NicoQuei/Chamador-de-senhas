package br.com.chamador.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentosTest {

    @ParameterizedTest
    @ValueSource(strings = {"529.982.247-25", "52998224725", "111.444.777-35"})
    @DisplayName("aceita CPF válido com ou sem pontuação")
    void cpfValido(String cpf) {
        assertThat(Documentos.cpfValido(cpf)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "529.982.247-24",  // dígito verificador errado
            "111.111.111-11",  // sequência repetida
            "000.000.000-00",
            "123456789",       // curto demais
            "529982247251",    // longo demais
            "abcdefghijk",
    })
    @DisplayName("recusa CPF inválido")
    void cpfInvalido(String cpf) {
        assertThat(Documentos.cpfValido(cpf)).isFalse();
    }

    @Test
    @DisplayName("CPF nulo ou vazio é inválido")
    void cpfNulo() {
        assertThat(Documentos.cpfValido(null)).isFalse();
        assertThat(Documentos.cpfValido("")).isFalse();
    }

    @Test
    @DisplayName("máscara expõe só os dígitos do meio")
    void mascaraCpf() {
        assertThat(Documentos.mascararCpf("52998224725")).isEqualTo("***.982.247-**");
        assertThat(Documentos.mascararCpf("529.982.247-25")).isEqualTo("***.982.247-**");
        assertThat(Documentos.mascararCpf("123")).isNull();
    }

    @Test
    @DisplayName("telefone aceita fixo (10) e celular (11) dígitos")
    void telefone() {
        assertThat(Documentos.telefoneValido("(11) 98888-7777")).isTrue();
        assertThat(Documentos.telefoneValido("1133334444")).isTrue();
        assertThat(Documentos.telefoneValido("988887777")).isFalse();
        assertThat(Documentos.telefoneValido("119888877771")).isFalse();
    }

    @Test
    @DisplayName("telefone é formatado conforme o tamanho")
    void formataTelefone() {
        assertThat(Documentos.formatarTelefone("11988887777")).isEqualTo("(11) 98888-7777");
        assertThat(Documentos.formatarTelefone("1133334444")).isEqualTo("(11) 3333-4444");
    }

    @Test
    @DisplayName("telefone vira número de WhatsApp com DDI e só dígitos")
    void paraWhatsapp() {
        assertThat(Documentos.paraWhatsapp("(85) 98888-7777", "55")).isEqualTo("5585988887777");
        assertThat(Documentos.paraWhatsapp("8533334444", "55")).isEqualTo("558533334444");
        // DDI ausente cai no Brasil.
        assertThat(Documentos.paraWhatsapp("85988887777", null)).isEqualTo("5585988887777");
        assertThat(Documentos.paraWhatsapp("85988887777", "  ")).isEqualTo("5585988887777");
    }

    @Test
    @DisplayName("sem telefone utilizável não há número de WhatsApp")
    void paraWhatsappInvalido() {
        // Telefone anonimizado pela retenção, ou incompleto: o botão não aparece.
        assertThat(Documentos.paraWhatsapp(null, "55")).isNull();
        assertThat(Documentos.paraWhatsapp("", "55")).isNull();
        assertThat(Documentos.paraWhatsapp("988887777", "55")).isNull();
        assertThat(Documentos.paraWhatsapp("859888877771", "55")).isNull();
    }

    @Test
    @DisplayName("nome do painel fica reconhecível sem expor o nome completo")
    void nomeResumido() {
        assertThat(Documentos.nomeResumido("Maria Aparecida da Silva")).isEqualTo("Maria S.");
        assertThat(Documentos.nomeResumido("João Souza")).isEqualTo("João S.");
        assertThat(Documentos.nomeResumido("Madonna")).isEqualTo("Madonna");
        assertThat(Documentos.nomeResumido("  ")).isNull();
        assertThat(Documentos.nomeResumido(null)).isNull();
    }
}
