# Tarefa 5.0: Acomodações e imagens

## Visão geral

Portar o cadastro, a edição, a desativação e a consulta de acomodações, com envio de imagens ao Cloudinary e a regra de casa duplicada.

<skills>
### Conformidade com skills

O projeto não tem `.agents/skills`. Nenhuma skill técnica se aplica.
</skills>

<rules>
### Conformidade com o AGENTS.md e as rules

Li `.claude/AGENTS.md` e as rules em `.claude/rules/`. Relevantes: métodos ≤30 linhas e no máximo três parâmetros (o `save(accommodation, images)` e o parser do `dados` devem respeitar isso), sem comentários, constantes para as mensagens, `CLOUDINARY_URL` por variável de ambiente. Desvio D1: convenção atual do `transacional`.
</rules>

<requirements>
- RF10: `POST /accommodations` multipart (`dados` + `images`); ADMIN ou HOST; `hostId` = usuário logado, `status=AVAILABLE`; casa com mesmo CEP e número é rejeitada (validação em código e índice único parcial); 201 com `Location`.
- RF11: `PUT /accommodations/{id}` (a validação de casa duplicada ignora o próprio id, D11); só dono ou ADMIN; `images` opcional; **sem `images` as imagens existentes são mantidas** (D7); 404 e 400 com `ErrorResponse`.
- RF12: `DELETE /accommodations/{id}`; só dono ou ADMIN; soft delete com `status=UNAVAILABLE`; 204; 404 com a mensagem de exclusão.
- RF13 (parte): `GET /accommodations` (todas, inclusive indisponíveis) e `GET /accommodations/{id}` públicos.
- RF15: `POST /images` autenticado, devolve as URLs; lista vazia gera 400.
- `AccommodationFormParser` único para POST e PUT: trim, remoção de aspas e escapes, `accommodationType` em maiúsculas.
- Novos ids em UUID; ids existentes preservados (D6).
- O contrato JSON de `AccommodationDto` não expõe `hostId` nem `stats`.
- Limite multipart de 10MB por arquivo e por requisição.
</requirements>

## Subtarefas

- [x] 5.1 Adicionar `cloudinary-http44` e MapStruct (se ausente) ao `pom.xml`; criar `CloudinaryConfig`
- [x] 5.2 Criar `ImageService` e `ImageResource`
- [x] 5.3 Criar `AccommodationRequestDto`, `AccommodationDto` (substitui `AccommodationDetailsDto` na resposta) e `AccommodationMapper`
- [x] 5.4 Criar `AccommodationFormParser`
- [x] 5.5 Ampliar `AccommodationService`/`AccommodationServiceImpl` (save, update preservando imagens, soft delete, autorização)
- [x] 5.6 Criar `ValidationsRegisterAccommodation` e `ValidateAccommodationRegistered`
- [x] 5.7 Criar `AccommodationResource` (sem o endpoint de imagem em disco)
- [x] 5.8 Portar e adaptar `AccommodationServiceImplTest`, `AccommodationResourceTest`, `ValidateAccommodationRegisteredTest`, `FileUploadUtilTest` (descartar o que testa código morto)
- [x] 5.9 Testes de integração listados abaixo

## Detalhes de implementação

Ver `techspec.md`: `AccommodationDto`, "Endpoints da API" (`POST|PUT|DELETE /accommodations`, `GET`), `POST /images`, D6, D7, D9.

## Critérios de aceitação relacionados

- CA-07
- CA-08
- CA-09

## Testes da tarefa

### Testes de unidade

- [x] TU-10 — `deveCriarAcomodacaoDisponivelComAnfitriaoLogado`
- [x] TU-11 — `deveRejeitarCasaComMesmoCepENumero`, `devePermitirApartamentoNoMesmoEndereco`
- [x] TU-12 — `deveNegarEdicaoDeAcomodacaoDeOutroAnfitriao`, `devePermitirAdministrador`
- [x] TU-13 — `deveManterImagensQuandoAtualizacaoNaoEnviarArquivos`
- [x] TU-14 — `deveConverterTipoDeAcomodacaoParaMaiusculas`, `deveTratarJsonComAspasEEscapes`
- [x] TU-24 — `deveMapearEntidadeParaDtoSemHostIdENemStats`

### Testes de integração

- [x] TI-06 — `criarAcomodacaoRetorna201ComLocation` (Cloudinary mockado)
- [x] TI-07 — `indiceUnicoImpedeCasaDuplicada`
- [x] TI-08 — `edicaoEExclusaoRespeitamDono`

## Arquivos relevantes

- `transacional/src/main/java/com/example/rent/resources/AccommodationResource.java`, `ImageResource.java` (novos)
- `transacional/src/main/java/com/example/rent/service/impl/AccommodationServiceImpl.java`, `service/AccommodationService.java`, `service/ImageService.java` (novo)
- `transacional/src/main/java/com/example/rent/mapper/AccommodationMapper.java` (novo)
- `transacional/src/main/java/com/example/rent/utils/AccommodationFormParser.java` (novo)
- `transacional/src/main/java/com/example/rent/validations/accommodation/*` (novo)
- `transacional/src/main/java/com/example/rent/config/CloudinaryConfig.java` (novo)
- `cadastral/src/main/java/com/unipampa/crud/resources/AccommodationResource.java`, `ImageResource.java`, `service/impl/AccommodationServiceImpl.java`, `service/ImageService.java`, `mappers/AccommodationMapper.java`, `config/CloudinaryConfig.java` (origem)
- `cadastral/src/test/java/com/unipampa/crud/**` (origem dos testes)

## Resultado

- `AccommodationResource` (POST, PUT, DELETE, GET lista e por id), `ImageResource` (`POST /images`), `AccommodationServiceImpl` ampliado, `ImageService` e `CloudinaryConfig`, `AccommodationFormParser`, `AccommodationMapper`, `AccommodationRequestDto`, `AccommodationResponseDto`, `ValidationsRegisterAccommodation` e `ValidateAccommodationRegistered`. A busca fica para a tarefa 6.0.
- `mvn verify`: 124 testes verdes (1 ignorado, o do token real). Em HTTP real (Postgres isolado, stub do Cloudinary e o `transacional` na porta 3030), a coleção de contrato passou em 41 de 53 verificações; as 12 restantes são todas de `/accommodations/search` (tarefa 6.0).
- Decisões e desvios:
  - A resposta se chama `AccommodationResponseDto` (e não `AccommodationDto`, como na TechSpec), porque `AccommodationDto` ainda é o DTO de mensagem do RabbitMQ até a tarefa 7.0 removê-lo.
  - **D11 refinado:** a coleção mostrou que ignorar só o próprio id não basta. A regra do `cadastral` conta qualquer tipo de acomodação no mesmo CEP e número, então uma casa que divide o endereço com um apartamento continuaria bloqueada. Agora a duplicidade só é reavaliada na edição se o endereço mudou (e, se mudou, outra acomodação com o mesmo CEP e número ainda barra, com a mensagem original).
  - Imagens de uma acomodação só são apagadas quando a edição envia novos arquivos (D7). O `imageCount` passou a ser gravado (no `cadastral` ficava em 0; a resposta já usava o tamanho da lista).
  - `dados` inválido ou tipo desconhecido responde 400 (`IllegalArgumentException` → 400); no `cadastral` virava 401. O parser ignora campos desconhecidos (o `cadastral` rejeitava).
  - Erros de upload ou de gravação na edição continuam virando o 400 genérico "Erro ao atualizar a acomodação...", agora com a causa registrada em log.
  - `CLOUDINARY_URL` tem valor padrão `cloudinary://local:local@local` para o app subir sem a variável (o upload falha só quando é usado); o limite multipart de 10MB foi para o `application.yml` base; `.env.example` ganhou `CLOUDINARY_URL`.
  - Novos ids de acomodação são UUID (D6). `hostId` referencia `users(id)`: um token de usuário que ainda não existe na tabela `users` gera erro de integridade, o que só se resolve com a migração da tarefa 8.0.
  - Os testes do `cadastral` eram acoplados ao Mongo, então foram reescritos para o novo código em vez de portados; o `FileUploadUtilTest` foi descartado junto com o código morto de gravação em disco, e o endpoint `GET /accommodations/images/{id}/{filename}` não foi migrado.
  - Segue igual ao `cadastral`: `allowsChildren` não é recebido na criação nem na edição (fica sempre falso).
