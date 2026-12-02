# Roteiro da demonstração

Um caminho só, do cartão novo até a coluna de conclusão, passando pelos quatro padrões:

| Passo | O que acontece na tela | Padrão | Onde mostrar no código |
| --- | --- | --- | --- |
| 1 | Criar um bug, que já nasce com prioridade Alta | Factory Method | `BugFactory` |
| 2 | Pôr prazo e etiqueta, trocar e remover a prioridade | Decorator | `ComPrazo`, `TipoExtra`, `CartaoService.decorar` |
| 3 | Mover o cartão e ver o histórico, a notificação e a outra aba | Observer | `CartaoService.mover`, os três observers |
| 4 | Encher a coluna Fazendo e ver o limite recusar | regra do service | `CartaoService.verificarLimite` |
| 5 | Ver o quadro inteiro chegando numa chamada só | Facade | `QuadroFacade.visaoGeral` |
| 6 | (opcional) Criar uma coluna e torná-la a de conclusão | Observer | `NotificacaoObserver`, `ColunaDoEvento` |
| 7 | (opcional) Criar outro quadro e trocar entre eles | Facade | `QuadroFacade.visaoGeral(quadroId)` |

## Antes de começar

1. Para começar do zero, pare o back e apague a pasta `backend/data/`. O back recria um quadro só, o **Meu quadro**, com as colunas A fazer, Fazendo (limite de 3) e Feito, e dois cartões de exemplo.
2. Suba o back e o front como no [README](../README.md#como-rodar).
3. Abra http://localhost:5173 em **duas abas lado a lado**: a segunda mostra o tempo real. As duas precisam estar no mesmo quadro.
4. Deixe o painel de **Atividade** aberto (o sino no topo).
5. Na primeira aba, abra o DevTools na aba **Network**, com o filtro `api`. Ele é usado no passo 5.

## 1. Criar um cartão (Factory Method)

**Na tela:**
1. Na coluna **A fazer**, clique no **+**.
2. Escolha **Bug**. O campo obrigatório muda para **Passos para reprodução**. Em Tarefa ele é *Critérios de aceite*, e em Melhoria, *Justificativa da melhoria*.
3. Preencha:
   - título: "Botão salvar não responde";
   - passos: "Abrir um cartão e clicar em salvar".
4. Clique em **Criar cartão**.

**O que mostrar:** o cartão aparece com a prioridade **Alta**, sem ninguém ter escolhido.

**O que explicar:** o `CartaoService` não sabe montar um bug. Ele escolhe a fábrica pelo tipo e pede o cartão a ela. A `BugFactory` faz duas coisas:
- exige os passos para reprodução;
- no `decorarInicialmente`, já envolve o cartão com `ComPrioridade(ALTA)`.

Um tipo novo de cartão seria uma fábrica nova, sem mexer no service.

## 2. Decorar o cartão (Decorator)

**Na tela:**
1. No menu **⋯** do cartão, clique em **Adicionar extra** e escolha **Prazo**. Use uma data que já passou e clique em **Adicionar**.
2. Faça o mesmo com uma **Etiqueta** "front".
3. Adicione mais um extra: **Prioridade Baixa**.
4. Clique no cartão para abrir os detalhes, ou use o **⋯** e depois **Ver e editar**. Em **Extras**, na prioridade, clique em **Voltar para Alta**.

**O que mostrar:**
- Os extras se somam no mesmo cartão, e o prazo vencido aparece em vermelho.
- A prioridade Baixa **substitui** a Alta.
- Ao remover a Baixa, a prioridade volta para Alta.

**O que explicar:**
- Cada extra é um decorador em volta do cartão: `ComEtiqueta(ComPrazo(ComPrioridade(cartao)))`.
- Com o mesmo extra repetido, vale o decorador mais externo. Por isso a Baixa ganha da Alta.
- Os decoradores não vão para o banco. O cartão guarda a lista de extras, e o `CartaoService.decorar` remonta a pilha a cada leitura, começando pela decoração inicial da fábrica.
- Remover a Baixa é remontar a pilha sem ela, e o que sobra é a Alta da `BugFactory`.

Com herança, 3 extras dariam 8 subclasses.

## 3. Mover o cartão (Observer)

**Na tela:**
1. Arraste o cartão para **Fazendo**. Outra forma é usar o **⋯** e depois **Mover para**.
2. Arraste o cartão para **Feito**.

**O que mostrar:**
- Depois do primeiro movimento:
  - no painel de Atividade, o **Histórico** ganha a linha "A fazer → Fazendo";
  - na **outra aba**, o cartão muda de coluna sozinho.
- Depois do segundo movimento:
  - aparece a notificação em **Concluídos** e um aviso na tela, nas duas abas;
  - a coluna Feito solta faíscas;
  - o prazo deixa de aparecer como vencido.

**O que explicar:**
- O `CartaoService.mover` não chama o histórico, a notificação nem o WebSocket. Ele cria um `MovimentoCartaoEvento` e avisa a lista de `ObservadorCartao`.
- Cada observador reage do seu jeito:
  - o `HistoricoObserver` registra o movimento;
  - o `NotificacaoObserver` avisa quando o cartão chega na coluna de conclusão;
  - o `QuadroTempoRealObserver` manda a mensagem pelo WebSocket para as outras abas.
- O aviso só sai depois do commit, e a falha de um observador não impede os outros.

## 4. Limite da coluna

**Na tela:**
1. Mova cartões para **Fazendo** até o contador ficar **3/3**, em vermelho. Dá para usar os dois cartões de exemplo e o bug.
2. Crie mais um cartão e tente arrastá-lo para Fazendo.

**O que mostrar:** antes de soltar, a coluna fica com contorno vermelho e mostra "Coluna cheia (3/3)". Ao soltar, o cartão volta. No menu **Mover para**, a coluna aparece desabilitada, com "(cheia)".

**O que explicar:** essa é uma regra de negócio. Ela fica no `CartaoService.verificarLimite`, e o back responde 409 se alguém tentar mesmo assim, por exemplo pela API. O Facade não trata essa exceção, só deixa ela passar. Isso ajuda a mostrar no passo 5 que ele não tem regra. O limite conta só os cartões do quadro aberto, como o passo 7 mostra.

## 5. Uma porta de entrada (Facade)

**Na tela:**
1. Na aba Network, recarregue a página. Aparece o `GET /api/quadro?quadroId=1`, que traz cartões, colunas, histórico e notificações. Em modo de desenvolvimento, o React pode fazer essa chamada duas vezes.
2. Mova um cartão na **outra aba**. Esta aba recarrega o quadro com um único `GET /api/quadro`.

**O que explicar:**
- Antes, o front juntava 4 chamadas a cada recarga, e com o tempo real isso acontecia a cada movimento.
- O `QuadroFacade` virou a porta de entrada do quadro: os controllers falam só com ele, e o `visaoGeral` junta tudo numa resposta.
- Ele só repassa e junta resultados. As regras continuam nos services, como o limite do passo 4 mostrou.

## 6. Coluna de conclusão personalizada (opcional)

**Na tela:**
1. Clique em **Nova coluna**, crie uma coluna "Revisão" e clique em **Criar coluna**.
2. No **⋯** da coluna, clique em **Marcar como conclusão**. O ✓ verde passa de Feito para Revisão.
3. Mova um cartão para **Revisão**.

**O que mostrar:** a notificação diz "chegou em Revisão", e não "Feito".

**O que explicar:** o `NotificacaoObserver` não conhece nenhuma coluna fixa. O evento leva uma foto da coluna de destino (`ColunaDoEvento`), e ele só confere se ela é a de conclusão. O histórico guarda o nome da coluna da época, então continua legível mesmo se a coluna for renomeada depois.

## 7. Vários quadros (opcional)

**Na tela:**
1. No topo, clique no **+** ao lado do seletor de quadros, digite "Estudos" e clique em **Criar quadro**. A tela troca para o quadro novo, vazio e com as mesmas colunas.
2. Crie um cartão e mova para **Fazendo**. Mesmo com o Fazendo do Meu quadro cheio, aqui ele aceita, e o contador mostra 1/3.
3. No seletor, volte para o **Meu quadro**.
4. Para apagar o quadro Estudos, escolha ele de novo, clique na lixeira e confirme. Os cartões dele vão junto.

**O que mostrar:** na aba Network, cada troca de quadro é um único `GET /api/quadro?quadroId=...`.

**O que explicar:**
- Para ter vários quadros, o front só passou a mandar o `quadroId` para o Facade. A tela continua chegando numa chamada só.
- Cada quadro tem os seus cartões, e as colunas são as mesmas em todos. O limite conta os cartões de cada quadro separadamente, e essa regra continua no `CartaoService`.
- O histórico e as notificações juntam os movimentos de todos os quadros.

## Se algo der errado

- **Quadro vazio ou aviso de erro:** o back não está rodando na porta 8080. Confira o terminal do `mvnw`.
- **A outra aba não atualiza:** confira se as duas abas estão no mesmo quadro e recarregue a aba. Ela se reconecta ao WebSocket ao abrir.
- **Recomeçar do zero:** pare o back, apague `backend/data/` e suba de novo.
