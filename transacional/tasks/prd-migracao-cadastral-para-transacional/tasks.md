# Resumo das tarefas de implementação de migração do cadastral para o transacional

PRD: [`prd.md`](./prd.md) · TechSpec: [`techspec.md`](./techspec.md)

## Tarefas

- [x] 1.0 Congelar o contrato do cadastral e preparar a base de testes
- [x] 2.0 Flyway, schema e entidades ampliadas
- [x] 3.0 Autenticação e JWT
- [x] 4.0 Usuários e seed de administradores
- [x] 5.0 Acomodações e imagens
- [x] 6.0 Busca de acomodações
- [x] 7.0 Reservas sem fila
- [x] 8.0 Utilitário de migração de dados Mongo para Postgres
- [ ] 9.0 Infra, virada e desativação do cadastral (9.1 a 9.8 concluídas e virada aplicada na stack local; falta a 9.9, só depois de um ciclo de release)

## Dependências

| Tarefa | Depende de |
|---|---|
| 1.0 | — |
| 2.0 | 1.0 |
| 3.0 | 2.0 |
| 4.0 | 3.0 |
| 5.0 | 4.0 |
| 6.0 | 5.0 |
| 7.0 | 5.0, 6.0 |
| 8.0 | 4.0, 5.0 |
| 9.0 | 7.0, 8.0 |

## Cobertura de critérios de aceitação

| CA | Tarefa(s) |
|---|---|
| CA-01, CA-02 | 3.0 |
| CA-03, CA-04, CA-05, CA-06, CA-15 | 4.0 |
| CA-07, CA-08, CA-09 | 5.0 |
| CA-10 | 6.0 |
| CA-11, CA-12, CA-13, CA-14 | 7.0 |
| CA-16, CA-17 | 8.0 |
| CA-18 | 1.0 (base), 9.0 (final) |
| CA-19 | 2.0, 7.0, 9.0 |
| CA-20 | 9.0 |

## Cobertura de casos de teste da TechSpec

| Casos | Tarefa |
|---|---|
| E2E-01 (base) | 1.0 |
| TI-15 | 2.0 |
| TU-01 a TU-03, TI-01, TI-02 | 3.0 |
| TU-04 a TU-09, TU-23, TI-03 a TI-05, TI-14 | 4.0 |
| TU-10 a TU-14, TU-24, TI-06 a TI-08 | 5.0 |
| TU-15, TU-16, TI-09 | 6.0 |
| TU-17 a TU-22, TI-10 a TI-13, TI-16 | 7.0 |
| E2E-02 | 8.0 |
| E2E-01 (final), E2E-03 | 9.0 |
