# Gerenciador Kanban

Projeto da disciplina de Padrões de Projeto. É um quadro Kanban simples, em que os cartões são criados, movidos entre as colunas e removidos. O quadro começa com as colunas **A fazer**, **Fazendo** (limite de 3 cartões) e **Feito**, e as colunas podem ser criadas, renomeadas, reordenadas e removidas. Uma delas é a coluna **de conclusão**: chegar nela gera a notificação de cartão concluído.

Também dá para ter vários quadros, por exemplo um por projeto. Cada quadro tem os seus cartões, e as colunas são as mesmas em todos.

O objetivo é aplicar padrões do GoF, pelo menos um de cada tipo:

| Tipo | Padrão | Onde entra |
| --- | --- | --- |
| Criacional | **Factory Method** | criação dos tipos de cartão (tarefa, bug, melhoria) |
| Estrutural | **Decorator** | extras de um cartão (prazo, prioridade, etiqueta) sem uma subclasse para cada combinação |
| Estrutural | **Facade** | uma porta de entrada única para o quadro: os controllers do quadro falam só com o `QuadroFacade`, e o `GET /api/quadro` devolve a tela inteira de um quadro numa chamada |
| Comportamental | **Observer** | quando um cartão muda de coluna, o histórico, as notificações e os quadros abertos (por WebSocket) são avisados |

A documentação dos padrões está em [`docs/padroes.md`](docs/padroes.md). Para cada padrão, ela traz o problema, a solução, o diagrama de classes e onde ele está no código. O roteiro para apresentar o projeto funcionando está em [`docs/demonstracao.md`](docs/demonstracao.md).

## Funcionalidades

- Criar cartões de três tipos: tarefa, bug e melhoria. Cada tipo tem um campo obrigatório próprio.
- Pôr prazo, prioridade e etiquetas num cartão, ver os detalhes e editar os textos.
- Arrastar os cartões entre as colunas, ou movê-los pelo menu do cartão.
- Criar, renomear, reordenar e remover colunas, com limite de cartões opcional por coluna. O limite conta os cartões de cada quadro separadamente.
- Criar, escolher e remover quadros no topo da tela. A tela lembra o último quadro aberto.
- Buscar e filtrar cartões por tipo, prioridade e etiqueta.
- Ver os cartões num calendário pelo prazo.
- Acompanhar o histórico de movimentos e os cartões concluídos no painel de atividade.
- Ver as mudanças em tempo real em todas as abas abertas.

## Tecnologias

- **Back:** Java 21 com Spring Boot 4 (API REST e WebSocket), Spring Data JPA e banco H2 salvo em arquivo
- **Front:** React 19 com Vite e dnd-kit (arrastar e soltar)

## Estrutura

```
gerenciador-kanban/
├── backend/                       # API em Spring Boot
│   └── src/main/java/br/com/kanban/
│       ├── config/                # dados iniciais, migrações, observers e WebSocket
│       ├── controller/            # endpoints REST
│       ├── domain/                # Cartao, Coluna e Quadro (entidades), extras e tipos
│       ├── repository/            # acesso ao banco (Spring Data JPA)
│       ├── service/               # regras dos cartões, das colunas e dos quadros
│       ├── websocket/             # envio das mudanças para as abas abertas
│       └── patterns/
│           ├── criacional/        # Factory Method
│           ├── estrutural/        # Decorator e Facade
│           └── comportamental/    # Observer
├── frontend/                      # tela do quadro em React
│   └── src/
│       ├── api/                   # chamadas para o back e WebSocket
│       └── components/
└── docs/
    ├── padroes.md                 # padrões, diagramas e onde estão no código
    └── demonstracao.md            # roteiro da apresentação
```

## Como rodar

Precisa do **JDK 21** e do **Node.js 20.19** ou mais novo (o Vite não roda em versões anteriores do Node 20). O Maven não precisa ser instalado, porque o projeto usa o `mvnw`.

**Back** (sobe em http://localhost:8080):

```bash
cd backend
./mvnw spring-boot:run        # no Windows: mvnw.cmd spring-boot:run
```

**Front** (abre em http://localhost:5173):

```bash
cd frontend
npm install
npm run dev
```

O front encaminha as chamadas de `/api` e o WebSocket `/ws` para o back, então os dois precisam estar rodando.

Os dados ficam em `backend/data/` (banco H2 embutido, não precisa instalar nada) e continuam lá quando o back reinicia. Na primeira vez, com o banco vazio, o back cria o quadro **Meu quadro**, as três colunas iniciais e dois cartões de exemplo. Um banco de uma versão anterior é migrado sozinho ao subir:
- os cartões de antes das colunas personalizadas vão para a coluna inicial correspondente;
- os cartões de antes dos vários quadros vão para o **Meu quadro**.

Para voltar ao quadro inicial, pare o back e apague a pasta `backend/data/`. Os testes usam um banco só em memória e não mexem nessa pasta.

**Testes do back:**

```bash
cd backend
./mvnw test
```

**Verificação do front** (lint e build de produção):

```bash
cd frontend
npm run lint
npm run build
```

## API

| Método | Rota | O que faz |
| --- | --- | --- |
| GET | `/api/quadros` | lista os quadros (`id`, `nome` e `cartoes`, a quantidade de cartões) |
| POST | `/api/quadros` | cria um quadro (`nome`, até 60 caracteres, sem repetir outro quadro) |
| DELETE | `/api/quadros/{id}` | remove o quadro junto com os cartões dele; não remove o único quadro |
| GET | `/api/quadro?quadroId=` | a tela inteira de um quadro numa chamada: `cartoes` e `colunas` do quadro, mais `historico` e `notificacoes`, que são de todos os quadros |
| GET | `/api/cartoes?quadroId=` | lista os cartões do quadro |
| POST | `/api/cartoes` | cria um cartão na primeira coluna (`quadroId`, `tipo`, `titulo`, `descricao` opcional, `detalhe` obrigatório) |
| PATCH | `/api/cartoes/{id}/coluna` | move o cartão (`colunaId`); devolve 409 se a coluna estiver cheia no quadro do cartão |
| POST | `/api/cartoes/{id}/extras` | adiciona um extra (`tipo`: `PRAZO`, `PRIORIDADE` ou `ETIQUETA`; `valor`: data `AAAA-MM-DD`, `BAIXA`/`MEDIA`/`ALTA` ou o texto da etiqueta) |
| DELETE | `/api/cartoes/{id}` | remove o cartão |
| PATCH | `/api/cartoes/{id}` | edita os textos do cartão (`titulo`, `descricao` opcional, `detalhe`) |
| DELETE | `/api/cartoes/{id}/extras/{tipo}` | remove um extra (`PRAZO`, `PRIORIDADE` ou `ETIQUETA`; para etiqueta, informe `?valor=`) |
| GET | `/api/colunas` | lista as colunas em ordem (`id`, `nome`, `posicao`, `conclusao`, `limite`, `quantidade`); aqui a `quantidade` soma os cartões de todos os quadros |
| POST | `/api/colunas` | cria uma coluna no fim (`nome`, `limite` opcional) |
| PATCH | `/api/colunas/{id}` | renomeia e muda o limite (`nome`, `limite`; `limite: null` tira o limite) |
| PUT | `/api/colunas/ordem` | reordena (`ids`: todas as colunas, na ordem nova) |
| PUT | `/api/colunas/{id}/conclusao` | marca a coluna como a de conclusão |
| DELETE | `/api/colunas/{id}` | remove a coluna; não remove a última, a de conclusão nem uma com cartões em qualquer quadro |

**Tempo real:** o WebSocket `ws://localhost:8080/ws/quadro` envia uma mensagem a cada cartão movido, por exemplo `{"evento":"CARTAO_MOVIDO","cartaoId":1,"origemId":1,"destinoId":3,"horario":"..."}`, e `{"evento":"COLUNAS_ALTERADAS"}` quando as colunas mudam. O quadro escuta essa rota e se atualiza sozinho, então mover um cartão numa aba muda as outras abas abertas. A mensagem não diz de qual quadro ela é: cada aba recarrega o quadro que está aberto nela.
