import './IndicadorConexao.css'

interface Props {
  conectado: boolean
}

/**
 * Estado do canal de tempo real. Numa operação de atendimento, saber que a tela
 * "congelou" é tão importante quanto o dado em si.
 */
export function IndicadorConexao({ conectado }: Props) {
  return (
    <span className={`conexao ${conectado ? 'conexao--ativa' : 'conexao--caida'}`}>
      <span className="conexao__ponto" aria-hidden="true" />
      {conectado ? 'Ao vivo' : 'Reconectando…'}
    </span>
  )
}
