import { useState } from 'react'
import './Marca.css'

/**
 * Identidade visual da Câmara.
 *
 * Tenta carregar o logo oficial de `public/logo-camara.svg` (ou `.png`). Enquanto o
 * arquivo não estiver lá, mostra um wordmark que reproduz a tipografia da marca —
 * "CÂMARA DE" espaçado e leve sobre "FORTALEZA" pesado.
 *
 * Deliberadamente NÃO redesenhei o brasão da torre em SVG: reproduzir à mão um emblema
 * oficial produz uma versão levemente errada que passa a circular como se fosse a
 * verdadeira. Melhor um wordmark honesto até o arquivo original chegar.
 *
 * Para ativar: salve o arquivo em `frontend/public/logo-camara.svg`.
 */

interface Props {
  /** `claro` para uso sobre fundo teal/escuro; `escuro` para uso sobre branco. */
  tom?: 'claro' | 'escuro'
  /** Altura do logo em px. */
  altura?: number
}

export function Marca({ tom = 'claro', altura = 34 }: Props) {
  const [semArquivo, setSemArquivo] = useState(false)

  if (!semArquivo) {
    return (
      <img
        src="/logo-camara.svg"
        alt="Câmara Municipal de Fortaleza"
        className="marca__imagem"
        style={{ height: altura }}
        onError={() => setSemArquivo(true)}
      />
    )
  }

  return (
    <span className={`marca marca--${tom}`} role="img" aria-label="Câmara de Fortaleza">
      <span className="marca__linha1">Câmara de</span>
      <span className="marca__linha2">Fortaleza</span>
    </span>
  )
}
