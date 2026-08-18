/**
 * Áudio do painel: gongo sintetizado + leitura em voz alta.
 *
 * O gongo é gerado com a Web Audio API em vez de um arquivo .mp3 para que o painel
 * funcione offline e sem asset externo. A voz usa a síntese do próprio sistema
 * operacional (SpeechSynthesis).
 *
 * A SpeechSynthesis tem três armadilhas conhecidas, todas tratadas aqui:
 *  1. `getVoices()` volta vazio no primeiro acesso — as vozes carregam de forma assíncrona.
 *  2. `speak()` no mesmo tick de um `cancel()` é engolido pelo Chrome.
 *  3. O utterance pode ser coletado pelo GC antes de terminar, cortando a fala no meio.
 *
 * Além disso, navegador nenhum toca áudio antes de um gesto do usuário — por isso
 * {@link liberarAudio} precisa ser chamada a partir de um clique.
 */

let contexto: AudioContext | null = null
let liberado = false
let vozes: SpeechSynthesisVoice[] = []

/**
 * Mantém referência viva aos utterances em execução (armadilha 3): sem isso o GC
 * pode recolher o objeto no meio da fala e o áudio corta.
 */
const falasPendentes = new Set<SpeechSynthesisUtterance>()

const temSintese = () => typeof window !== 'undefined' && 'speechSynthesis' in window

function obterContexto(): AudioContext | null {
  if (typeof window === 'undefined') return null
  if (!contexto) {
    const Construtor =
      window.AudioContext ??
      (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext
    if (!Construtor) return null
    contexto = new Construtor()
  }
  return contexto
}

/** Espera as vozes do sistema aparecerem (armadilha 1). */
function carregarVozes(): Promise<SpeechSynthesisVoice[]> {
  if (!temSintese()) return Promise.resolve([])

  const imediatas = window.speechSynthesis.getVoices()
  if (imediatas.length > 0) {
    vozes = imediatas
    return Promise.resolve(vozes)
  }

  return new Promise((resolve) => {
    const concluir = () => {
      window.clearTimeout(limite)
      vozes = window.speechSynthesis.getVoices()
      resolve(vozes)
    }
    // Se o evento nunca vier, seguimos com o que houver: melhor voz padrão que silêncio.
    const limite = window.setTimeout(concluir, 2500)
    window.speechSynthesis.addEventListener('voiceschanged', concluir, { once: true })
  })
}

function vozPortuguesa(): SpeechSynthesisVoice | undefined {
  const disponiveis = vozes.length > 0 ? vozes : temSintese() ? window.speechSynthesis.getVoices() : []
  return (
    disponiveis.find((voz) => voz.lang === 'pt-BR') ??
    disponiveis.find((voz) => voz.lang.replace('_', '-') === 'pt-BR') ??
    disponiveis.find((voz) => voz.lang.startsWith('pt'))
  )
}

/** Nome da voz que será usada, ou null se o sistema não tem português instalado. */
export function nomeDaVoz(): string | null {
  return vozPortuguesa()?.name ?? null
}

/** Chame dentro de um clique para destravar o áudio da aba. */
export async function liberarAudio(): Promise<boolean> {
  const ctx = obterContexto()
  if (ctx && ctx.state === 'suspended') {
    try {
      await ctx.resume()
    } catch {
      return false
    }
  }
  await carregarVozes()
  liberado = ctx ? ctx.state === 'running' : true
  return liberado
}

export function audioLiberado(): boolean {
  return liberado
}

/** Gongo de duas notas (mi → dó), com envelope suave para não estourar em caixa de TV. */
export function tocarGongo(volume = 0.35): Promise<void> {
  const ctx = obterContexto()
  if (!ctx) return Promise.resolve()

  const agora = ctx.currentTime
  const notas = [
    { frequencia: 659.25, inicio: 0 },
    { frequencia: 523.25, inicio: 0.28 },
  ]

  notas.forEach(({ frequencia, inicio }) => {
    const oscilador = ctx.createOscillator()
    const ganho = ctx.createGain()

    oscilador.type = 'sine'
    oscilador.frequency.setValueAtTime(frequencia, agora + inicio)

    ganho.gain.setValueAtTime(0, agora + inicio)
    ganho.gain.linearRampToValueAtTime(volume, agora + inicio + 0.02)
    ganho.gain.exponentialRampToValueAtTime(0.0001, agora + inicio + 0.75)

    oscilador.connect(ganho)
    ganho.connect(ctx.destination)
    oscilador.start(agora + inicio)
    oscilador.stop(agora + inicio + 0.8)
  })

  return new Promise((resolve) => setTimeout(resolve, 950))
}

/**
 * Fala e só resolve quando terminar — necessário para enfileirar anúncios sem
 * que um atropele o outro quando dois guichês chamam quase junto.
 */
export function falarAguardando(texto: string): Promise<void> {
  if (!temSintese()) return Promise.resolve()
  const sintese = window.speechSynthesis

  return new Promise((resolve) => {
    sintese.cancel()

    // Armadilha 2: o speak() precisa cair num tick posterior ao cancel().
    window.setTimeout(() => {
      const fala = new SpeechSynthesisUtterance(texto)
      falasPendentes.add(fala)

      fala.lang = 'pt-BR'
      fala.rate = 0.95
      fala.pitch = 1
      fala.volume = 1
      const voz = vozPortuguesa()
      if (voz) fala.voice = voz

      let concluido = false
      const encerrar = () => {
        if (concluido) return
        concluido = true
        window.clearTimeout(seguranca)
        window.clearInterval(manterAcordado)
        falasPendentes.delete(fala)
        resolve()
      }

      // Rede de segurança: se onend não vier (acontece), a fila de anúncios não trava.
      const seguranca = window.setTimeout(encerrar, 15000)
      // O Chrome suspende a síntese sozinho depois de alguns segundos.
      const manterAcordado = window.setInterval(() => {
        if (sintese.speaking && sintese.paused) sintese.resume()
      }, 4000)

      fala.onend = encerrar
      fala.onerror = encerrar

      sintese.speak(fala)
      if (sintese.paused) sintese.resume()
    }, 130)
  })
}

/** Sequência completa do anúncio: gongo e locução. */
export async function anunciar(texto: string): Promise<void> {
  await tocarGongo()
  await falarAguardando(texto)
}
