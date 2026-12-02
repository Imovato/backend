import { createServer } from "node:http";

const porta = Number(process.env.STUB_PORTA ?? 3020);
let contador = 0;

createServer((req, res) => {
  req.resume();
  req.on("end", () => {
    contador += 1;
    res.writeHead(200, { "Content-Type": "application/json" });
    res.end(JSON.stringify({ secure_url: `https://stub.local/imagem-${contador}.jpg`, public_id: `stub-${contador}` }));
  });
}).listen(porta, "0.0.0.0", () => console.log(`stub cloudinary em ${porta}`));
