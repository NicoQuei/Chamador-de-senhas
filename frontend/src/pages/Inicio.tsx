import { Link } from 'react-router-dom'
import { Icone, type NomeIcone } from '../components/Icone'
import { Marca } from '../components/Marca'
import './Inicio.css'

const TELAS: {
  para: string
  icone: NomeIcone
  numero: string
  titulo: string
  descricao: string
  onde: string
}[] = [
  {
    para: '/recepcao',
    icone: 'documento',
    numero: '01',
    titulo: 'Recepção',
    descricao: 'Cadastra o cliente e emite a senha normal ou de prioridade.',
    onde: 'Balcão de entrada',
  },
  {
    para: '/guiche',
    icone: 'pessoa',
    numero: '02',
    titulo: 'Guichê',
    descricao: 'Chama a próxima senha, rechama, finaliza e registra ausência.',
    onde: 'Computador do atendente',
  },
  {
    para: '/painel',
    icone: 'som',
    numero: '03',
    titulo: 'Painel',
    descricao: 'Exibe e anuncia em voz alta a senha chamada e o guichê.',
    onde: 'TV da sala de espera',
  },
  {
    para: '/historico',
    icone: 'documento',
    numero: '04',
    titulo: 'Histórico',
    descricao: 'Consulta todos os atendimentos, com filtros e totais do período.',
    onde: 'Supervisão',
  },
]

export function Inicio() {
  return (
    <main className="inicio">
      <header className="inicio__topo">
        <Marca tom="escuro" altura={48} />
      </header>

      <div className="inicio__cabecalho">
        <p className="inicio__orgao">Central da Cidadania</p>
        <h1 className="inicio__titulo">Escolha a tela deste dispositivo</h1>
        <p className="inicio__subtitulo">
          Cada ponto de atendimento abre uma tela e a deixa aberta. Tudo se sincroniza em
          tempo real.
        </p>
      </div>

      <div className="inicio__grade">
        {TELAS.map((tela) => (
          <Link key={tela.para} to={tela.para} className="cartao-tela">
            <span className="cartao-tela__numero tabular">{tela.numero}</span>
            <span className="cartao-tela__icone">
              <Icone nome={tela.icone} tamanho={24} />
            </span>
            <h2 className="cartao-tela__titulo">{tela.titulo}</h2>
            <p className="cartao-tela__descricao">{tela.descricao}</p>
            <span className="cartao-tela__onde">{tela.onde}</span>
            <span className="cartao-tela__seta">
              <Icone nome="avancar" tamanho={18} />
            </span>
          </Link>
        ))}
      </div>
    </main>
  )
}
