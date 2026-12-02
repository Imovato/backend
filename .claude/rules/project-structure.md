# Estrutura de pastas

Este documento define a organização esperada do projeto, que é uma API Java com Spring Boot. Os diretórios de código ficam dentro de `src/`, salvo quando indicado de outra forma.

Nomes de pastas e pacotes seguem o inglês, como nos projetos Spring usuais. Nomes de classes, métodos e variáveis seguem o português, conforme os padrões de codificação.

## Visão geral

```text
.
├── src/
├── pom.xml
└── .env.example
```

O projeto contém apenas a API. Todos os arquivos de configuração, dependências e scripts ficam na raiz do projeto.

## Estrutura do código

```text
.
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── br/com/empresa/projeto/
│   │   │       ├── config/
│   │   │       ├── controller/
│   │   │       ├── dto/
│   │   │       ├── exception/
│   │   │       ├── mapper/
│   │   │       ├── model/
│   │   │       ├── repository/
│   │   │       ├── service/
│   │   │       ├── client/
│   │   │       └── AplicacaoPrincipal.java
│   │   └── resources/
│   │       └── application.yml
│   └── test/
│       └── java/
│           └── br/com/empresa/projeto/
├── pom.xml
└── .env.example
```

O caminho `br/com/empresa/projeto/` é um exemplo e deve ser substituído pelo pacote base do projeto. Os pacotes ficam em minúsculas, sem acentos e sem hífen.

- `config/`: configurações do Spring, como beans, segurança, CORS e serialização. Classes anotadas com `@Configuration`.
- `controller/`: define os endpoints HTTP com `@RestController`, recebe as requisições, valida entradas básicas e monta as respostas. Não deve conter regras de negócio.
- `dto/`: records de entrada e saída da API. Cada tipo deve ficar em um arquivo próprio, com nome correspondente ao conceito representado.
- `exception/`: exceções de negócio e o tratador global de erros, anotado com `@RestControllerAdvice`, que converte exceções em respostas HTTP.
- `mapper/`: conversão entre entidades (`model`) e DTOs (`dto`), para que nem as entidades nem as regras de negócio dependam do formato da API.
- `model/`: entidades mapeadas para o banco de dados, anotadas com `@Entity`.
- `repository/`: interfaces de acesso a dados, como `JpaRepository`, consultas e persistência.
- `service/`: concentra as regras de negócio, anotadas com `@Service`. Os serviços devem ser independentes do protocolo HTTP sempre que possível, ou seja, não devem importar classes de `org.springframework.web`.
- `client/`: clientes de APIs externas, como chamadas feitas com `RestClient` ou `WebClient`. Pode ser omitido enquanto o projeto não tiver integrações externas.
- `AplicacaoPrincipal.java`: classe com `@SpringBootApplication` que inicializa a aplicação. Deve ficar na raiz do pacote base para que o Spring encontre os demais pacotes.
- `src/main/resources/`: arquivos de configuração da aplicação, como `application.yml`, e recursos carregados em tempo de execução.
- `src/test/java/`: testes unitários e de integração, organizados no mesmo pacote do código testado.

### Testes

Em projetos Maven e Gradle, os testes ficam em `src/test/java`, e não ao lado do código de produção. Por isso, a estrutura de pacotes dos testes espelha a de `src/main/java`.

- Testes unitários recebem o sufixo `Teste`, por exemplo, `ServicoPedidoTeste.java`, dentro de `service/`.
- Testes de integração recebem o sufixo `IntegracaoTeste`, por exemplo, `PedidoControladorIntegracaoTeste.java`, dentro de `controller/`.

### Fluxo esperado

```text
requisição HTTP → controller → service → repository → resposta HTTP
```

Os `controller` podem usar `service` e `mapper`. Os `service` podem usar `repository`, `client`, `model` e `mapper`. A camada `repository` não deve depender de `controller` nem de `service`.

Os `controller` não devem retornar entidades de `model/`. Eles devem converter o resultado para os tipos de `dto/` antes de montar a resposta.

## Convenções

- Crie uma pasta nova somente  necessário e ela representar uma responsabilidade clara e recorrente.
- Não coloque regras de negócio em `controller`.
- Um tipo público por arquivo, com o mesmo nome do arquivo, como determina a linguagem Java.
- Não coloque chaves de api ou secrets em `application.yml`; use variáveis de ambiente e o arquivo `.env.example` como referência.