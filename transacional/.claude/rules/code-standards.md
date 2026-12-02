# Padrões de codificação (Java)

Estas regras se aplicam ao backend e aos demais módulos Java, salvo quando houver uma restrição técnica específica documentada no próprio projeto.

## Não inserir comentários

Não insira comentários no código, incluindo Javadoc. O código deve ser escrito de forma clara, com nomes que expressem a intenção e métodos pequenos que expliquem o fluxo por si mesmos.

Comentários só são permitidos quando forem absolutamente necessários, por exemplo, para explicar uma decisão técnica que não possa ser expressa no código.

## Todo o código em português

Classes, interfaces, records, enums, métodos, variáveis, parâmetros, campos e constantes devem ter nomes em português, sem acentos, pois identificadores Java devem usar apenas letras ASCII. Mensagens exibidas ao usuário e textos de erro mantêm a acentuação normal, pois são strings.

Não traduza o que pertence à linguagem ou a bibliotecas externas: tipos da API padrão (`String`, `List`, `Optional`, `BigDecimal`), métodos da API padrão (`stream`, `filter`, `toList`, `isBlank`), anotações e classes de frameworks. Também não traduza nomes definidos fora do código, como variáveis de ambiente e chaves de configuração.

Exceções de convenção: getters, setters e métodos `is` de JavaBeans (`getX`, `setX`, `isX`) permanecem nesse formato, porque frameworks como JPA e Jackson dependem dessa convenção.

Evite:

```java
public User registerUser(RegisterUserInput input) {
  String normalizedEmail = normalizeEmail(input.email());
  return userRepository.create(new User(input.name(), normalizedEmail));
}
```

Prefira:

```java
public Usuario cadastrarUsuario(EntradaCadastroUsuario entrada) {
  String emailNormalizado = normalizarEmail(entrada.email());
  return repositorioUsuario.criar(new Usuario(entrada.nome(), emailNormalizado));
}
```

## Formatação

A formatação segue o estilo `GoogleStyle` definido no arquivo `code_style.xml`. As regras principais são:

- Indentação de 2 espaços e indentação de continuação de 4 espaços. Não use tabs.
- Margem de 100 colunas. Quebre a linha quando a instrução ultrapassar esse limite.
- Use chaves em `if`, `else`, `for`, `while` e `do`, mesmo quando houver uma única instrução.
- Ao quebrar uma expressão booleana ou ternária, o operador (`&&`, `||`, `?` e `:`) fica no início da linha seguinte.
- Não use imports com asterisco. Os imports estáticos vêm primeiro, depois uma linha em branco e, por fim, os demais imports.
- Deixe exatamente uma linha em branco após o cabeçalho da classe.
- Não deixe linha em branco antes da chave de fechamento `}`.

```java
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.springframework.stereotype.Service;
```

```java
public class ServicoDesconto {

  private static final BigDecimal VALOR_MINIMO_APROVACAO = new BigDecimal("1000");

  boolean podeAprovar(Pedido pedido) {
    return pedido.getStatus() == StatusPedido.PRONTO
        && pedido.getTotal().compareTo(VALOR_MINIMO_APROVACAO) >= 0;
  }
}
```

## Limitar classes e arquivos a 100 linhas

Classes e arquivos `.java` devem ter, no máximo, 100 linhas. Quando esse limite for atingido, extraia responsabilidades para outras classes, métodos ou arquivos coesos.

```java
public class ServicoPedido {

  private final RepositorioPedido repositorioPedido;
  private final ServicoPagamento servicoPagamento;

  public ServicoPedido(RepositorioPedido repositorioPedido, ServicoPagamento servicoPagamento) {
    this.repositorioPedido = repositorioPedido;
    this.servicoPagamento = servicoPagamento;
  }

  public Pedido criar(DadosCriacaoPedido dadosPedido) {
    Pedido pedido = montarPedido(dadosPedido);
    servicoPagamento.autorizar(pedido.getTotal());
    return repositorioPedido.salvar(pedido);
  }

  private Pedido montarPedido(DadosCriacaoPedido dadosPedido) {
    return new Pedido(dadosPedido.itens(), dadosPedido.idCliente());
  }
}
```

Se a classe ou o arquivo crescer, separe, por exemplo, a validação, a persistência e as regras de negócio em classes próprias.

## Limitar métodos a 30 linhas

Métodos devem ter, no máximo, 30 linhas. Se o comportamento for maior, divida-o em métodos privados ou classes auxiliares com responsabilidades claras.

```java
public Usuario cadastrarUsuario(EntradaCadastroUsuario entrada) {
  validarEntradaUsuario(entrada);
  String emailNormalizado = normalizarEmail(entrada.email());
  String hashSenha = gerarHashSenha(entrada.senha());

  return repositorioUsuario.criar(new Usuario(entrada.nome().trim(), emailNormalizado, hashSenha));
}
```

Cada método extraído deve continuar tendo uma única responsabilidade e permanecer dentro do limite de 30 linhas.

## Preferir cláusulas de guarda

Não aninhe mais de três níveis de `if`/`else`. Dê preferência a cláusulas de guarda e `return` antecipado para encerrar casos inválidos ou excepcionais antes do fluxo principal.

Evite:

```java
ResultadoPagamento processarPagamento(Pedido pedido) {
  if (pedido != null) {
    if (pedido.getStatus() == StatusPedido.PRONTO) {
      if (pedido.getTotal().signum() > 0) {
        return cobrar(pedido);
      }
    }
  }

  return ResultadoPagamento.falha();
}
```

Prefira:

```java
ResultadoPagamento processarPagamento(Pedido pedido) {
  if (pedido == null
      || pedido.getStatus() != StatusPedido.PRONTO
      || pedido.getTotal().signum() <= 0) {
    return ResultadoPagamento.falha();
  }

  return cobrar(pedido);
}
```

Quando houver vários casos independentes, retorne cedo em cada um e mantenha o caminho de sucesso no menor nível possível de indentação.

## Limitar parâmetros a três

Evite métodos e construtores com mais de três parâmetros. Quando vários dados pertencem ao mesmo contexto, agrupe-os em um objeto de parâmetro nomeado, de preferência um `record`.

Evite:

```java
public Usuario criarUsuario(String nome, String email, String perfil, boolean ativo) {
  return repositorioUsuario.criar(new Usuario(nome, email, perfil, ativo));
}
```

Prefira:

```java
public record DadosNovoUsuario(String nome, String email, String perfil, boolean ativo) {}

public Usuario criarUsuario(DadosNovoUsuario dados) {
  return repositorioUsuario.criar(dados);
}
```

O objeto de parâmetro deve representar um conceito do domínio, e não ser apenas uma forma de esconder parâmetros sem relação entre si.

## Evitar linhas em branco dentro de métodos

Evite linhas em branco dentro de métodos. A organização visual deve ser feita pela extração de métodos e por nomes claros. Linhas em branco são permitidas entre membros de uma classe e entre métodos de um arquivo.

Esta regra prevalece sobre a configuração `KEEP_BLANK_LINES_IN_CODE` do estilo, que permitiria uma linha em branco dentro de métodos.

Evite:

```java
public BigDecimal calcularTotal(List<Item> itens) {
  List<Item> itensValidos = itens.stream().filter(Item::ehValido).toList();

  BigDecimal subtotal = somarPrecos(itensValidos);

  return aplicarDesconto(subtotal);
}
```

Prefira:

```java
public BigDecimal calcularTotal(List<Item> itens) {
  List<Item> itensValidos = itens.stream().filter(Item::ehValido).toList();
  BigDecimal subtotal = somarPrecos(itensValidos);
  return aplicarDesconto(subtotal);
}
```

## Extrair números, strings e mensagens mágicas

Números, textos usados como regra de negócio, limites, códigos, chaves e mensagens de erro devem ser extraídos para constantes `private static final`, com nomes em português que expressem o significado do valor.

As constantes devem ficar no topo da classe, antes dos campos de instância e dos métodos. O nome deve expressar o significado do valor, não apenas o seu tipo.

Evite:

```java
if (usuario.getTentativasLogin() >= 5) {
  bloquearUsuario(usuario);
}

if (resposta.codigoStatus() == 404) {
  return Optional.empty();
}

throw new IllegalStateException("Chave de pagamento não configurada");
```

Prefira:

```java
private static final int MAXIMO_TENTATIVAS_LOGIN = 5;
private static final int STATUS_NAO_ENCONTRADO = 404;
private static final String MENSAGEM_CHAVE_PAGAMENTO_AUSENTE = "Chave de pagamento não configurada";

if (usuario.getTentativasLogin() >= MAXIMO_TENTATIVAS_LOGIN) {
  bloquearUsuario(usuario);
}

if (resposta.codigoStatus() == STATUS_NAO_ENCONTRADO) {
  return Optional.empty();
}

throw new IllegalStateException(MENSAGEM_CHAVE_PAGAMENTO_AUSENTE);
```

## Declarar variáveis perto do uso

Declare variáveis o mais próximo possível do local onde são utilizadas. Evite declarar valores no início do método quando eles só serão necessários muito depois.

Evite:

```java
public void enviarFatura(Pedido pedido) {
  Cliente cliente = repositorioCliente.buscarPorId(pedido.getIdCliente());
  Fatura fatura = servicoFatura.criar(pedido);
  String destinatario = cliente.getEmail();
  String mensagem = montarMensagemFatura(fatura);

  servicoAuditoria.registrar(pedido.getId());
  servicoEmail.enviar(destinatario, mensagem);
}
```

Prefira:

```java
public void enviarFatura(Pedido pedido) {
  Fatura fatura = servicoFatura.criar(pedido);
  String mensagem = montarMensagemFatura(fatura);
  Cliente cliente = repositorioCliente.buscarPorId(pedido.getIdCliente());
  String destinatario = cliente.getEmail();
  servicoEmail.enviar(destinatario, mensagem);
  servicoAuditoria.registrar(pedido.getId());
}
```

Essa proximidade reduz o escopo das variáveis e facilita a leitura do fluxo.

## Manter dados sensíveis fora do código

Nunca coloque dados sensíveis, como chaves de API, tokens, senhas ou credenciais, diretamente no código ou no repositório. Armazene-os em variáveis de ambiente ou em um arquivo `.env` externo, mantenha o `.env` fora do controle de versão (`.gitignore`) e disponibilize um `.env.example` sem valores reais quando necessário.

Os nomes das variáveis de ambiente e as mensagens de erro também devem ser constantes `private static final`. O nome da variável de ambiente é uma configuração externa, por isso seu valor permanece como definido no ambiente.

Evite:

```java
private static final String CHAVE_API_PAGAMENTO = "sk_live_123456789";
```

Prefira:

```properties
pagamento.chave-api=${PAYMENT_API_KEY}
```

```java
private static final String VARIAVEL_CHAVE_PAGAMENTO = "PAYMENT_API_KEY";
private static final String MENSAGEM_CHAVE_PAGAMENTO_AUSENTE = "PAYMENT_API_KEY não configurada";

String chaveApiPagamento = System.getenv(VARIAVEL_CHAVE_PAGAMENTO);

if (chaveApiPagamento == null || chaveApiPagamento.isBlank()) {
  throw new IllegalStateException(MENSAGEM_CHAVE_PAGAMENTO_AUSENTE);
}
```

Não registre valores sensíveis em logs, não os inclua em mensagens de erro e nunca confirme chaves reais em exemplos ou documentação.