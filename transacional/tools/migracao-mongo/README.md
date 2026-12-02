# migracao-mongo

Utilitário de execução única que copia **usuários** e **acomodações** do MongoDB (`cadastral`) para o PostgreSQL (`transacional`). Fica fora do JAR da aplicação e nunca escreve no Mongo.

Referências: [`techspec.md`](../../tasks/prd-migracao-cadastral-para-transacional/techspec.md) (D5, D6, D10, R3 a R5), [`task_8.md`](../../tasks/prd-migracao-cadastral-para-transacional/task_8.md) e `docs/analise-migracao-cadastral-para-transacional.md` (seção 7.1).

## O que ele faz

| Origem (Mongo) | Destino (PostgreSQL) |
|---|---|
| coleção `user` | `users`: preserva `_id` (ObjectId como texto, `admin-N` como está) e o **hash BCrypt sem alteração** |
| coleção `accommodation` | `accommodation` e `accommodation_images` (ordem das imagens preservada) |
| coleção `role` | descartada: o tipo do usuário vem do campo `type` ou, na falta dele, do `roleName` do papel embutido |

Regras de transformação:

- **Administradores do seed** (`admin-1..4`) não têm `type`, `stats`, `cpf` nem `name`: viram `ROLE_ADMINISTRATOR`, `AVAILABLE`, com `cpf` e `name` nulos.
- `price` é lido como texto, `Decimal128` ou número (o Spring Data grava `BigDecimal` como texto) e vira `numeric(12,2)`. Mais de duas casas gera aviso de arredondamento.
- Datas são tratadas como UTC. Texto em branco vira `NULL`.
- Acomodação sem `stats` assume `AVAILABLE`. Acomodação cujo `hostId` não existe em nenhum usuário é gravada com `host_id` nulo e listada em `anfitrioesOrfaos`.
- **Reconciliação com as cópias que o `transacional` já tem** (gravadas por RabbitMQ): `UPSERT` por id, com o Mongo como fonte dos dados cadastrais. A exceção é o **status**: se a cópia no PostgreSQL está `BOOKING` ou `RENTED`, esse status é mantido (a reserva ativa pertence ao `transacional`) e o id aparece em `statusMantidosDoDestino`. Linhas que só existem no PostgreSQL não são tocadas e aparecem em `*SomenteNoDestino`.
- **Tudo ou nada:** a gravação é uma única transação. Erros estruturais (id ausente, tipo ou status desconhecido, valor inválido) e duplicidade de `email`, `userName` ou `cpf` (entre os dados do Mongo e as linhas que só existem no destino) **impedem qualquer gravação** e saem com código 2.
- O relatório nunca traz valores sensíveis (email, CPF, senha): só ids, nomes de campo e contagens.

## Pré-requisitos

- JDK 21 e Maven (`mvn -B package` gera `target/migracao-mongo.jar`).
- O esquema do `transacional` já aplicado (suba o `transacional` uma vez, ou rode o Flyway: `V1` e `V2`). O utilitário não cria tabelas.
- O `transacional` **parado** durante a carga final (nenhuma reserva nova entre a leitura e a gravação).

## Variáveis de ambiente

| Variável | Padrão | Descrição |
|---|---|---|
| `MONGODB_URI` | `mongodb://localhost:27017` | Conexão com o Mongo (somente leitura) |
| `MONGODB_DB` | `imovato` | Banco do Mongo |
| `PG_URL` | obrigatória | Ex.: `jdbc:postgresql://localhost:5432/transacional` |
| `PG_USER` | obrigatória | |
| `PG_PASSWORD` | obrigatória | |

## Comandos

```bash
java -jar target/migracao-mongo.jar migrar --simular --relatorio relatorio.json
java -jar target/migracao-mongo.jar migrar --relatorio relatorio.json
java -jar target/migracao-mongo.jar verificar
java -jar target/migracao-mongo.jar restricoes            # só confere
java -jar target/migracao-mongo.jar restricoes --aplicar  # confere e aplica
```

Códigos de saída: `0` sucesso, `1` falha inesperada (configuração, conexão), `2` problemas encontrados (erros de dados, verificação reprovada).

## Procedimento

1. **Ensaio em cópia.** Restaure uma cópia do Mongo e do PostgreSQL de produção em ambientes de ensaio e rode `migrar --simular`. Leia o relatório: `problemas` (erros e avisos), `divergenciasComAsCopiasDoDestino`, `anfitrioesOrfaos`, `usuariosSomenteNoDestino`.
2. **Corrija os dados** que geraram erro (duplicidade de email, username ou CPF; tipos inválidos) e repita a simulação até não haver erros.
3. `migrar` (sem `--simular`) e, em seguida, `verificar`. Todas as linhas devem sair `OK`.
4. **Login de teste por perfil (manual).** O utilitário não conhece as senhas. Suba o `transacional` apontando para o banco migrado e faça `POST /auth` com uma conta real de cada perfil (hóspede, anfitrião, administrador). Em seguida valide uma busca em `GET /accommodations/search` comparando com a do `cadastral`.
5. `restricoes` (sem `--aplicar`) mostra quais colunas ainda têm nulos. Só com todas as linhas `OK` rode `restricoes --aplicar`. Antes, confirme que o front **sempre envia** título, descrição, preço, tipo, cidade e estado: o `cadastral` nunca validava esses campos e, depois das restrições, a criação sem eles passa a falhar no banco.
6. **Virada:** repita 3 a 4 contra os dados congelados do Mongo (escrita parada no `cadastral`).

## Repetição em caso de falha

- O comando é **idempotente** (`UPSERT` por id; as imagens de cada acomodação são substituídas). Se a gravação falhar, a transação inteira é desfeita; corrija a causa e rode de novo.
- Se o `migrar` terminar com código 2, nada foi gravado.
- Nunca é preciso limpar o destino antes de repetir. Para recomeçar do zero em ambiente de ensaio, restaure a cópia do PostgreSQL.

## Verificações (`verificar`)

| Verificação | Falha quando |
|---|---|
| usuarios / acomodacoes ausentes no destino | algum id do Mongo não existe no PostgreSQL |
| hashes de senha diferentes | algum hash difere do original |
| tipos de usuario diferentes | `user_type` difere do tipo derivado do Mongo |
| soma dos precos | a soma de `price` do Mongo difere da do PostgreSQL |
| busca equivalente (disponiveis) | uma acomodação desativada no Mongo aparece disponível no PostgreSQL. Uma acomodação disponível no Mongo e `BOOKING`/`RENTED` no destino é a única diferença aceita |
| anfitrioes resolvidos | `host_id` não bate com o `hostId` do Mongo quando o anfitrião existe |
| referencia ... | há linhas órfãs (reserva, hóspede, convite, aluguel ou anfitrião sem a linha referenciada) |

## Restrições `NOT NULL` (`restricoes`)

Aplica `NOT NULL` em `accommodation.{title, description, price, type, city, state, host_id}` e `users.{user_name, password}`, **somente** se nenhuma dessas colunas tiver nulo. A TechSpec chamava isso de `V3__restricoes.sql`; ficou como comando do utilitário, e não como migration do Flyway, porque ela só pode rodar depois da carga e depende do estado dos dados (um `V3` automático quebraria a subida do `transacional` em qualquer banco com nulos). É idempotente.

## Testes

```bash
mvn -B verify   # unidade + integração (Testcontainers: precisa de Docker) e cobertura mínima de 80%
```

Os testes de integração usam MongoDB e PostgreSQL reais e aplicam as migrations do `transacional` (`../../src/main/resources/db/migration`).
