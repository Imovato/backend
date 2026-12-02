# Tarefa 8.0: Utilitário de migração de dados Mongo para Postgres

## Visão geral

Construir e ensaiar o utilitário de execução única que carrega usuários e acomodações do MongoDB no PostgreSQL do `transacional`, preservando ids e hashes, e que reconcilia as cópias parciais já existentes. O utilitário fica fora do JAR da aplicação.

<skills>
### Conformidade com skills

O projeto não tem `.agents/skills`. Nenhuma skill técnica se aplica.
</skills>

<rules>
### Conformidade com o AGENTS.md e as rules

Li `.claude/AGENTS.md` e as rules em `.claude/rules/`. Relevantes: dados sensíveis fora de código e de logs (CPF, email, hash nunca em log nem em arquivo solto), credenciais por variável de ambiente, sem comentários. O utilitário é ferramenta auxiliar em `transacional/tools/migracao-mongo`; as rules de pacote e a cobertura de 80% valem para o código da aplicação, e a lógica de transformação do utilitário deve ser testada por unidade.
</rules>

<requirements>
- RF20: carregar todos os usuários e acomodações preservando ids (ObjectId e `admin-1..4`) e hashes BCrypt sem alteração.
- Administradores do seed não têm `type`, `cpf` nem `name`: definir `type=ROLE_ADMINISTRATOR` e tolerar `cpf` e `name` nulos.
- `roles` descartado; `price` para `numeric(12,2)`; `imagesUrls` para `accommodation_images`.
- RF21: `UPSERT` por id; Mongo é a fonte dos dados cadastrais; divergências com as cópias existentes geram um relatório.
- Criar `V3__restricoes.sql` com os `NOT NULL` de `title`, `description`, `price`, `type`, `city`, `state`, `host_id` (acomodação) e `user_name`, `password` (usuário), aplicável só depois da carga e da remoção dos receivers (tarefa 7.0).
- Relatório de duplicatas de email, username e CPF **antes** de criar os índices únicos (risco R4).
- Verificações obrigatórias: contagens por tabela, soma de `price`, toda reserva com FK válida para acomodação e usuário, login de teste por perfil, busca com os mesmos ids nos dois sistemas.
- Execução repetível e segura contra uma cópia dos dados reais; sem escrita no Mongo.
</requirements>

## Subtarefas

- [x] 8.1 Criar o projeto do utilitário em `transacional/tools/migracao-mongo` (leitura do Mongo, escrita no Postgres, configuração por variáveis)
- [x] 8.2 Implementar as transformações (usuário, administrador do seed, acomodação, imagens) com testes de unidade
- [x] 8.3 Implementar o `UPSERT` e o relatório de divergências e duplicatas
- [x] 8.4 Implementar o script de verificação (contagens, somas, FKs, amostras)
- [x] 8.5 Ensaiar em cópia do banco real e registrar o resultado
- [x] 8.6 Criar e testar as restrições NOT NULL (comando `restricoes` do utilitário, no lugar de uma migration V3; ver Resultado)
- [x] 8.7 Documentar o procedimento de execução e o de repetição em caso de falha

## Detalhes de implementação

Ver `techspec.md`: "Modelos de dados" (`accommodation`, `users`), D5, D6, D10, riscos R3, R4 e R5; PRD, RF20 e RF21. Procedimento detalhado na seção 7.1 de `docs/analise-migracao-cadastral-para-transacional.md`.

## Critérios de aceitação relacionados

- CA-16
- CA-17

## Testes da tarefa

### Testes de unidade

Sem caso numerado na TechSpec; a lógica de transformação do utilitário recebe testes de unidade próprios e entra na regra de 80% de cobertura do módulo.

### Testes E2E

- [x] E2E-02 — `migracaoEmCopiaDosDadosReais`

## Arquivos relevantes

- `transacional/tools/migracao-mongo/` (novo)
- `transacional/src/main/resources/db/migration/V2__cadastral.sql`
- `cadastral/src/main/java/com/unipampa/crud/entities/User.java`, `Accommodation.java`, `Role.java`
- `cadastral/src/main/java/com/unipampa/crud/config/MongoScriptInitializer.java`

## Resultado

- Utilitário em `transacional/tools/migracao-mongo` (Maven independente, Java 21, JAR executável por `maven-shade`): comandos `migrar [--simular] [--relatorio]`, `verificar` e `restricoes [--aplicar]`, configurados por `MONGODB_URI`, `MONGODB_DB`, `PG_URL`, `PG_USER`, `PG_PASSWORD`. Só lê o Mongo. A gravação é uma única transação (tudo ou nada), idempotente (`UPSERT` por id; imagens substituídas) e o relatório nunca traz email, CPF ou hash, só ids e contagens. Procedimento e códigos de saída em `tools/migracao-mongo/README.md`.
- **54 testes verdes e cobertura de linhas acima de 80%** (`mvn verify` no utilitário, regra do JaCoCo ativa): unidade das transformações, dos analisadores e da configuração; integração com MongoDB e PostgreSQL reais (Testcontainers) aplicando as migrations reais do `transacional`, cobrindo migração completa, reconciliação com cópias existentes, idempotência, simulação, duplicidade, rollback no meio da gravação, verificação (6 cenários de reprovação), restrições e a linha de comando.
- **Ensaio (E2E-02)** com documentos gravados pelo `cadastral` real (pilha isolada populada pela coleção de contrato; o seu Mongo local só tem os 4 administradores e não foi alterado): 8 usuários e 2 acomodações migrados, 14 verificações `OK`, 9 restrições liberadas, segunda execução com 0 inseridos. Em seguida o `transacional` subiu sobre o banco migrado e foi comparado com o `cadastral`: **login idêntico para cada perfil** (mesmo `userId`), buscas idênticas e `GET /accommodations` igual campo a campo (preço e ordem das imagens). O ensaio contra uma cópia dos dados **de produção** continua dependendo de acesso a essa cópia (item de ensaio da tarefa 9.0).
- Achados nos dados e no código de origem, que a ferramenta trata:
  - O Spring Data grava `price` como **texto**, e os ids de acomodação e usuário como ObjectId; o utilitário lê texto, `Decimal128` e número.
  - **Senhas em texto puro:** no `cadastral`, `PUT /users/{id}` copia a senha enviada sem criptografar. Qualquer usuário que tenha editado o perfil tem uma "senha" fora do formato BCrypt e **já não consegue entrar hoje** (confirmado no ensaio: 401 nos dois sistemas). O utilitário migra o valor como está e emite um aviso por usuário (só o id) para você decidir o que fazer (por exemplo, redefinição de senha). O `transacional` não reproduz o defeito (D12).
  - Os administradores criados pelo `AdminSeedRunner` do `transacional` antes da carga têm os mesmos ids `admin-1..4` do Mongo e são atualizados pelo `UPSERT`.
- Desvios da tarefa original:
  - **Restrições `NOT NULL` como comando, não como migration `V3`:** uma `V3` automática do Flyway quebraria a subida do `transacional` em qualquer banco que ainda tenha nulos (o `cadastral` nunca validava esses campos) e os testes que inserem linhas parciais. O comando `restricoes --aplicar` confere as nove colunas, só aplica se nenhuma tiver nulo e é idempotente. Depois de aplicadas, criar acomodação sem título, descrição, preço, tipo, cidade ou estado passa a falhar no banco; confirme que o front sempre os envia.
  - O relatório de duplicidade (email, username, CPF) é um **erro que impede a gravação**, e não um aviso.
  - Bug corrigido durante a tarefa: `AplicadorRestricoes` e `DestinoPostgres` deixavam a conexão com `autoCommit=false`, o que travou a segunda classe de integração por locks; ambos agora restauram o modo original.
