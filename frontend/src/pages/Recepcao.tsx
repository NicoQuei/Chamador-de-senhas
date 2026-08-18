import { useCallback, useEffect, useRef, useState } from 'react'
import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { api, ApiError } from '../api/client'
import type { Estatisticas, Fila, SenhaEmitida, TipoSenha } from '../api/types'
import { Aviso, useAviso } from '../components/Aviso'
import { Botao } from '../components/Botao'
import { EtiquetaTipo } from '../components/EtiquetaTipo'
import { Icone } from '../components/Icone'
import { IndicadorConexao } from '../components/IndicadorConexao'
import { Marca } from '../components/Marca'
import { useEventos } from '../hooks/useEventos'
import { useIntervalo } from '../hooks/useIntervalo'
import {
  cpfValido,
  mascararCpf,
  mascararTelefone,
  nomeValido,
  telefoneValido,
} from '../lib/documentos'
import { duracao, hora } from '../lib/formato'
import './Recepcao.css'

/** Tempo que o comprovante fica na tela antes de liberar o balcão para o próximo. */
const SEGUNDOS_COMPROVANTE = 15

interface Formulario {
  cliente: string
  cpf: string
  telefone: string
  servico: string
}

type Erros = Partial<Record<keyof Formulario, string>>

const FORMULARIO_VAZIO: Formulario = { cliente: '', cpf: '', telefone: '', servico: '' }

/** Validação local — o backend revalida tudo antes de gravar. */
function validar(form: Formulario): Erros {
  const erros: Erros = {}
  if (!nomeValido(form.cliente)) erros.cliente = 'Informe o nome completo'
  if (!form.cpf.trim()) erros.cpf = 'Informe o CPF'
  else if (!cpfValido(form.cpf)) erros.cpf = 'CPF inválido'
  if (!form.telefone.trim()) erros.telefone = 'Informe o telefone'
  else if (!telefoneValido(form.telefone)) erros.telefone = 'Telefone incompleto'
  if (!form.servico) erros.servico = 'Escolha o serviço'
  return erros
}

export function Recepcao() {
  const [form, setForm] = useState<Formulario>(FORMULARIO_VAZIO)
  const [erros, setErros] = useState<Erros>({})
  const [servicos, setServicos] = useState<string[]>([])
  const [emitindo, setEmitindo] = useState<TipoSenha | null>(null)
  const [emitida, setEmitida] = useState<SenhaEmitida | null>(null)
  const [restante, setRestante] = useState(SEGUNDOS_COMPROVANTE)
  const [estatisticas, setEstatisticas] = useState<Estatisticas | null>(null)
  const [fila, setFila] = useState<Fila | null>(null)
  const { aviso, mostrar, limpar } = useAviso()

  const campoNome = useRef<HTMLInputElement>(null)
  const formRef = useRef(form)
  formRef.current = form

  const carregar = useCallback(async () => {
    try {
      const [novasEstatisticas, novaFila] = await Promise.all([api.estatisticas(), api.fila()])
      setEstatisticas(novasEstatisticas)
      setFila(novaFila)
    } catch {
      // Silencioso: o indicador de conexão já comunica a falha.
    }
  }, [])

  const carregarServicos = useCallback(async () => {
    try {
      setServicos(await api.servicos())
    } catch {
      setServicos([])
    }
  }, [])

  useEffect(() => {
    void carregar()
    void carregarServicos()
  }, [carregar, carregarServicos])

  const conectado = useEventos({ aoAtualizar: carregar, aoChamar: carregar })
  useIntervalo(carregar, 20000)

  // Sem a lista de serviços não há como emitir senha — tenta de novo assim que o
  // servidor responder, em vez de deixar o atendente travado num select vazio.
  useEffect(() => {
    if (conectado && servicos.length === 0) void carregarServicos()
  }, [conectado, servicos.length, carregarServicos])

  const alterar = (campo: keyof Formulario, valor: string) => {
    setForm((atual) => ({ ...atual, [campo]: valor }))
    setErros((atual) => ({ ...atual, [campo]: undefined }))
  }

  const emitir = useCallback(
    async (tipo: TipoSenha) => {
      if (emitindo) return

      const dados = formRef.current
      const encontrados = validar(dados)
      if (Object.keys(encontrados).length > 0) {
        setErros(encontrados)
        mostrar('erro', 'Complete o cadastro antes de emitir a senha')
        document.getElementById(`campo-${Object.keys(encontrados)[0]}`)?.focus()
        return
      }

      setEmitindo(tipo)
      try {
        const resposta = await api.emitirSenha({
          tipo,
          cliente: dados.cliente.trim(),
          cpf: dados.cpf,
          telefone: dados.telefone,
          servico: dados.servico,
        })
        setEmitida(resposta)
        setRestante(SEGUNDOS_COMPROVANTE)
        setForm(FORMULARIO_VAZIO)
        setErros({})
      } catch (erro) {
        if (erro instanceof ApiError && erro.campos.length > 0) {
          // O backend é a autoridade: exibe o erro dele no campo correspondente.
          setErros(
            Object.fromEntries(erro.campos.map((c) => [c.campo, c.mensagem])) as Erros,
          )
          mostrar('erro', 'Revise os campos destacados')
        } else {
          mostrar(
            'erro',
            erro instanceof ApiError ? erro.message : 'Não foi possível emitir a senha',
          )
        }
      } finally {
        setEmitindo(null)
      }
    },
    [emitindo, mostrar],
  )

  // Contagem regressiva do comprovante.
  useEffect(() => {
    if (!emitida) return
    if (restante <= 0) {
      setEmitida(null)
      campoNome.current?.focus()
      return
    }
    const id = window.setTimeout(() => setRestante((valor) => valor - 1), 1000)
    return () => window.clearTimeout(id)
  }, [emitida, restante])

  /**
   * Atalhos com Alt: o formulário tem campos de texto, então teclas soltas
   * atrapalhariam a digitação.
   */
  useEffect(() => {
    const aoTeclar = (evento: KeyboardEvent) => {
      if (evento.key === 'Escape') {
        setEmitida(null)
        return
      }
      if (!evento.altKey) return
      const tecla = evento.key.toLowerCase()
      if (tecla === 'n') {
        evento.preventDefault()
        void emitir('NORMAL')
      }
      if (tecla === 'p') {
        evento.preventDefault()
        void emitir('PRIORIDADE')
      }
    }
    window.addEventListener('keydown', aoTeclar)
    return () => window.removeEventListener('keydown', aoTeclar)
  }, [emitir])

  const aguardando = estatisticas?.aguardando ?? 0

  return (
    <div className="recepcao">
      <header className="recepcao__topo">
        <div className="recepcao__identidade">
          <Link to="/" className="recepcao__voltar" aria-label="Voltar ao início">
            <Icone nome="voltar" tamanho={20} titulo="Voltar ao início" />
          </Link>
          <Marca tom="claro" altura={32} />
          <span className="recepcao__divisor" aria-hidden="true" />
          <div>
            <p className="recepcao__modulo">Recepção · Central da Cidadania</p>
            <h1 className="recepcao__titulo">Cadastro e emissão de senhas</h1>
          </div>
        </div>
        <IndicadorConexao conectado={conectado} />
      </header>

      <main className="recepcao__conteudo">
        <section className="recepcao__acoes" aria-label="Cadastro do cliente">
          <form
            className="cadastro"
            onSubmit={(e) => {
              e.preventDefault()
              void emitir('NORMAL')
            }}
            noValidate
          >
            <h2 className="cadastro__titulo">Dados do cliente</h2>

            <div className="cadastro__campos">
              <Campo
                id="campo-cliente"
                rotulo="Nome completo"
                erro={erros.cliente}
                largura="dupla"
              >
                <input
                  id="campo-cliente"
                  ref={campoNome}
                  className={`campo__entrada ${erros.cliente ? 'is-invalido' : ''}`}
                  value={form.cliente}
                  onChange={(e) => alterar('cliente', e.target.value)}
                  placeholder="Ex.: Maria Aparecida da Silva"
                  autoComplete="off"
                  maxLength={120}
                  autoFocus
                />
              </Campo>

              <Campo id="campo-cpf" rotulo="CPF" erro={erros.cpf}>
                <input
                  id="campo-cpf"
                  className={`campo__entrada tabular ${erros.cpf ? 'is-invalido' : ''}`}
                  value={form.cpf}
                  onChange={(e) => alterar('cpf', mascararCpf(e.target.value))}
                  placeholder="000.000.000-00"
                  inputMode="numeric"
                  autoComplete="off"
                />
              </Campo>

              <Campo id="campo-telefone" rotulo="Telefone" erro={erros.telefone}>
                <input
                  id="campo-telefone"
                  className={`campo__entrada tabular ${erros.telefone ? 'is-invalido' : ''}`}
                  value={form.telefone}
                  onChange={(e) => alterar('telefone', mascararTelefone(e.target.value))}
                  placeholder="(00) 00000-0000"
                  inputMode="tel"
                  autoComplete="off"
                />
              </Campo>

              <Campo
                id="campo-servico"
                rotulo="Serviço"
                erro={erros.servico}
                largura="dupla"
              >
                <select
                  id="campo-servico"
                  className={`campo__entrada ${erros.servico ? 'is-invalido' : ''}`}
                  value={form.servico}
                  onChange={(e) => alterar('servico', e.target.value)}
                >
                  <option value="">
                    {servicos.length === 0
                      ? 'Lista indisponível — sem conexão com o servidor'
                      : 'Selecione o serviço…'}
                  </option>
                  {servicos.map((servico) => (
                    <option key={servico} value={servico}>
                      {servico}
                    </option>
                  ))}
                </select>
              </Campo>
            </div>
          </form>

          <p className="recepcao__instrucao">Emitir senha para</p>

          <div className="recepcao__botoes">
            <button
              type="button"
              className="cartao-emissao cartao-emissao--normal"
              onClick={() => void emitir('NORMAL')}
              disabled={emitindo !== null}
            >
              <span className="cartao-emissao__icone">
                <Icone nome="normal" tamanho={24} />
              </span>
              <span className="cartao-emissao__titulo">Atendimento normal</span>
              <span className="cartao-emissao__descricao">Fila comum</span>
              <span className="cartao-emissao__fila tabular">
                {estatisticas?.aguardandoNormal ?? 0} na fila
              </span>
              <kbd className="cartao-emissao__atalho">Alt+N</kbd>
            </button>

            <button
              type="button"
              className="cartao-emissao cartao-emissao--prioridade"
              onClick={() => void emitir('PRIORIDADE')}
              disabled={emitindo !== null}
            >
              <span className="cartao-emissao__icone">
                <Icone nome="prioridade" tamanho={24} />
              </span>
              <span className="cartao-emissao__titulo">Atendimento prioritário</span>
              <span className="cartao-emissao__descricao">
                Idoso, gestante, PCD, criança de colo
              </span>
              <span className="cartao-emissao__fila tabular">
                {estatisticas?.aguardandoPrioridade ?? 0} na fila
              </span>
              <kbd className="cartao-emissao__atalho">Alt+P</kbd>
            </button>
          </div>
        </section>

        <aside className="recepcao__lateral" aria-label="Situação da fila">
          <div className="painel-lateral">
            <h2 className="painel-lateral__titulo">Agora</h2>
            <div className="indicadores">
              <Indicador rotulo="Aguardando" valor={aguardando} destaque />
              <Indicador rotulo="Em atendimento" valor={estatisticas?.emAtendimento ?? 0} />
              <Indicador rotulo="Atendidas hoje" valor={estatisticas?.finalizadas ?? 0} />
              <Indicador
                rotulo="Espera média"
                texto={duracao(estatisticas?.tempoMedioEsperaSegundos ?? 0)}
              />
            </div>
          </div>

          <div className="painel-lateral painel-lateral--lista">
            <h2 className="painel-lateral__titulo">
              Próximas da fila
              {fila?.proximaSugerida && (
                <span className="painel-lateral__dica">
                  próxima: <strong>{fila.proximaSugerida.codigo}</strong>
                </span>
              )}
            </h2>

            {aguardando === 0 ? (
              <p className="vazio">Nenhuma senha aguardando.</p>
            ) : (
              <ul className="lista-senhas">
                {[...(fila?.prioridade ?? []), ...(fila?.normal ?? [])]
                  .sort((a, b) => a.criadoEm.localeCompare(b.criadoEm))
                  .slice(0, 8)
                  .map((senha) => (
                    <li key={senha.id} className="lista-senhas__item">
                      <div className="lista-senhas__principal">
                        <span
                          className={`lista-senhas__codigo tabular ${
                            senha.prioritaria ? 'is-prioridade' : 'is-normal'
                          }`}
                        >
                          {senha.codigo}
                        </span>
                        <span className="lista-senhas__nome">{senha.cliente}</span>
                      </div>
                      <span className="lista-senhas__meta">
                        {senha.servico}
                        <br />
                        {hora(senha.criadoEm)} · {duracao(senha.esperaSegundos)}
                      </span>
                    </li>
                  ))}
              </ul>
            )}
          </div>
        </aside>
      </main>

      {emitida && (
        <Comprovante emitida={emitida} restante={restante} aoFechar={() => setEmitida(null)} />
      )}

      <Aviso aviso={aviso} aoFechar={limpar} />
    </div>
  )
}

function Campo({
  id,
  rotulo,
  erro,
  largura,
  children,
}: {
  id: string
  rotulo: string
  erro?: string
  largura?: 'dupla'
  children: ReactNode
}) {
  return (
    <div className={`campo ${largura === 'dupla' ? 'campo--dupla' : ''}`}>
      <label className="campo__rotulo" htmlFor={id}>
        {rotulo}
      </label>
      {children}
      {erro && (
        <span className="campo__erro" role="alert">
          {erro}
        </span>
      )}
    </div>
  )
}

function Indicador({
  rotulo,
  valor,
  texto,
  destaque = false,
}: {
  rotulo: string
  valor?: number
  texto?: string
  destaque?: boolean
}) {
  return (
    <div className={`indicador ${destaque ? 'indicador--destaque' : ''}`}>
      <span className="indicador__valor tabular">{texto ?? valor ?? 0}</span>
      <span className="indicador__rotulo">{rotulo}</span>
    </div>
  )
}

function Comprovante({
  emitida,
  restante,
  aoFechar,
}: {
  emitida: SenhaEmitida
  restante: number
  aoFechar: () => void
}) {
  const { senha, pessoasNaFrente, previsaoEsperaMinutos } = emitida

  return (
    <div className="comprovante-fundo" role="dialog" aria-modal="true" aria-label="Senha emitida">
      <div className={`comprovante ${senha.prioritaria ? 'is-prioridade' : 'is-normal'}`}>
        <div className="comprovante__cabecalho">
          <EtiquetaTipo tipo={senha.tipo} tamanho="lg" />
          <span className="comprovante__hora tabular">{hora(senha.criadoEm)}</span>
        </div>

        <p className="comprovante__legenda">Sua senha</p>
        <p className="comprovante__codigo tabular">{senha.codigo}</p>

        <p className="comprovante__cliente">{senha.cliente}</p>
        <p className="comprovante__servico">{senha.servico}</p>

        <div className="comprovante__informacoes">
          <div>
            <span className="comprovante__numero tabular">{pessoasNaFrente}</span>
            <span className="comprovante__descricao">
              {pessoasNaFrente === 1 ? 'pessoa na frente' : 'pessoas na frente'}
            </span>
          </div>
          <div className="comprovante__divisor" aria-hidden="true" />
          <div>
            <span className="comprovante__numero tabular">~{previsaoEsperaMinutos}</span>
            <span className="comprovante__descricao">minutos de espera</span>
          </div>
        </div>

        <p className="comprovante__orientacao">
          Aguarde o chamado no painel. Fique atento ao número e ao guichê.
        </p>

        <div className="comprovante__acoes">
          <Botao variante="secundario" tamanho="lg" onClick={() => window.print()}>
            <Icone nome="imprimir" tamanho={18} />
            Imprimir
          </Botao>
          <Botao variante="primario" tamanho="lg" onClick={aoFechar} atalho="Esc">
            Concluir ({restante}s)
          </Botao>
        </div>
      </div>
    </div>
  )
}
