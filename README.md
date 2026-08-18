# Central da Cidadania — Chamador de Senhas

Sistema de chamada de senhas com fila **normal** e **prioridade** para a Central da Cidadania
da Câmara Municipal de Fortaleza. Quatro telas: recepção (cadastra e emite), guichê (chama e
atende), painel (anuncia na TV) e histórico (consulta e contato).

- **Backend:** Java 21 + Spring Boot 3.5, arquitetura em camadas, H2 e eventos em tempo real via SSE.
- **Frontend:** Vite + React 19 + TypeScript, telas independentes que se sincronizam sozinhas.

---

## Como rodar

Pré-requisitos: **JDK 21+** e **Node 20+**. Maven não precisa estar instalado — o projeto traz o wrapper.

### 1. Backend (porta 8080)

```bash
cd backend
./mvnw spring-boot:run      # Windows: .\mvnw.cmd spring-boot:run
```

Na primeira execução são criados os quatro guichês da Central (`Guichê 03` a `Guichê 06`,
seguindo a numeração física das posições) e o banco H2 em `backend/data/chamador.mv.db`.

O zero à esquerda é proposital: a listagem ordena por nome, e sem ele um `Guichê 10`
apareceria antes do `Guichê 3`. A TV mostra só o número (`03`) e a locução remove o zero
— anuncia "guichê três".

### 2. Frontend (porta 5173)

```bash
cd frontend
npm install
npm run dev
```

O Vite já faz proxy de `/api` para `http://localhost:8080` — nada a configurar.

### 3. Abrir as telas

| Tela | URL | Onde fica |
|---|---|---|
| Recepção | http://localhost:5173/recepcao | Balcão de entrada / totem |
| Guichê | http://localhost:5173/guiche | Computador de cada atendente |
| Painel | http://localhost:5173/painel | TV da sala de espera |
| Histórico | http://localhost:5173/historico | Supervisão |

Para usar em rede, o dev server escuta em todas as interfaces: abra
`http://IP-DA-MAQUINA:5173/painel` na TV. Nesse caso, ajuste `chamador.origens-permitidas`
no `application.yml` se for consumir a API direto (sem o proxy do Vite).

> **Som no painel:** navegadores bloqueiam áudio antes de uma interação. Ao abrir a TV
> aparece uma tela pedindo **"Ativar som e começar"** — um clique e pronto. Depois disso
> o gongo e a locução em português funcionam sozinhos. Se recarregar a página, o navegador
> exige o clique de novo (é regra dele, não do sistema).
>
> Ao lado do relógio fica o diagnóstico da voz: "testar voz" reproduz um anúncio de exemplo;
> se aparecer **"sem voz pt-BR"**, o Windows não tem português instalado — adicione em
> *Configurações → Hora e idioma → Idioma → Português (Brasil) → Voz*.

---

## As telas

### Recepção
Cadastro obrigatório — **nome completo, CPF, telefone e serviço** — e, logo abaixo, os dois
botões que emitem a senha. Um passo só: o último clique já é a escolha do tipo de atendimento.

- **CPF é validado de verdade** (dígitos verificadores), no navegador enquanto se digita e de
  novo no servidor. CPF e telefone recebem máscara automática.
- **Serviço** vem de uma lista configurável (`GET /api/servicos`), evitando erro de digitação.
- Erros aparecem no campo, não numa caixa genérica; o foco vai para o primeiro campo inválido.
- Ao emitir, o comprovante mostra código, nome, serviço, quantas **pessoas realmente estão na
  frente** e a previsão de espera. Fecha sozinho em 15 s para liberar o balcão.
- Atalhos: `Alt+N` normal, `Alt+P` prioridade, `Esc` fecha o comprovante. (Com `Alt` porque a
  tela agora tem campos de texto — teclas soltas atrapalhariam a digitação.)
- `Imprimir` usa uma folha de estilo específica que imprime só o comprovante.

### Guichê
O atendente escolhe o guichê uma vez (fica salvo no navegador) e opera daí em diante.

- O cartão da senha em atendimento mostra **código, nome, serviço, CPF mascarado e telefone** —
  tudo que o atendente precisa para conferir a identidade sem sair da tela.
- **Chamar próxima** já mostra qual senha virá (`Chamar próxima · P003`).
- **Rechamar**, **Finalizar**, **Não compareceu** e **Devolver à fila**.
- Também é possível clicar em qualquer senha da lista para chamá-la fora da ordem.
- Atalhos: `Espaço` chamar, `R` rechamar, `F` finalizar, `A` ausente.
- Chamar a próxima finaliza automaticamente a senha anterior daquele guichê — evita senhas
  penduradas quando o atendente esquece de encerrar.

### Painel (TV)
Fundo branco e um eixo vertical único, lido de cima para baixo: **senha** em corpo gigante,
**nome**, **serviço** e, fechando a pilha, o **guichê**. Quatro chamadas anteriores na lateral
e a situação de cada guichê no rodapé.

Prioridade não pinta o fundo — vira uma tarja dourada no rótulo. Tingir a tela derrubaria o
contraste dos números, que é o que faz o painel ler de longe (16.7:1 sobre branco).

- Anúncio sonoro: gongo sintetizado (Web Audio) + locução pt-BR (SpeechSynthesis), falando
  código, nome e guichê — quem está distraído se reconhece por um dos três.
- Anúncios são enfileirados: se dois guichês chamam quase juntos, o segundo espera o primeiro.
- Botão de tela cheia e relógio.

### Histórico (supervisão)
Todos os atendimentos já feitos, com filtros de período, tipo, situação, serviço, guichê e
busca por nome ou CPF. Os totais do topo valem para **todo o recorte filtrado**, não só para
a página exibida.

Abre nos últimos 30 dias — limpar as datas consulta a base inteira.

**Botão de WhatsApp por linha.** Abre a conversa daquele requerente com a mensagem já
escrita — sem procurar contato, sem digitar, sem personalizar. Some quando a linha não
tem telefone (registro anonimizado).

> **O clique final de "enviar" não tem como ser removido.** Navegador nenhum dispara
> WhatsApp sozinho. Envio automático exige a **API oficial do WhatsApp Business**, que
> por sua vez exige conta Meta Business, número verificado e modelo de mensagem aprovado
> pela Meta — é processo de contratação, não de código. O botão elimina todo o resto.

O texto é configurável e vale para todo mundo:

```yaml
chamador:
  whatsapp:
    ativo: true          # false esconde a coluna
    ddi: "55"
    mensagem: >-
      Olá, {nome}! Aqui é a Central da Cidadania da Câmara Municipal de Fortaleza.
      Entramos em contato sobre o seu atendimento de {servico} (senha {senha})
      do dia {data}. Ficamos à disposição.
```

Marcadores: `{nome}` (só o primeiro nome), `{senha}`, `{servico}`, `{data}`. Mudar o
texto exige reiniciar o backend. O modelo vai uma vez para a tela, que substitui os
marcadores por linha — mandá-lo montado nas 25 linhas da página repetiria o mesmo
parágrafo 25 vezes no JSON.

---

## Por que o histórico não fica pesado

A preocupação natural é que guardar todo atendimento acabe travando o sistema. Vale medir
antes de decidir: um posto movimentado faz ~400 senhas/dia → ~100 mil linhas/ano →
**cerca de 20 MB por ano**. Para um banco isso é irrelevante.

O gargalo real é outro: **mandar 100 mil linhas para o navegador**. É o front que morre,
não o banco. Por isso as três defesas ficam no servidor:

**1. Paginação no banco.** `GET /api/historico` devolve no máximo 100 linhas por
requisição — o limite é aplicado no servidor, então nem alterando a URL dá para pedir a
base inteira. A tela usa páginas de 25.

**2. Durações gravadas em coluna.** `espera_segundos` e `atendimento_segundos` são
calculadas no momento em que acontecem, e não na consulta. Sem elas, toda média de
relatório exigiria aritmética de data em SQL (que muda de dialeto em dialeto) ou carregar
as linhas na memória para somar em Java. Com elas, `avg()` resolve — o resumo de um ano
inteiro sai sem trazer nenhuma linha. O mesmo truque tirou a previsão de espera do caminho
quente: antes ela relia o dia inteiro a cada senha emitida.

**3. Índices** em `criado_em` (ordenação), `cpf` (busca) e `(data_referencia, anonimizado_em)`
(varredura da retenção).

### Retenção: guarda permanente nesta instalação

**Nada é apagado nem anonimizado.**

```yaml
chamador:
  retencao:
    anonimizar-apos-dias: 0   # desligado
    excluir-apos-dias: 0      # desligado
```

A Central da Cidadania é órgão da Câmara Municipal de Fortaleza: o histórico de atendimento
ao cidadão é documento público, com dever de guarda, e a LGPD prevê base legal própria para
tratamento pela administração pública (art. 7º, II e III; art. 23) — diferente de uma
empresa privada, que precisaria justificar cada dia a mais de armazenamento.

Desempenho não é motivo para apagar: ~20 MB por ano, com a tela paginando no banco. A base
cresce por anos sem impacto.

Três testes em `RetencaoDesligadaTest` travam esse comportamento — um atendimento de 10 anos
atrás continua íntegro depois de a rotina rodar. Se alguém ligar a retenção sem querer, ou
se o padrão do código mudar, o build quebra.

O rodapé da tela de histórico **lê a política do servidor** em vez de repetir um texto fixo:
mudou o `application.yml`, muda a mensagem. Texto fixo ali seria uma mentira esperando
acontecer.

<details>
<summary>Se um dia for preciso ativar a retenção</summary>

O mecanismo continua no código, apenas desligado. **Anonimizar** é preferível a apagar:
somem nome, CPF, telefone e observação, e a linha continua com tipo, serviço, guichê,
horários e durações — o histórico e as estatísticas permanecem completos.

```yaml
retencao:
  anonimizar-apos-dias: 90   # apaga o dado pessoal, mantém a linha
  excluir-apos-dias: 365     # remove a linha de vez
  hora-da-limpeza: 3
```

Roda diariamente no horário configurado, em lotes de 500 com transação curta por lote.
Para disparar na hora: `POST /api/historico/retencao/executar`.
</details>

---

## Identidade visual

A paleta sai da marca da Câmara de Fortaleza:

| Token | Valor | Onde vive |
|---|---|---|
| `--marca-teal` | `#009B8E` | Fundo do logo. Reservado à marca e a peças grandes. |
| `--marca-ouro` | `#FDB913` | Coroa da torre → **prioridade** e anel de foco. |
| `--marca-azul` | `#9AD4E3` | Corpo da torre → **senha normal no painel da TV**. |

Duas dessas cores não podem ser usadas como vieram, e isso desenhou o resto:

**O teal da marca dá 3.45:1 contra branco** — reprova para texto normal nos dois sentidos.
Fica reservado ao logo; quem carrega texto e fundo de cabeçalho é o `#00786E` (5.37:1), um
tom abaixo e visualmente a mesma cor.

**O ouro dá 1.73:1 sobre branco.** Em fundo claro existe só como barra, borda e foco. Como
texto, apenas sobre o teal profundo do painel (8.01:1) — que é exatamente onde a prioridade
aparece na TV.

No painel, as cores voltam a ser as do brasão: senha normal em **azul-torre**, prioridade em
**ouro-coroa**, sobre teal profundo. Os 28 pares de cor do sistema passam em WCAG AA.

> Os três valores acima foram lidos por amostragem da imagem do logo. Se a Câmara tiver
> manual de marca com os códigos oficiais, corrija-os em
> [`tokens.css`](frontend/src/styles/tokens.css) — todas as outras cores derivam deles.

### Logo oficial

Salve o arquivo em **`frontend/public/logo-camara.svg`** e ele aparece sozinho no cabeçalho
das cinco telas, sem mexer em código. Enquanto não estiver lá, o sistema mostra um wordmark
("CÂMARA DE / FORTALEZA") que reproduz a tipografia da marca. Detalhes em
`frontend/public/LEIA-ME-logo.txt`.

Não redesenhei o brasão da torre em SVG de propósito: reproduzir à mão um emblema oficial
produz uma versão levemente errada que passa a circular como se fosse a verdadeira.

---

## Dados pessoais: o que aparece onde

Passar a exigir CPF e telefone muda o perfil de risco do sistema — o painel é uma tela pública,
vista pela sala de espera inteira. Três decisões que valem conhecer:

| Dado | Banco | Recepção / Guichê | Painel (TV) e canal SSE |
|---|---|---|---|
| Nome | completo | completo | **abreviado**: "Maria S." |
| CPF | completo | **mascarado**: `***.982.247-**` | não trafega |
| Telefone | completo | formatado | não trafega |
| Serviço | ✓ | ✓ | ✓ |

- **O CPF completo nunca sai da aplicação.** Os dígitos do meio bastam para o atendente conferir
  a identidade e são os mesmos que documentos oficiais já expõem.
- **O painel usa um DTO próprio** (`SenhaPainelResponse`), não um recorte do DTO completo. O
  canal de eventos, que a TV também escuta, carrega o mesmo recorte. Não é possível vazar CPF
  para a TV por esquecimento — o campo não existe nesse tipo.
- **O nome na TV vem abreviado por padrão.** Se você quiser o nome completo, é uma linha:
  `chamador.exibir-nome-completo-no-painel: true`.

Dois testes automatizados guardam isso: um verifica que o DTO do painel não tem componentes
`cpf`/`telefone`/`observacao`, outro que a recepção recebe o CPF já mascarado.

---

## A regra que sustenta o sistema

Prioridade não pode furar a fila indefinidamente, senão a fila normal nunca anda. A política
aplicada é a proporção usada em agências e postos públicos:

> A cada **N** senhas prioritárias chamadas em sequência, a próxima obrigatoriamente é normal
> (se houver alguma esperando).

Com o padrão `N = 2`, a ordem sai `P, P, N, P, P, N, …`. Configurável em
`chamador.proporcao-prioridade` (0 desliga a regra e o atendimento vira FIFO puro).

Dois detalhes que costumam passar batido e estão tratados:

- **Rechamada não conta duas vezes.** O contador de prioridades consecutivas é derivado do
  histórico e deduplicado por senha, então rechamar `P001` três vezes não empurra a fila normal.
- **A contagem sobrevive a reinício.** Nada é guardado em memória: o estado sai do banco.

A mesma política projeta a ordem completa da fila, que é o que permite dizer ao cliente
"há 4 pessoas na sua frente" contando a intercalação real entre as duas filas — e não só
a própria fila.

---

## Arquitetura do backend

```
br.com.chamador
├── api/                 Camada de entrada: controllers REST, SSE e tradução de erros
│   ├── controller/      SenhaController, GuicheController, AtendimentoController, PainelController
│   └── exception/       ManipuladorGlobalDeErros + corpo de erro padrão
├── application/         Casos de uso — orquestra domínio e persistência, controla transação
│   ├── dto/             Contratos de entrada e saída da API
│   ├── event/           EventoFila (o que aconteceu na fila)
│   ├── exception/       RegraDeNegocioException, RecursoNaoEncontradoException
│   ├── mapper/          Entidade → DTO
│   ├── port/            PublicadorDeEventos (porta de saída)
│   └── service/         SenhaService, AtendimentoService, FilaService, PainelService, ...
├── domain/              Regra de negócio pura, sem Spring
│   ├── model/           Senha (máquina de estados), Guiche, ContadorSenha, enums
│   ├── repository/      Interfaces de persistência
│   └── service/         PoliticaChamada — decide a próxima senha
├── infrastructure/      Detalhes técnicos plugáveis
│   ├── realtime/        SseHub + adaptador da porta de eventos
│   └── seed/            Carga inicial dos guichês
└── config/              Propriedades, CORS, agendamento, beans de domínio
```

Dependências apontam sempre para dentro: `api → application → domain`. A infraestrutura
implementa portas definidas na aplicação, então trocar SSE por WebSocket ou H2 por PostgreSQL
não encosta na regra de negócio.

Três decisões que valem explicação:

- **As transições de estado moram na entidade `Senha`**, não nos serviços. `senha.chamar(...)`,
  `senha.finalizar(...)` e afins recusam transições inválidas, então nenhum caminho da API
  consegue deixar uma senha em estado impossível.
- **Eventos só saem depois do commit** (`@TransactionalEventListener(AFTER_COMMIT)`). Nenhuma
  tela é avisada de uma mudança que ainda poderia sofrer rollback.
- **A numeração usa uma tabela de contador com lock pessimista**, não `max(numero) + 1`. Duas
  recepções emitindo ao mesmo tempo não geram código duplicado.

## Tempo real

O canal é **SSE** (`GET /api/eventos/stream`), não WebSocket: o tráfego é unidirecional
servidor → tela, o navegador reconecta sozinho e uma TV atrás de proxy corporativo passa em
HTTP comum.

São só dois eventos, de propósito:

| Evento | Quando | O que a tela faz |
|---|---|---|
| `chamada` | senha chamada ou rechamada | painel anuncia na hora; demais recarregam |
| `atualizacao` | emissão, finalização, ausência, cancelamento | recarrega o que exibe |

O estado de verdade fica no servidor; as telas recarregam em vez de aplicar deltas. Além disso
cada tela tem um *polling* de segurança (15–30 s) e um heartbeat do servidor a cada 25 s, para
que nenhum evento perdido deixe a tela congelada.

## API

| Método | Rota | Uso |
|---|---|---|
| `POST` | `/api/senhas` | Emite senha (`tipo`, `cliente`, `cpf`, `telefone`, `servico`) |
| `GET` | `/api/servicos` | Lista de serviços para a recepção |
| `GET` | `/api/historico` | Histórico paginado (`de`, `ate`, `tipo`, `status`, `guicheId`, `servico`, `busca`, `pagina`, `tamanho`) |
| `GET` | `/api/historico/servicos` | Serviços já registrados, para o filtro |
| `GET` | `/api/historico/whatsapp` | Modelo da mensagem de contato |
| `GET` | `/api/historico/retencao` | Política de retenção vigente |
| `POST` | `/api/historico/retencao/executar` | Dispara a limpeza agora |
| `GET` | `/api/senhas/fila` | Fila separada por tipo + próxima sugerida |
| `POST` | `/api/senhas/{id}/cancelar` | Cancela senha |
| `GET` | `/api/guiches` | Lista guichês (`?somenteAtivos=true`) |
| `POST` | `/api/guiches` | Cadastra guichê |
| `PUT` | `/api/guiches/{id}` | Atualiza guichê |
| `POST` | `/api/guiches/{id}/chamar-proxima` | Chama a próxima da fila |
| `POST` | `/api/guiches/{id}/chamar/{senhaId}` | Chama uma senha específica |
| `POST` | `/api/guiches/{id}/rechamar` | Repete o anúncio |
| `GET` | `/api/guiches/{id}/senha-atual` | Senha no guichê |
| `GET` | `/api/guiches/{id}/historico` | Atendimentos do dia |
| `POST` | `/api/atendimentos/{id}/iniciar` \| `finalizar` \| `ausente` \| `devolver` | Transições |
| `GET` | `/api/painel` | Estado completo da TV |
| `GET` | `/api/estatisticas` | Indicadores do dia |
| `GET` | `/api/eventos/stream` | Canal SSE |

Erros voltam sempre no mesmo formato, com `mensagem` pronta para exibir ao operador:

```json
{ "status": 409, "erro": "Operação não permitida", "mensagem": "Não há senhas aguardando na fila" }
```

## Configuração

`backend/src/main/resources/application.yml`:

```yaml
chamador:
  proporcao-prioridade: 2              # prioritárias seguidas antes de obrigar uma normal (0 = FIFO)
  tamanho-historico-painel: 4          # chamadas anteriores exibidas na TV
  previsao-padrao-minutos: 5           # tempo assumido enquanto não há histórico do dia
  exibir-nome-completo-no-painel: false # true mostra o nome inteiro na TV
  servicos: [...]                      # opções oferecidas na recepção
  origens-permitidas: [...]            # CORS
  guiches-iniciais: [...]              # criados na primeira execução
```

Mexeu em `servicos`? Só recarregar a recepção — a lista vem da API, não está no frontend.

---

## Numeração diária

**As senhas reiniciam em 001 todo dia**, e cada tipo tem seu próprio sequencial: à
meia-noite volta a `N001` e `P001`.

O mecanismo é uma tabela `contador_senha` com chave única **(tipo + data)**. Virou o
dia, a chave muda, não existe contador para ela e um novo nasce em zero. A tabela
existe em vez de um `max(numero) + 1` porque ela permite lock pessimista: duas
recepções emitindo ao mesmo tempo são serializadas, sem código duplicado.

Fila, painel e estatísticas também filtram pela data — a TV amanhece limpa.

> **Senha não chamada não passa para o dia seguinte.** Ela some da fila (continua no
> banco, visível no histórico) mas ninguém consegue mais chamá-la. Hoje isso é
> silencioso: não há um fechamento de expediente que cancele as pendências. Se a
> operação precisar disso, é uma rotina agendada pequena.

---

## Testes

```bash
cd backend
./mvnw test
```

57 testes:

- **`PoliticaChamadaTest` (9)** — proporção, inanição da fila normal, FIFO puro, projeção da ordem.
- **`DocumentosTest` (16)** — CPF válido/inválido (dígito verificador, sequências repetidas),
  máscara, telefone fixo e celular, abreviação de nome, número de WhatsApp com DDI.
- **`FluxoAtendimentoTest` (16)** — fluxo completo contra o contexto Spring: numeração,
  intercalação, rechamada, ausência, devolução, cancelamento, painel e não vazamento de PII.
- **`HistoricoRetencaoTest` (9)** — paginação, limite de página imposto pelo servidor,
  filtros, busca por CPF pontuado e por nome, médias agregadas, e o mecanismo de
  anonimização (hoje desligado): o dado pessoal some e o relatório continua íntegro.
- **`RetencaoDesligadaTest` (3)** — a configuração desta instalação: guarda permanente,
  registro de 10 anos intacto após a rotina, execuções repetidas sem efeito.
- **`ContadorDiarioTest` (4)** — o reinício diário: contadores independentes por dia e
  por tipo, mesmo código em dias diferentes sem colidir, e senha de ontem fora da fila
  de hoje.

## Banco de dados

H2 em arquivo (`backend/data/`), console em http://localhost:8080/h2-console
(JDBC `jdbc:h2:file:./data/chamador`, usuário `sa`, sem senha).

> O schema evolui por `ddl-auto: update`, que **não afrouxa coluna existente**. Ao mudar
> `cpf`/`telefone` para anuláveis (necessário para a anonimização), o banco de
> desenvolvimento precisou ser recriado — apague `backend/data/` se vier de uma versão
> anterior. Em produção, troque `ddl-auto` por Flyway ou Liquibase e escreva a migração.

Para trocar por PostgreSQL basta a dependência e o `spring.datasource` — nenhuma outra camada muda.

## Build de produção

```bash
cd frontend && npm run build     # gera frontend/dist
cd backend  && ./mvnw package    # gera backend/target/chamador-central-1.0.0.jar
```

Sirva o `dist` em qualquer servidor estático apontando `VITE_API_URL` para a URL da API,
ou copie o conteúdo para `backend/src/main/resources/static/` para publicar tudo em um só jar.
