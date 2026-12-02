# Contexto do projeto

## Padrões de codificação

Consulte [`.agents/rules/code-standards.md`](.agents/rules/code-standards.md) para os padrões de codificação e exemplos aplicáveis ao backend Java, incluindo comentários, limites de classes e métodos, cláusulas de guarda, parâmetros, constantes e nomes em português.

Consulte [`.agents/rules/java.md`](.agents/rules/java.md) para as regras específicas de Java, incluindo imutabilidade, `Optional`, nulos, streams, exceções, injeção de dependências, logs e nomes de testes.

## Regras de testes

Consulte [`.agents/rules/tests.md`](.agents/rules/tests.md) para as regras de testes unitários, cobertura mínima de 80%, princípio FIRST, uso de Mockito e organização dos testes em `src/test/java`.

Este repositório contém apenas o backend. Os comandos abaixo devem ser executados na raiz do projeto, onde estão o `build.gradle` e o `gradlew`.

## Estrutura do projeto

Consulte [`.agents/rules/folder-structure.md`](.agents/rules/folder-structure.md) para a organização de pastas e pacotes do backend e dos testes.

## Backend

- Papel: API HTTP da aplicação.
- Tecnologia: Java 17 ou superior, Spring Boot, Spring Web, Spring Data JPA e Gradle.
- Pacote base: `br.com.empresa.projeto`. Substitua pelo pacote real do projeto.
- Classe principal: `AplicacaoPrincipal`, na raiz do pacote base.
- Porta: definida por `server.port` em `application.yml`, ou pela variável de ambiente `SERVER_PORT`. Se não estiver definida, usa `8080`.
- Health check: `GET /health`.

## Pré-requisitos

É necessário ter o JDK 17 ou superior instalado. O projeto usa o Gradle Wrapper, por isso não é preciso instalar o Gradle separadamente.

## Execução em desenvolvimento

```bash
./gradlew bootRun
```

No Windows, use `gradlew.bat bootRun`.

Para usar outra porta, defina a variável de ambiente antes de executar:

```bash
SERVER_PORT=8081 ./gradlew bootRun
```

## Testes, validações e build

```bash
./gradlew test     # executa os testes unitários
./gradlew check    # executa os testes e verifica a cobertura mínima de 80%
./gradlew bootJar  # gera o JAR executável em build/libs/
```

No Windows, substitua `./gradlew` por `gradlew.bat`.

Quando o projeto tiver uma ferramenta de análise estática configurada, como Checkstyle, Spotless ou SpotBugs, execute-a junto com `./gradlew check`.

## Observações para alterações

- Preserve a separação de responsabilidades entre `controller`, `service`, `repository`, `dto`, `model`, `mapper`, `exception` e `config`.
- Não coloque segredos em `application.yml`. Use variáveis de ambiente e documente as novas variáveis em `.env.example`.
- Antes de concluir qualquer alteração, execute `./gradlew check`.
- Toda regra de negócio nova ou alterada deve ter testes unitários que sigam as regras de `.agents/rules/tests.md`.

<critical>SEMPRE SIGA AS REGRAS DE TESTE EM ./agents/rules/tests.md e implemente os testes para o código produzido</critical>