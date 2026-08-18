/**
 * Máscaras e validação de CPF/telefone no cliente.
 *
 * A validação aqui é para dar retorno imediato ao atendente enquanto ele digita —
 * o backend valida de novo, com as mesmas regras, porque validação de cliente
 * nunca é garantia.
 */

export const digitos = (valor: string) => valor.replace(/\D/g, '')

/** Formata progressivamente enquanto digita: `529` → `529`, `5299822` → `529.982.2`. */
export function mascararCpf(valor: string): string {
  const numeros = digitos(valor).slice(0, 11)
  return numeros
    .replace(/^(\d{3})(\d)/, '$1.$2')
    .replace(/^(\d{3})\.(\d{3})(\d)/, '$1.$2.$3')
    .replace(/^(\d{3})\.(\d{3})\.(\d{3})(\d)/, '$1.$2.$3-$4')
}

/** `11988887777` → `(11) 98888-7777`; fixo vira `(11) 3333-4444`. */
export function mascararTelefone(valor: string): string {
  const numeros = digitos(valor).slice(0, 11)
  if (numeros.length <= 2) return numeros.replace(/^(\d{0,2})/, '($1')
  if (numeros.length <= 6) return numeros.replace(/^(\d{2})(\d{0,4})/, '($1) $2')
  if (numeros.length <= 10) return numeros.replace(/^(\d{2})(\d{4})(\d{0,4})/, '($1) $2-$3')
  return numeros.replace(/^(\d{2})(\d{5})(\d{0,4})/, '($1) $2-$3')
}

/** Mesmo algoritmo do backend: dois dígitos verificadores + rejeição de repetições. */
export function cpfValido(valor: string): boolean {
  const cpf = digitos(valor)
  if (cpf.length !== 11) return false
  if (/^(\d)\1{10}$/.test(cpf)) return false

  const verificador = (ate: number) => {
    let soma = 0
    let peso = ate + 1
    for (let i = 0; i < ate; i++) soma += Number(cpf[i]) * peso--
    const resto = soma % 11
    return resto < 2 ? 0 : 11 - resto
  }

  return verificador(9) === Number(cpf[9]) && verificador(10) === Number(cpf[10])
}

export function telefoneValido(valor: string): boolean {
  const numeros = digitos(valor)
  return numeros.length === 10 || numeros.length === 11
}

export function nomeValido(valor: string): boolean {
  return valor.trim().length >= 3
}
