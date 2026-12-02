# Padrões de projeto

O projeto aplica quatro padrões do GoF, pelo menos um de cada tipo:

| Tipo | Padrão | Pasta |
| --- | --- | --- |
| Criacional | [Factory Method](#factory-method-criacional) | [`patterns/criacional/`](../backend/src/main/java/br/com/kanban/patterns/criacional/) |
| Estrutural | [Decorator](#decorator-estrutural) | [`patterns/estrutural/`](../backend/src/main/java/br/com/kanban/patterns/estrutural/) |
| Comportamental | [Observer](#observer-comportamental) | [`patterns/comportamental/`](../backend/src/main/java/br/com/kanban/patterns/comportamental/) |
| Estrutural | [Facade](#facade-estrutural) | [`patterns/estrutural/QuadroFacade.java`](../backend/src/main/java/br/com/kanban/patterns/estrutural/QuadroFacade.java) |

O roteiro para mostrar cada um funcionando está em [`demonstracao.md`](demonstracao.md).

## Como os padrões se encaixam

Uma requisição sobre os cartões, as colunas ou a atividade entra por um controller, que fala só com o `QuadroFacade`. O Facade repassa para o `CartaoService` ou para o `ColunaService`. O `CartaoService` usa o Factory Method para criar os cartões, o Decorator para montar os extras e, ao mover um cartão, avisa os observadores.

```mermaid
flowchart LR
    Front[Front em React] -->|REST| Controllers
    Controllers --> Facade[QuadroFacade<br/>Facade]
    Facade --> CartaoService
    Facade --> ColunaService
    CartaoService --> Fabricas[CartaoFactory<br/>Factory Method]
    CartaoService --> Decoradores[CartaoDecorator<br/>Decorator]
    CartaoService -->|avisa| Observadores[ObservadorCartao<br/>Observer]
    Observadores --> Historico[HistoricoObserver]
    Observadores --> Notificacao[NotificacaoObserver]
    Observadores --> TempoReal[QuadroTempoRealObserver]
    TempoReal -->|WebSocket| Front
```

## Factory Method (criacional)

**Problema:** cada tipo de cartão tem regras próprias. Um bug, por exemplo, exige os passos para reproduzir e já nasce com prioridade alta. Com `new Cartao(...)` espalhado pelo código, cada regra nova vira um `if (tipo == BUG)`.

**Solução:** uma fábrica abstrata `CartaoFactory` com o método `criar(...)` e uma fábrica concreta por tipo. O `CartaoService` escolhe a fábrica pelo tipo e não precisa saber como cada cartão é montado.

O método recebe `titulo`, `descricao` e `detalhe`. O `id` é gerado pelo banco quando o `CartaoService` salva o cartão, e o cartão novo entra no quadro escolhido, na primeira coluna. O campo `detalhe` é obrigatório e seu significado depende do tipo:
- critérios de aceite para TAREFA;
- passos para reprodução para BUG;
- justificativa para MELHORIA.

Cada fábrica valida esse campo e cria o cartão do próprio tipo.

As fábricas também decidem os extras que o cartão tem desde a criação, pelo método `decorarInicialmente`. Por padrão ele devolve o cartão sem extras, e a `BugFactory` o sobrescreve para envolver o bug com `ComPrioridade(ALTA)`. É aqui que o Factory Method encontra o Decorator.

```mermaid
classDiagram
    class CartaoFactory {
        <<abstract>>
        +criar(titulo, descricao, detalhe) Cartao*
        +decorarInicialmente(cartao) ItemQuadro
        #exigirDetalhe(detalhe, nome) String
    }
    class BugFactory {
        +criar(titulo, descricao, detalhe) Cartao
        +decorarInicialmente(cartao) ItemQuadro
    }
    class CartaoService {
        -fabrica(tipo) CartaoFactory
        +criar(quadroId, tipo, titulo, descricao, detalhe) ItemQuadro
    }
    CartaoFactory <|-- TarefaFactory
    CartaoFactory <|-- BugFactory
    CartaoFactory <|-- MelhoriaFactory
    CartaoService --> CartaoFactory : escolhe pelo tipo
    CartaoFactory ..> Cartao : cria
    BugFactory ..> ComPrioridade : prioridade ALTA
```

**Onde está no código:**
- [`CartaoFactory`](../backend/src/main/java/br/com/kanban/patterns/criacional/CartaoFactory.java), [`TarefaFactory`](../backend/src/main/java/br/com/kanban/patterns/criacional/TarefaFactory.java), [`BugFactory`](../backend/src/main/java/br/com/kanban/patterns/criacional/BugFactory.java) e [`MelhoriaFactory`](../backend/src/main/java/br/com/kanban/patterns/criacional/MelhoriaFactory.java).
- [`CartaoService`](../backend/src/main/java/br/com/kanban/service/CartaoService.java): `fabrica(tipo)` escolhe a fábrica, `criar` usa a fábrica para criar o cartão e `decorar` usa a fábrica para aplicar os extras iniciais.
- Testes: [`CartaoFactoryTest`](../backend/src/test/java/br/com/kanban/patterns/criacional/CartaoFactoryTest.java).

## Decorator (estrutural)

**Problema:** um cartão pode ter prazo, prioridade, etiqueta ou várias dessas coisas juntas. Criar uma subclasse para cada combinação (`CartaoComPrazoEPrioridade`...) explode o número de classes: com 3 extras seriam 8 combinações.

**Solução:** uma interface comum para o cartão e decoradores que envolvem um cartão e acrescentam um extra. Os decoradores podem ser empilhados: `new ComPrazo(new ComPrioridade(cartao, ALTA), prazo)`.

O `Cartao` e o `CartaoDecorator` implementam `ItemQuadro`. O decorador repassa todas as chamadas para o item que envolve, e cada decorador concreto sobrescreve só o `getExtras()`, somando o seu extra aos extras do item de dentro. O cartão sem decorador devolve `Extras.NENHUM`. Quando o mesmo extra aparece duas vezes, vale o decorador mais externo; etiquetas se acumulam sem repetir.

**Persistência:** os decoradores não são salvos no banco. O `Cartao` é a entidade e guarda a lista de extras aplicados (`ExtraAplicado`: tipo e valor), na ordem em que foram adicionados. A cada leitura, o `CartaoService` remonta a pilha:
1. começa pela decoração inicial da fábrica (`decorarInicialmente`);
2. para cada extra salvo, usa o `TipoExtra` para envolver o item com o decorador correspondente.

**Adicionar um extra:** o `POST /api/cartoes/{id}/extras` aplica o novo decorador sobre a versão atual (o que já valida o valor) e só então registra o extra no cartão. Uma prioridade adicionada depois substitui a inicial, pois vale o decorador mais externo. Como o decorador consulta o cartão original, mover o cartão continua refletindo na versão decorada.

**Remover um extra** (`DELETE /api/cartoes/{id}/extras/{tipo}`) é deixar de aplicar o decorador correspondente: o extra sai da lista salva no cartão e a pilha é remontada sem ele. Por isso, remover a prioridade de um BUG faz ela voltar para ALTA, que é a decoração inicial da `BugFactory`.

```mermaid
classDiagram
    class ItemQuadro {
        <<interface>>
        +getId() long
        +getTipo() TipoCartao
        +getTitulo() String
        +getDescricao() String
        +getDetalhe() String
        +getColunaId() long
        +getExtras() Extras
    }
    class CartaoDecorator {
        <<abstract>>
        #item ItemQuadro
        +getExtras() Extras
    }
    class ComPrazo {
        -prazo LocalDate
        +getExtras() Extras
    }
    class ComPrioridade {
        -prioridade Prioridade
        +getExtras() Extras
    }
    class ComEtiqueta {
        -etiqueta String
        +getExtras() Extras
    }
    class TipoExtra {
        <<enumeration>>
        PRAZO
        PRIORIDADE
        ETIQUETA
        +aplicar(item, valor) ItemQuadro
    }
    ItemQuadro <|.. Cartao
    ItemQuadro <|.. CartaoDecorator
    CartaoDecorator o-- ItemQuadro : envolve
    CartaoDecorator <|-- ComPrazo
    CartaoDecorator <|-- ComPrioridade
    CartaoDecorator <|-- ComEtiqueta
    TipoExtra ..> CartaoDecorator : cria
    ItemQuadro ..> Extras
```

**Onde está no código:**
- [`ItemQuadro`](../backend/src/main/java/br/com/kanban/patterns/estrutural/ItemQuadro.java), [`CartaoDecorator`](../backend/src/main/java/br/com/kanban/patterns/estrutural/CartaoDecorator.java), [`ComPrazo`](../backend/src/main/java/br/com/kanban/patterns/estrutural/ComPrazo.java), [`ComPrioridade`](../backend/src/main/java/br/com/kanban/patterns/estrutural/ComPrioridade.java), [`ComEtiqueta`](../backend/src/main/java/br/com/kanban/patterns/estrutural/ComEtiqueta.java) e [`TipoExtra`](../backend/src/main/java/br/com/kanban/patterns/estrutural/TipoExtra.java).
- [`Cartao`](../backend/src/main/java/br/com/kanban/domain/Cartao.java), o componente concreto, e [`Extras`](../backend/src/main/java/br/com/kanban/domain/Extras.java), o resultado da pilha.
- [`CartaoService`](../backend/src/main/java/br/com/kanban/service/CartaoService.java): `decorar` remonta a pilha, `adicionarExtra` empilha um decorador e `removerExtra` remonta sem ele.
- Testes: [`CartaoDecoratorTest`](../backend/src/test/java/br/com/kanban/patterns/estrutural/CartaoDecoratorTest.java).

## Observer (comportamental)

**Problema:** quando um cartão muda de coluna, várias partes do sistema precisam reagir: o histórico registra, as notificações avisam e as outras abas abertas precisam se atualizar. Se o `CartaoService` chamar cada uma diretamente, ele fica acoplado a todas, e cada reação nova exige mexer nele.

**Solução:** o serviço é o sujeito e mantém uma lista de observadores. Ao mover um cartão, ele avisa todos com um evento, e cada observador decide o que fazer. O `ObservadoresConfig` registra no `CartaoService` todo componente que implementa `ObservadorCartao`, então um observador novo entra sem mudar o service.

O evento (`MovimentoCartaoEvento`) leva o cartão e uma foto das colunas de origem e destino (`ColunaDoEvento`: id, nome e se é a coluna de conclusão), tirada no momento do movimento.
- Como as colunas são personalizadas, o `NotificacaoObserver` não procura uma coluna fixa: ele avisa quando o cartão chega na coluna marcada como **de conclusão**, seja ela qual for.
- O `HistoricoObserver` guarda os nomes das colunas junto dos ids, para o histórico continuar legível se uma coluna for renomeada ou removida depois.

```mermaid
classDiagram
    class ObservadorCartao {
        <<interface>>
        +aoMoverCartao(evento)
    }
    class CartaoService {
        -observadores List~ObservadorCartao~
        +adicionarObservador(o)
        +removerObservador(o)
        +mover(id, colunaId) Cartao
    }
    class MovimentoCartaoEvento {
        <<record>>
        +cartao Cartao
        +colunaOrigem ColunaDoEvento
        +colunaDestino ColunaDoEvento
        +horario LocalDateTime
    }
    class ColunaDoEvento {
        <<record>>
        +id long
        +nome String
        +conclusao boolean
    }
    CartaoService ..> MovimentoCartaoEvento : cria
    MovimentoCartaoEvento --> ColunaDoEvento
    CartaoService --> ObservadorCartao : avisa
    ObservadoresConfig ..> CartaoService : registra os observadores
    ObservadorCartao <|.. HistoricoObserver
    ObservadorCartao <|.. NotificacaoObserver
    ObservadorCartao <|.. QuadroTempoRealObserver
    QuadroTempoRealObserver --> QuadroWebSocketHandler : envia a todas as abas
```

No front, o histórico e as notificações aparecem em um painel ao lado do quadro. Eles juntam os movimentos de todos os quadros.

**O aviso só sai depois do commit.** Um movimento desfeito não chega a ninguém, e a aba que recarrega o quadro já recebe a coluna nova. Os observadores já rodam dentro desse "depois do commit", então não devem agendar outro: o Spring não executa um callback registrado nessa fase, e o aviso se perderia.

**Uma falha não afeta os outros.** O `CartaoService` avisa cada observador separadamente. Se um deles lançar uma exceção, ela é registrada no log e os outros continuam recebendo o evento.

### Quadro em tempo real

O `QuadroTempoRealObserver` é mais um observador. A cada movimento:
1. ele publica uma mensagem pequena (`evento`, `cartaoId`, `origemId`, `destinoId`, `horario`) no WebSocket `/ws/quadro`;
2. o `QuadroWebSocketHandler` envia essa mensagem para todas as abas conectadas;
3. o front, que também funciona como observador, recarrega o quadro ao receber a mensagem. A mensagem não diz de qual quadro ela é, então cada aba recarrega o quadro que está aberto nela.

Como o `CartaoService` só conhece a interface `ObservadorCartao`, nada mudou nele para isso.

Mudanças nas colunas também chegam às outras abas: criar, renomear, reordenar, marcar a de conclusão ou remover. O `ColunaService` envia `{"evento":"COLUNAS_ALTERADAS"}` pelo mesmo WebSocket, depois do commit. Esse aviso não passa pelo Observer dos cartões, porque não é um movimento de cartão.

**Onde está no código:**
- [`ObservadorCartao`](../backend/src/main/java/br/com/kanban/patterns/comportamental/ObservadorCartao.java), [`MovimentoCartaoEvento`](../backend/src/main/java/br/com/kanban/patterns/comportamental/MovimentoCartaoEvento.java), [`ColunaDoEvento`](../backend/src/main/java/br/com/kanban/patterns/comportamental/ColunaDoEvento.java), [`HistoricoObserver`](../backend/src/main/java/br/com/kanban/patterns/comportamental/HistoricoObserver.java), [`NotificacaoObserver`](../backend/src/main/java/br/com/kanban/patterns/comportamental/NotificacaoObserver.java) e [`QuadroTempoRealObserver`](../backend/src/main/java/br/com/kanban/patterns/comportamental/QuadroTempoRealObserver.java).
- [`CartaoService`](../backend/src/main/java/br/com/kanban/service/CartaoService.java): `mover` cria o evento, `notificarAposCommit` espera o commit e `notificar` avisa cada observador.
- [`ObservadoresConfig`](../backend/src/main/java/br/com/kanban/config/ObservadoresConfig.java) registra os observadores, e [`QuadroWebSocketHandler`](../backend/src/main/java/br/com/kanban/websocket/QuadroWebSocketHandler.java) guarda as abas conectadas.
- No front, [`api/tempoReal.js`](../frontend/src/api/tempoReal.js) escuta o WebSocket.
- Testes: [`ObservadoresCartaoTest`](../backend/src/test/java/br/com/kanban/patterns/comportamental/ObservadoresCartaoTest.java) e [`QuadroTempoRealTest`](../backend/src/test/java/br/com/kanban/websocket/QuadroTempoRealTest.java).

## Facade (estrutural)

**Problema:** cada padrão virou um pedaço do sistema. O Factory Method fica na criação, o Decorator nos extras, o Observer no histórico, nas notificações e no tempo real, e o limite nas colunas. Só que quem está de fora precisava saber como esses pedaços se encaixam:
- o front montava a tela juntando 4 chamadas (`/api/cartoes`, `/api/colunas`, `/api/historico` e `/api/notificacoes`), e com o tempo real isso acontecia a cada movimento;
- o `AtividadeController` dependia direto do `HistoricoObserver` e do `NotificacaoObserver`;
- o `CartaoController.mover` chamava `service.mover` e depois `service.item`, para devolver o cartão com os extras;
- cada controller conhecia um service diferente.

**Solução:** o `QuadroFacade`, em `patterns/estrutural`, é a porta de entrada única para o quadro. Ele fica entre os controllers e esses pedaços, e os controllers falam só com ele.
- Ele oferece operações de alto nível, como `visaoGeral`, `criarCartao`, `moverCartao`, `adicionarExtra`, `criarColuna` e `reordenarColunas`.
- O `GET /api/quadro?quadroId=` usa o `visaoGeral` e devolve a tela inteira de um quadro numa chamada só. É essa rota que o front usa para carregar e recarregar o quadro, e também para trocar de quadro.
- O cadastro de quadros fica de fora: o `QuadrosController`, que lista, cria e remove quadros, fala direto com o `QuadroService`.

O Facade **só repassa e junta resultados**. Validação, limite por coluna e as outras regras continuam no `CartaoService` e no `ColunaService`. Uma exceção de regra, como a de coluna cheia, passa pelo Facade sem ser tratada nele. A única decisão dele é de orquestração: o `visaoGeral` lê cartões e colunas na mesma transação, para a contagem das colunas bater com a lista de cartões. Os cartões e a contagem das colunas são do quadro pedido, e o histórico e as notificações são de todos os quadros.

```mermaid
classDiagram
    class QuadroFacade {
        +visaoGeral(quadroId) VisaoQuadro
        +listarCartoes(quadroId) List~ItemQuadro~
        +criarCartao(quadroId, tipo, titulo, descricao, detalhe) ItemQuadro
        +moverCartao(id, colunaId) ItemQuadro
        +editarCartao(id, titulo, descricao, detalhe) ItemQuadro
        +adicionarExtra(id, tipo, valor) ItemQuadro
        +removerExtra(id, tipo, valor) ItemQuadro
        +removerCartao(id)
        +listarColunas() List~ResumoColuna~
        +criarColuna(nome, limite) ResumoColuna
        +editarColuna(id, nome, limite) ResumoColuna
        +reordenarColunas(ids) List~ResumoColuna~
        +marcarConclusao(id) ResumoColuna
        +removerColuna(id)
        +historico() List~Registro~
        +notificacoes() List~Notificacao~
    }
    class VisaoQuadro {
        <<record>>
        +cartoes
        +colunas
        +historico
        +notificacoes
    }
    QuadroController --> QuadroFacade
    CartaoController --> QuadroFacade
    ColunaController --> QuadroFacade
    AtividadeController --> QuadroFacade
    QuadroFacade ..> VisaoQuadro : monta
    QuadroFacade --> CartaoService : cartões (Factory Method, Decorator)
    QuadroFacade --> ColunaService : colunas e limite
    QuadroFacade --> HistoricoObserver : histórico
    QuadroFacade --> NotificacaoObserver : notificações
```

**Por que não em outro lugar:**
- **No próprio `CartaoService`:** ele já é o Sujeito do Observer e tem as regras de negócio dos cartões. Juntar ali as colunas e a atividade misturaria papéis e deixaria o service sabendo de tudo.
- **Só no front:** um "facade" no JavaScript esconderia as chamadas, mas elas continuariam sendo várias requisições, repetidas a cada movimento por causa do tempo real.
- **Nos controllers:** era justamente onde essa orquestração estava espalhada.

**Onde está no código:**
- [`QuadroFacade`](../backend/src/main/java/br/com/kanban/patterns/estrutural/QuadroFacade.java).
- Quem usa o Facade: [`QuadroController`](../backend/src/main/java/br/com/kanban/controller/QuadroController.java), com o `GET /api/quadro?quadroId=`, e [`CartaoController`](../backend/src/main/java/br/com/kanban/controller/CartaoController.java), [`ColunaController`](../backend/src/main/java/br/com/kanban/controller/ColunaController.java) e [`AtividadeController`](../backend/src/main/java/br/com/kanban/controller/AtividadeController.java).
- No front, [`api/quadro.js`](../frontend/src/api/quadro.js) e o `carregar()` do [`App.jsx`](../frontend/src/App.jsx).
- Testes: [`QuadroFacadeTest`](../backend/src/test/java/br/com/kanban/patterns/estrutural/QuadroFacadeTest.java) e [`QuadroControllerTest`](../backend/src/test/java/br/com/kanban/controller/QuadroControllerTest.java).
