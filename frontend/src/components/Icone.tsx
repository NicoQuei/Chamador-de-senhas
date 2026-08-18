import type { ReactNode, SVGProps } from 'react'

/**
 * Conjunto de ícones do sistema.
 *
 * Desenhados na mão sobre grade de 24px, traço de 1.75 e `currentColor`, para que
 * herdem cor e peso do texto ao lado. Substituem os emojis que havia antes: emoji
 * é fonte do sistema operacional — muda de forma entre Windows, Android e a TV,
 * não aceita ajuste de traço e não acompanha a cor do tema.
 *
 * Por padrão são decorativos (`aria-hidden`). Quando o ícone for a única coisa
 * dentro de um botão, passe `titulo` — vira `<title>` e o leitor de tela anuncia.
 */

export type NomeIcone =
  | 'som'
  | 'somDesligado'
  | 'telaCheia'
  | 'alerta'
  | 'prioridade'
  | 'normal'
  | 'voltar'
  | 'avancar'
  | 'check'
  | 'ausente'
  | 'repetir'
  | 'relogio'
  | 'pessoa'
  | 'telefone'
  | 'documento'
  | 'imprimir'
  | 'trocar'
  | 'whatsapp'

interface Props extends Omit<SVGProps<SVGSVGElement>, 'name'> {
  nome: NomeIcone
  /** Tamanho em px. Use os degraus 16, 20, 24, 32 para manter o traço coerente. */
  tamanho?: number
  titulo?: string
}

const CAMINHOS: Record<NomeIcone, ReactNode> = {
  som: (
    <>
      <path d="M4 9.5v5h3.5L12 18.5v-13L7.5 9.5H4Z" />
      <path d="M15.5 9a4 4 0 0 1 0 6" />
      <path d="M18 6.5a7.5 7.5 0 0 1 0 11" />
    </>
  ),
  somDesligado: (
    <>
      <path d="M4 9.5v5h3.5L12 18.5v-13L7.5 9.5H4Z" />
      <path d="m16 9.5 4 5M20 9.5l-4 5" />
    </>
  ),
  telaCheia: (
    <>
      <path d="M4 9V4h5" />
      <path d="M20 9V4h-5" />
      <path d="M4 15v5h5" />
      <path d="M20 15v5h-5" />
    </>
  ),
  alerta: (
    <>
      <path d="M12 4 2.5 20.5h19L12 4Z" />
      <path d="M12 10v4.5" />
      <path d="M12 17.5h.01" />
    </>
  ),
  // Prioridade: pessoa com bengala — o pictograma de acessibilidade usado em
  // sinalização brasileira, mais preciso que uma estrela genérica.
  prioridade: (
    <>
      <circle cx="12" cy="4.75" r="2.25" />
      <path d="M12 9v5.5" />
      <path d="M9 10.5h6" />
      <path d="m10.5 14.5-1.5 6" />
      <path d="m13.5 14.5 1.5 6" />
    </>
  ),
  normal: (
    <>
      <circle cx="12" cy="8" r="3.25" />
      <path d="M5.5 20.5c0-3.6 2.9-6.5 6.5-6.5s6.5 2.9 6.5 6.5" />
    </>
  ),
  voltar: <path d="M15 5 8 12l7 7" />,
  avancar: <path d="m9 5 7 7-7 7" />,
  check: <path d="m4.5 12.5 5 5 10-11" />,
  ausente: (
    <>
      <path d="m5.5 5.5 13 13" />
      <path d="m18.5 5.5-13 13" />
    </>
  ),
  repetir: (
    <>
      <path d="M4 12a8 8 0 0 1 13.7-5.6L20 8.5" />
      <path d="M20 4v4.5h-4.5" />
      <path d="M20 12a8 8 0 0 1-13.7 5.6L4 15.5" />
      <path d="M4 20v-4.5h4.5" />
    </>
  ),
  relogio: (
    <>
      <circle cx="12" cy="12" r="8.5" />
      <path d="M12 7v5.3l3.2 2" />
    </>
  ),
  pessoa: (
    <>
      <circle cx="12" cy="7.5" r="3.5" />
      <path d="M4.5 20.5c0-4.1 3.4-7.5 7.5-7.5s7.5 3.4 7.5 7.5" />
    </>
  ),
  telefone: (
    <path d="M7.5 3.5h-3a1 1 0 0 0-1 1.1c.6 8.3 7.6 15.3 15.9 15.9a1 1 0 0 0 1.1-1v-3a1 1 0 0 0-.8-1l-3.2-.6a1 1 0 0 0-1 .4l-1 1.3a13 13 0 0 1-6-6l1.3-1a1 1 0 0 0 .4-1l-.6-3.2a1 1 0 0 0-1-.8Z" />
  ),
  documento: (
    <>
      <path d="M6 3.5h8L19 8v12.5H6V3.5Z" />
      <path d="M13.5 3.5V8.5H19" />
      <path d="M9 13h7M9 16.5h5" />
    </>
  ),
  imprimir: (
    <>
      <path d="M7 9V3.5h10V9" />
      <path d="M5 9h14a1 1 0 0 1 1 1v6h-3.5" />
      <path d="M4 16V10a1 1 0 0 1 1-1" />
      <path d="M4 16h3.5" />
      <path d="M7.5 13.5h9v7h-9v-7Z" />
    </>
  ),
  trocar: (
    <>
      <path d="M4 8.5h13L13.5 5" />
      <path d="M20 15.5H7l3.5 3.5" />
    </>
  ),
  // Balão de conversa com a "cauda" no canto inferior esquerdo, no mesmo traço
  // dos demais — não é a logomarca do WhatsApp, que é marca registrada.
  whatsapp: (
    <>
      <path d="M20.5 11.5a8.5 8.5 0 0 1-12.6 7.45L3.5 20.5l1.6-4.3A8.5 8.5 0 1 1 20.5 11.5Z" />
      <path d="M9 9.5c0 3 2.5 5.5 5.5 5.5" />
    </>
  ),
}

export function Icone({ nome, tamanho = 20, titulo, ...resto }: Props) {
  return (
    <svg
      xmlns="http://www.w3.org/2000/svg"
      width={tamanho}
      height={tamanho}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={1.75}
      strokeLinecap="round"
      strokeLinejoin="round"
      role={titulo ? 'img' : undefined}
      aria-hidden={titulo ? undefined : true}
      focusable="false"
      {...resto}
    >
      {titulo && <title>{titulo}</title>}
      {CAMINHOS[nome]}
    </svg>
  )
}
