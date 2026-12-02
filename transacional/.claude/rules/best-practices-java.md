# Regras de Java

Estas regras se aplicam a todo código Java do backend. Complementam o documento `padroes-de-codificacao-java-v3.md`. Em caso de conflito, siga a regra mais específica do contexto, desde que ela não reduza a segurança ou a clareza do código.

Os exemplos usam Java 17 ou superior, com `record`, `instanceof` com padrão e `Stream.toList()`.

## Preferir campos e variáveis imutáveis

Declare campos como `private final` sempre que possível. Evite reatribuir variáveis locais, pois isso dificulta rastrear o valor em cada ponto do método.

Evite:

```java
private List<String> tags;

public void adicionarTag(String tag) {
  tags.add(tag);
}
```

Prefira:

```java
public List<String> adicionarTag(List<String> tags, String tag) {
  List<String> novasTags = new ArrayList<>(tags);
  novasTags.add(tag);
  return List.copyOf(novasTags);
}
```

Não altere parâmetros, coleções recebidas ou estado compartilhado. Retorne novos valores.

## Comparações de valores e igualdade

Use `==` apenas para primitivos e enums. Para objetos, use `equals`, e prefira `Objects.equals` quando o valor puder ser nulo.

Evite:

```java
if (nomeCliente == "Ana") {
  return true;
}
```

Prefira:

```java
if ("Ana".equals(nomeCliente)) {
  return true;
}
```

Records já implementam `equals` e `hashCode` pelos componentes. Entidades JPA devem implementar esses métodos com base apenas no identificador, para evitar comportamentos inesperados em coleções.

## Nulos e `Optional`

Não retorne `null` de métodos que retornam coleções. Retorne uma coleção vazia.

Use `Optional` como retorno de métodos que podem não encontrar um valor. Não use `Optional` em parâmetros, campos ou coleções.

Evite:

```java
public Usuario buscarUsuario(Long id) {
  return repositorioUsuario.findById(id).orElse(null);
}
```

Prefira:

```java
public Optional<Usuario> buscarUsuario(Long id) {
  return repositorioUsuario.findById(id);
}

public Usuario buscarUsuarioAtivo(Long id) {
  return repositorioUsuario.findById(id)
      .orElseThrow(() -> new UsuarioNaoEncontradoExcecao(id));
}
```

Evite chamar `Optional.get()` sem verificação. Use `orElseThrow`, `map` ou `ifPresent`.

Para validar parâmetros obrigatórios, use `Objects.requireNonNull` com mensagem em constante:

```java
private static final String MENSAGEM_ID_OBRIGATORIO = "O identificador é obrigatório";

public Usuario buscarUsuarioAtivo(Long id) {
  Objects.requireNonNull(id, MENSAGEM_ID_OBRIGATORIO);
  return buscarUsuarioAtivoPeloId(id);
}
```

## Tipos genéricos e conversões

Não use tipos brutos. Escreva `List<Pedido>`, e não `List`.

Não use `Object` como retorno genérico. Use generics para preservar o tipo.

Evite conversões manuais. Use o padrão em `instanceof`:

Evite:

```java
String texto = (String) valor;
```

Prefira:

```java
if (!(valor instanceof String texto)) {
  return Optional.empty();
}

return Optional.of(texto);
```

## Streams e coleções

Use `stream()` para filtrar, transformar e reduzir coleções. Use `for` quando houver efeitos colaterais ou quando o fluxo ficar mais claro dessa forma.

Evite:

```java
List<String> nomes = new ArrayList<>();

for (Usuario usuario : usuarios) {
  if (usuario.isAtivo()) {
    nomes.add(usuario.getNome());
  }
}
```

Prefira:

```java
List<String> nomes = usuarios.stream()
    .filter(Usuario::isAtivo)
    .map(Usuario::getNome)
    .toList();
```

Não modifique a coleção de origem dentro de um stream. Prefira `toList()`, que retorna uma lista imutável.

## Exceções

Use exceções de negócio específicas, que estendam `RuntimeException`. Nomeie a exceção conforme o erro representado.

Não capture `Exception` ou `Throwable` sem necessidade, e nunca deixe um bloco `catch` vazio. Preserve a causa original ao relançar um erro.

Evite:

```java
try {
  return clienteIntegracao.consultar();
} catch (Exception excecao) {
  return null;
}
```

Prefira:

```java
private static final String MENSAGEM_INTEGRACAO_INDISPONIVEL = "Serviço de integração indisponível";

try {
  return clienteIntegracao.consultar();
} catch (RestClientException excecao) {
  throw new IntegracaoIndisponivelExcecao(MENSAGEM_INTEGRACAO_INDISPONIVEL, excecao);
}
```

O tratamento das exceções para respostas HTTP fica no tratador global, na pasta `exception/`, anotado com `@RestControllerAdvice`.

## Injeção de dependências

Injete dependências pelo construtor. Não use `@Autowired` em campos.

Evite:

```java
@Autowired
private RepositorioPedido repositorioPedido;
```

Prefira:

```java
public class ServicoPedido {

  private final RepositorioPedido repositorioPedido;

  public ServicoPedido(RepositorioPedido repositorioPedido) {
    this.repositorioPedido = repositorioPedido;
  }
}
```

## Logs

Use SLF4J. Não use `System.out` nem `System.err`.

Use placeholders `{}` em vez de concatenar strings. Não registre dados sensíveis, como senhas, tokens ou chaves.

Evite:

```java
System.out.println("Pedido " + pedido.getId() + " criado");
```

Prefira:

```java
private static final Logger LOG = LoggerFactory.getLogger(ServicoPedido.class);

LOG.info("Pedido {} criado", pedido.getId());
```

## Nomes de métodos booleanos e conversões

Use prefixos claros para métodos booleanos: `ehValido`, `possuiPermissao` e `podePublicar`. Evite nomes que não deixem claro o que a condição verifica.

Use nomes de conversão que indiquem a origem e o destino. Por exemplo, em `mapper/`, prefira `paraDto` e `deEntidade`.

## Testes

Use JUnit 5. Escreva os nomes dos métodos de teste em português, descrevendo o comportamento esperado.

Evite:

```java
@Test
void testBuscarUsuario() {
}
```

Prefira:

```java
@Test
void deveLancarExcecaoQuandoUsuarioNaoExiste() {
  assertThrows(UsuarioNaoEncontradoExcecao.class, () -> servicoUsuario.buscarUsuarioAtivo(ID_INEXISTENTE));
}
```

Constantes usadas em testes, como `ID_INEXISTENTE`, seguem a regra de constantes `private static final`.

## Validação obrigatória

Ao concluir qualquer tarefa que altere código Java, execute os testes do projeto:

```bash
mvn test
```

Execute também a ferramenta de análise estática configurada no projeto:

```bash
<comando-de-lint-do-projeto>
```

O comando de análise estática deve ser substituído pelo comando real do projeto. Os testes e a análise não substituem a verificação do comportamento esperado pela mudança.