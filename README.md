
# Grupo 4: Renovação de Empréstimos

**Sistema de Gerenciamento de Biblioteca Online. Atividade prática de TDD com JUnit 5**

  Este documento explica como o projeto está organizado, o que cada classe faz, quais regras de negócio foram implementadas, como os testes foram escritos e como o ciclo **Red → Green → Refactor** foi seguido (com evidências).

---

## 1. Visão geral

A funcionalidade do grupo permite que um usuário **renove um empréstimo de livro**, ou seja, que ele **estenda a data de devolução**. Isso só é possível quando a renovação é válida.

### Regras de negócio implementadas

| #   | Regra                                                                                               | O que acontece se for violada       |
| --- | --------------------------------------------------------------------------------------------------- | ----------------------------------- |
| R1  | O empréstimo precisa existir                                                                        | `EmprestimoNaoEncontradoException`  |
| R2  | O id informado não pode ser nulo                                                                    | `IllegalArgumentException`          |
| R3  | Um empréstimo já devolvido não pode ser renovado                                                    | `EmprestimoJaDevolvidoException`    |
| R4  | A renovação só pode ser feita **até a data do vencimento** (o próprio dia do vencimento ainda vale) | `EmprestimoVencidoException`        |
| R5  | Cada empréstimo pode ser renovado no máximo 2 vezes                                                 | `LimiteRenovacoesAtingidoException` |
| R6  | Cada renovação adiciona 7 dias à data de vencimento atual                                           | (regra de cálculo)                  |

> **Observação:** a renovação conta a partir do **vencimento atual**, e não da data de hoje. Exemplo: se o empréstimo vence em 10/12 e é renovado em 07/12, o novo vencimento passa a ser 17/12.
> Quando a renovação é recusada, o empréstimo **não é alterado**: a data e o contador continuam iguais. Os testes também verificam isso.

### Fluxo da renovação

```mermaid

flowchart TD

    A["renovar(id)"] --> B{"id é nulo?"}

    B -- sim --> E1["IllegalArgumentException"]

    B -- não --> C{"empréstimo existe?"}

    C -- não --> E2["EmprestimoNaoEncontradoException"]

    C -- sim --> D{"já foi devolvido?"}

    D -- sim --> E3["EmprestimoJaDevolvidoException"]

    D -- não --> F{"hoje > vencimento?"}

    F -- sim --> E4["EmprestimoVencidoException"]

    F -- não --> G{"renovações >= 2?"}

    G -- sim --> E5["LimiteRenovacoesAtingidoException"]

    G -- não --> H["vencimento += 7 dias<br/>renovações += 1<br/>salva no repositório"]

    H --> I["retorna o empréstimo renovado"]

```

  

---

  

## 2. Estrutura do projeto
```

Trabalho-9-12/

├── pom.xml     -> configuração Maven (Java 17 + JUnit 5.13.4)

├── DOCUMENTACAO.md      -> este arquivo

├── src/

│   ├── main/java/br/edu/ifto/biblioteca/

│   │   ├── dominio/

│   │   │   └── Emprestimo.java    -> entidade + regras do próprio empréstimo

│   │   ├── repositorio/

│   │   │   ├── EmprestimoRepositorio.java     -> interface (contrato de armazenamento)

│   │   │   └── EmprestimoRepositorioEmMemoria.java -> implementação com HashMap

│   │   ├── servico/

│   │   │   └── RenovacaoService.java        -> caso de uso "renovar empréstimo"

│   │   └── excecao/

│   │       ├── RenovacaoException.java    -> superclasse das exceções de negócio

│   │       ├── EmprestimoNaoEncontradoException.java

│   │       ├── EmprestimoJaDevolvidoException.java

│   │       ├── EmprestimoVencidoException.java

│   │       └── LimiteRenovacoesAtingidoException.java

│   └── test/java/br/edu/ifto/biblioteca/servico/

│       └── RenovacaoServiceTest.java               -> testes JUnit 5

└── evidencias/                     -> saída de cada execução dos ciclos TDD

```
### Arquitetura em camadas
```mermaid

classDiagram

    class RenovacaoService {

        +LIMITE_RENOVACOES = 2

        +DIAS_POR_RENOVACAO = 7

        -EmprestimoRepositorio repositorio

        -Clock relogio

        +renovar(Long id) Emprestimo

    }

    class EmprestimoRepositorio {

        <<interface>>

        +salvar(Emprestimo)

        +buscarPorId(Long) Optional

    }

    class EmprestimoRepositorioEmMemoria

    class Emprestimo {

        -Long id

        -String usuario

        -String livro

        -LocalDate dataEmprestimo

        -LocalDate dataVencimento

        -int quantidadeRenovacoes

        -boolean devolvido

        +estaVencidoEm(LocalDate) boolean

        +atingiuLimiteDeRenovacoes(int) boolean

        +renovar(int dias)

        +registrarDevolucao()

    }

    class RenovacaoException {

        <<abstract>>

    }

    RenovacaoService --> EmprestimoRepositorio

    EmprestimoRepositorio <|.. EmprestimoRepositorioEmMemoria

    RenovacaoService ..> Emprestimo

    RenovacaoService ..> RenovacaoException

    RenovacaoException <|-- EmprestimoNaoEncontradoException

    RenovacaoException <|-- EmprestimoJaDevolvidoException

    RenovacaoException <|-- EmprestimoVencidoException

    RenovacaoException <|-- LimiteRenovacoesAtingidoException

```

  

---

## 3. O que cada classe faz

### `dominio/Emprestimo.java`

É a **entidade** que representa um empréstimo: id, usuário, livro, data do empréstimo, data de vencimento, quantas vezes já foi renovado e se já foi devolvido.

Ela também guarda as regras que dependem **só do próprio estado** do empréstimo:

- `estaVencidoEm(data)` retorna `true` se a data informada for **depois** do vencimento. No dia do vencimento, o empréstimo ainda não conta como vencido.

- `atingiuLimiteDeRenovacoes(limite)` informa se o contador já chegou ao limite.

- `renovar(dias)` soma os dias ao vencimento e incrementa o contador.

- `registrarDevolucao()` marca o empréstimo como devolvido.

O construtor usa `Objects.requireNonNull` para impedir que um empréstimo seja criado com campos obrigatórios nulos.


### `repositorio/EmprestimoRepositorio.java` (interface)

É o **contrato** de armazenamento: `salvar` e `buscarPorId`, que retorna um `Optional`. Como o serviço depende da interface e não de uma implementação concreta (princípio da inversão de dependência), dá para trocar a memória por um banco de dados real sem mexer na regra de negócio.

### `repositorio/EmprestimoRepositorioEmMemoria.java`

É uma implementação simples com `HashMap<Long, Emprestimo>`. Serve para o projeto e para os testes, sem precisar de banco de dados.

### `servico/RenovacaoService.java`

É o **caso de uso** da renovação, e o método principal é `renovar(Long idEmprestimo)`:

1. `buscarEmprestimo` valida o id (não pode ser nulo) e busca o empréstimo no repositório. Se ele não existir, lança `EmprestimoNaoEncontradoException`.

2. `validarRenovacao` verifica, nesta ordem, se o empréstimo foi devolvido, se está vencido e se atingiu o limite.

3. Se tudo estiver certo, chama `emprestimo.renovar(7)`, salva no repositório e retorna o empréstimo atualizado.

As regras numéricas ficam em constantes públicas (`LIMITE_RENOVACOES = 2`, `DIAS_POR_RENOVACAO = 7`). Os testes usam essas mesmas constantes, então mudar a regra exige mudar um único lugar.

**Por que o `Clock` é injetado?** As regras dependem de "hoje". Se o serviço usasse `LocalDate.now()` direto, o resultado dos testes mudaria conforme o dia em que fossem executados. Com o `Clock` injetado, os testes fixam "hoje" em **07/12/2026** e sempre dão o mesmo resultado (testes determinísticos). Em produção, existe um construtor que usa o relógio do sistema.

### `excecao/*`

- `RenovacaoException` é a superclasse abstrata (subclasse de `RuntimeException`) de todas as exceções de negócio. Com ela, quem chama o serviço pode tratar qualquer renovação inválida com um único `catch (RenovacaoException e)`.

- Há uma exceção específica para cada motivo de recusa. A mensagem de cada uma explica o problema (por exemplo: *"Empréstimo 3 já atingiu o limite de 2 renovações"*).

- Para id nulo, foi usada a exceção padrão do Java `IllegalArgumentException`, porque se trata de um erro de uso do método e não de uma regra de negócio.

---

## 4. Os testes (`RenovacaoServiceTest.java`)

### Recursos do JUnit 5 utilizados

| Recurso                               | Onde/por quê                                                                                                                                        |
| ------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------- |
| `@Test`                               | Marca cada caso de teste                                                                                                                            |
| `@BeforeEach`                         | Método `configurar()`: cria um repositório **novo** e um serviço com relógio fixo **antes de cada teste**, para que um teste não interfira no outro |
| `@DisplayName`                        | Nomes legíveis em português na classe, nos grupos e em cada teste (aparecem no relatório)                                                           |
| `@ParameterizedTest` + `@ValueSource` | Executa o mesmo teste com vários valores: dias de atraso (1, 2, 15, 30), dias para vencer (0, 1, 3, 7) e ids inexistentes (99, 0, -1)               |
| `@Nested`                             | Separa os testes em **"Cenários positivos"** e **"Cenários negativos"**                                                                             |
| `assertThrows`                        | Verifica se a exceção esperada foi lançada (e permite inspecionar a mensagem)                                                                       |
| `assertAll`                           | Agrupa várias verificações. Se mais de uma falhar, todas aparecem no relatório                                                                      |
| `assertEquals` / `assertTrue`         | Verificações de valores                                                                                                                             |

### Casos de teste

**Cenários positivos** (7 execuções):

| Teste                                                                | O que verifica                                                                        |
| -------------------------------------------------------------------- | ------------------------------------------------------------------------------------- |
| Renovação válida                                                     | Antes do vencimento, o prazo aumenta 7 dias e o contador vai para 1                   |
| Renovação até o dia do vencimento *(parametrizado: 0, 1, 3, 7 dias)* | Testa o **valor-limite**: no próprio dia do vencimento (0) a renovação ainda é aceita |
| Segunda renovação dentro do limite                                   | Duas renovações seguidas são aceitas e os prazos se acumulam (+14 dias)               |
| Registro no repositório                                              | A alteração fica salva e pode ser lida de novo                                        |


**Cenários negativos** (10 execuções):

| Teste                                                          | O que verifica                                                                                               |
| -------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------ |
| Renovação após vencimento *(parametrizado: 1, 2, 15, 30 dias)* | Lança `EmprestimoVencidoException` **e não altera** data nem contador                                        |
| Limite de renovações atingido                                  | A 3ª renovação lança `LimiteRenovacoesAtingidoException`, a mensagem cita o limite e o estado continua igual |
| Empréstimo inexistente *(parametrizado: 99, 0, -1)*            | Lança `EmprestimoNaoEncontradoException`                                                                     |
| Empréstimo já devolvido                                        | Lança `EmprestimoJaDevolvidoException`                                                                       |
| Id nulo                                                        | Lança `IllegalArgumentException`                                                                             |


**Total: 17 execuções de teste, todas aprovadas.** A tabela abaixo mostra que os casos mínimos pedidos no enunciado estão cobertos:


| Caso mínimo exigido                        | Teste correspondente                                      |
| ------------------------------------------ | --------------------------------------------------------- |
| renovação válida                           | "Renovação válida…" (+ parametrizado e segunda renovação) |
| renovação após vencimento                  | "Renovação após vencimento…" (4 casos)                    |
| limite de renovações atingido              | "Limite de renovações atingido…"                          |
| empréstimo inexistente                     | "Empréstimo inexistente…" (3 casos)                       |
| *(extra) bloqueio de renovações inválidas* | "empréstimo já devolvido" e "id nulo"                     |

### Padrão usado nos testes: Arrange / Act / Assert

Cada teste segue três blocos:

1. **Arrange** (preparar): cria o empréstimo com o método auxiliar `emprestimoComVencimentoEm(id, vencimento)`.

2. **Act** (agir): chama `service.renovar(id)`.

3. **Assert** (verificar): confere o resultado ou a exceção.


---

## 5. Como o TDD foi aplicado (Red → Green → Refactor)


O desenvolvimento foi feito em **ciclos curtos**. Cada fase tem uma saída da execução dos testes salva na pasta `evidencias/`. 

| Ciclo | Fase        | O que foi feito                                                                                                                           | Evidência                       |
| ----- | ----------- | ----------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------- |
| 1     | 🔴 RED      | Teste "renovação válida" escrito **antes** de existir qualquer classe. Falha porque o código não compila: as classes não existem          | `ciclo1-red.txt`                |
| 1     | 🟢 GREEN    | Criadas `Emprestimo`, repositório e serviço com o **mínimo**: somar 7 dias, sem nenhuma validação                                         | `ciclo1-green.txt`              |
| 2     | 🔴 RED      | Teste "empréstimo inexistente". Falha: o serviço lançava `NoSuchElementException` (por causa do `Optional.get()`)                         | `ciclo2-red.txt`                |
| 2     | 🟢 GREEN    | `orElseThrow(EmprestimoNaoEncontradoException)`                                                                                           | `ciclo2-green.txt`              |
| 3     | 🔴 RED      | Teste **parametrizado** "após vencimento". Falha nos 4 casos: *"nothing was thrown"*                                                      | `ciclo3-red.txt`                |
| 3     | 🟢 GREEN    | `if (hoje.isAfter(vencimento)) throw ...`                                                                                                 | `ciclo3-green.txt`              |
| 4     | 🔴 RED      | Teste "limite atingido". Falha: a 3ª renovação era aceita                                                                                 | `ciclo4-red.txt`                |
| 4     | 🟢 GREEN    | `if (renovacoes >= 2) throw ...`                                                                                                          | `ciclo4-green.txt`              |
| 5     | 🔴 RED      | Testes "devolvido" e "id nulo". Os 2 falham                                                                                               | `ciclo5-red.txt`                |
| 5     | 🟢 GREEN    | Validações de devolução e de id nulo                                                                                                      | `ciclo5-green.txt`              |
| -     | 🔵 REFACTOR | **Código de produção** melhorado sem mudar o comportamento (veja abaixo). Os 9 testes continuaram verdes                                  | `refactor1-codigo-producao.txt` |
| -     | 🔵 REFACTOR | **Testes** reorganizados com `@Nested`, método auxiliar, constantes e `assertAll`, e incluídos casos de valor-limite. 17 execuções verdes | `refactor2-testes.txt`          |

### O que mudou nas refatorações  

**Código de produção:**

- Foi criada a interface `EmprestimoRepositorio`, e o serviço passou a depender dela, não da implementação em memória.

- As regras "está vencido?" e "atingiu o limite?" saíram do serviço e foram para a entidade `Emprestimo` (`estaVencidoEm`, `atingiuLimiteDeRenovacoes`).

- Os "números mágicos" `2` e `7` viraram as constantes `LIMITE_RENOVACOES` e `DIAS_POR_RENOVACAO`.

- O método `renovar` foi dividido em `buscarEmprestimo` + `validarRenovacao`, o que facilita a leitura.

- Foi criada a hierarquia de exceções com a superclasse `RenovacaoException`.

- Foram adicionadas validações de nulos no construtor, o `salvar` explícito após renovar e comentários Javadoc.

  
**Testes:**

- Os testes foram agrupados em `@Nested` (positivos/negativos).

- O método auxiliar `emprestimoComVencimentoEm` elimina a repetição na criação dos empréstimos.

- Os testes passaram a usar as constantes do serviço em vez de valores fixos.

- Foram adicionados casos de **valor-limite** (renovar no próprio dia do vencimento, segunda renovação, ids 0 e -1).

  
> **Sobre os testes adicionados na refatoração:** eles já passaram na primeira execução, porque o comportamento já estava implementado. São testes de **reforço de cobertura e valores-limite**, não novos ciclos RED. Vale citar isso na apresentação para mostrar transparência no uso do TDD.

> **Sobre o RED do ciclo 1:** em Java, quando o teste usa classes que ainda não existem, o "vermelho" é um **erro de compilação**. Isso é normal no TDD. Nos ciclos seguintes, as classes de exceção foram criadas vazias junto com o teste para que o RED aparecesse como **falha de asserção**, o que fica mais claro numa demonstração.

---

## 6. Resultado da execução final (`evidencias/execucao-final.txt`)

```

+ Renovação de Empréstimos

  + Cenários negativos

    + Renovação após vencimento: lança EmprestimoVencidoException e não altera o empréstimo

      [OK]     vencido há 1 dia(s)

      [OK]     vencido há 2 dia(s)

      [OK]     vencido há 15 dia(s)

      [OK]     vencido há 30 dia(s)

    + Empréstimo inexistente: lança EmprestimoNaoEncontradoException

      [OK]     id = 99

      [OK]     id = 0

      [OK]     id = -1

    [OK]     Limite de renovações atingido: a 3ª renovação lança LimiteRenovacoesAtingidoException

    [OK]     Renovação inválida: empréstimo já devolvido lança EmprestimoJaDevolvidoException

    [OK]     Renovação inválida: id nulo lança IllegalArgumentException

  + Cenários positivos

    + Renovação permitida em qualquer dia até o vencimento (inclusive o próprio dia)

      [OK]     vence em 0 dia(s) -> renovação permitida

      [OK]     vence em 1 dia(s) -> renovação permitida

      [OK]     vence em 3 dia(s) -> renovação permitida

      [OK]     vence em 7 dia(s) -> renovação permitida

    [OK]     Renovação válida: antes do vencimento, estende o prazo em 7 dias e conta 1 renovação

    [OK]     Segunda renovação dentro do limite é permitida e acumula os prazos

    [OK]     A renovação fica registrada no repositório

  

==================== RESUMO ====================

Testes encontrados : 17

Testes aprovados   : 17

Testes com falha   : 0

```

---

## 7. Decisões de projeto


- **Prazo de renovação de 7 dias e limite de 2 renovações:** o enunciado não define esses valores. Escolhemos números comuns em bibliotecas e os deixamos em constantes, fáceis de alterar.

- **Renovar no dia do vencimento é permitido:** essa escolha está documentada e é testada como valor-limite (`0 dias`).

- **Ordem das validações:** primeiro a existência, depois a devolução, o vencimento e por fim o limite. Assim o usuário recebe a mensagem mais relevante para a situação.

- **Recusa não altera o estado:** todas as validações acontecem **antes** de modificar o empréstimo.

- **Sem banco de dados nem frameworks:** o foco do trabalho é o TDD. O repositório em memória mantém os testes rápidos e isolados.

- **Integração com os outros grupos:** a entidade `Emprestimo` pode ser compartilhada com o Grupo 5 (empréstimo) e o Grupo 6 (devolução, que usaria `registrarDevolucao()`).
