import { useEffect, useRef, useState } from 'react'
import { urlEventos } from '../api/client'
import type { EventoFila } from '../api/types'

interface Handlers {
  /** Uma senha acabou de ser chamada/rechamada. */
  aoChamar?: (evento: EventoFila) => void
  /** Qualquer outra mudança na fila — recarregue o que estiver na tela. */
  aoAtualizar?: (evento: EventoFila) => void
}

const RECONEXAO_MS = 3000

/**
 * Assina o canal de eventos do servidor (SSE).
 *
 * O EventSource já reconecta sozinho na maioria dos casos, mas se o backend cair
 * ele encerra de vez — por isso a reconexão explícita com temporizador.
 */
export function useEventos(handlers: Handlers): boolean {
  const [conectado, setConectado] = useState(false)
  const handlersRef = useRef(handlers)
  handlersRef.current = handlers

  useEffect(() => {
    let fonte: EventSource | null = null
    let temporizador: number | undefined
    let ativo = true

    const conectar = () => {
      if (!ativo) return
      fonte = new EventSource(urlEventos())

      fonte.addEventListener('conectado', () => setConectado(true))
      fonte.addEventListener('open', () => setConectado(true))

      fonte.addEventListener('chamada', (e) => {
        const evento = JSON.parse((e as MessageEvent).data) as EventoFila
        handlersRef.current.aoChamar?.(evento)
      })

      fonte.addEventListener('atualizacao', (e) => {
        const evento = JSON.parse((e as MessageEvent).data) as EventoFila
        handlersRef.current.aoAtualizar?.(evento)
      })

      fonte.onerror = () => {
        setConectado(false)
        fonte?.close()
        fonte = null
        if (ativo) temporizador = window.setTimeout(conectar, RECONEXAO_MS)
      }
    }

    conectar()

    return () => {
      ativo = false
      window.clearTimeout(temporizador)
      fonte?.close()
    }
  }, [])

  return conectado
}
