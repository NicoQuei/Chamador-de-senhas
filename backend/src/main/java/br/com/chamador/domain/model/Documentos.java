package br.com.chamador.domain.model;

/**
 * Regras de CPF e telefone.
 *
 * <p>Armazenamos sempre só os dígitos: formatar é responsabilidade da exibição, e
 * comparar/buscar por documento fica trivial.</p>
 */
public final class Documentos {

    private Documentos() {
    }

    public static String somenteDigitos(String valor) {
        return valor == null ? null : valor.replaceAll("\\D", "");
    }

    /** Validação real de CPF: dois dígitos verificadores + rejeição de sequências repetidas. */
    public static boolean cpfValido(String valor) {
        String cpf = somenteDigitos(valor);
        if (cpf == null || cpf.length() != 11) {
            return false;
        }
        // 000.000.000-00, 111.111.111-11 etc. passam no cálculo mas não existem.
        if (cpf.chars().distinct().count() == 1) {
            return false;
        }
        return digitoVerificador(cpf, 9) == charParaInt(cpf, 9)
                && digitoVerificador(cpf, 10) == charParaInt(cpf, 10);
    }

    private static int digitoVerificador(String cpf, int posicao) {
        int soma = 0;
        int peso = posicao + 1;
        for (int i = 0; i < posicao; i++) {
            soma += charParaInt(cpf, i) * peso--;
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static int charParaInt(String texto, int indice) {
        return texto.charAt(indice) - '0';
    }

    /** Telefone brasileiro: 10 dígitos (fixo) ou 11 (celular com o 9). */
    public static boolean telefoneValido(String valor) {
        String telefone = somenteDigitos(valor);
        if (telefone == null) {
            return false;
        }
        return telefone.length() == 10 || telefone.length() == 11;
    }

    /**
     * Mascara o CPF para exibição: {@code 12345678901} → {@code ***.456.789-**}.
     *
     * <p>Os dígitos do meio bastam para o atendente confirmar a identidade e são os
     * mesmos que documentos oficiais já expõem. O CPF completo nunca sai do banco.</p>
     */
    public static String mascararCpf(String valor) {
        String cpf = somenteDigitos(valor);
        if (cpf == null || cpf.length() != 11) {
            return null;
        }
        return "***.%s.%s-**".formatted(cpf.substring(3, 6), cpf.substring(6, 9));
    }

    /** {@code 11987654321} → {@code (11) 98765-4321}. */
    public static String formatarTelefone(String valor) {
        String telefone = somenteDigitos(valor);
        if (telefone == null) {
            return null;
        }
        if (telefone.length() == 11) {
            return "(%s) %s-%s".formatted(
                    telefone.substring(0, 2), telefone.substring(2, 7), telefone.substring(7));
        }
        if (telefone.length() == 10) {
            return "(%s) %s-%s".formatted(
                    telefone.substring(0, 2), telefone.substring(2, 6), telefone.substring(6));
        }
        return telefone;
    }

    /**
     * Telefone no formato que o WhatsApp exige: só dígitos, com DDI na frente.
     *
     * <p>{@code (85) 98888-7777} + DDI 55 → {@code 5585988887777}. Devolve {@code null}
     * se o telefone não for válido ou tiver sido anonimizado — sem número não há botão.</p>
     */
    public static String paraWhatsapp(String telefone, String ddi) {
        if (!telefoneValido(telefone)) {
            return null;
        }
        String numeros = somenteDigitos(ddi);
        String prefixo = numeros == null || numeros.isBlank() ? "55" : numeros;
        return prefixo + somenteDigitos(telefone);
    }

    /**
     * Primeiro nome + inicial do sobrenome, para o painel da TV.
     *
     * <p>"Maria Aparecida da Silva" → "Maria A." — a pessoa se reconhece, a sala inteira
     * não fica sabendo o nome completo de quem está sendo atendido.</p>
     */
    public static String nomeResumido(String nomeCompleto) {
        if (nomeCompleto == null || nomeCompleto.isBlank()) {
            return null;
        }
        String[] partes = nomeCompleto.trim().split("\\s+");
        if (partes.length == 1) {
            return partes[0];
        }
        String ultimo = partes[partes.length - 1];
        return "%s %s.".formatted(partes[0], ultimo.substring(0, 1).toUpperCase());
    }
}
