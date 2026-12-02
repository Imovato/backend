import { readFileSync, writeFileSync } from "node:fs";

const [arquivoBase, arquivoNovo, arquivoSaida] = process.argv.slice(2);

if (!arquivoBase || !arquivoNovo) {
  console.error("uso: node comparar.mjs <resultado-cadastral.json> <resultado-transacional.json> [saida.md]");
  process.exit(2);
}

const base = JSON.parse(readFileSync(arquivoBase, "utf8"));
const novo = JSON.parse(readFileSync(arquivoNovo, "utf8"));
const porNome = new Map(novo.resultados.map((resultado) => [resultado.nome, resultado]));

const linhas = base.resultados.map((anterior) => {
  const atual = porNome.get(anterior.nome);
  if (!atual) return { nome: anterior.nome, ca: anterior.ca, situacao: "AUSENTE", detalhe: "verificação não executada no alvo novo" };
  if (!atual.ok) return { nome: anterior.nome, ca: anterior.ca, situacao: "FALHA", detalhe: atual.falhas.join("; ") };
  if (atual.desvioEsperado) {
    return { nome: anterior.nome, ca: anterior.ca, situacao: "DESVIO ACEITO", detalhe: `${anterior.status} → ${atual.status} (${atual.desvioEsperado.split(":")[0]})` };
  }
  if (atual.status === anterior.status) return { nome: anterior.nome, ca: anterior.ca, situacao: "IGUAL", detalhe: `${anterior.status}` };
  return { nome: anterior.nome, ca: anterior.ca, situacao: "DIVERGÊNCIA", detalhe: `${anterior.status} → ${atual.status}` };
});

const contagem = (situacao) => linhas.filter((linha) => linha.situacao === situacao).length;
const inesperadas = linhas.filter((linha) => ["AUSENTE", "FALHA", "DIVERGÊNCIA"].includes(linha.situacao));

const saida = [
  "# Contrato: cadastral × transacional",
  "",
  `Baseline: \`${base.alvo}\` (${base.total} verificações, ${base.falhas} falhas). Alvo: \`${novo.alvo}\` (${novo.total} verificações, ${novo.falhas} falhas).`,
  "",
  `| Situação | Quantidade |`,
  `|---|---|`,
  ...["IGUAL", "DESVIO ACEITO", "DIVERGÊNCIA", "FALHA", "AUSENTE"].map((situacao) => `| ${situacao} | ${contagem(situacao)} |`),
  "",
  "## Desvios aceitos (TechSpec: D7, D8, D11)",
  "",
  "| Verificação | CA | cadastral → transacional |",
  "|---|---|---|",
  ...linhas.filter((linha) => linha.situacao === "DESVIO ACEITO").map((linha) => `| ${linha.nome} | ${linha.ca} | ${linha.detalhe} |`),
  "",
  inesperadas.length === 0 ? "Nenhuma divergência inesperada." : "## Divergências inesperadas\n\n" + inesperadas.map((linha) => `- ${linha.nome} (${linha.ca}): ${linha.situacao}, ${linha.detalhe}`).join("\n"),
  "",
].join("\n");

if (arquivoSaida) writeFileSync(arquivoSaida, saida);
console.log(saida);
process.exit(inesperadas.length === 0 ? 0 : 1);
