# Dados de demonstração

O script `deploy/seed-demo-data.sh` cria uma base fictícia para testar moradia compartilhada. Ele inclui dois imóveis para cada um dos dez campi da UNIPAMPA: Alegrete, Bagé, Caçapava do Sul, Dom Pedrito, Itaqui, Jaguarão, Santana do Livramento, São Borja, São Gabriel e Uruguaiana.

Os imóveis variam entre quartos individuais, repúblicas e apartamentos para dividir, com preço mensal, quantidade de quartos, banheiros, ocupação máxima, aceitação de pets e descrição de convivência. Endereços, pessoas e ofertas são fictícios.

## Executar

Local:

```bash
BASE_URL=http://localhost bash deploy/seed-demo-data.sh
```

AWS, a partir da EC2:

```bash
BASE_URL=http://SEU_ELASTIC_IP bash deploy/seed-demo-data.sh
```

O script registra ou reutiliza as contas de demonstração, autentica o host e cria os imóveis pela API. As contas padrão são:

- host: `demo.host@imovato.local` / `ImovatoDemoHost2026!`
- guest: `demo.guest@imovato.local` / `ImovatoDemoGuest2026!`

Essas senhas são públicas e servem somente para desenvolvimento. Altere-as com `HOST_EMAIL`, `HOST_PASSWORD`, `GUEST_EMAIL` e `GUEST_PASSWORD` quando necessário.

O seed é idempotente por título: se o imóvel já existir, ele não é duplicado. Também remove os dois imóveis genéricos da versão anterior.

## Organização do banco

O banco PostgreSQL usado no MVP é `transacional`. Os serviços usam schemas separados:

- `cadastral`: usuários, papéis e imóveis;
- `transacional`: dados próprios das operações transacionais.

Em um banco novo, crie os schemas antes de subir os serviços ou use o SQL de `docker/postgres/init` no ambiente local.
