import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, ApiError } from '../api/client'
import type { Fila, Guiche as GuicheModelo, Senha } from '../api/types'
import { Aviso, useAviso } from '../components/Aviso'
import { Botao } from '../components/Botao'
import { EtiquetaTipo } from '../components/EtiquetaTipo'
import { Icone } from '../components/Icone'
import { IndicadorConexao } from '../components/IndicadorConexao'
import { Marca } from '../components/Marca'
import { useEventos } from '../hooks/useEventos'
import { useIntervalo } from '../hooks/useIntervalo'
import { duracao, hora } from '../lib/formato'
import './Guiche.css'

const CHAVE_GUICHE = 'chamador:guiche'
const CHAVE_ATENDENTE = 'chamador:atendente'

type Acao = 'chamar' | 'rechamar' | 'finalizar' | 'ausente' | 'devolver' | null

type CargaGuiches = 'carregando' | 'ok' | 'falha'

export function Guiche() {
  const [guiches, setGuiches] = useState<GuicheModelo[]>([])
  const [cargaGuiches, setCargaGuiches] = useState<CargaGuiches>('carregando')
  const [guicheId, setGuicheId] = useState<number | null>(() => {
    const salvo = localStorage.getItem(CHAVE_GUICHE)
    return salvo ? Number(salvo) : null
  })
  const [atendente, setAtendente] = useState(() => localStorage.getItem(CHAVE_ATENDENTE) ?? '')
  const [senhaAtual, setSenhaAtual] = useState<Senha | null>(null)
  const [fila, setFila] = useState<Fila | null>(null)
  const [historico, setHistorico] = useState<Senha[]>([])
  const [acao, setAcao] = useState<Acao>(null)
  const { aviso, mostrar, limpar } = useAviso()

  const guiche = useMemo(
    () => guiches.find((item) => item.id === guicheId) ?? null,
    [guiches, guicheId],
  )

  /**
   * Distingue "ainda não carregou", "servidor inacessível" e "carregou e está vazio".
   * Antes os três caíam no mesmo texto de lista vazia, e uma queda do backend virava
   * a mensagem enganosa "nenhum guichê cadastrado".
   */
  const carregarGuiches = useCallback(async () => {
    setCargaGuiches((atual) => (atual === 'falha' ? 'carregando' : atual))
    try {
      setGuiches(await api.guiches(true))
      setCargaGuiches('ok')
    } catch {
      setCargaGuiches('falha')
    }
  }, [])

  const carregar = useCallback(async () => {
    if (!guicheId) return
    try {
      const [atual, novaFila, novoHistorico] = await Promise.all([
        api.senhaAtual(guicheId),
        api.fila(),
        api.historico(guicheId, 8),
      ])
      setSenhaAtual(atual)
      setFila(novaFila)
      setHistorico(novoHistorico)
    } catch {
      // O indicador de conexão comunica a queda; não vale interromper o atendente.
    }
  }, [guicheId])

  useEffect(() => {
    void carregarGuiches()
  }, [carregarGuiches])

  useEffect(() => {
    void carregar()
  }, [carregar])

  const conectado = useEventos({ aoAtualizar: carregar, aoChamar: carregar })
  useIntervalo(carregar, 15000)

  // Servidor voltou: recarrega a lista de guichês sozinho, sem exigir F5 do atendente.
  useEffect(() => {
    if (conectado) void carregarGuiches()
  }, [conectado, carregarGuiches])

  useIntervalo(() => {
    if (cargaGuiches === 'falha') void carregarGuiches()
  }, 5000)

  const escolherGuiche = (id: number) => {
    localStorage.setItem(CHAVE_GUICHE, String(id))
    setGuicheId(id)
  }

  const trocarGuiche = () => {
    localStorage.removeItem(CHAVE_GUICHE)
    setGuicheId(null)
    setSenhaAtual(null)
  }

  const salvarAtendente = (nome: string) => {
    setAtendente(nome)
    localStorage.setItem(CHAVE_ATENDENTE, nome)
  }

  /** Executa uma ação do guichê tratando erro e recarregando o estado. */
  const executar = useCallback(
    async (nome: Exclude<Acao, null>, operacao: () => Promise<unknown>, sucesso?: string) => {
      if (acao) return
      setAcao(nome)
      try {
        await operacao()
        if (sucesso) mostrar('sucesso', sucesso)
        await carregar()
      } catch (erro) {
        mostrar('erro', erro instanceof ApiError ? erro.message : 'Falha na operação')
      } finally {
        setAcao(null)
      }
    },
    [acao, carregar, mostrar],
  )

  const chamarProxima = useCallback(() => {
    if (!guicheId) return
    void executar('chamar', () => api.chamarProxima(guicheId, atendente || undefined))
  }, [atendente, executar, guicheId])

  const chamarEspecifica = useCallback(
    (senha: Senha) => {
      if (!guicheId) return
      void executar(
        'chamar',
        () => api.chamarEspecifica(guicheId, senha.id, atendente || undefined),
        `Senha ${senha.codigo} chamada`,
      )
    },
    [atendente, executar, guicheId],
  )

  const rechamar = useCallback(() => {
    if (!guicheId || !senhaAtual) return
    void executar('rechamar', () => api.rechamar(guicheId), `${senhaAtual.codigo} rechamada`)
  }, [executar, guicheId, senhaAtual])

  const finalizar = useCallback(() => {
    if (!senhaAtual) return
    void executar(
      'finalizar',
      () => api.finalizar(senhaAtual.id),
      `${senhaAtual.codigo} finalizada`,
    )
  }, [executar, senhaAtual])

  const marcarAusente = useCallback(() => {
    if (!senhaAtual) return
    void executar(
      'ausente',
      () => api.ausente(senhaAtual.id),
      `${senhaAtual.codigo} marcada como ausente`,
    )
  }, [executar, senhaAtual])

  const devolver = useCallback(() => {
    if (!senhaAtual) return
    void executar(
      'devolver',
      () => api.devolver(senhaAtual.id),
      `${senhaAtual.codigo} devolvida para a fila`,
    )
  }, [executar, senhaAtual])

  // Atalhos de teclado do console.
  useEffect(() => {
    if (!guicheId) return
    const aoTeclar = (evento: KeyboardEvent) => {
      const alvo = evento.target as HTMLElement | null
      if (alvo && ['INPUT', 'TEXTAREA', 'SELECT'].includes(alvo.tagName)) return

      const tecla = evento.key.toLowerCase()
      if (evento.code === 'Space' || tecla === 'enter') {
        evento.preventDefault()
        chamarProxima()
      } else if (tecla === 'r') {
        rechamar()
      } else if (tecla === 'f') {
        finalizar()
      } else if (tecla === 'a') {
        marcarAusente()
      }
    }
    window.addEventListener('keydown', aoTeclar)
    return () => window.removeEventListener('keydown', aoTeclar)
  }, [chamarProxima, finalizar, guicheId, marcarAusente, rechamar])

  if (!guicheId || !guiche) {
    return (
      <SelecaoGuiche
        guiches={guiches}
        carga={cargaGuiches}
        aoTentarNovamente={() => void carregarGuiches()}
        atendente={atendente}
        aoDefinirAtendente={salvarAtendente}
        aoEscolher={escolherGuiche}
        aviso={aviso}
        aoFecharAviso={limpar}
      />
    )
  }

  const aguardando = [...(fila?.prioridade ?? []), ...(fila?.normal ?? [])]
  const proxima = fila?.proximaSugerida

  return (
    <div className="guiche">
      <header className="guiche__topo">
        <div className="guiche__identidade">
          <Link to="/" className="guiche__voltar" aria-label="Voltar ao início">
            <Icone nome="voltar" tamanho={20} titulo="Voltar ao início" />
          </Link>
          <Marca tom="claro" altura={32} />
          <span className="guiche__divisor" aria-hidden="true" />
          <div>
            <p className="guiche__modulo">Atendimento · Central da Cidadania</p>
            <h1 className="guiche__titulo">{guiche.nome}</h1>
          </div>
        </div>

        <div className="guiche__topo-direita">
          <input
            className="guiche__atendente"
            value={atendente}
            onChange={(e) => salvarAtendente(e.target.value)}
            placeholder="Seu nome"
            aria-label="Nome do atendente"
            maxLength={120}
          />
          <IndicadorConexao conectado={conectado} />
          <Botao variante="fantasma" onClick={trocarGuiche}>
            Trocar guichê
          </Botao>
        </div>
      </header>

      <main className="guiche__conteudo">
        <section className="guiche__principal">
          {senhaAtual ? (
            <article
              className={`atual ${senhaAtual.prioritaria ? 'is-prioridade' : 'is-normal'}`}
              aria-live="polite"
            >
              <div className="atual__cabecalho">
                <EtiquetaTipo tipo={senhaAtual.tipo} tamanho="lg" />
                <span className="atual__status">
                  {senhaAtual.statusDescricao}
                  {senhaAtual.vezesChamada > 1 && ` · ${senhaAtual.vezesChamada} chamadas`}
                </span>
              </div>

              <div className="atual__linha">
                <p className="atual__codigo tabular">{senhaAtual.codigo}</p>
                <div className="atual__cliente">
                  <span className="atual__cliente-nome">{senhaAtual.cliente}</span>
                  <span className="atual__cliente-servico">{senhaAtual.servico}</span>
                </div>
              </div>

              <dl className="atual__dados">
                <div>
                  <dt>CPF</dt>
                  <dd className="tabular">{senhaAtual.cpfMascarado}</dd>
                </div>
                <div>
                  <dt>Telefone</dt>
                  <dd className="tabular">{senhaAtual.telefone}</dd>
                </div>
                <div>
                  <dt>Emitida</dt>
                  <dd className="tabular">{hora(senhaAtual.criadoEm)}</dd>
                </div>
                <div>
                  <dt>Esperou</dt>
                  <dd className="tabular">{duracao(senhaAtual.esperaSegundos)}</dd>
                </div>
              </dl>

              <div className="atual__acoes">
                <Botao
                  variante="sucesso"
                  tamanho="lg"
                  atalho="F"
                  onClick={finalizar}
                  carregando={acao === 'finalizar'}
                >
                  Finalizar atendimento
                </Botao>
                <Botao
                  variante="secundario"
                  tamanho="lg"
                  atalho="R"
                  onClick={rechamar}
                  carregando={acao === 'rechamar'}
                >
                  Rechamar
                </Botao>
                <Botao
                  variante="perigo"
                  tamanho="lg"
                  atalho="A"
                  onClick={marcarAusente}
                  carregando={acao === 'ausente'}
                >
                  Não compareceu
                </Botao>
                <Botao
                  variante="fantasma"
                  tamanho="lg"
                  onClick={devolver}
                  carregando={acao === 'devolver'}
                >
                  Devolver à fila
                </Botao>
              </div>
            </article>
          ) : (
            <article className="atual atual--vazio">
              <span className="atual__icone">
                <Icone nome="relogio" tamanho={32} />
              </span>
              <h2 className="atual__vazio-titulo">Guichê livre</h2>
              <p className="atual__vazio-texto">
                {aguardando.length > 0
                  ? `${aguardando.length} ${
                      aguardando.length === 1 ? 'pessoa aguardando' : 'pessoas aguardando'
                    }.`
                  : 'Nenhuma senha na fila no momento.'}
              </p>
            </article>
          )}

          <div className="guiche__chamar">
            <Botao
              variante="primario"
              tamanho="xl"
              blocoInteiro
              atalho={aguardando.length > 0 ? 'Espaço' : undefined}
              onClick={chamarProxima}
              carregando={acao === 'chamar'}
              disabled={aguardando.length === 0}
            >
              {aguardando.length === 0
                ? 'Fila vazia — nenhuma senha para chamar'
                : proxima
                  ? `Chamar próxima · ${proxima.codigo}`
                  : 'Chamar próxima senha'}
            </Botao>
            <p className="guiche__dica">
              {aguardando.length === 0 ? (
                <>
                  O botão volta a funcionar assim que a recepção emitir uma senha.
                  {senhaAtual && ' Para repetir o anúncio da senha atual, use Rechamar.'}
                </>
              ) : (
                proxima && (
                  <>
                    Sugestão baseada na proporção de {fila?.proporcaoPrioridade} prioridade
                    {fila && fila.proporcaoPrioridade > 1 ? 's' : ''} para 1 normal.
                  </>
                )
              )}
            </p>
          </div>

          {historico.length > 0 && (
            <section className="historico" aria-label="Atendimentos recentes deste guichê">
              <h2 className="secao__titulo">Seus últimos atendimentos</h2>
              <ul className="historico__lista">
                {historico.map((senha) => (
                  <li key={`${senha.id}-${senha.chamadoEm}`} className="historico__item">
                    <span
                      className={`historico__codigo tabular ${
                        senha.prioritaria ? 'is-prioridade' : 'is-normal'
                      }`}
                    >
                      {senha.codigo}
                    </span>
                    <span className="historico__status">{senha.statusDescricao}</span>
                    <span className="historico__hora tabular">{hora(senha.chamadoEm)}</span>
                  </li>
                ))}
              </ul>
            </section>
          )}
        </section>

        <aside className="guiche__fila" aria-label="Fila de espera">
          <div className="secao">
            <h2 className="secao__titulo">
              Aguardando
              <span className="secao__contador tabular">{aguardando.length}</span>
            </h2>

            <GrupoFila
              rotulo="Prioridade"
              senhas={fila?.prioridade ?? []}
              proximaId={proxima?.id}
              desabilitado={acao !== null}
              aoChamar={chamarEspecifica}
            />
            <GrupoFila
              rotulo="Normal"
              senhas={fila?.normal ?? []}
              proximaId={proxima?.id}
              desabilitado={acao !== null}
              aoChamar={chamarEspecifica}
            />
          </div>

          {(fila?.emAtendimento?.length ?? 0) > 0 && (
            <div className="secao">
              <h2 className="secao__titulo">Nos guichês agora</h2>
              <ul className="fila-lista">
                {fila?.emAtendimento.map((senha) => (
                  <li key={senha.id} className="fila-lista__item fila-lista__item--estatico">
                    <span
                      className={`fila-lista__codigo tabular ${
                        senha.prioritaria ? 'is-prioridade' : 'is-normal'
                      }`}
                    >
                      {senha.codigo}
                    </span>
                    <span className="fila-lista__meta">
                      <strong className="fila-lista__nome">{senha.cliente}</strong>
                      {senha.guicheNome}
                    </span>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </aside>
      </main>

      <Aviso aviso={aviso} aoFechar={limpar} />
    </div>
  )
}

function GrupoFila({
  rotulo,
  senhas,
  proximaId,
  desabilitado,
  aoChamar,
}: {
  rotulo: string
  senhas: Senha[]
  proximaId?: number
  desabilitado: boolean
  aoChamar: (senha: Senha) => void
}) {
  return (
    <div className="grupo-fila">
      <h3 className="grupo-fila__rotulo">
        {rotulo}
        <span className="tabular">{senhas.length}</span>
      </h3>

      {senhas.length === 0 ? (
        <p className="grupo-fila__vazio">Nenhuma senha</p>
      ) : (
        <ul className="fila-lista">
          {senhas.map((senha) => (
            <li key={senha.id}>
              <button
                className={`fila-lista__item ${senha.id === proximaId ? 'is-proxima' : ''}`}
                onClick={() => aoChamar(senha)}
                disabled={desabilitado}
                title={`Chamar ${senha.codigo} agora`}
              >
                <span
                  className={`fila-lista__codigo tabular ${
                    senha.prioritaria ? 'is-prioridade' : 'is-normal'
                  }`}
                >
                  {senha.codigo}
                </span>
                <span className="fila-lista__meta">
                  <strong className="fila-lista__nome">{senha.cliente}</strong>
                  {senha.servico} · {duracao(senha.esperaSegundos)}
                </span>
                {senha.id === proximaId && <span className="fila-lista__selo">próxima</span>}
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}

function SelecaoGuiche({
  guiches,
  carga,
  atendente,
  aoDefinirAtendente,
  aoEscolher,
  aoTentarNovamente,
  aviso,
  aoFecharAviso,
}: {
  guiches: GuicheModelo[]
  carga: CargaGuiches
  atendente: string
  aoDefinirAtendente: (nome: string) => void
  aoEscolher: (id: number) => void
  aoTentarNovamente: () => void
  aviso: ReturnType<typeof useAviso>['aviso']
  aoFecharAviso: () => void
}) {
  return (
    <div className="selecao">
      <div className="selecao__caixa">
        <p className="selecao__modulo">Console de atendimento</p>
        <h1 className="selecao__titulo">Em qual guichê você está?</h1>
        <p className="selecao__texto">
          A escolha fica salva neste computador — você só precisa fazer isso uma vez.
        </p>

        <label className="campo selecao__campo">
          <span className="campo__rotulo">Seu nome (opcional)</span>
          <input
            className="campo__entrada"
            value={atendente}
            onChange={(e) => aoDefinirAtendente(e.target.value)}
            placeholder="Ex.: Ana Souza"
            maxLength={120}
          />
        </label>

        {carga === 'carregando' ? (
          <p className="selecao__vazio">Carregando guichês…</p>
        ) : carga === 'falha' ? (
          <div className="selecao__falha" role="alert">
            <p className="selecao__falha-titulo">Sem conexão com o servidor</p>
            <p className="selecao__falha-texto">
              O frontend está no ar, mas não conseguiu falar com a API em{' '}
              <code>localhost:8080</code>. Normalmente é o backend parado — inicie-o em outro
              terminal:
            </p>
            <pre className="selecao__falha-comando">
              cd backend{'\n'}
              .\mvnw.cmd spring-boot:run
            </pre>
            <p className="selecao__falha-texto">
              A tela se recupera sozinha assim que o servidor responder.
            </p>
            <button className="selecao__falha-botao" onClick={aoTentarNovamente}>
              Tentar agora
            </button>
          </div>
        ) : guiches.length === 0 ? (
          <p className="selecao__vazio">
            Conectado ao servidor, mas nenhum guichê ativo está cadastrado. Cadastre em{' '}
            <code>POST /api/guiches</code> ou revise <code>chamador.guiches-iniciais</code> no{' '}
            <code>application.yml</code>.
          </p>
        ) : (
          <div className="selecao__grade">
            {guiches.map((item) => (
              <button
                key={item.id}
                className="selecao__opcao"
                onClick={() => aoEscolher(item.id)}
              >
                <span className="selecao__opcao-nome">{item.nome}</span>
                {item.setor && <span className="selecao__opcao-setor">{item.setor}</span>}
                {item.senhaAtual && (
                  <span className="selecao__opcao-ocupado">
                    em atendimento: {item.senhaAtual.codigo}
                  </span>
                )}
              </button>
            ))}
          </div>
        )}

        <Link to="/" className="selecao__voltar">
          <Icone nome="voltar" tamanho={16} />
          Voltar
        </Link>
      </div>

      <Aviso aviso={aviso} aoFechar={aoFecharAviso} />
    </div>
  )
}
