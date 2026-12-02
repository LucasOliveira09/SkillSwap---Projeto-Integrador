// Importa somente as nove respostas capturadas pelo teste HTTP; faz backup antes de gravar.
import { readFileSync, writeFileSync, copyFileSync, mkdirSync } from 'node:fs';
const arquivo = 'postman/projeto-integrador.postman_collection.json';
const origem = process.argv[2] ?? 'backend/target/evidencias-postman-sergio.json';
const captura = JSON.parse(readFileSync(origem, 'utf8'));
const colecao = JSON.parse(readFileSync(arquivo, 'utf8'));
if (captura.respostas.length !== 9 || !captura.origem.includes('HTTP real')) throw Error('Captura inesperada.');
const itens = colecao.item.flatMap(p => p.item);
const codigos = {200:'OK',201:'Created',204:'No Content'};
for (const e of captura.respostas) {
  const item = itens.find(i => i.name === e.nome);
  if (!item || item.request.method !== e.metodo || !(e.status in codigos)) throw Error('Requisição não corresponde à captura: ' + e.nome);
  // Idempotência: não altera respostas históricas ou já importadas.
  if (item.response.length) continue;
  item.response.push({ name: `${e.status} ${codigos[e.status]} — HTTP/H2 ${captura.capturadoEm}`,
    originalRequest: structuredClone(item.request), status: codigos[e.status], code: e.status,
    _postman_previewlanguage: 'json', header: Object.entries(e.headers).map(([key,value])=>({key,value})),
    cookie: [], body: e.body,
  });
}
colecao.info.description = colecao.info.description.replace('novas consultas e pasta 10 aguardam execução e Save Response manual.', 'novas consultas e pasta 10 têm exemplos HTTP/H2; Save Response manual permanece pendente.');
const nota = `Nove respostas adicionais capturadas por HTTP real em H2 descartável (${captura.capturadoEm}); não equivalem a Save Response manual nem a validação MySQL. IDs dos exemplos pertencem à execução isolada.`;
if (!colecao.info.description.includes(nota)) colecao.info.description += '\n' + nota;
colecao.item.find(p => p.name.startsWith('10 -')).description = 'Exemplos HTTP/H2 capturados; Save Response manual pendente. Para executar novamente, selecionar imagem local e seguir a ordem; IDs são capturados dos retornos reais.';
mkdirSync('.runtime/sergio', {recursive:true});
const backup = '.runtime/sergio/colecao-backup-' + Date.now() + '.json';
copyFileSync(arquivo, backup);
writeFileSync(arquivo, JSON.stringify(colecao,null,2)+'\n');
console.log(JSON.stringify({backup,requisicoes:itens.length,respostas:itens.reduce((n,i)=>n+i.response.length,0)}));
