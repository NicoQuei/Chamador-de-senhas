import type {
  CampoInvalido,
  Estatisticas,
  Fila,
  FiltrosHistorico,
  Guiche,
  Historico,
  ModeloWhatsapp,
  NovaSenha,
  Painel,
  PoliticaRetencao,
  Senha,
  SenhaEmitida,
} from './types'

const BASE = import.meta.env.VITE_API_URL ?? '/api'

/** Erro de API já com a mensagem que o backend quer mostrar ao operador. */
export class ApiError extends Error {
  readonly status: number
  /** Erros por campo, quando a falha é de validação (HTTP 400). */
  readonly campos: CampoInvalido[]

  constructor(mensagem: string, status: number, campos: CampoInvalido[] = []) {
    super(mensagem)
    this.name = 'ApiError'
    this.status = status
    this.campos = campos
  }
}

async function requisitar<T>(caminho: string, init?: RequestInit): Promise<T> {
  let resposta: Response
  try {
    resposta = await fetch(`${BASE}${caminho}`, {
      headers: { 'Content-Type': 'application/json' },
      ...init,
    })
  } catch {
    throw new ApiError('Sem conexão com o servidor', 0)
  }

  if (!resposta.ok) {
    let mensagem = `Falha na requisição (${resposta.status})`
    let campos: CampoInvalido[] = []
    try {
      const corpo = await resposta.json()
      if (corpo?.mensagem) mensagem = corpo.mensagem
      if (Array.isArray(corpo?.campos)) campos = corpo.campos
    } catch {
      // resposta sem corpo JSON — mantém a mensagem padrão
    }
    throw new ApiError(mensagem, resposta.status, campos)
  }

  if (resposta.status === 204) return undefined as T
  const texto = await resposta.text()
  return (texto ? JSON.parse(texto) : undefined) as T
}

const post = <T,>(caminho: string, corpo?: unknown) =>
  requisitar<T>(caminho, {
    method: 'POST',
    body: corpo === undefined ? undefined : JSON.stringify(corpo),
  })

export const api = {
  // Recepção
  emitirSenha: (dados: NovaSenha) => post<SenhaEmitida>('/senhas', dados),
  cancelarSenha: (id: number) => post<Senha>(`/senhas/${id}/cancelar`),
  fila: () => requisitar<Fila>('/senhas/fila'),
  estatisticas: () => requisitar<Estatisticas>('/estatisticas'),
  servicos: () => requisitar<string[]>('/servicos'),

  // Guichê
  guiches: (somenteAtivos = false) =>
    requisitar<Guiche[]>(`/guiches?somenteAtivos=${somenteAtivos}`),
  guiche: (id: number) => requisitar<Guiche>(`/guiches/${id}`),
  // Guichê livre devolve corpo vazio; normaliza para null em vez de undefined.
  senhaAtual: (guicheId: number) =>
    requisitar<Senha | null>(`/guiches/${guicheId}/senha-atual`).then((senha) => senha ?? null),
  historico: (guicheId: number, limite = 8) =>
    requisitar<Senha[]>(`/guiches/${guicheId}/historico?limite=${limite}`),
  chamarProxima: (guicheId: number, atendente?: string) =>
    post<Senha>(`/guiches/${guicheId}/chamar-proxima`, { atendente: atendente ?? null }),
  chamarEspecifica: (guicheId: number, senhaId: number, atendente?: string) =>
    post<Senha>(`/guiches/${guicheId}/chamar/${senhaId}`, { atendente: atendente ?? null }),
  rechamar: (guicheId: number) => post<Senha>(`/guiches/${guicheId}/rechamar`),

  // Atendimento
  iniciar: (senhaId: number) => post<Senha>(`/atendimentos/${senhaId}/iniciar`),
  finalizar: (senhaId: number) => post<Senha>(`/atendimentos/${senhaId}/finalizar`),
  ausente: (senhaId: number) => post<Senha>(`/atendimentos/${senhaId}/ausente`),
  devolver: (senhaId: number) => post<Senha>(`/atendimentos/${senhaId}/devolver`),

  // Painel
  painel: () => requisitar<Painel>('/painel'),

  // Histórico
  consultarHistorico: (filtros: FiltrosHistorico) =>
    requisitar<Historico>(`/historico${montarConsulta(filtros)}`),
  servicosDoHistorico: () => requisitar<string[]>('/historico/servicos'),
  modeloWhatsapp: () => requisitar<ModeloWhatsapp>('/historico/whatsapp'),
  politicaRetencao: () => requisitar<PoliticaRetencao>('/historico/retencao'),
  executarRetencao: () => post<unknown>('/historico/retencao/executar'),
}

/** Monta a query string ignorando campos vazios, que no backend significam "não filtra". */
function montarConsulta(filtros: object): string {
  const parametros = new URLSearchParams()
  for (const [chave, valor] of Object.entries(filtros)) {
    if (valor === undefined || valor === null || valor === '') continue
    parametros.set(chave, String(valor))
  }
  const consulta = parametros.toString()
  return consulta ? `?${consulta}` : ''
}

export const urlEventos = () => `${BASE}/eventos/stream`
