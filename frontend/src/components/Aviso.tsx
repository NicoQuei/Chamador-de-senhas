import { useCallback, useEffect, useRef, useState } from 'react'
import { Icone, type NomeIcone } from './Icone'
import './Aviso.css'

export type TipoAviso = 'erro' | 'sucesso' | 'info'

export interface AvisoAtual {
  tipo: TipoAviso
  texto: string
}

const DURACAO_MS = 4500

/** Mensagens efêmeras de sucesso/erro para as ações do operador. */
export function useAviso() {
  const [aviso, setAviso] = useState<AvisoAtual | null>(null)
  const temporizador = useRef<number>(0)

  const mostrar = useCallback((tipo: TipoAviso, texto: string) => {
    window.clearTimeout(temporizador.current)
    setAviso({ tipo, texto })
    temporizador.current = window.setTimeout(() => setAviso(null), DURACAO_MS)
  }, [])

  const limpar = useCallback(() => {
    window.clearTimeout(temporizador.current)
    setAviso(null)
  }, [])

  useEffect(() => () => window.clearTimeout(temporizador.current), [])

  return { aviso, mostrar, limpar }
}

export function Aviso({ aviso, aoFechar }: { aviso: AvisoAtual | null; aoFechar: () => void }) {
  if (!aviso) return null

  const icone: NomeIcone =
    aviso.tipo === 'erro' ? 'alerta' : aviso.tipo === 'sucesso' ? 'check' : 'documento'

  return (
    <div className={`aviso aviso--${aviso.tipo}`} role="status" aria-live="polite">
      <span className="aviso__icone">
        <Icone nome={icone} tamanho={18} />
      </span>
      <span className="aviso__texto">{aviso.texto}</span>
      <button className="aviso__fechar" onClick={aoFechar} aria-label="Fechar aviso">
        <Icone nome="ausente" tamanho={16} />
      </button>
    </div>
  )
}
