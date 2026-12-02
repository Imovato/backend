# Tarefa 6.0: Busca de acomodações

## Visão geral

Reimplementar a busca com filtros, que hoje usa `MongoTemplate` e filtra preço em memória, como `Specification` JPA, preservando as regras observáveis.

<skills>
### Conformidade com skills

O projeto não tem `.agents/skills`. Nenhuma skill técnica se aplica.
</skills>

<rules>
### Conformidade com o AGENTS.md e as rules

Li `.claude/AGENTS.md` e as rules em `.claude/rules/`. Relevantes: `Optional` e coleções (nunca `null`, retornar lista vazia), streams sem efeitos colaterais, métodos curtos, constantes para nomes de campos. Desvio D1: convenção atual do `transacional`.
</rules>

<requirements>
- RF14: `GET /accommodations/search` público, sempre com `status = AVAILABLE`.
- Filtros opcionais: `city`, `state`, `neighborhood` (igualdade, ignorados se em branco), `priceMin`/`priceMax` (inclusivos, no banco), `price` (alias legado de `priceMax`), `accommodationType` (maiúsculas; inválido devolve `200 []`), `maxOccupancyMin` (`>=`), `allowsPets`, `allowsChildren`, `isSharedHosting`.
- Ordenação por `id` para resultado estável.
- O filtro de preço volta para a consulta; o teste de regressão do commit `6bc9121` ("corrigindo filtro de preço máximo") continua valendo.
- Índices de busca criados na migration da tarefa 2.0.
</requirements>

## Subtarefas

- [x] 6.1 Criar `AccommodationFilterDto` e `AccommodationSpecs` (`repository/specification`)
- [x] 6.2 Implementar `findByFilters` no `AccommodationServiceImpl` usando `JpaSpecificationExecutor`
- [x] 6.3 Adicionar `GET /accommodations/search` ao `AccommodationResource` com alias `price` e tipo inválido
- [x] 6.4 Portar `AccommodationServiceFilterTest` e `AccommodationRepositoryFilterTest` para JPA
- [x] 6.5 Teste de integração com combinação de todos os filtros

## Detalhes de implementação

Ver `techspec.md`: `GET /accommodations/search` (parâmetros e regras), "Modelos de dados" (índices) e "Sequenciamento do desenvolvimento" (item 5).

## Critérios de aceitação relacionados

- CA-10

## Testes da tarefa

### Testes de unidade

- [x] TU-15 — `deveFiltrarPorPrecoMinimoEMaximoInclusive` e demais filtros
- [x] TU-16 — `deveUsarParametroPriceComoPrecoMaximo`, `deveRetornarListaVaziaParaTipoInvalido`

### Testes de integração

- [x] TI-09 — `buscaCombinandoTodosOsFiltros`

## Arquivos relevantes

- `transacional/src/main/java/com/example/rent/repository/specification/AccommodationSpecs.java` (novo)
- `transacional/src/main/java/com/example/rent/dto/AccommodationFilterDto.java` (novo)
- `transacional/src/main/java/com/example/rent/service/impl/AccommodationServiceImpl.java`
- `transacional/src/main/java/com/example/rent/resources/AccommodationResource.java`
- `cadastral/src/main/java/com/unipampa/crud/repository/impl/AccommodationRepositoryImpl.java`, `service/impl/AccommodationServiceImpl.java` (origem)
- `cadastral/src/test/java/com/unipampa/crud/service/impl/AccommodationServiceFilterTest.java`, `repository/AccommodationRepositoryFilterTest.java` (origem dos testes)

## Resultado

- `GET /accommodations/search` com `AccommodationSearchRequest` (entrada, com o alias `price` e a conversão do tipo), `AccommodationFilterDto`, `AccommodationSpecs` (todos os filtros no SQL, sempre com `status = AVAILABLE`), `findByFilters` no serviço (ordenado por `id`) e `@EntityGraph` em `imagesUrls` no repositório, para a lista de imagens não gerar uma consulta por acomodação.
- `mvn verify`: 141 testes verdes (1 ignorado, o do token real). Em HTTP real, a coleção de contrato inteira passa contra o `transacional`: **53 de 53 verificações**, com os desvios D7, D8 e D11 aceitos.
- Como o filtro agora é SQL, TU-15 não é um teste de unidade: a lógica só pode ser exercitada contra o banco. TU-15 e TI-09 foram cobertos por `BuscaAcomodacoesIntegracaoTeste` (7 cenários: disponibilidade, preço inclusivo, preço ausente, alias, tipo, capacidade, cidade, booleanos, combinação, ordem e imagens). TU-16 está em `AccommodationSearchRequestTeste` (6 testes) e `BuscaAcomodacoesResourceTeste` (3). A regra de preço não depende mais de filtro em memória (o ponto do commit `6bc9121`): acomodação sem preço some quando há filtro de preço e aparece quando não há.
- Comportamento mantido do `cadastral`: tipo inválido devolve `200 []`; `allowsChildren=true` só encontra acomodações que tenham esse campo verdadeiro (a criação nunca o define, então fica vazio na prática).
- Uma ressalva do MockMvc: `get("/x?city=Porto%20Alegre")` codifica duas vezes; os testes usam valores sem espaço. Em HTTP real o espaço funciona normalmente.
