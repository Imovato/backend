# Tarefa 1.0: Congelar o contrato do cadastral e preparar a base de testes

## Visão geral

Registrar o comportamento atual do `cadastral` como referência de paridade e preparar a infraestrutura de testes do `transacional` (Testcontainers e cobertura mínima). Sem esse contrato congelado não há como provar que a migração preserva a API.

<skills>
### Conformidade com skills

O projeto não tem `.agents/skills`. Nenhuma skill técnica se aplica.
</skills>

<rules>
### Conformidade com o AGENTS.md e as rules

Li `.claude/AGENTS.md` e as rules em `.claude/rules/` (os caminhos `.agents/rules/` do AGENTS.md não existem; o projeto é Maven, não Gradle). Relevantes: cobertura ≥80% com JaCoCo (`test-standards.md`), testes em `src/test/java` com sufixo `Teste`/`IntegracaoTeste`, segredos fora do `application.yml`. Desvio D1 da TechSpec: o código segue a convenção atual do `transacional`.
</rules>

<requirements>
- Exportar o OpenAPI do `cadastral` (springdoc) e guardá-lo no repositório.
- Criar a coleção de contrato executável por script contra qualquer base URL (os 14 endpoints migrados), com os resultados esperados do `cadastral`.
- Registrar na coleção os desvios esperados (D7, D8 e D11 da TechSpec) como diferenças aceitas.
- Adicionar ao `pom.xml` as dependências de teste Testcontainers (PostgreSQL) e a regra `check` do JaCoCo. A cobertura inicial do módulo é 15,8%, então o mínimo fica na propriedade `jacoco.cobertura.minima`, travado em 0.15 (sem regressão) e elevado a 0.80 na tarefa 9.0.
- Documentar como executar a coleção (`tools/contrato/README.md`).
</requirements>

## Subtarefas

- [x] 1.1 Subir o `cadastral` localmente (`docker compose up`) e exportar `/v3/api-docs` para `transacional/tools/contrato/openapi-cadastral.json`
- [x] 1.2 Escrever a coleção de contrato para `/auth`, `/users`, `/accommodations`, `/accommodations/search` e `/images` (status, campos e mensagens)
- [x] 1.3 Executar a coleção contra o `cadastral` e gravar o resultado como baseline
- [x] 1.4 Marcar na coleção as diferenças esperadas (400/404/403 no lugar de 401 sem tratador; imagens preservadas na edição; edição de casa funciona)
- [x] 1.5 Adicionar Testcontainers e a execução `check` do JaCoCo ao `pom.xml`; confirmar que `mvn verify` roda
- [x] 1.6 Documentar a execução em `tools/contrato/README.md`

## Detalhes de implementação

Ver `techspec.md`: "Abordagem de testes" (cobertura e organização), "Sequenciamento do desenvolvimento" (item 1) e "Principais decisões" (D7, D8).

## Critérios de aceitação relacionados

- CA-18 (versão base; a execução final fica na tarefa 9.0)

## Testes da tarefa

### Testes E2E

- [x] E2E-01 — `contratoDosEndpointsContraCadastralEContraTransacional` (execução contra o `cadastral`, produzindo o baseline)

## Arquivos relevantes

- `transacional/pom.xml`
- `transacional/tools/contrato/` (novo)
- `cadastral/src/main/resources/application-local.yml`
- `docker-compose.yml`

## Resultado

- Baseline: 53 de 53 verificações passam contra o `cadastral` (`tools/contrato/resultado-cadastral.json`).
- Corrigidos dois testes que já estavam quebrados antes da tarefa (`BookingServiceImplInviteTest`: construtor sem `AccommodationClient` e fixture sem hóspede e com lista imutável). A tarefa 7.0 os adapta de novo.
- Descobertas que alteraram a TechSpec: erros sem tratador respondem 401 (e não 500) no `cadastral`, e editar uma casa sempre falha (decisão D11).
- Build local exige JDK 21 (o `JAVA_HOME` do sistema é o 25, que não compila com este Lombok): `C:UsersSamuel.jdkscorretto-21.0.10`.
