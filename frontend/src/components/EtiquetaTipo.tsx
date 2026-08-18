import type { TipoSenha } from '../api/types'
import { Icone } from './Icone'
import './EtiquetaTipo.css'

interface Props {
  tipo: TipoSenha
  tamanho?: 'sm' | 'md' | 'lg'
}

/**
 * Identifica o tipo da senha. Cor + ícone + texto: quem não distingue cores
 * ainda lê "Prioridade", e de longe o ícone já entrega a informação.
 */
export function EtiquetaTipo({ tipo, tamanho = 'md' }: Props) {
  const prioritaria = tipo === 'PRIORIDADE'
  return (
    <span
      className={`etiqueta etiqueta--${prioritaria ? 'prioridade' : 'normal'} etiqueta--${tamanho}`}
    >
      <Icone
        nome={prioritaria ? 'prioridade' : 'normal'}
        tamanho={tamanho === 'lg' ? 20 : 14}
      />
      {prioritaria ? 'Prioridade' : 'Normal'}
    </span>
  )
}
