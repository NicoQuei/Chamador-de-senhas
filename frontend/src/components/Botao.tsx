import type { ButtonHTMLAttributes, ReactNode } from 'react'
import './Botao.css'

type Variante = 'primario' | 'secundario' | 'sucesso' | 'perigo' | 'fantasma'
type Tamanho = 'md' | 'lg' | 'xl'

interface Props extends ButtonHTMLAttributes<HTMLButtonElement> {
  variante?: Variante
  tamanho?: Tamanho
  carregando?: boolean
  /** Tecla de atalho exibida no canto do botão (o listener fica na tela). */
  atalho?: string
  icone?: ReactNode
  blocoInteiro?: boolean
}

export function Botao({
  variante = 'secundario',
  tamanho = 'md',
  carregando = false,
  atalho,
  icone,
  blocoInteiro = false,
  children,
  className = '',
  disabled,
  ...resto
}: Props) {
  const classes = [
    'botao',
    `botao--${variante}`,
    `botao--${tamanho}`,
    blocoInteiro ? 'botao--bloco' : '',
    carregando ? 'botao--carregando' : '',
    className,
  ]
    .filter(Boolean)
    .join(' ')

  return (
    <button className={classes} disabled={disabled || carregando} {...resto}>
      {carregando && <span className="botao__girador" aria-hidden="true" />}
      {!carregando && icone && <span className="botao__icone" aria-hidden="true">{icone}</span>}
      <span className="botao__texto">{children}</span>
      {atalho && !carregando && <kbd className="botao__atalho">{atalho}</kbd>}
    </button>
  )
}
