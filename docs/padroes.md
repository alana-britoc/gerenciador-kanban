# Padrões de projeto

## Factory Method (criacional)

**Problema:** cada tipo de cartão tem regras próprias. Um bug, por exemplo, pode exigir os passos para reproduzir e já nascer com prioridade alta. Com `new Cartao(...)` espalhado pelo código, cada regra nova vira um `if (tipo == BUG)`.

**Solução:** uma fábrica abstrata `CartaoFactory` com o método `criar(...)`, e uma fábrica concreta por tipo. O `CartaoService` escolhe a fábrica pelo tipo e não precisa saber como cada cartão é montado.

O método recebe `titulo`, `descricao` e `detalhe`; o `id` é gerado pelo banco quando o `CartaoService` salva o cartão. O campo `detalhe` é obrigatório e seu significado depende do tipo: critérios de aceite para TAREFA, passos para reprodução para BUG e justificativa para MELHORIA. Cada fábrica valida esse campo e cria o cartão do próprio tipo. O campo é devolvido pela API e exibido no quadro. Prioridade permanece fora desta issue, pois os extras combináveis serão tratados pelo Decorator.

```mermaid
classDiagram
    class CartaoFactory {
        <<abstract>>
        +criar(titulo, descricao, detalhe) Cartao
    }
    CartaoFactory <|-- TarefaFactory
    CartaoFactory <|-- BugFactory
    CartaoFactory <|-- MelhoriaFactory
    CartaoService --> CartaoFactory
    CartaoFactory ..> Cartao : cria
```

## Decorator (estrutural)

**Problema:** um cartão pode ter prazo, prioridade, etiqueta ou várias dessas coisas juntas. Criar uma subclasse para cada combinação (`CartaoComPrazoEPrioridade`...) explode o número de classes.

**Solução:** uma interface comum para o cartão e decoradores que envolvem um cartão e acrescentam um extra. Os decoradores podem ser empilhados: `new ComPrazo(new ComPrioridade(cartao, ALTA), prazo)`.

O `Cartao` e o `CartaoDecorator` implementam `ItemQuadro`. O decorador repassa todas as chamadas para o item que envolve, e cada decorador concreto sobrescreve só o `getExtras()`, somando o seu extra aos extras do item de dentro. O cartão sem decorador devolve `Extras.NENHUM`. Quando o mesmo extra aparece duas vezes, vale o decorador mais externo; etiquetas se acumulam sem repetir.

Os decoradores não são salvos no banco. O `Cartao` é a entidade e guarda a lista de extras aplicados (`ExtraAplicado`: tipo e valor), na ordem em que foram adicionados. A cada leitura, o `CartaoService` remonta a pilha: começa pela decoração inicial da fábrica e, para cada extra salvo, usa o `TipoExtra` para envolver o item com o decorador correspondente. Ao criar um BUG, a `BugFactory` aplica `ComPrioridade(ALTA)` como decoração inicial; as demais fábricas não aplicam extras iniciais. O `POST /api/cartoes/{id}/extras` aplica o novo decorador sobre a versão atual (o que já valida o valor) e só então registra o extra no cartão. Uma prioridade adicionada depois substitui a inicial, pois vale o decorador mais externo. Como o decorador consulta o cartão original, mover o cartão continua refletindo na versão decorada.

Remover um extra (`DELETE /api/cartoes/{id}/extras/{tipo}`) é deixar de aplicar o decorador correspondente: o extra sai da lista salva no cartão e a pilha é remontada sem ele. Por isso, remover a prioridade de um BUG faz ela voltar para ALTA, que é a decoração inicial da `BugFactory`.

```mermaid
classDiagram
    class ItemQuadro {
        <<interface>>
        +getTitulo() String
        +getColuna() Coluna
        +getExtras() Extras
    }
    ItemQuadro <|.. Cartao
    ItemQuadro <|.. CartaoDecorator
    class CartaoDecorator {
        <<abstract>>
        #item ItemQuadro
    }
    CartaoDecorator o-- ItemQuadro
    CartaoDecorator <|-- ComPrazo
    CartaoDecorator <|-- ComPrioridade
    CartaoDecorator <|-- ComEtiqueta
    TipoExtra ..> CartaoDecorator : cria
```

## Observer (comportamental)

**Problema:** quando um cartão muda de coluna, várias partes do sistema precisam reagir: o histórico registra, as notificações avisam e, no futuro, as métricas contam. Se o `CartaoService` chamar cada uma diretamente, ele fica acoplado a todas.

**Solução:** o serviço é o sujeito e mantém uma lista de observadores. Ao mover um cartão, ele avisa todos com um evento, e cada observador decide o que fazer.

O evento (`MovimentoCartaoEvento`) leva o cartão e uma foto das colunas de origem e destino (`ColunaDoEvento`: id, nome e se é a coluna de conclusão), tirada no momento do movimento. Como as colunas são personalizadas, o `NotificacaoObserver` não procura uma coluna fixa: ele avisa quando o cartão chega na coluna marcada como **de conclusão**, seja ela qual for. O `HistoricoObserver` guarda os nomes das colunas junto dos ids, para o histórico continuar legível se uma coluna for renomeada ou removida depois.

```mermaid
classDiagram
    class ObservadorCartao {
        <<interface>>
        +aoMoverCartao(evento)
    }
    class CartaoService {
        -observadores List~ObservadorCartao~
        +adicionarObservador(o)
        +mover(id, colunaId)
    }
    class MovimentoCartaoEvento {
        +cartao
        +colunaOrigem ColunaDoEvento
        +colunaDestino ColunaDoEvento
    }
    CartaoService ..> MovimentoCartaoEvento : cria
    CartaoService --> ObservadorCartao : avisa
    ObservadorCartao <|.. HistoricoObserver
    ObservadorCartao <|.. NotificacaoObserver
    ObservadorCartao <|.. QuadroTempoRealObserver
    QuadroTempoRealObserver --> QuadroWebSocketHandler : envia a todas as abas
```

No front, o histórico e as notificações aparecem em um painel ao lado do quadro.

### Quadro em tempo real

O `QuadroTempoRealObserver` é mais um observador: a cada movimento, ele publica uma mensagem pequena (`evento`, `cartaoId`, `origemId`, `destinoId`, `horario`) no WebSocket `/ws/quadro`, e o `QuadroWebSocketHandler` a envia para todas as abas conectadas. O front passa a ser um observador também: ao receber a mensagem, recarrega o quadro. Como o `CartaoService` só conhece a interface `ObservadorCartao`, nada mudou nele para isso.

Como o `CartaoService` só avisa os observadores depois que a transação do movimento faz commit, um movimento desfeito não chega a ninguém, e a aba que recarrega o quadro já recebe a coluna nova. Os observadores já rodam dentro desse "depois do commit", então não devem agendar outro: o Spring não executa um callback registrado nessa fase, e o aviso se perderia.

Mudanças nas colunas (criar, renomear, reordenar, marcar a de conclusão, remover) também chegam às outras abas: o `ColunaService` envia `{"evento":"COLUNAS_ALTERADAS"}` pelo mesmo WebSocket, depois do commit. Esse aviso não passa pelo Observer dos cartões, porque não é um movimento de cartão.

## Facade (estrutural)

**Problema:** cada padrão virou um pedaço do sistema. O Factory Method fica na criação, o Decorator nos extras, o Observer no histórico, nas notificações e no tempo real, e o limite nas colunas. Só que quem está de fora precisava saber como esses pedaços se encaixam:
- o front montava a tela juntando 4 chamadas (`/api/cartoes`, `/api/colunas`, `/api/historico` e `/api/notificacoes`), e com o tempo real isso acontecia a cada movimento;
- o `AtividadeController` dependia direto do `HistoricoObserver` e do `NotificacaoObserver`;
- o `CartaoController.mover` chamava `service.mover` e depois `service.item`, para devolver o cartão com os extras;
- cada controller conhecia um service diferente.

**Solução:** o `QuadroFacade`, em `patterns/estrutural`, é a porta de entrada única para o quadro. Ele fica entre os controllers e esses pedaços e oferece operações de alto nível: `visaoGeral`, `criarCartao`, `moverCartao`, `adicionarExtra`, `criarColuna`, `reordenarColunas`... Os controllers falam só com ele. O `GET /api/quadro` usa o `visaoGeral` e devolve a tela inteira numa chamada só, que é o que o front usa para carregar e recarregar o quadro.

O Facade **só repassa e junta resultados**. Validação, limite por coluna e as outras regras continuam no `CartaoService` e no `ColunaService`, e uma exceção de regra (por exemplo, coluna cheia) passa pelo Facade sem ser tratada nele. A única decisão dele é de orquestração: o `visaoGeral` lê cartões e colunas na mesma transação, para a contagem das colunas bater com a lista de cartões.

```mermaid
classDiagram
    class QuadroFacade {
        +visaoGeral() VisaoQuadro
        +criarCartao(tipo, titulo, descricao, detalhe)
        +moverCartao(id, colunaId)
        +adicionarExtra(id, tipo, valor)
        +criarColuna(nome, limite)
        +reordenarColunas(ids)
        +historico()
        +notificacoes()
    }
    CartaoController --> QuadroFacade
    ColunaController --> QuadroFacade
    AtividadeController --> QuadroFacade
    QuadroController --> QuadroFacade
    QuadroFacade --> CartaoService : cartões (Factory Method, Decorator)
    QuadroFacade --> ColunaService : colunas e limite
    QuadroFacade --> HistoricoObserver : histórico
    QuadroFacade --> NotificacaoObserver : notificações
```

**Por que não em outro lugar:**
- **No próprio `CartaoService`:** ele já é o Sujeito do Observer e tem as regras de negócio dos cartões. Juntar ali as colunas e a atividade misturaria papéis e deixaria o service sabendo de tudo.
- **Só no front:** um "facade" no JavaScript esconderia as chamadas, mas elas continuariam sendo várias requisições, repetidas a cada movimento por causa do tempo real.
- **Nos controllers:** era justamente onde essa orquestração estava espalhada.

