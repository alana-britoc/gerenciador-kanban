# Gerenciador Kanban

Projeto da disciplina de Padrões de Projeto. É um quadro Kanban simples, em que os cartões são criados, movidos entre as colunas e removidos. O quadro começa com as colunas **A fazer**, **Fazendo** (limite de 3 cartões) e **Feito**, e as colunas podem ser criadas, renomeadas, reordenadas e removidas. Uma delas é a coluna **de conclusão**: chegar nela gera a notificação de cartão concluído.

O objetivo é aplicar padrões do GoF, pelo menos um de cada tipo:

| Tipo | Padrão | Onde entra |
| --- | --- | --- |
| Criacional | **Factory Method** | criação dos tipos de cartão (tarefa, bug, melhoria) |
| Estrutural | **Decorator** | extras de um cartão (prazo, prioridade, etiqueta) sem uma subclasse para cada combinação |
| Estrutural | **Facade** | uma porta de entrada única para o quadro: os controllers falam só com o `QuadroFacade`, e o `GET /api/quadro` devolve a tela inteira numa chamada |
| Comportamental | **Observer** | quando um cartão muda de coluna, o histórico, as notificações e os quadros abertos (por WebSocket) são avisados |

Os detalhes e os diagramas de cada padrão estão em [`docs/padroes.md`](docs/padroes.md).

## Tecnologias

- **Back:** Java 21 com Spring Boot (API REST), Spring Data JPA e banco H2 salvo em arquivo
- **Front:** React com Vite

## Estrutura

```
gerenciador-kanban/
├── backend/                       # API em Spring Boot
│   └── src/main/java/br/com/kanban/
│       ├── config/                # cartões de exemplo do banco vazio
│       ├── controller/            # endpoints REST
│       ├── domain/                # Cartao (entidade), Coluna, TipoCartao
│       ├── repository/            # acesso ao banco (Spring Data JPA)
│       ├── service/               # regras do quadro
│       └── patterns/
│           ├── criacional/        # Factory Method
│           ├── estrutural/        # Decorator e Facade
│           └── comportamental/    # Observer
├── frontend/                      # tela do quadro em React
│   └── src/
│       ├── api/                   # chamadas para o back
│       └── components/
└── docs/
    └── padroes.md
```

## Como rodar

Precisa do **JDK 21** e do **Node.js 20** ou mais novo.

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

Os dados ficam em `backend/data/` (banco H2 embutido, não precisa instalar nada) e continuam lá quando o back reinicia. Na primeira vez, com o banco vazio, o back cria as três colunas iniciais e dois cartões de exemplo. Um banco de antes das colunas personalizadas é migrado sozinho ao subir: cada cartão vai para a coluna inicial correspondente. Para voltar ao quadro inicial, pare o back e apague a pasta `backend/data/`. Os testes usam um banco só em memória e não mexem nessa pasta.

**Testes do back:**

```bash
cd backend
./mvnw test
```

## API

| Método | Rota | O que faz |
| --- | --- | --- |
| GET | `/api/quadro` | a tela inteira numa chamada: `cartoes`, `colunas`, `historico` e `notificacoes` |
| GET | `/api/cartoes` | lista os cartões |
| POST | `/api/cartoes` | cria um cartão (`tipo`, `titulo`, `descricao` opcional, `detalhe` obrigatório) |
| PATCH | `/api/cartoes/{id}/coluna` | move o cartão (`colunaId`); devolve 409 se a coluna estiver cheia |
| POST | `/api/cartoes/{id}/extras` | adiciona um extra (`tipo`: `PRAZO`, `PRIORIDADE` ou `ETIQUETA`; `valor`: data `AAAA-MM-DD`, `BAIXA`/`MEDIA`/`ALTA` ou o texto da etiqueta) |
| DELETE | `/api/cartoes/{id}` | remove o cartão |
| PATCH | `/api/cartoes/{id}` | edita os textos do cartão (`titulo`, `descricao` opcional, `detalhe`) |
| DELETE | `/api/cartoes/{id}/extras/{tipo}` | remove um extra (`PRAZO`, `PRIORIDADE` ou `ETIQUETA`; para etiqueta, informe `?valor=`) |
| GET | `/api/colunas` | lista as colunas em ordem (`id`, `nome`, `posicao`, `conclusao`, `limite`, `quantidade`) |
| POST | `/api/colunas` | cria uma coluna no fim (`nome`, `limite` opcional) |
| PATCH | `/api/colunas/{id}` | renomeia e muda o limite (`nome`, `limite`; `limite: null` tira o limite) |
| PUT | `/api/colunas/ordem` | reordena (`ids`: todas as colunas, na ordem nova) |
| PUT | `/api/colunas/{id}/conclusao` | marca a coluna como a de conclusão |
| DELETE | `/api/colunas/{id}` | remove a coluna; não remove a última, a de conclusão nem uma com cartões |

**Tempo real:** o WebSocket `ws://localhost:8080/ws/quadro` envia uma mensagem a cada cartão movido, por exemplo `{"evento":"CARTAO_MOVIDO","cartaoId":1,"origemId":1,"destinoId":3,"horario":"..."}`, e `{"evento":"COLUNAS_ALTERADAS"}` quando as colunas mudam. O quadro escuta essa rota e se atualiza sozinho, então mover um cartão numa aba muda as outras abas abertas.
