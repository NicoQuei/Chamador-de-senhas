export type TipoSenha = 'NORMAL' | 'PRIORIDADE'

export type StatusSenha =
  | 'AGUARDANDO'
  | 'CHAMADA'
  | 'EM_ATENDIMENTO'
  | 'FINALIZADA'
  | 'NAO_COMPARECEU'
  | 'CANCELADA'

/** Senha com os dados do cadastro — recepção e guichê. */
export interface Senha {
  id: number
  codigo: string
  tipo: TipoSenha
  tipoDescricao: string
  prioritaria: boolean
  status: StatusSenha
  statusDescricao: string
  cliente: string
  /** CPF parcial vindo do servidor (`***.456.789-**`). O completo nunca trafega. */
  cpfMascarado: string
  telefone: string
  servico: string
  observacao?: string | null
  guicheId?: number | null
  guicheNome?: string | null
  atendente?: string | null
  vezesChamada: number
  criadoEm: string
  chamadoEm?: string | null
  encerradoEm?: string | null
  esperaSegundos: number
}

/** Recorte público da senha — é tudo que o painel da TV recebe. */
export interface SenhaPainel {
  id: number
  codigo: string
  tipo: TipoSenha
  prioritaria: boolean
  cliente: string
  servico: string
  guicheNome?: string | null
  vezesChamada: number
  chamadoEm?: string | null
}

export interface SenhaEmitida {
  senha: Senha
  pessoasNaFrente: number
  previsaoEsperaMinutos: number
}

export interface Fila {
  prioridade: Senha[]
  normal: Senha[]
  emAtendimento: Senha[]
  proximaSugerida?: Senha | null
  proporcaoPrioridade: number
}

export interface Guiche {
  id: number
  nome: string
  setor?: string | null
  ativo: boolean
  senhaAtual?: Senha | null
}

export interface GuichePainel {
  id: number
  nome: string
  senhaAtual?: SenhaPainel | null
}

export interface Painel {
  atual?: SenhaPainel | null
  anteriores: SenhaPainel[]
  guiches: GuichePainel[]
  aguardando: number
  atualizadoEm: string
}

export interface Estatisticas {
  data: string
  emitidas: number
  aguardando: number
  aguardandoPrioridade: number
  aguardandoNormal: number
  emAtendimento: number
  finalizadas: number
  naoCompareceram: number
  canceladas: number
  tempoMedioEsperaSegundos: number
  tempoMedioAtendimentoSegundos: number
}

export interface EventoFila {
  tipo: 'CHAMADA' | 'ATUALIZACAO'
  motivo: string
  senha?: SenhaPainel | null
  momento: string
}

/** Cadastro da recepção — todos os campos são obrigatórios. */
export interface NovaSenha {
  tipo: TipoSenha
  cliente: string
  cpf: string
  telefone: string
  servico: string
  observacao?: string
}

/** Erro de validação devolvido pelo backend por campo. */
export interface CampoInvalido {
  campo: string
  mensagem: string
}

/* -------------------------------------------------------------------------
   Histórico de atendimentos
   ------------------------------------------------------------------------- */

/**
 * Uma linha do histórico.
 *
 * Campos pessoais são anuláveis: quando `anonimizada` é true, o prazo de retenção
 * venceu e nome/CPF/telefone foram apagados. A linha continua válida para relatório.
 */
export interface AtendimentoHistorico {
  id: number
  data: string
  codigo: string
  tipo: TipoSenha
  prioritaria: boolean
  status: StatusSenha
  statusDescricao: string
  cliente: string | null
  cpfMascarado: string | null
  telefone: string | null
  /** Só dígitos com DDI (`5585988887777`), pronto para o link do WhatsApp. */
  telefoneWhatsapp: string | null
  servico: string
  guicheNome: string | null
  atendente: string | null
  vezesChamada: number
  criadoEm: string
  chamadoEm: string | null
  encerradoEm: string | null
  esperaSegundos: number | null
  atendimentoSegundos: number | null
  anonimizada: boolean
}

export interface Pagina<T> {
  conteudo: T[]
  pagina: number
  tamanho: number
  totalDeItens: number
  totalDePaginas: number
  primeira: boolean
  ultima: boolean
}

/** Totais de todo o recorte filtrado — não apenas da página exibida. */
export interface ResumoHistorico {
  total: number
  finalizadas: number
  naoCompareceram: number
  canceladas: number
  prioridade: number
  normal: number
  tempoMedioEsperaSegundos: number
  tempoMedioAtendimentoSegundos: number
}

export interface Historico {
  pagina: Pagina<AtendimentoHistorico>
  resumo: ResumoHistorico
}

export interface FiltrosHistorico {
  de?: string
  ate?: string
  tipo?: TipoSenha | ''
  status?: StatusSenha | ''
  guicheId?: number | ''
  servico?: string
  busca?: string
  pagina?: number
  tamanho?: number
}

/** Modelo da mensagem de WhatsApp, com marcadores a substituir por linha. */
export interface ModeloWhatsapp {
  ativo: boolean
  ddi: string
  mensagem: string
}

/** Política de retenção vigente no servidor. Zero significa desligado. */
export interface PoliticaRetencao {
  anonimizarAposDias: number
  excluirAposDias: number
  pendentesDeAnonimizacao: number
}
