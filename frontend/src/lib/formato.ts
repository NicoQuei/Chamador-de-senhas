/** Formata segundos como "3 min" / "1 h 20 min" / "45 s". */
export function duracao(segundos: number): string {
  if (!segundos || segundos < 0) return '—'
  if (segundos < 60) return `${Math.round(segundos)} s`
  const minutos = Math.round(segundos / 60)
  if (minutos < 60) return `${minutos} min`
  const horas = Math.floor(minutos / 60)
  const resto = minutos % 60
  return resto === 0 ? `${horas} h` : `${horas} h ${resto} min`
}

/** "14:32" a partir de um ISO do backend. */
export function hora(iso?: string | null): string {
  if (!iso) return '—'
  const data = new Date(iso)
  if (Number.isNaN(data.getTime())) return '—'
  return data.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' })
}

/** "14:32:07" — usado no relógio do painel. */
export function horaCompleta(data: Date): string {
  return data.toLocaleTimeString('pt-BR', {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  })
}

export function dataPorExtenso(data: Date): string {
  const texto = data.toLocaleDateString('pt-BR', {
    weekday: 'long',
    day: '2-digit',
    month: 'long',
  })
  return texto.charAt(0).toUpperCase() + texto.slice(1)
}

/** "P007" → "P, zero, zero, sete" para a leitura em voz alta sair inteligível. */
export function codigoFalado(codigo: string): string {
  return codigo
    .split('')
    .map((caractere) => (caractere === '0' ? 'zero' : caractere))
    .join(', ')
}

/** "Guichê 03" → "Guichê 3" (evita a voz ler "zero três"). */
export function guicheFalado(nome: string): string {
  return nome.replace(/\b0+(\d)/g, '$1')
}

/** "Maria A." → "Maria A" — sem o ponto final, que a síntese lê como pausa estranha. */
export function nomeFalado(nome: string): string {
  return nome.replace(/\.$/, '').trim()
}

/**
 * "Guichê 01" → "01".
 *
 * No painel a palavra "GUICHÊ" já é o rótulo acima do número, então repeti-la dentro
 * do número roubaria o espaço que faz a leitura funcionar de longe. Se o nome não
 * tiver dígito nenhum (ex.: "Mesa Azul"), devolve o nome inteiro.
 */
export function numeroDoGuiche(nome: string | null | undefined): string {
  if (!nome) return '—'
  const digitos = nome.match(/\d+/)
  return digitos ? digitos[0] : nome
}
