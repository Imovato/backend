# Regras de testes unitários em Java

Estas regras se aplicam aos testes unitários do backend Java. Testes de integração e testes E2E não fazem parte deste documento. Os exemplos usam JUnit 5 e Mockito 5, como incluídos no `spring-boot-starter-test`, e Java 17 ou superior.

Os testes seguem as regras de nomenclatura, formatação e constantes de `padroes-de-codificacao-java-v3.md` e de `regras-de-java.md`. Todo o código de teste, incluindo nomes de classes, métodos e variáveis, deve estar em português.

## Cobertura obrigatória

<critical>**Todo código de regra de negócio deve ser coberto por testes unitários. Esta é uma regra crítica e não deve ser ignorada.**</critical>

A cobertura mínima exigida é de 80% de linhas. O percentual é um piso, e não o único critério de qualidade: os testes devem validar comportamentos, requisitos e cenários relevantes por meio de asserções significativas.

A prioridade deve ser dada ao código de maior risco para o negócio. Por exemplo, o cálculo do valor final de um pedido é mais crítico do que o cadastro de uma categoria de produto e deve receber mais cenários, incluindo sucesso, falha, limites e recuperação.

Não aumente a cobertura apenas para atingir o percentual mínimo. Código sem comportamento relevante não deve receber testes artificiais, e código crítico não deve ficar sem testes porque o percentual geral já foi alcançado.

A cobertura é verificada pelo JaCoCo, integrado à tarefa `check` do Gradle. A configuração abaixo, no `build.gradle`, faz o build falhar quando a cobertura de linhas ficar abaixo de 80%:

```groovy
plugins {
    id 'jacoco'
}

test {
    finalizedBy jacocoTestReport
}

jacocoTestReport {
    dependsOn test
}

jacocoTestCoverageVerification {
    dependsOn jacocoTestReport
    violationRules {
        rule {
            limit {
                counter = 'LINE'
                value = 'COVEREDRATIO'
                minimum = 0.80
            }
        }
    }
}

check {
    dependsOn jacocoTestCoverageVerification
}
```

## Princípio FIRST

Os testes devem seguir o princípio FIRST. O aspecto Timely pode ser ignorado neste projeto.

### Fast

Os testes unitários devem executar rapidamente. Não use banco de dados, rede, filas, sistema de arquivos ou serviços externos. Toda dependência deve ser substituída por um mock ou por uma implementação simples em memória.

### Independent

Cada teste deve ser independente dos demais. Não compartilhe estado mutável entre testes e não dependa da ordem de execução.

Prepare os dados dentro de cada teste, por meio de métodos auxiliares. Use `@BeforeEach` apenas para criar a classe testada e os mocks, que o Mockito já cria automaticamente com `@ExtendWith`.

Evite:

```java
private static Pedido pedidoCompartilhado = new Pedido();

@Test
void deveAlterarStatusDoPedido() {
  pedidoCompartilhado.setStatus(StatusPedido.CONFIRMADO);
}
```

Prefira:

```java
@Test
void deveConfirmarPedidoQuandoPagamentoForAprovado() {
  Pedido pedido = pedidoComTotal(VALOR_PEDIDO_PADRAO);
  when(gatewayPagamento.autorizar(VALOR_PEDIDO_PADRAO)).thenReturn(true);

  Pedido resultado = servicoCheckout.finalizar(pedido);

  assertEquals(StatusPedido.CONFIRMADO, resultado.getStatus());
}

private Pedido pedidoComTotal(BigDecimal total) {
  return new Pedido(List.of(new Item(total)), ID_CLIENTE_PADRAO);
}
```

### Repeatable

Os testes devem produzir o mesmo resultado a cada execução. Não dependa do horário atual, de números aleatórios ou de dados que mudem entre execuções.

Mockito não deve ser usado para substituir métodos estáticos como `LocalDate.now()`. Em vez disso, injete um `Clock` na classe testada e forneça um relógio fixo no teste:

```java
private static final int DIAS_DE_CARENCIA = 30;

@Test
void deveCalcularVencimentoAPartirDoRelogioInjetado() {
  Clock relogioFixo = Clock.fixed(Instant.parse("2026-01-15T12:00:00Z"), ZoneOffset.UTC);
  ServicoAssinatura servicoAssinatura = new ServicoAssinatura(relogioFixo);

  LocalDate vencimento = servicoAssinatura.calcularVencimento(DIAS_DE_CARENCIA);

  assertEquals(LocalDate.of(2026, 2, 14), vencimento);
}
```

Os valores usados nos testes, como `DIAS_DE_CARENCIA`, também devem ser constantes nomeadas.

### Self-validated

Cada teste deve falhar quando o comportamento estiver errado. Testes que apenas executam código, sem asserções ou apenas com verificações triviais, não são suficientes.

Valide o retorno, o estado final, as exceções lançadas e as interações relevantes com as dependências. Uma asserção deve representar um requisito do comportamento testado.

## Estrutura dos testes

Organize cada teste em três partes: preparação, execução e verificação. Não escreva comentários para separar essas partes, pois as regras de código proíbem comentários. Separe-as por métodos auxiliares com nomes expressivos, como no exemplo acima, e não por linhas em branco, que também são proibidas dentro de métodos.

Cada teste deve verificar um único conceito ou comportamento. Prefira vários testes pequenos a um teste com muitas razões para falhar.

### Nomes dos testes

Os nomes dos métodos de teste devem começar com `deve` e descrever a condição e o resultado esperado. Evite nomes genéricos como `testarFinalizar` ou `deveFuncionar`.

Evite:

```java
@Test
void testFinalizar() {
}
```

Prefira:

```java
@Test
void naoDeveSalvarPedidoQuandoPagamentoForRecusado() {
}
```

### Testes parametrizados

Use `@ParameterizedTest` para o mesmo comportamento com diferentes entradas, como limites e valores inválidos.

```java
@ParameterizedTest
@ValueSource(strings = {"", " ", "email-sem-arroba"})
void deveRecusarEmailInvalido(String email) {
  assertFalse(ValidadorEmail.ehValido(email));
}
```

## Mockito

### Configuração

Use `@ExtendWith(MockitoExtension.class)` em todas as classes de teste que usam mocks. O `MockitoExtension` usa stubs estritos por padrão, o que faz o teste falhar quando um `when` não é usado. Isso evita stubs desnecessários.

```java
@ExtendWith(MockitoExtension.class)
class ServicoCheckoutTeste {

  @Mock
  private GatewayPagamento gatewayPagamento;

  @Mock
  private RepositorioPedido repositorioPedido;

  @InjectMocks
  private ServicoCheckout servicoCheckout;
}
```

Use `@InjectMocks` na classe testada. A injeção por construtor do projeto é compatível com essa anotação.

### Stubs

Crie stubs apenas para os valores que o teste usa. Use `when(...).thenReturn(...)` para retornos e `doThrow(...).when(...)` ou `when(...).thenThrow(...)` para exceções.

Evite:

```java
when(gatewayPagamento.autorizar(any())).thenReturn(true);
when(repositorioPedido.buscarPorId(any())).thenReturn(Optional.empty());
```

Quando o teste não usa `buscarPorId`, o stub acima deve ser removido. Se for necessário, o stub deve usar um argumento específico, e não `any()`.

### Verificações de interação

Verifique interações apenas quando elas fazem parte do requisito, como a não gravação de um pedido recusado ou o envio de uma notificação. Use `never()` para provar que uma ação não aconteceu e `times(n)` para quantidades específicas.

```java
@Test
void naoDeveSalvarPedidoQuandoPagamentoForRecusado() {
  Pedido pedido = pedidoComTotal(VALOR_PEDIDO_PADRAO);
  when(gatewayPagamento.autorizar(VALOR_PEDIDO_PADRAO)).thenReturn(false);

  assertThrows(PagamentoRecusadoExcecao.class, () -> servicoCheckout.finalizar(pedido));

  verify(repositorioPedido, never()).salvar(any(Pedido.class));
}
```

Evite `verifyNoMoreInteractions` em testes comuns, pois ele acopla o teste à implementação. Use-o apenas quando a ausência de outras interações fizer parte do requisito.

Quando o valor enviado a uma dependência importa, use `ArgumentCaptor` para inspecioná-lo:

```java
@Captor
private ArgumentCaptor<Pedido> captorPedido;

@Test
void deveSalvarPedidoComStatusConfirmado() {
  Pedido pedido = pedidoComTotal(VALOR_PEDIDO_PADRAO);
  when(gatewayPagamento.autorizar(VALOR_PEDIDO_PADRAO)).thenReturn(true);

  servicoCheckout.finalizar(pedido);

  verify(repositorioPedido).salvar(captorPedido.capture());
  assertEquals(StatusPedido.CONFIRMADO, captorPedido.getValue().getStatus());
}
```

### O que não mockar

- Não mocke a classe testada.
- Não mocke records, DTOs e objetos de valor simples. Crie-os diretamente.
- Não mocke coleções, `String`, `BigDecimal` ou outros tipos da API padrão.
- Não use `@Spy` como atalho. Use-o apenas quando precisar de uma implementação real com um comportamento específico substituído.
- Evite `mockStatic`. Se ele for inevitável, use-o dentro de um bloco `try-with-resources` que feche o mock ao final do teste.

## Prioridade e ordem de criação

Antes de escrever os testes, identifique os requisitos e classifique as classes por risco e impacto no negócio. Depois, siga esta ordem:

1. Regras de negócio críticas, como cálculos, transições de estado e autorizações.
2. Validações, estados de erro e exceções de negócio.
3. Limites, valores nulos, vazios e transformações de dados.
4. Classes de mapeamento e conversão em `mapper/`.
5. Controladores testados unitariamente, chamando seus métodos diretamente com o serviço mockado, sem `MockMvc`.

Execute a suíte e analise as lacunas de cobertura antes de complementar cenários menos críticos.

## Organização

Os testes ficam em `src/test/java`, espelhando o pacote da classe testada. Use o sufixo `Teste` no nome da classe, como em `ServicoCheckoutTeste.java`.

```text
src/
└── test/
    └── java/
        └── br/com/empresa/projeto/
            ├── controller/
            │   └── PedidoControladorTeste.java
            ├── mapper/
            │   └── PedidoMapperTeste.java
            └── service/
                └── ServicoCheckoutTeste.java
```

## Validação obrigatória

Ao concluir qualquer alteração em código Java, execute os testes e a verificação de cobertura:

```bash
./gradlew check
```

No Windows, use `gradlew.bat check`.

Uma alteração só deve ser considerada concluída quando os testes passarem, a cobertura mínima de 80% for respeitada e os cenários críticos estiverem protegidos por testes.