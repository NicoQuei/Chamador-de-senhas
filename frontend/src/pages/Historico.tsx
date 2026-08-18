import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, ApiError } from '../api/client'
import type {
  AtendimentoHistorico,
  FiltrosHistorico,
  Guiche,
  Historico as HistoricoModelo,
  ModeloWhatsapp,
  PoliticaRetencao,
  StatusSenha,
  TipoSenha,
} from '../api/types'
import { Aviso, useAviso } from '../components/Aviso'
import { Icone } from '../components/Icone'
import { Marca } from '../components/Marca'
import { duracao, hora } from '../lib/formato'
import './Historico.css'

const TAMANHO_PAGINA = 25

const STATUS: { valor: StatusSenha; rotulo: string }[] = [
  { valor: 'FINALIZADA', rotulo: 'Finalizada' },
  { valor: 'NAO_COMPARECEU', rotulo: 'Não compareceu' },
  { valor: 'CANCELADA', rotulo: 'Cancelada' },
  { valor: 'AGUARDANDO', rotulo: 'Aguardando' },
  { valor: 'CHAMADA', rotulo: 'Chamada' },
  { valor: 'EM_ATENDIMENTO', rotulo: 'Em atendimento' },
]

/**
 * Monta o link que abre a conversa no WhatsApp com a mensagem já escrita.
 *
 * O envio continua sendo um clique da pessoa: o navegador não dispara WhatsApp
 * sozinho. Só a API oficial do WhatsApp Business faz isso, e ela exige conta Meta
 * Business, número verificado e modelo aprovado pela Meta.
 */
function linkWhatsapp(
  modelo: ModeloWhatsapp,
  atendimento: AtendimentoHistorico,
): string | null {
  if (!modelo.ativo || !atendimento.telefoneWhatsapp || !atendimento.cliente) {
    return null
  }
  // Só o primeiro nome: "Olá, Maria!" soa melhor que o nome completo.
  const primeiroNome = atendimento.cliente.trim().split(/\s+/)[0]
  const texto = modelo.mensagem
    .replaceAll('{nome}', primeiroNome)
    .replaceAll('{senha}', atendimento.codigo)
    .replaceAll('{servico}', atendimento.servico)
    .replaceAll('{data}', new Date(atendimento.criadoEm).toLocaleDateString('pt-BR'))

  return `https://wa.me/${atendimento.telefoneWhatsapp}?text=${encodeURIComponent(texto)}`
}

const hojeISO = () => new Date().toISOString().slice(0, 10)

const diasAtras = (dias: number) => {
  const data = new Date()
  data.setDate(data.getDate() - dias)
  return data.toISOString().slice(0, 10)
}

interface Formulario {
  de: string
  ate: string
  tipo: TipoSenha | ''
  status: StatusSenha | ''
  guicheId: number | ''
  servico: string
  busca: string
}

/* Abre nos últimos 30 dias em vez de "tudo": a consulta sai barata e o caso comum é
   olhar o passado recente. Quem quiser a base inteira limpa as datas. */
const FILTRO_INICIAL: Formulario = {
  de: diasAtras(30),
  ate: hojeISO(),
  tipo: '',
  status: '',
  guicheId: '',
  servico: '',
  busca: '',
}

export function Historico() {
  const [form, setForm] = useState<Formulario>(FILTRO_INICIAL)
  const [aplicado, setAplicado] = useState<Formulario>(FILTRO_INICIAL)
  const [pagina, setPagina] = useState(0)
  const [dados, setDados] = useState<HistoricoModelo | null>(null)
  const [carregando, setCarregando] = useState(true)
  const [guiches, setGuiches] = useState<Guiche[]>([])
  const [servicos, setServicos] = useState<string[]>([])
  const [retencao, setRetencao] = useState<PoliticaRetencao | null>(null)
  const [modeloZap, setModeloZap] = useState<ModeloWhatsapp | null>(null)
  const { aviso, mostrar, limpar } = useAviso()

  const carregar = useCallback(async () => {
    setCarregando(true)
    try {
      const filtros: FiltrosHistorico = { ...aplicado, pagina, tamanho: TAMANHO_PAGINA }
      setDados(await api.consultarHistorico(filtros))
    } catch (erro) {
      mostrar(
        'erro',
        erro instanceof ApiError ? erro.message : 'Não foi possível carregar o histórico',
      )
    } finally {
      setCarregando(false)
    }
  }, [aplicado, pagina, mostrar])

  useEffect(() => {
    void carregar()
  }, [carregar])

  useEffect(() => {
    api.guiches().then(setGuiches).catch(() => setGuiches([]))
    api.servicosDoHistorico().then(setServicos).catch(() => setServicos([]))
    api.politicaRetencao().then(setRetencao).catch(() => setRetencao(null))
    api.modeloWhatsapp().then(setModeloZap).catch(() => setModeloZap(null))
  }, [])

  const aplicar = () => {
    setPagina(0)
    setAplicado(form)
  }

  const limparFiltros = () => {
    const vazio: Formulario = { ...FILTRO_INICIAL, de: '', ate: '' }
    setForm(vazio)
    setPagina(0)
    setAplicado(vazio)
  }

  const alterar = (campo: keyof Formulario, valor: string | number) =>
    setForm((atual) => ({ ...atual, [campo]: valor }))

  const resumo = dados?.resumo
  const conteudo = dados?.pagina.conteudo ?? []

  const intervalo = useMemo(() => {
    if (!dados || dados.pagina.totalDeItens === 0) return null
    const inicio = dados.pagina.pagina * dados.pagina.tamanho + 1
    const fim = inicio + dados.pagina.conteudo.length - 1
    return `${inicio}–${fim} de ${dados.pagina.totalDeItens.toLocaleString('pt-BR')}`
  }, [dados])

  return (
    <div className="historico-pagina">
      <header className="historico__topo">
        <div className="historico__identidade">
          <Link to="/" className="historico__voltar" aria-label="Voltar ao início">
            <Icone nome="voltar" tamanho={20} titulo="Voltar ao início" />
          </Link>
          <Marca tom="claro" altura={32} />
          <span className="historico__divisor" aria-hidden="true" />
          <div>
            <p className="historico__modulo">Relatórios · Central da Cidadania</p>
            <h1 className="historico__titulo">Histórico de atendimentos</h1>
          </div>
        </div>
        {intervalo && <span className="historico__intervalo tabular">{intervalo}</span>}
      </header>

      <main className="historico__conteudo">
        <form
          className="filtros"
          onSubmit={(e) => {
            e.preventDefault()
            aplicar()
          }}
        >
          <div className="filtros__campos">
            <label className="filtro">
              <span className="filtro__rotulo">De</span>
              <input
                type="date"
                className="filtro__entrada tabular"
                value={form.de}
                onChange={(e) => alterar('de', e.target.value)}
              />
            </label>

            <label className="filtro">
              <span className="filtro__rotulo">Até</span>
              <input
                type="date"
                className="filtro__entrada tabular"
                value={form.ate}
                onChange={(e) => alterar('ate', e.target.value)}
              />
            </label>

            <label className="filtro">
              <span className="filtro__rotulo">Tipo</span>
              <select
                className="filtro__entrada"
                value={form.tipo}
                onChange={(e) => alterar('tipo', e.target.value)}
              >
                <option value="">Todos</option>
                <option value="NORMAL">Normal</option>
                <option value="PRIORIDADE">Prioridade</option>
              </select>
            </label>

            <label className="filtro">
              <span className="filtro__rotulo">Situação</span>
              <select
                className="filtro__entrada"
                value={form.status}
                onChange={(e) => alterar('status', e.target.value)}
              >
                <option value="">Todas</option>
                {STATUS.map((s) => (
                  <option key={s.valor} value={s.valor}>
                    {s.rotulo}
                  </option>
                ))}
              </select>
            </label>

            <label className="filtro">
              <span className="filtro__rotulo">Serviço</span>
              <select
                className="filtro__entrada"
                value={form.servico}
                onChange={(e) => alterar('servico', e.target.value)}
              >
                <option value="">Todos</option>
                {servicos.map((servico) => (
                  <option key={servico} value={servico}>
                    {servico}
                  </option>
                ))}
              </select>
            </label>

            <label className="filtro">
              <span className="filtro__rotulo">Guichê</span>
              <select
                className="filtro__entrada"
                value={form.guicheId}
                onChange={(e) =>
                  alterar('guicheId', e.target.value === '' ? '' : Number(e.target.value))
                }
              >
                <option value="">Todos</option>
                {guiches.map((guiche) => (
                  <option key={guiche.id} value={guiche.id}>
                    {guiche.nome}
                  </option>
                ))}
              </select>
            </label>

            <label className="filtro filtro--larga">
              <span className="filtro__rotulo">Nome ou CPF</span>
              <input
                className="filtro__entrada"
                value={form.busca}
                onChange={(e) => alterar('busca', e.target.value)}
                placeholder="Ex.: Maria Souza ou 529.982.247-25"
              />
            </label>
          </div>

          <div className="filtros__acoes">
            <button type="submit" className="filtros__aplicar">
              Aplicar filtros
            </button>
            <button type="button" className="filtros__limpar" onClick={limparFiltros}>
              Limpar
            </button>
          </div>
        </form>

        {resumo && (
          <section className="resumo" aria-label="Totais do período filtrado">
            <Total rotulo="Atendimentos" valor={resumo.total} destaque />
            <Total rotulo="Finalizados" valor={resumo.finalizadas} />
            <Total rotulo="Não compareceram" valor={resumo.naoCompareceram} />
            <Total rotulo="Cancelados" valor={resumo.canceladas} />
            <Total rotulo="Prioridade" valor={resumo.prioridade} />
            <Total rotulo="Normais" valor={resumo.normal} />
            <Total rotulo="Espera média" texto={duracao(resumo.tempoMedioEsperaSegundos)} />
            <Total
              rotulo="Atendimento médio"
              texto={duracao(resumo.tempoMedioAtendimentoSegundos)}
            />
          </section>
        )}

        <div className="tabela-area">
          <table className="tabela">
            <thead>
              <tr>
                <th scope="col">Data</th>
                <th scope="col">Senha</th>
                <th scope="col">Cliente</th>
                <th scope="col">CPF</th>
                <th scope="col">Serviço</th>
                <th scope="col">Guichê</th>
                <th scope="col">Atendente</th>
                <th scope="col">Situação</th>
                <th scope="col" className="tabela__num">
                  Espera
                </th>
                <th scope="col" className="tabela__num">
                  Atendimento
                </th>
                {modeloZap?.ativo && (
                  <th scope="col" className="tabela__acao">
                    Contato
                  </th>
                )}
              </tr>
            </thead>
            <tbody>
              {conteudo.map((linha) => (
                <Linha key={linha.id} atendimento={linha} modeloZap={modeloZap} />
              ))}
            </tbody>
          </table>

          {!carregando && conteudo.length === 0 && (
            <p className="tabela__vazio">
              Nenhum atendimento encontrado com esses filtros.
            </p>
          )}
          {carregando && <p className="tabela__vazio">Carregando…</p>}
        </div>

        {dados && dados.pagina.totalDePaginas > 1 && (
          <nav className="paginacao" aria-label="Navegação de páginas">
            <button
              className="paginacao__botao"
              onClick={() => setPagina((p) => Math.max(p - 1, 0))}
              disabled={dados.pagina.primeira}
            >
              <Icone nome="voltar" tamanho={16} />
              Anterior
            </button>
            <span className="paginacao__posicao tabular">
              Página {dados.pagina.pagina + 1} de {dados.pagina.totalDePaginas}
            </span>
            <button
              className="paginacao__botao"
              onClick={() => setPagina((p) => p + 1)}
              disabled={dados.pagina.ultima}
            >
              Próxima
              <Icone nome="avancar" tamanho={16} />
            </button>
          </nav>
        )}

        <NotaRetencao politica={retencao} />
      </main>

      <Aviso aviso={aviso} aoFechar={limpar} />
    </div>
  )
}

/**
 * Descreve o destino dos dados a partir da política que o servidor informa.
 *
 * Texto fixo aqui seria uma mentira esperando acontecer: bastaria alguém mudar o
 * `application.yml` para a tela passar a afirmar o contrário do que o sistema faz.
 */
function NotaRetencao({ politica }: { politica: PoliticaRetencao | null }) {
  if (!politica) return null

  const permanente =
    politica.anonimizarAposDias <= 0 && politica.excluirAposDias <= 0

  if (permanente) {
    return (
      <footer className="retencao retencao--permanente">
        <p className="retencao__texto">
          <strong>Guarda permanente.</strong> Nenhum atendimento é apagado ou anonimizado —
          o histórico completo fica disponível por tempo indeterminado, como documento do
          órgão. O CPF aparece sempre parcial na tela; o número completo existe apenas no
          banco de dados.
        </p>
      </footer>
    )
  }

  return (
    <footer className="retencao">
      <p className="retencao__texto">
        {politica.anonimizarAposDias > 0 && (
          <>
            Os dados pessoais (nome, CPF e telefone) são apagados automaticamente após{' '}
            <strong>{politica.anonimizarAposDias} dias</strong>. A linha permanece no
            histórico e continua contando nos totais — só deixa de identificar a pessoa.{' '}
          </>
        )}
        {politica.excluirAposDias > 0 && (
          <>
            O registro é <strong>removido definitivamente</strong> após{' '}
            {politica.excluirAposDias} dias.{' '}
          </>
        )}
        {politica.pendentesDeAnonimizacao > 0 && (
          <>
            <strong>{politica.pendentesDeAnonimizacao.toLocaleString('pt-BR')}</strong>{' '}
            registro(s) aguardando a próxima limpeza.
          </>
        )}
      </p>
    </footer>
  )
}

function Total({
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
    <div className={`total ${destaque ? 'total--destaque' : ''}`}>
      <span className="total__valor tabular">
        {texto ?? (valor ?? 0).toLocaleString('pt-BR')}
      </span>
      <span className="total__rotulo">{rotulo}</span>
    </div>
  )
}

function Linha({
  atendimento,
  modeloZap,
}: {
  atendimento: AtendimentoHistorico
  modeloZap: ModeloWhatsapp | null
}) {
  const dataBR = new Date(atendimento.criadoEm).toLocaleDateString('pt-BR')
  const zap = modeloZap ? linkWhatsapp(modeloZap, atendimento) : null

  return (
    <tr className={atendimento.prioritaria ? 'is-prioridade' : ''}>
      <td className="tabular">
        {dataBR}
        <span className="tabela__hora"> {hora(atendimento.criadoEm)}</span>
      </td>
      <td>
        <span
          className={`tabela__codigo tabular ${
            atendimento.prioritaria ? 'is-prioridade' : 'is-normal'
          }`}
        >
          {atendimento.codigo}
        </span>
      </td>
      <td className="tabela__cliente">
        {atendimento.anonimizada ? (
          <span className="tabela__anonimo">dados removidos</span>
        ) : (
          atendimento.cliente
        )}
      </td>
      <td className="tabular">{atendimento.cpfMascarado ?? '—'}</td>
      <td>{atendimento.servico}</td>
      <td>{atendimento.guicheNome ?? '—'}</td>
      <td>{atendimento.atendente ?? '—'}</td>
      <td>
        <span className={`selo-status selo-status--${atendimento.status.toLowerCase()}`}>
          {atendimento.statusDescricao}
        </span>
      </td>
      <td className="tabular tabela__num">
        {atendimento.esperaSegundos === null ? '—' : duracao(atendimento.esperaSegundos)}
      </td>
      <td className="tabular tabela__num">
        {atendimento.atendimentoSegundos === null
          ? '—'
          : duracao(atendimento.atendimentoSegundos)}
      </td>

      {modeloZap?.ativo && (
        <td className="tabela__acao">
          {zap ? (
            <a
              className="botao-zap"
              href={zap}
              target="_blank"
              rel="noopener noreferrer"
              title={`Abrir conversa com ${atendimento.cliente} no WhatsApp`}
            >
              <Icone nome="whatsapp" tamanho={16} />
              WhatsApp
            </a>
          ) : (
            <span className="tabela__sem-acao" title="Sem telefone disponível">
              —
            </span>
          )}
        </td>
      )}
    </tr>
  )
}
