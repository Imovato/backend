# Tarefa 9.0: Infra, virada e desativação do cadastral

## Visão geral

Ajustar a infraestrutura para o serviço único, provar a paridade de contrato, ensaiar o rollback e executar a virada. A remoção do `cadastral` e do MongoDB só ocorre depois de um ciclo de release.

<skills>
### Conformidade com skills

O projeto não tem `.agents/skills`. Nenhuma skill técnica se aplica.
</skills>

<rules>
### Conformidade com o AGENTS.md e as rules

Li `.claude/AGENTS.md` e as rules em `.claude/rules/`. Relevantes: segredos só por variável de ambiente e documentados em `.env.example`, nada de credenciais reais versionadas, `mvn verify` verde (testes e cobertura) antes de concluir. Desvio D1 não se aplica a esta tarefa.
</rules>

<requirements>
- `docker-compose.yml`: remover `cadastral`, `mongo`, volumes `mongo-data` e `uploads-data` e `CADASTRAL_URL`; o `transacional` recebe `env_file`, `CLOUDINARY_URL`, `JWT_EXPIRATION_MS` e `RESERVA_CANCELAMENTO_INTERVALO_MS`; remover o RabbitMQ se nenhum uso restar (RF22).
- Criar `.env.example` com todas as variáveis novas; garantir que segredos reais não estão no repositório e rotacionar qualquer segredo já versionado (risco do item 8.9 da análise).
- Gateway: apontar as rotas para o `transacional`, conforme a resposta à questão aberta sobre como o front acessa os serviços. Manter temporariamente a porta `5757` encaminhando para o `transacional`, se necessário.
- Executar a coleção de contrato contra o `transacional` e comparar com o baseline da tarefa 1.0 (CA-18).
- Ensaiar o rollback: `cadastral` e MongoDB intactos e parados, atendendo a coleção de contrato (CA-20).
- Janela de virada curta com escrita congelada no `cadastral`, migração final, verificações e smoke test (premissas do PRD: parada curta, rollback por retorno ao sistema antigo).
- Atualizar o `README.md` da raiz, que hoje descreve oito microsserviços que não refletem o estado real.
- Elevar o mínimo de cobertura do JaCoCo a 0.80 (hoje 0.15, ver tarefa 1.0).
- Manter o `cadastral` e o MongoDB parados e intactos por pelo menos um ciclo de release; remoção do código do `cadastral` só depois.
</requirements>

## Subtarefas

- [x] 9.1 Ajustar `docker-compose.yml` e criar `.env.example`
- [x] 9.2 Confirmar como o front resolve a URL dos serviços e ajustar o gateway/portas (resposta: o front chama as portas direto; sem mudança no gateway, e o `transacional` passa a atender também a `5757`)
- [x] 9.3 Executar a coleção de contrato no `transacional` e registrar o resultado versus o baseline
- [x] 9.4 Ensaiar o rollback em ambiente de ensaio
- [x] 9.5 Escrever o plano da virada (passo a passo, responsáveis, critérios de reversão)
- [x] 9.6 Executar a virada e o smoke test (na stack local, com autorização do usuário)
- [x] 9.7 Atualizar o `README.md` da raiz
- [x] 9.8 (feito na tarefa 7.0) Elevar `jacoco.cobertura.minima` do `pom.xml` de 0.15 para 0.80 e confirmar `mvn verify` verde
- [ ] 9.9 Após o ciclo de release sem incidentes, remover o `cadastral` e as referências a ele

## Detalhes de implementação

Ver `techspec.md`: "Sequenciamento do desenvolvimento" (itens 8 e 9), "Pontos de integração" (variáveis de ambiente), "Monitoramento e observabilidade", riscos R6 e R10; análise em `docs/analise-migracao-cadastral-para-transacional.md` (seções 6.7 e 7.2).

## Critérios de aceitação relacionados

- CA-18
- CA-19
- CA-20

## Testes da tarefa

### Testes E2E

- [x] E2E-01 — `contratoDosEndpointsContraCadastralEContraTransacional` (execução final contra o `transacional`)
- [x] E2E-03 — `rollbackParaCadastral`

## Arquivos relevantes

- `docker-compose.yml`
- `.env`, `.env.example` (novo)
- `gateway/src/main/resources/application.yml`, `application-dev.yml`
- `README.md` (raiz)
- `transacional/tools/contrato/`
- `transacional/Dockerfile`

## Resultado

Tarefa **parcialmente concluída**: tudo está feito, exceto a **9.9**, que só pode ocorrer depois de um ciclo de release sem reversão (o `cadastral`, o MongoDB e o RabbitMQ ficam parados e intactos até lá).

- **9.1** `docker-compose.yml`: por padrão sobem só `postgres` e `transacional` (portas `5858` e `5757`, `ADMIN*` pelo `env_file`, `CLOUDINARY_URL`, `RESERVA_*`); `cadastral`, `mongo` e `rabbitmq` ficaram no perfil `rollback`, com os volumes preservados. `.env.example` criado na raiz.
- **9.2** Front chama as portas direto, então o gateway não mudou (ele só tem a rota automática por nome de serviço do Eureka).
- **9.3** `tools/contrato/comparar.mjs` e [`comparativo.md`](../../tools/contrato/comparativo.md): 43 verificações idênticas, 10 desvios aceitos (D7, D8 e D11), 0 divergências inesperadas, executado sobre os dados migrados.
- **9.4** Reversão ensaiada em pilha isolada: o hash do Mongo ficou idêntico antes da carga, depois da carga e com o `transacional` servindo, e com o `transacional` parado o `cadastral` respondeu 53 de 53.
- **9.5** [`docs/plano-de-virada-e-reversao.md`](../../docs/plano-de-virada-e-reversao.md): papéis, decisões pendentes, pré-requisitos, backups, passos, smoke test, critérios de reversão, reversão, retirada do `cadastral` e registro de execução.
- **9.6** Virada aplicada na stack local do usuário em 2026-12-02, das 00:04 às 00:07 UTC. Backups em `backup/`, tag `pre-migracao-cadastral` no commit `6bc9121`, Flyway assumiu o schema existente (baseline V1) e aplicou a V2, carga com 4 usuários e 0 problemas, 14 verificações `OK`, smoke test 14 de 14 (inclui um token do `cadastral` emitido antes da virada, aceito pelo `transacional`).
- **9.7** README da raiz reescrito (arquitetura real, execução local, perfil `rollback`, testes, migração).
- **9.8** Feito na tarefa 7.0.
- **E2E-01 final** e **E2E-03**: ver 9.3 e 9.4.
- Incidente da virada: por cerca de 2 minutos todo login deu 401. A causa foi minha: troquei o segredo JWT fixo do compose por `${JWT_SECRET:-padrão}` e o `.env` do usuário tem um `JWT_SECRET` de poucos caracteres. Corrigido na hora (compose volta ao segredo fixo) e, para não repetir, o `transacional` passou a **falhar na subida** com `JWT_SECRET` menor que 32 caracteres (teste novo no `JwtProviderTeste`).
- Descobertas fora do escopo, registradas no plano: o Actuator não estava no `pom.xml` (adicionado; `GET /actuator/health` público, as demais métricas exigem autenticação), o CORS dos dois serviços não libera `PATCH`, e o `.env` do `cadastral` e um `application-heroku.yml` ficaram no histórico do git (rotacionar).
- `mvn verify` do `transacional`: 171 testes (1 ignorado), cobertura acima de 80%.
- A imagem do `transacional` em execução foi construída **antes** da falha rápida do `JWT_SECRET`; o próximo `docker compose up -d --build transacional` a inclui.
