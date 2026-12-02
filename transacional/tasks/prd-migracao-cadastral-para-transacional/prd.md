# Documento de Requisitos do Produto (PRD)

## Visão geral

O Imovato opera hoje com dois serviços de negócio: o **cadastral** (usuários, login, acomodações e imagens) e o **transacional** (reservas, convites para dividir o aluguel, check-in e cancelamento). Eles dependem um do outro para o fluxo de reserva. O transacional guarda uma cópia reduzida dos dados do cadastral e o consulta por HTTP. O status de disponibilidade da acomodação volta ao cadastral de forma assíncrona. Se o cadastral estiver fora do ar ou uma mensagem se perder, uma acomodação reservada pode continuar aparecendo como disponível na busca.

Esta iniciativa consolida os dois em **um único serviço, o transacional**, que passa a oferecer todos os endpoints e regras de negócio do cadastral. Os dados de usuários e acomodações passam a viver no mesmo banco das reservas. O valor entregue é consistência na disponibilidade das acomodações, menos custo operacional (um serviço e um banco a menos) e menos código duplicado. Para o front-end e para os usuários finais, nada deve mudar.

A análise técnica que originou este PRD está em `docs/analise-migracao-cadastral-para-transacional.md`.

## Objetivos

- **Paridade funcional:** 100% dos endpoints do cadastral (15) disponíveis no transacional com o mesmo caminho, método, permissões, códigos de status e campos de resposta. Meta: zero alterações necessárias no front-end.
- **Consistência de disponibilidade:** a acomodação reservada ou cancelada reflete o novo status imediatamente na busca. Meta: 0 divergências entre reservas ativas e status da acomodação após a virada.
- **Sem perda de dados:** 100% dos usuários e acomodações migrados, com ids, senhas e relacionamentos preservados. Meta: todo login de teste funciona com a senha original e toda reserva existente continua ligada à sua acomodação e ao seu usuário.
- **Continuidade de sessão:** tokens emitidos antes da virada continuam válidos até expirarem (validade de 4 horas).
- **Simplificação operacional:** ao final, sistema em produção com um serviço de negócio e um banco de dados de aplicação; cadastral e MongoDB desativados.
- **Janela de virada curta:** indisponibilidade planejada de poucos minutos, comunicada previamente.

## Histórias de usuário

**Hóspede**
- US1: Como hóspede, quero me cadastrar e entrar com meu email e senha para reservar acomodações.
- US2: Como hóspede, quero buscar acomodações disponíveis por cidade, preço, tipo, capacidade e outros filtros para encontrar a que atende meu grupo.
- US3: Como hóspede, quero que uma acomodação já reservada deixe de aparecer como disponível para não perder tempo nem fazer reserva duplicada.
- US4: Como hóspede, quero continuar logado após a mudança, sem precisar entrar de novo, para não ser interrompido.
- US5: Como hóspede, quero consultar e atualizar meu perfil, ou desativar minha conta.

**Anfitrião**
- US6: Como anfitrião, quero cadastrar, editar e desativar minhas acomodações com fotos para anunciá-las.
- US7: Como anfitrião, quero que só eu (ou um administrador) possa alterar minhas acomodações.
- US8: Como anfitrião, quero que o status da minha acomodação mude sozinho quando houver reserva ou cancelamento.

**Administrador**
- US9: Como administrador, quero listar usuários e gerenciar qualquer usuário ou acomodação para fazer a moderação.
- US10: Como administrador, quero que as contas de administrador existam desde a primeira inicialização do sistema.

**Equipe técnica**
- US11: Como responsável pela operação, quero manter um só serviço e um só banco para reduzir custo e risco.
- US12: Como responsável pela operação, quero voltar ao sistema antigo se a virada falhar para não ficar com o sistema fora do ar.

**Casos de borda**
- US13: Como usuário, quero receber os mesmos erros de hoje (email, CPF ou nome de usuário já cadastrados; tentativa de criar administrador; acomodação não encontrada; acesso negado) para que o front continue tratando as mensagens corretamente.

## Principais funcionalidades

### F1. Autenticação
Login por email e senha com emissão de token de sessão. Existe hoje no cadastral e é necessário para todo o restante.
- RF1: `POST /auth` autentica por email e senha e retorna o token e o id do usuário; qualquer falha retorna 401.
- RF2: O token tem validade de 4 horas e é aceito pelo mesmo conjunto de endpoints protegidos.
- RF3: Tokens emitidos pelo cadastral antes da virada são aceitos pelo transacional.

### F2. Gestão de usuários
- RF4: `POST /users` cadastra usuário com perfil hóspede ou anfitrião, aberto ao público. Rejeita username, email ou CPF já usados e rejeita o perfil administrador.
- RF5: `GET /users` lista usuários com paginação, restrito a administradores.
- RF6: `GET /users/{id}` e `GET /users/email/{email}` retornam o usuário a perfis autenticados; o primeiro só ao próprio usuário ou a um administrador.
- RF7: `PUT /users/{id}` atualiza dados sem permitir troca de perfil; só o dono ou administrador.
- RF8: `DELETE /users/{id}` desativa o usuário (sem apagar o registro); só o dono ou administrador.
- RF9: Administradores iniciais (4) e perfis são criados na primeira inicialização, sem duplicar nas seguintes.

### F3. Gestão de acomodações
- RF10: `POST /accommodations` cria acomodação com dados e imagens; restrito a anfitrião e administrador. O anfitrião é o usuário logado e o status inicial é disponível. Uma casa com o mesmo CEP e número já cadastrados é rejeitada.
- RF11: `PUT /accommodations/{id}` edita dados e opcionalmente as imagens; só o anfitrião dono ou administrador.
- RF12: `DELETE /accommodations/{id}` desativa a acomodação; só o dono ou administrador.
- RF13: `GET /accommodations` e `GET /accommodations/{id}` são públicos.
- RF14: `GET /accommodations/search` é público, só retorna acomodações disponíveis e aceita filtros opcionais: cidade, estado, bairro, faixa de preço (mínimo e máximo, mais o parâmetro legado `price` como máximo), tipo, capacidade mínima, aceita animais, aceita crianças, hospedagem compartilhada. Tipo inválido retorna lista vazia.
- RF15: `POST /images` envia imagens ao serviço de armazenamento externo e devolve as URLs.

### F4. Reservas com disponibilidade consistente
- RF16: Criar e cancelar reserva (inclusive o cancelamento automático agendado) atualiza o status da acomodação no mesmo passo, sem depender de mensagens entre serviços.
- RF17: Duas reservas simultâneas da mesma acomodação nunca são ambas aceitas.
- RF18: Pagamento, check-in, convites para dividir o aluguel e contagem de convidados continuam funcionando como hoje, lendo dados de acomodação e usuário do próprio serviço.
- RF19: Se a acomodação ou o usuário de uma reserva não existir, o sistema responde com erro claro de "não encontrado" em vez de falhar silenciosamente.

### F5. Migração e desativação
- RF20: Todos os usuários e acomodações existentes são carregados no banco do transacional preservando ids e hashes de senha. Contas administradoras iniciais, que não têm CPF, nome ou perfil preenchidos no sistema atual, também são migradas.
- RF21: Divergências entre os dados do cadastral e as cópias já existentes no transacional são reconciliadas antes da virada.
- RF22: Ao final, o cadastral, o MongoDB e a troca de mensagens entre os dois serviços são removidos do ambiente.

## Critérios de aceitação

- CA-01 (RF1, US1): Dado um usuário cadastrado, quando faz `POST /auth` com email e senha corretos, então recebe 200 com token e id; com senha errada ou email inexistente recebe 401.
- CA-02 (RF3, US4): Dado um token emitido pelo cadastral antes da virada e ainda não expirado, quando é usado em qualquer endpoint protegido do transacional, então a requisição é aceita.
- CA-03 (RF4, US13): Dado que o email, CPF ou username já existem, quando se tenta cadastrar, então o cadastro é rejeitado com a mesma mensagem de hoje; dado perfil administrador, o cadastro é rejeitado.
- CA-04 (RF4): Dado um cadastro válido de hóspede, quando enviado, então retorna 201 sem corpo e o usuário consegue fazer login em seguida.
- CA-05 (RF5, RF6, RF7, RF8, US9): Dado um hóspede comum, quando tenta listar usuários, então é negado; dado o dono do perfil ou um administrador, quando consulta, atualiza ou desativa, então a operação é permitida; dado outro usuário, é negada.
- CA-06 (RF7): Dado um usuário hóspede, quando tenta trocar seu perfil para anfitrião via atualização, então a requisição é negada.
- CA-07 (RF10, US6): Dado um anfitrião autenticado, quando cria uma acomodação com dados válidos e imagens, então recebe 201 com o local do recurso, ela fica disponível e o anfitrião é o usuário logado.
- CA-08 (RF10): Dada uma casa com mesmo CEP e número já cadastrados, quando se tenta cadastrar outra, então é rejeitada.
- CA-09 (RF11, RF12, US7): Dado um anfitrião que não é dono da acomodação e não é administrador, quando tenta editá-la ou desativá-la, então a ação é negada; dado o dono ou administrador, a ação é permitida, e a desativação retorna 204.
- CA-10 (RF13, RF14, US2): Dada uma busca com qualquer combinação de filtros, quando executada sem login, então retorna apenas acomodações disponíveis que atendem a todos os filtros informados, incluindo os limites de preço mínimo e máximo; sem filtros, retorna todas as disponíveis.
- CA-11 (RF16, US3, US8): Dada uma acomodação disponível, quando uma reserva é criada, então ela deixa de aparecer na busca imediatamente; quando a reserva é cancelada (manual ou agendada), então volta a aparecer.
- CA-12 (RF17): Dadas duas tentativas simultâneas de reservar a mesma acomodação, quando processadas, então apenas uma é aceita.
- CA-13 (RF18): Dado o fluxo reservar, pagar, fazer check-in e cancelar, e o fluxo de convidar e responder convite, quando executados, então produzem os mesmos resultados de antes da migração.
- CA-14 (RF19): Dada uma reserva ou convite que aponta para acomodação inexistente, quando processada, então retorna erro "não encontrado" explícito.
- CA-15 (RF9, US10): Dado um banco novo, quando o serviço inicia, então existem os perfis e os 4 administradores; dado um banco já populado, uma nova inicialização não cria duplicatas.
- CA-16 (RF20, objetivos): Dada a migração executada em cópia dos dados reais, quando concluída, então as contagens de usuários e acomodações batem com a origem, todo login de teste de cada perfil funciona com a senha original e toda reserva existente referencia uma acomodação e um usuário válidos.
- CA-17 (RF21): Dadas divergências entre o cadastral e o transacional antes da virada, quando a reconciliação termina, então existe um relatório de divergências e nenhuma pendente.
- CA-18 (Objetivo de paridade): Dado o conjunto de testes de contrato dos 15 endpoints, quando executado contra o transacional, então todos passam com o mesmo resultado obtido contra o cadastral antes da migração.
- CA-19 (RF22, US11): Dado o ambiente final, quando o sistema é iniciado, então funciona sem o cadastral, sem MongoDB e sem a troca de mensagens entre os serviços.
- CA-20 (US12): Dada uma falha detectada após a virada, quando se decide reverter, então o sistema volta a operar apontando para o cadastral e o MongoDB, que permanecem intactos e parados por pelo menos um ciclo de release após a virada.

## Experiência do usuário

- **Perfis:** hóspede, anfitrião e administrador, os mesmos de hoje. Visitantes sem login podem navegar e buscar acomodações.
- **Fluxos principais:** cadastro e login; busca e visualização de acomodações; criação e edição de anúncio com fotos; reserva, pagamento, check-in e cancelamento; convite de amigos para dividir o aluguel.
- **Impacto esperado para o usuário final:** nenhum, exceto uma janela curta de indisponibilidade na virada, anunciada com antecedência. Os usuários não precisam entrar de novo nem refazer nenhuma ação.
- **Mensagens de erro:** textos e códigos de status mantidos como estão hoje, para o front continuar exibindo as mensagens existentes.
- **UI/Acessibilidade:** sem alteração de interface. O front-end está em outro repositório e não faz parte deste trabalho.

## Restrições técnicas de alto nível

- **Banco único:** os dados de usuários e acomodações passam a ficar no banco relacional do transacional (PostgreSQL). O MongoDB é desativado ao final.
- **Compatibilidade de contrato:** mesmos caminhos, métodos, permissões, códigos de status e nomes de campos JSON dos endpoints migrados.
- **Autenticação:** o segredo e o formato dos tokens atuais são mantidos para que as sessões abertas continuem válidas.
- **Armazenamento de imagens:** continua no serviço externo atual (Cloudinary); as URLs já gravadas não mudam.
- **Dados sensíveis:** CPF, email e hashes de senha são dados pessoais; a carga de migração deve ser executada em ambiente controlado, sem expor esses dados em logs ou arquivos soltos. Os segredos não ficam no repositório.
- **Janela de virada:** parada curta e planejada (minutos), com escrita congelada no sistema antigo. Zero downtime está fora do escopo.
- **Reversibilidade:** o cadastral e o MongoDB permanecem intactos e parados por ao menos um ciclo de release após a virada.
- **Desempenho:** a busca de acomodações não pode ficar mais lenta do que a atual para o volume existente.
- **Qualidade:** testes existentes dos dois serviços e os testes de contrato precisam passar antes da virada.

## Fora do escopo

- **Correções de segurança já identificadas** (hash de senha devolvido nas respostas de usuário e consulta por email sem checar quem é o dono do perfil). A migração mantém o comportamento atual; as correções ficam para um trabalho separado, mas **permanecem como risco conhecido e devem ser registradas**.
- Novas funcionalidades ou mudanças de contrato da API.
- Alterações no front-end.
- Troca do provedor de imagens.
- Estratégia de zero downtime (dupla escrita temporária entre os bancos).
- Script de rollback com sincronização inversa (do novo banco para o MongoDB). O rollback é feito voltando ao sistema antigo, e as escritas feitas após a virada seriam perdidas.
- Endpoint de leitura de imagens salvas em disco local (`/accommodations/images/{id}/{filename}`), considerado legado desde o uso do Cloudinary; sua remoção depende de confirmar que nenhuma URL antiga o utiliza.
- Refatoração ampla das regras de reserva que já existem no transacional.
- Reorganização de pacotes, nomes de projeto ou decisões de gateway e discovery.

## Dependências e premissas

- **Premissa:** o gateway e o discovery não são requisito para a virada; falta confirmar como o front acessa os serviços hoje (porta direta, gateway ou outro proxy).
- **Premissa:** o front não usa mais o endpoint de imagens em disco. A confirmar com o time do front.
- **Premissa:** a perda das escritas feitas após a virada, em caso de rollback, é aceitável.
- **Dependência:** acesso ao MongoDB e ao PostgreSQL de produção para ensaiar a migração em cópia dos dados reais.
- **Dependência:** variáveis de ambiente dos administradores iniciais e do Cloudinary disponíveis no ambiente do transacional.
- **Próximo passo do fluxo:** TechSpec (`criar-techspec`), que detalha schema, estratégia de bloqueio de concorrência, plano de migração em fases e gerenciamento das mudanças no código.
