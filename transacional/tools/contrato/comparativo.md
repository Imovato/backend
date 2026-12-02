# Contrato: cadastral × transacional

Baseline: `cadastral` (53 verificações, 0 falhas). Alvo: `transacional` (53 verificações, 0 falhas).

| Situação | Quantidade |
|---|---|
| IGUAL | 43 |
| DESVIO ACEITO | 10 |
| DIVERGÊNCIA | 0 |
| FALHA | 0 |
| AUSENTE | 0 |

## Desvios aceitos (TechSpec: D7, D8, D11)

| Verificação | CA | cadastral → transacional |
|---|---|---|
| POST /users email duplicado | CA-03 | 401 → 400 (D8) |
| POST /users username duplicado | CA-03 | 401 → 400 (D8) |
| POST /users CPF duplicado | CA-03 | 401 → 400 (D8) |
| POST /users tipo administrador | CA-03 | 401 → 400 (D8) |
| GET /users/{id} inexistente | CA-05 | 401 → 404 (D8) |
| POST /accommodations casa duplicada | CA-08 | 401 → 400 (D8) |
| PUT /accommodations/{id} de outro anfitrião | CA-09 | 401 → 403 (D8) |
| PUT /accommodations/{id} de casa sem mudar o endereço | CA-09 | 401 → 200 (D11) |
| PUT /accommodations/{id} sem imagens | CA-09 | 200 → 200 (D7) |
| DELETE /accommodations/{id} de outro anfitrião | CA-09 | 401 → 403 (D8) |

Nenhuma divergência inesperada.
