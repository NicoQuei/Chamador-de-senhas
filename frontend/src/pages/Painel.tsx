import { useCallback, useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import type { Painel as PainelModelo, SenhaPainel } from '../api/types'
import { Icone } from '../components/Icone'
import { IndicadorConexao } from '../components/IndicadorConexao'
import { Marca } from '../components/Marca'
import { useEventos } from '../hooks/useEventos'
import { useIntervalo } from '../hooks/useIntervalo'
import { anunciar, audioLiberado, liberarAudio, nomeDaVoz } from '../lib/audio'
import {
  codigoFalado,
  dataPorExtenso,
  guicheFalado,
  hora,
  horaCompleta,
  nomeFalado,
  numeroDoGuiche,
} from '../lib/formato'
import './Painel.css'

/** Duração do realce visual da senha recém-chamada. */
const DESTAQUE_MS = 12000

export function Painel() {
  const [painel, setPainel] = useState<PainelModelo | null>(null)
  const [agora, setAgora] = useState(() => new Date())
  const [somAtivo, setSomAtivo] = useState(audioLiberado)
  const [voz, setVoz] = useState<string | null>(null)
  const [destacando, setDestacando] = useState(false)

  const filaAnuncios = useRef<SenhaPainel[]>([])
  const anunciando = useRef(false)
  const somAtivoRef = useRef(somAtivo)
  somAtivoRef.current = somAtivo

  const carregar = useCallback(async () => {
    try {
      setPainel(await api.painel())
    } catch {
      // Mantém o último estado na tela; o indicador de conexão sinaliza a falha.
    }
  }, [])

  useEffect(() => {
    void carregar()
  }, [carregar])

  useIntervalo(() => setAgora(new Date()), 1000)
  useIntervalo(carregar, 30000)

  /**
   * Processa a fila de anúncios em série. Se dois guichês chamam quase juntos,
   * o segundo aguarda o fim do primeiro em vez de cortá-lo no meio.
   */
  const processarAnuncios = useCallback(async () => {
    if (anunciando.current) return
    anunciando.current = true

    while (filaAnuncios.current.length > 0) {
      const senha = filaAnuncios.current.shift()!
      setDestacando(true)

      if (somAtivoRef.current) {
        // Código soletrado, nome e guichê: quem está distraído se reconhece por um dos três.
        const partes = [
          `Senha ${codigoFalado(senha.codigo)}`,
          senha.cliente ? nomeFalado(senha.cliente) : null,
          senha.guicheNome ? guicheFalado(senha.guicheNome) : 'atendimento',
        ].filter(Boolean)
        await anunciar(partes.join('. '))
      }

      window.setTimeout(() => setDestacando(false), DESTAQUE_MS)
    }

    anunciando.current = false
  }, [])

  const aoChamar = useCallback(
    (evento: { senha?: SenhaPainel | null }) => {
      if (!evento.senha) return
      const chamada = evento.senha
      // Atualiza o destaque na hora; o refetch confirma o resto do painel.
      setPainel((atual) =>
        atual
          ? {
              ...atual,
              atual: chamada,
              anteriores:
                atual.atual && atual.atual.id !== chamada.id
                  ? [atual.atual, ...atual.anteriores].slice(0, 4)
                  : atual.anteriores,
            }
          : atual,
      )
      filaAnuncios.current.push(chamada)
      void processarAnuncios()
      void carregar()
    },
    [carregar, processarAnuncios],
  )

  const conectado = useEventos({ aoChamar, aoAtualizar: carregar })

  const ativarSom = async () => {
    const ok = await liberarAudio()
    setSomAtivo(ok)
    setVoz(nomeDaVoz())
    if (ok) await anunciar('Painel de senhas ativado')
  }

  const testarSom = () => {
    void anunciar('Teste do painel. Senha P, zero, zero, um. Maria S. Guichê 1')
  }

  const alternarTelaCheia = () => {
    if (document.fullscreenElement) {
      void document.exitFullscreen()
    } else {
      void document.documentElement.requestFullscreen()
    }
  }

  const atual = painel?.atual ?? null
  const guichesOcupados = (painel?.guiches ?? []).filter((g) => g.senhaAtual)

  return (
    <div className="tema-painel painel">
      <header className="painel__topo">
        <div className="painel__marca">
          <Link to="/" className="painel__logo" title="Voltar ao início">
            <Marca tom="claro" altura={38} />
          </Link>
          <span className="painel__divisor" aria-hidden="true" />
          <div className="painel__identidade">
            <span className="painel__orgao">Central da Cidadania</span>
            <span className="painel__data">{dataPorExtenso(agora)}</span>
          </div>
        </div>

        <div className="painel__ferramentas">
          <IndicadorConexao conectado={conectado} />
          {somAtivo && (
            <button
              className={`painel__voz ${voz ? '' : 'is-alerta'}`}
              onClick={testarSom}
              title={voz ? `Voz: ${voz}` : 'Nenhuma voz em português instalada no sistema'}
            >
              <Icone nome={voz ? 'som' : 'alerta'} tamanho={16} />
              {voz ? 'Testar voz' : 'Sem voz pt-BR'}
            </button>
          )}
          <button
            className="painel__botao"
            onClick={alternarTelaCheia}
            title="Alternar tela cheia"
          >
            <Icone nome="telaCheia" tamanho={18} titulo="Alternar tela cheia" />
          </button>
          <span className="painel__relogio tabular">{horaCompleta(agora)}</span>
        </div>
      </header>

      {!somAtivo && <AtivarSom aoAtivar={() => void ativarSom()} />}

      <main className="painel__conteudo">
        <section
          className={[
            'chamada',
            atual?.prioritaria ? 'chamada--prioridade' : 'chamada--normal',
            destacando ? 'chamada--destaque' : '',
          ]
            .filter(Boolean)
            .join(' ')}
          aria-live="assertive"
          aria-atomic="true"
        >
          {/* Eixo único, lido de cima para baixo: o que foi chamado, quem é,
              para onde ir. A hierarquia é só de tamanho — sem colunas nem filetes
              internos competindo com a leitura à distância. */}
          {atual ? (
            <div className="chamada__pilha" key={`${atual.id}-${atual.vezesChamada}`}>
              <p className="chamada__rotulo">
                <Icone nome={atual.prioritaria ? 'prioridade' : 'normal'} tamanho={22} />
                {atual.prioritaria ? 'Atendimento prioritário' : 'Senha'}
              </p>

              <p className="chamada__senha tabular">{atual.codigo}</p>

              <p className="chamada__cliente">{atual.cliente}</p>
              <p className="chamada__servico">{atual.servico}</p>

              <p className="chamada__guiche">
                <span className="chamada__guiche-rotulo">Guichê</span>
                <span className="chamada__guiche-numero tabular">
                  {numeroDoGuiche(atual.guicheNome)}
                </span>
              </p>
            </div>
          ) : (
            <div className="chamada__pilha">
              <p className="chamada__rotulo">Aguardando</p>
              <p className="chamada__senha chamada__senha--vazia tabular">—</p>
              <p className="chamada__servico">Nenhuma senha chamada até o momento</p>
            </div>
          )}
        </section>

        <aside className="painel__lateral">
          <h2 className="painel__subtitulo">Chamadas anteriores</h2>
          <ul className="anteriores">
            {(painel?.anteriores ?? []).map((senha) => (
              <li
                key={senha.id}
                className={`anterior ${senha.prioritaria ? 'is-prioridade' : 'is-normal'}`}
              >
                <span className="anterior__codigo tabular">{senha.codigo}</span>
                <span className="anterior__guiche tabular">
                  {numeroDoGuiche(senha.guicheNome)}
                </span>
                <span className="anterior__cliente">{senha.cliente}</span>
                <span className="anterior__servico">
                  {senha.servico} · {hora(senha.chamadoEm)}
                </span>
              </li>
            ))}
            {(painel?.anteriores?.length ?? 0) === 0 && (
              <li className="anterior anterior--vazio">Sem histórico ainda</li>
            )}
          </ul>
        </aside>
      </main>

      <footer className="painel__rodape">
        <div className="guiches">
          {(painel?.guiches ?? []).map((guiche) => (
            <div
              key={guiche.id}
              className={`guiche-status ${guiche.senhaAtual ? 'is-ocupado' : ''}`}
            >
              <span className="guiche-status__nome">{guiche.nome}</span>
              <span className="guiche-status__senha tabular">
                {guiche.senhaAtual?.codigo ?? 'livre'}
              </span>
            </div>
          ))}
        </div>

        <div className="painel__resumo">
          <span className="painel__resumo-valor tabular">{painel?.aguardando ?? 0}</span>
          <span className="painel__resumo-rotulo">
            {guichesOcupados.length} de {painel?.guiches.length ?? 0} guichês ocupados ·
            aguardando
          </span>
        </div>
      </footer>
    </div>
  )
}

/**
 * Sobreposição de ativação do áudio.
 *
 * Navegador nenhum toca som antes de um clique, e um botãozinho no canto passava
 * despercebido — o painel ficava mudo sem ninguém entender por quê. Aqui a ativação
 * vira o primeiro e único passo da tela.
 */
function AtivarSom({ aoAtivar }: { aoAtivar: () => void }) {
  return (
    <div className="ativar-som" role="dialog" aria-modal="true">
      <div className="ativar-som__caixa">
        <span className="ativar-som__icone">
          <Icone nome="som" tamanho={32} />
        </span>
        <h2 className="ativar-som__titulo">Ativar o som do painel</h2>
        <p className="ativar-som__texto">
          O navegador só libera áudio depois de um clique. Toque no botão abaixo uma vez
          e o painel passa a anunciar cada senha em voz alta.
        </p>
        <button className="ativar-som__botao" onClick={aoAtivar} autoFocus>
          Ativar som e começar
        </button>
        <p className="ativar-som__rodape">
          Depois disso, deixe esta aba aberta. Se recarregar a página, será preciso clicar
          de novo.
        </p>
      </div>
    </div>
  )
}
