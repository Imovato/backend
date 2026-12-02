import { writeFileSync } from "node:fs";

const [base, alvo = "cadastral"] = process.argv.slice(2);
const emailAdmin = process.env.ADMIN1_EMAIL;
const senhaAdmin = process.env.ADMIN1_PASSWORD;

if (!base || !["cadastral", "transacional"].includes(alvo) || !emailAdmin || !senhaAdmin) {
  console.error("uso: ADMIN1_EMAIL=... ADMIN1_PASSWORD=... node contrato.mjs <baseUrl> [cadastral|transacional]");
  process.exit(2);
}

const sufixo = Date.now().toString(36);
const resultados = [];
const PNG = Uint8Array.from(Buffer.from("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==", "base64"));

async function chamar(metodo, caminho, { token, json, form } = {}) {
  const cabecalhos = {};
  if (token) cabecalhos.Authorization = `Bearer ${token}`;
  if (json) cabecalhos["Content-Type"] = "application/json";
  const resposta = await fetch(base + caminho, {
    method: metodo,
    headers: cabecalhos,
    body: json ? JSON.stringify(json) : form,
    redirect: "manual",
  });
  const texto = await resposta.text();
  let corpo = null;
  try { corpo = JSON.parse(texto); } catch { corpo = null; }
  return { status: resposta.status, texto, corpo, location: resposta.headers.get("location") };
}

function formulario(dados, quantidadeImagens) {
  const form = new FormData();
  form.append("dados", JSON.stringify(dados));
  for (let i = 0; i < quantidadeImagens; i++) {
    form.append("images", new Blob([PNG], { type: "image/jpeg" }), `imagem${i}.jpg`);
  }
  return form;
}

function divergencias(resposta, esperado) {
  const falhas = [];
  if (esperado.status !== undefined && resposta.status !== esperado.status) {
    falhas.push(`status ${resposta.status} (esperado ${esperado.status})`);
  }
  if (esperado.vazio && resposta.texto !== "") falhas.push("corpo deveria ser vazio");
  const corpo = resposta.corpo;
  for (const campo of esperado.campos ?? []) {
    if (corpo === null || typeof corpo !== "object" || !(campo in corpo)) falhas.push(`campo ausente: ${campo}`);
  }
  for (const campo of esperado.semCampos ?? []) {
    if (corpo !== null && typeof corpo === "object" && campo in corpo) falhas.push(`campo indevido: ${campo}`);
  }
  if (esperado.mensagem !== undefined && corpo?.message !== esperado.mensagem) {
    falhas.push(`message "${corpo?.message}" (esperado "${esperado.mensagem}")`);
  }
  if (esperado.texto !== undefined && resposta.texto !== esperado.texto) {
    falhas.push(`texto "${resposta.texto}" (esperado "${esperado.texto}")`);
  }
  if (esperado.ids !== undefined) {
    const obtidos = Array.isArray(corpo) ? corpo.map((item) => item.id).sort() : null;
    if (JSON.stringify(obtidos) !== JSON.stringify([...esperado.ids].sort())) falhas.push(`ids ${JSON.stringify(obtidos)}`);
  }
  if (esperado.contem !== undefined) {
    const obtidos = Array.isArray(corpo) ? corpo.map((item) => item.id) : [];
    for (const id of esperado.contem) if (!obtidos.includes(id)) falhas.push(`lista sem ${id}`);
  }
  if (esperado.imagens !== undefined && corpo?.imagesUrls?.length !== esperado.imagens) {
    falhas.push(`imagesUrls=${corpo?.imagesUrls?.length} (esperado ${esperado.imagens})`);
  }
  if (esperado.locationInicia !== undefined && !resposta.location?.includes(esperado.locationInicia)) {
    falhas.push(`Location "${resposta.location}"`);
  }
  if (esperado.igual !== undefined) {
    for (const [campo, valor] of Object.entries(esperado.igual)) {
      if (corpo?.[campo] !== valor) falhas.push(`${campo}=${JSON.stringify(corpo?.[campo])} (esperado ${JSON.stringify(valor)})`);
    }
  }
  return falhas;
}

function verificar(nome, ca, resposta, esperado, desvioTransacional) {
  const efetivo = alvo === "transacional" && desvioTransacional ? { ...esperado, ...desvioTransacional.esperado } : esperado;
  const falhas = divergencias(resposta, efetivo);
  const registro = {
    nome, ca, status: resposta.status, ok: falhas.length === 0, falhas,
    desvioEsperado: desvioTransacional ? desvioTransacional.motivo : undefined,
  };
  resultados.push(registro);
  console.log(`${registro.ok ? "OK   " : "FALHA"} ${nome} [${resposta.status}]${falhas.length ? " -> " + falhas.join("; ") : ""}`);
}

const D8 = "D8: exceção sem tratador responde 401 no cadastral (o redirecionamento para /error é protegido); transacional responde o status mapeado";
const D11 = "D11: a validação de casa duplicada no cadastral enxerga a própria casa e impede qualquer edição; o transacional ignora o próprio id";
const D7 = "D7: cadastral apaga as imagens ao editar sem arquivos; transacional mantém";

async function usuario(nome, tipo) {
  const dados = {
    email: `${nome}-${sufixo}@contrato.test`, name: `Usuario ${nome}`, userName: `${nome}${sufixo}`,
    cpf: `${nome}-${sufixo}`, password: "senha-123", role: tipo, type: tipo,
  };
  const resposta = await chamar("POST", "/users", { json: dados });
  const login = await chamar("POST", "/auth", { json: { email: dados.email, password: dados.password } });
  return { dados, criacao: resposta, token: login.corpo?.token, id: login.corpo?.userId };
}

function acomodacao(sobrescrever) {
  return {
    title: `Imovel ${sufixo}`, neighborhood: `Bairro-${sufixo}`, codAddress: `CEP-${sufixo}`, city: "Porto Alegre",
    description: "Descricao de contrato", address: "Rua do Contrato", state: "RS", price: 2500.0, streetNumber: 123,
    imageQuantity: 3, accommodationType: "house", maxOccupancy: 4, roomCount: 2, bathroomCount: 1,
    allowsPets: true, isSharedHosting: false, ...sobrescrever,
  };
}

const loginAdmin = await chamar("POST", "/auth", { json: { email: emailAdmin, password: senhaAdmin } });
verificar("POST /auth admin retorna token", "CA-01", loginAdmin, { status: 200, campos: ["token", "userId", "type"], igual: { type: "Bearer" } });
const tokenAdmin = loginAdmin.corpo?.token;

verificar("POST /auth senha errada", "CA-01",
  await chamar("POST", "/auth", { json: { email: emailAdmin, password: "errada" } }), { status: 401, vazio: true });
verificar("POST /auth email inexistente", "CA-01",
  await chamar("POST", "/auth", { json: { email: `nao-existe-${sufixo}@contrato.test`, password: "x" } }), { status: 401, vazio: true });

const hospede = await usuario("hospede", "ROLE_GUEST");
const anfitriao = await usuario("anfitriao", "ROLE_HOST");
const anfitriao2 = await usuario("anfitriao2", "ROLE_HOST");
const descartavel = await usuario("descartavel", "ROLE_GUEST");
verificar("POST /users hóspede", "CA-04", hospede.criacao, { status: 201, vazio: true });
verificar("POST /users anfitrião", "CA-04", anfitriao.criacao, { status: 201, vazio: true });

const duplicado = (campo, valor) => ({ ...hospede.dados, ...{ [campo]: valor } });
verificar("POST /users email duplicado", "CA-03",
  await chamar("POST", "/users", { json: { ...duplicado("userName", `outro${sufixo}`), cpf: `cpf-novo-${sufixo}` } }),
  { status: 401 }, { esperado: { status: 400, mensagem: "Email is already registered!", campos: ["message", "timestamp"] }, motivo: D8 });
verificar("POST /users username duplicado", "CA-03",
  await chamar("POST", "/users", { json: { ...hospede.dados, email: `novo-${sufixo}@contrato.test`, cpf: `cpf-novo2-${sufixo}` } }),
  { status: 401 }, { esperado: { status: 400, mensagem: "Username is already taken!" }, motivo: D8 });
verificar("POST /users CPF duplicado", "CA-03",
  await chamar("POST", "/users", { json: { ...hospede.dados, email: `novo2-${sufixo}@contrato.test`, userName: `novo2${sufixo}` } }),
  { status: 401 }, { esperado: { status: 400, mensagem: "CPF is already registered!" }, motivo: D8 });
verificar("POST /users tipo administrador", "CA-03",
  await chamar("POST", "/users", { json: { ...hospede.dados, email: `adm-${sufixo}@contrato.test`, userName: `adm${sufixo}`, cpf: `adm-${sufixo}`, type: "ROLE_ADMINISTRATOR" } }),
  { status: 401 }, { esperado: { status: 400 }, motivo: D8 });

verificar("GET /users como hóspede", "CA-05", await chamar("GET", "/users", { token: hospede.token }), { status: 401 });
const listaUsuarios = await chamar("GET", "/users", { token: tokenAdmin });
verificar("GET /users como administrador (página de 3)", "CA-05", listaUsuarios, { status: 200, campos: ["content", "totalElements", "size"], igual: { size: 3 } });
verificar("GET /users/{id} do próprio usuário", "CA-05", await chamar("GET", `/users/${hospede.id}`, { token: hospede.token }),
  { status: 200, campos: ["id", "email", "userName", "cpf", "type", "stats", "password"] });
verificar("GET /users/{id} de outro usuário", "CA-05", await chamar("GET", `/users/${hospede.id}`, { token: anfitriao.token }), { status: 401 });
verificar("GET /users/{id} como administrador", "CA-05", await chamar("GET", `/users/${hospede.id}`, { token: tokenAdmin }), { status: 200 });
verificar("GET /users/{id} inexistente", "CA-05", await chamar("GET", `/users/inexistente-${sufixo}`, { token: tokenAdmin }),
  { status: 401 }, { esperado: { status: 404 }, motivo: D8 });
verificar("GET /users/email/{email}", "CA-05", await chamar("GET", `/users/email/${encodeURIComponent(hospede.dados.email)}`, { token: hospede.token }), { status: 200, campos: ["id", "email"] });
verificar("GET /users/email/{email} inexistente", "CA-05", await chamar("GET", `/users/email/nao-${sufixo}@contrato.test`, { token: hospede.token }),
  { status: 404, texto: "Usuário não encontrado para esse email!" });

verificar("PUT /users/{id} trocando o tipo", "CA-06",
  await chamar("PUT", `/users/${hospede.id}`, { token: hospede.token, json: { ...hospede.dados, type: "ROLE_HOST" } }),
  { status: 403, texto: "Você não pode executar essa ação" });
verificar("PUT /users/{id} atualizando o nome", "CA-05",
  await chamar("PUT", `/users/${hospede.id}`, { token: hospede.token, json: { ...hospede.dados, name: "Nome Atualizado" } }),
  { status: 200, igual: { name: "Nome Atualizado" } });
verificar("PUT /users/{id} de outro usuário", "CA-05",
  await chamar("PUT", `/users/${hospede.id}`, { token: anfitriao.token, json: { ...hospede.dados, type: "ROLE_GUEST" } }), { status: 401 });
verificar("DELETE /users/{id} de outro usuário", "CA-05", await chamar("DELETE", `/users/${descartavel.id}`, { token: hospede.token }), { status: 401 });
verificar("DELETE /users/{id} do próprio usuário", "CA-05", await chamar("DELETE", `/users/${descartavel.id}`, { token: descartavel.token }),
  { status: 200, texto: "Usuário deletado!" });

const form = (dados, imagens) => ({ token: anfitriao.token, form: formulario(dados, imagens) });
verificar("POST /accommodations sem token", "CA-07", await chamar("POST", "/accommodations", { form: formulario(acomodacao(), 3) }), { status: 401 });
verificar("POST /accommodations como hóspede", "CA-07", await chamar("POST", "/accommodations", { token: hospede.token, form: formulario(acomodacao(), 3) }), { status: 401 });
const casa = await chamar("POST", "/accommodations", form(acomodacao(), 3));
verificar("POST /accommodations casa", "CA-07", casa,
  { status: 201, locationInicia: "/accommodations/", imagens: 3, igual: { accommodationType: "HOUSE", codAddress: `CEP-${sufixo}` }, semCampos: ["hostId", "stats"], campos: ["id", "imageQuantity", "isSharedHosting"] });
verificar("POST /accommodations casa duplicada", "CA-08", await chamar("POST", "/accommodations", form(acomodacao(), 3)),
  { status: 401 }, { esperado: { status: 400 }, motivo: D8 });
const apto = await chamar("POST", "/accommodations", form(acomodacao({
  accommodationType: "APARTMENT", price: 800.0, city: "Pelotas", maxOccupancy: 2, allowsPets: false, isSharedHosting: true,
}), 3));
verificar("POST /accommodations apartamento no mesmo endereço", "CA-08", apto, { status: 201, igual: { accommodationType: "APARTMENT" } });
const idCasa = casa.corpo?.id;
const idApto = apto.corpo?.id;

verificar("GET /accommodations anônimo", "CA-10", await chamar("GET", "/accommodations"), { status: 200, contem: [idCasa, idApto] });
verificar("GET /accommodations/{id}", "CA-10", await chamar("GET", `/accommodations/${idCasa}`), { status: 200, igual: { id: idCasa } });
verificar("GET /accommodations/{id} inexistente", "CA-10", await chamar("GET", `/accommodations/nao-${sufixo}`),
  { status: 404, mensagem: "Acomodação não encontrada para o ID fornecido.", campos: ["timestamp"] });

const bairro = `neighborhood=${encodeURIComponent(`Bairro-${sufixo}`)}`;
const busca = async (nome, consulta, ids) =>
  verificar(`GET /accommodations/search ${nome}`, "CA-10", await chamar("GET", `/accommodations/search?${bairro}${consulta}`), { status: 200, ids });
await busca("sem filtros além do bairro", "", [idCasa, idApto]);
await busca("priceMax=1000", "&priceMax=1000", [idApto]);
await busca("priceMin=2000", "&priceMin=2000", [idCasa]);
await busca("alias price=1000", "&price=1000", [idApto]);
await busca("preço mínimo e máximo inclusivos", "&priceMin=800&priceMax=800", [idApto]);
await busca("accommodationType=house minúsculo", "&accommodationType=house", [idCasa]);
await busca("accommodationType inválido", "&accommodationType=xyz", []);
await busca("maxOccupancyMin=3", "&maxOccupancyMin=3", [idCasa]);
await busca("allowsPets=false", "&allowsPets=false", [idApto]);
await busca("isSharedHosting=true", "&isSharedHosting=true", [idApto]);
await busca("city=Pelotas", "&city=Pelotas", [idApto]);

const dadosEdicao = acomodacao({ title: `Editado ${sufixo}` });
verificar("PUT /accommodations/{id} de outro anfitrião", "CA-09",
  await chamar("PUT", `/accommodations/${idCasa}`, { token: anfitriao2.token, form: formulario(dadosEdicao, 0) }),
  { status: 401 }, { esperado: { status: 403 }, motivo: D8 });
verificar("PUT /accommodations/{id} inexistente", "CA-09",
  await chamar("PUT", `/accommodations/nao-${sufixo}`, { token: anfitriao.token, form: formulario(dadosEdicao, 0) }),
  { status: 404, mensagem: "Acomodação não encontrada para o ID fornecido. Atualização não realizada." });
const dadosApto = acomodacao({ accommodationType: "APARTMENT", price: 800.0, city: "Pelotas", maxOccupancy: 2, allowsPets: false, isSharedHosting: true, title: `Editado ${sufixo}` });
verificar("PUT /accommodations/{id} de casa sem mudar o endereço", "CA-09",
  await chamar("PUT", `/accommodations/${idCasa}`, { token: anfitriao.token, form: formulario(dadosEdicao, 0) }),
  { status: 401 }, { esperado: { status: 200, igual: { title: `Editado ${sufixo}` } }, motivo: D11 });
verificar("PUT /accommodations/{id} sem imagens", "CA-09",
  await chamar("PUT", `/accommodations/${idApto}`, { token: anfitriao.token, form: formulario(dadosApto, 0) }),
  { status: 200, igual: { title: `Editado ${sufixo}` }, imagens: 0 }, { esperado: { imagens: 3 }, motivo: D7 });
verificar("PUT /accommodations/{id} com imagens", "CA-09",
  await chamar("PUT", `/accommodations/${idApto}`, { token: anfitriao.token, form: formulario(dadosApto, 2) }), { status: 200, imagens: 2 });

verificar("DELETE /accommodations/{id} de outro anfitrião", "CA-09",
  await chamar("DELETE", `/accommodations/${idApto}`, { token: anfitriao2.token }), { status: 401 }, { esperado: { status: 403 }, motivo: D8 });
verificar("DELETE /accommodations/{id} inexistente", "CA-09",
  await chamar("DELETE", `/accommodations/nao-${sufixo}`, { token: anfitriao.token }),
  { status: 404, mensagem: "Acomodação não encontrada para o ID fornecido. Exclusão não realizada." });
verificar("DELETE /accommodations/{id} do dono", "CA-09", await chamar("DELETE", `/accommodations/${idApto}`, { token: anfitriao.token }), { status: 204, vazio: true });
await busca("após desativar o apartamento", "", [idCasa]);
verificar("GET /accommodations ainda lista a desativada", "CA-10", await chamar("GET", "/accommodations"), { status: 200, contem: [idCasa, idApto] });

const imagens = new FormData();
imagens.append("files", new Blob([PNG], { type: "image/jpeg" }), "a.jpg");
imagens.append("files", new Blob([PNG], { type: "image/jpeg" }), "b.jpg");
const upload = await chamar("POST", "/images", { token: anfitriao.token, form: imagens });
verificar("POST /images", "CA-07", upload, { status: 200 });
if (!Array.isArray(upload.corpo) || upload.corpo.length !== 2) {
  verificar("POST /images devolve uma URL por arquivo", "CA-07", { status: 0, texto: upload.texto, corpo: null }, { status: 200 });
}
verificar("POST /images sem token", "CA-07", await chamar("POST", "/images", { form: new FormData() }), { status: 401 });

const falhou = resultados.filter((r) => !r.ok).length;
writeFileSync(new URL(`./resultado-${alvo}.json`, import.meta.url), JSON.stringify({ alvo, base, sufixo, total: resultados.length, falhas: falhou, resultados }, null, 2));
console.log(`\n${resultados.length - falhou}/${resultados.length} verificações ok contra ${alvo}`);
process.exit(falhou === 0 ? 0 : 1);
