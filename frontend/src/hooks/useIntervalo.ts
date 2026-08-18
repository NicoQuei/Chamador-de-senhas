import { useEffect, useRef } from 'react'

/**
 * Executa uma ação periodicamente. Rede de segurança para o SSE: mesmo que um
 * evento se perca, a tela volta ao estado correto no próximo ciclo.
 */
export function useIntervalo(acao: () => void, intervaloMs: number) {
  const acaoRef = useRef(acao)
  acaoRef.current = acao

  useEffect(() => {
    if (intervaloMs <= 0) return
    const id = window.setInterval(() => acaoRef.current(), intervaloMs)
    return () => window.clearInterval(id)
  }, [intervaloMs])
}
