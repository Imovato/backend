# Plano de virada e reversão: cadastral → transacional

Escopo: tirar o `cadastral` de operação e passar a atender tudo pelo `transacional`. O ambiente hoje é **local, em `docker compose`**; onde o plano fala em produção, a sequência é a mesma e só os comandos de infraestrutura mudam.

Documentos relacionados: [PRD](../tasks/prd-migracao-cadastral-para-transacional/prd.md), [TechSpec](../tasks/prd-migracao-cadastral-para-transacional/techspec.md), [utilitário de migração](../tools/migracao-mongo/README.md), [comparativo de contrato](../tools/contrato/comparativo.md).

## Papéis

| Papel | Responsabilidade |
|---|---|
| Responsável pela operação | Executa os passos, decide a reversão, registra a execução |
| Dev backend | Roda o utilitário de migração, analisa o relatório, corrige dados |
| Dev front | Confirma que o front chega nos serviços pelas portas `5858`/`5757` e valida o smoke test |
| Dono do produto | Aceita os desvios de contrato e decide a redefinição de senhas (ver "Decisões antes da virada") |

## Decisões antes da virada

Nenhuma destas bloqueia a execução técnica, mas todas mudam o que o usuário vê. Registre o aceite.

| # | Decisão | Origem |
|---|---|---|
| 1 | Aceitar os desvios de contrato: erros que hoje respondem 401 passam a 400/404/403 com `{message, timestamp}` (D8); editar acomodação sem enviar fotos mantém as fotos (D7); editar casa passa a funcionar (D11); `PUT /users` criptografa a senha (D12); só acomodação disponível pode ser reservada, e cancelar não reativa anúncio desativado (D13) | TechSpec |
| 2 | **Usuários com senha em texto puro** (efeito do `PUT /users` do `cadastral`): já não conseguem entrar hoje e continuarão assim. Definir uma redefinição de senha | Achado da tarefa 8.0 (R12) |
| 3 | Aplicar ou não as restrições `NOT NULL` (`restricoes --aplicar`). Só aplicar se o front sempre enviar título, descrição, preço, tipo, cidade e estado | Tarefa 8.0 |
| 4 | Ligar o agendador de cancelamento já na virada ou depois de inspecionar as reservas vencidas acumuladas (ele cancela todas na primeira execução) | Risco R6 |
| 5 | Rotacionar `JWT_SECRET` e as senhas dos administradores: o `.env` do `cadastral` esteve versionado e continua no histórico do git. Rotacionar o `JWT_SECRET` **invalida os tokens existentes**, então faça depois da virada | Tarefa 9.0 |

## Pré-requisitos (marque antes de começar)

- [ ] `mvn verify` verde em `transacional` e em `transacional/tools/migracao-mongo`
- [ ] Ensaio concluído: `migrar --simular` sem erros contra uma **cópia dos dados reais** (o ensaio feito até aqui usou dados gerados pelo `cadastral` real, não uma cópia de produção)
- [ ] Coleção de contrato verde nos dois serviços e comparativo sem divergência inesperada
- [ ] Backups feitos (abaixo) e conferidos
- [ ] Tag no git: `git tag pre-migracao-cadastral` (permite reconstruir os dois serviços como estavam)
- [ ] Decisões 1 a 4 registradas
- [ ] `.env` preenchido (administradores, `JWT_SECRET` igual ao do `cadastral`, `CLOUDINARY_URL` real)

## Backups

```bash
mkdir -p backup
docker compose --profile rollback up -d mongo
docker compose exec -T mongo mongodump --db imovato --archive --gzip > backup/mongo-imovato.archive.gz
docker compose exec -T postgres pg_dump -U imovato transacional > backup/transacional-antes.sql
```

Guarde também o volume `mongo-data` (não rode `docker compose down -v`).

## Virada (janela curta, escrita parada)

| # | Passo | Comando / verificação |
|---|---|---|
| 1 | Avisar a janela de indisponibilidade | |
| 2 | Parar a escrita: parar o `cadastral` e o `transacional` | `docker compose stop cadastral transacional` |
| 3 | Garantir o schema do PostgreSQL (primeira vez: subir o `transacional` uma vez e parar de novo; o Flyway cria o schema) | `docker compose up -d postgres transacional` e depois `docker compose stop transacional` |
| 4 | Simular a carga e ler o relatório | `java -jar migracao-mongo.jar migrar --simular --relatorio relatorio.json` (variáveis em [README](../tools/migracao-mongo/README.md)). Sem erros em `problemas`; avisos entendidos |
| 5 | Carga | `java -jar migracao-mongo.jar migrar --relatorio relatorio.json` (exit 0) |
| 6 | Verificar | `java -jar migracao-mongo.jar verificar`: todas as linhas `OK` |
| 7 | (Se decidido) Restrições | `restricoes`, e só então `restricoes --aplicar` |
| 8 | Subir o `transacional`, já na porta `5757` também | `docker compose up -d --build transacional` (a porta `5757` precisa estar livre: o `cadastral` já está parado) |
| 9 | Smoke test (abaixo) | |
| 10 | Liberar o front e anotar o horário | |

## Smoke test

Contra o `transacional` em operação, **sem criar lixo** (a coleção de contrato cria dados, então use-a só em ensaio):

- [ ] `GET /actuator/health` retorna `UP`
- [ ] Login de um administrador, de um anfitrião e de um hóspede reais; o `userId` é o mesmo de antes
- [ ] Um token emitido pelo `cadastral` **antes** da virada é aceito (por exemplo, `GET /invites/pending`)
- [ ] `GET /accommodations/search` devolve o mesmo conjunto que o `cadastral` devolvia (acomodações com reserva ativa podem sumir)
- [ ] Criar uma acomodação com fotos reais (valida o Cloudinary) e desativá-la
- [ ] Reserva, pagamento, cancelamento e convite de ponta a ponta com contas de teste

## Critérios de reversão

Reverter se, nos primeiros 30 minutos, ocorrer qualquer um:

1. `verificar` com falha que não seja explicada e aceita
2. Login falhando para um perfil que funcionava (exceto os usuários com senha em texto puro já conhecidos)
3. Erros 5xx recorrentes nos endpoints migrados
4. Busca ou detalhes de acomodação divergentes do `cadastral`
5. O front não consegue operar (falha de CORS, de URL ou de contrato)

## Reversão

1. `docker compose stop transacional`
2. Antes de seguir, **liste o que foi escrito no `transacional` depois da virada** (usuários, acomodações e reservas criados nesse intervalo), porque não voltam sozinhos: `SELECT id, creation_date FROM users WHERE creation_date > '<horário da virada, UTC>'`, e o equivalente para reservas
3. `docker compose --profile rollback up -d mongo rabbitmq cadastral` (o `cadastral` volta com o Mongo exatamente como estava)
4. Smoke test do `cadastral`
5. Reaplicar manualmente, se necessário, as escritas listadas no passo 2
6. O PostgreSQL e o `transacional` são preservados. Corrigida a causa, repita a virada: o utilitário é idempotente

Se for preciso reconstruir os dois serviços como estavam antes da migração (inclusive o `transacional` antigo, que consumia RabbitMQ): `git checkout pre-migracao-cadastral` e `docker compose --profile rollback up -d --build`, atenção ao compose daquela tag.

## Depois da virada

- Acompanhar logs e `GET /actuator/health` e `/actuator/metrics`
- Decidir o agendador (decisão 4): com `RESERVA_CANCELAMENTO_HABILITADO=false` na primeira subida, conferir quantas reservas vencidas existem e só então habilitar
- Rotacionar segredos (decisão 5) em janela própria
- Aguardar **um ciclo de release** sem reversão

## Retirada do cadastral (tarefa 9.9, só depois do ciclo de release)

1. Confirmar que ninguém usa mais o `cadastral`, o MongoDB nem o RabbitMQ
2. Guardar o último `mongodump` fora do repositório
3. Remover do repositório: a pasta `cadastral/`, os serviços `cadastral`, `mongo` e `rabbitmq` e os volumes `mongo-data` e `uploads-data` do `docker-compose.yml`, o perfil `rollback`, e as referências a eles no README, no `.env.example` (variáveis do `RabbitMQ`) e nos documentos
4. Remover a porta `5757` do `transacional` quando o front estiver apontando para `5858` (ou para o endereço definitivo)
5. Atualizar o `tasks.md`

## Evidências do ensaio

Feitas em pilha isolada (Mongo, PostgreSQL, RabbitMQ e `cadastral` reais, portas 30xx), sem tocar nos containers `backend-*`:

| Verificação | Resultado |
|---|---|
| Coleção de contrato no `cadastral` (baseline) | 53 de 53 |
| Migração de 8 usuários e 2 acomodações (4 dos usuários já existiam no destino, criados pelo seed) | aplicada; 14 verificações `OK`; segunda execução com 0 inseridos |
| Hash do Mongo antes da carga, depois da carga e com o `transacional` servindo | idêntico nos três momentos (o Mongo não é alterado) |
| Coleção de contrato no `transacional` sobre os dados migrados | 53 de 53: 43 idênticas, 10 desvios aceitos, 0 divergências ([comparativo](../tools/contrato/comparativo.md)) |
| Login por perfil e busca, `cadastral` × `transacional` sobre os dados migrados | idênticos (inclusive o 401 de um usuário com senha em texto puro) |
| Reversão simulada: `transacional` parado, `cadastral` mantido | 53 de 53 sobre o mesmo Mongo |

O que **não** foi feito: o ensaio sobre uma cópia de dados reais de produção (não existe produção hoje) e a retirada do `cadastral` (passo posterior, depois de um ciclo de release). A virada foi executada na stack local em 2026-12-02; ver o registro de execução abaixo.

## Pendências e riscos abertos

| Item | Detalhe |
|---|---|
| R1 | As respostas de `/users` continuam devolvendo o hash da senha, e `GET /users/email/{email}` não confere o dono. Fora do escopo da migração por decisão do PRD |
| R11 | Usuário desativado continua conseguindo autenticar, como no `cadastral` |
| R12 | Senhas em texto puro de quem editou o perfil (decisão 2) |
| CORS | O CORS libera só `http://localhost:3000` e os métodos `PUT`, `GET`, `POST` e `DELETE`, igual nos dois serviços. `PATCH` (cancelar, pagar, responder convite) não está liberado: se o front chamar esses endpoints pelo navegador de outra origem, o pré-voo falha. Já era assim antes da migração |
| Segredos | O `.env` do `cadastral` e um `application-heroku.yml` estiveram versionados; rotacionar (decisão 5) |
| `jjwt` 0.9.1 | Biblioteca antiga mantida por compatibilidade de token |
| `JWT_SECRET` do `.env` | O `.env` da raiz tem um `JWT_SECRET` de poucos caracteres, que nunca foi usado (o compose fixava o segredo de desenvolvimento). Com ele, nenhum login funcionaria. O compose local mantém o segredo fixo e o serviço agora **recusa subir** com segredo menor que 32 caracteres. Ao rotacionar (decisão 5), defina um valor longo no ambiente do serviço |
| Usuários e dados no ambiente local | Só existem os 4 administradores e nenhuma acomodação: os fluxos de hóspede, anfitrião, fotos reais e reserva não puderam ser exercitados nesta stack. Estão cobertos pelo ensaio isolado, pelos testes automatizados e pela coleção de contrato |

## Registro de execução

| Data | Responsável | Resultado | Observações |
|---|---|---|---|
| 2026-12-02, 00:04 a 00:07 UTC (3 min), stack local `docker compose` | Executada pelo Claude Code, com a autorização do usuário | **Aprovada**, sem reversão | Backups em `backup/` (mongodump e pg_dump) e tag `pre-migracao-cadastral` no commit `6bc9121`. Flyway assumiu o schema existente como baseline (V1) e aplicou a V2. Carga: 4 usuários (já criados pelo seed no destino, viraram atualizações), 0 acomodações, 0 problemas; as 14 verificações `OK`; restrições `NOT NULL` apenas conferidas (decisão 3 em aberto). Smoke test: 14 de 14 `OK`, incluindo um token do `cadastral` emitido antes da virada, aceito pelo `transacional`. `cadastral`, Mongo e RabbitMQ parados, com os volumes preservados. **Incidente:** por ~2 min todo login deu 401, porque eu troquei o segredo fixo do compose por `${JWT_SECRET:-padrão}` e o `.env` tem um valor curto; corrigido no mesmo momento (compose volta ao segredo fixo) e o serviço passou a recusar segredos inválidos na subida |
