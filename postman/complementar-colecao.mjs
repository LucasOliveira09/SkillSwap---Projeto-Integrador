// Acrescenta roteiros sem inventar respostas; preserva os exemplos já capturados.
export function complementarColecao(colecao) {
  const basic = { type: 'basic', basic: [
    { key: 'username', value: '{{profissionalEmail}}', type: 'string' },
    { key: 'password', value: '{{profissionalSenha}}', type: 'string' },
  ] };
  function item(name, method, rota, status, { corpo, captura, publico = false, multipart = false } = {}) {
    const exec = [`pm.test('HTTP ${status}', () => pm.response.to.have.status(${status}));`];
    if (captura) exec.push(`if (pm.response.code === ${status}) pm.collectionVariables.set('${captura}', pm.response.json().${captura === 'fotoUrl' ? 'url' : 'id'});`);
    return { name, request: { method, auth: publico ? { type: 'noauth' } : basic,
      header: corpo ? [{ key: 'Content-Type', value: 'application/json' }] : [],
      url: { raw: '{{baseUrl}}' + rota, host: ['{{baseUrl}}'], path: rota.slice(1).split('/') },
      description: 'Adicionado na auditoria de 23/11/2026. Executar e salvar a resposta real pelo Postman. Sem exemplo de resposta fabricado.',
      ...(corpo ? { body: { mode: 'raw', raw: JSON.stringify(corpo, null, 2), options: { raw: { language: 'json' } } } } : {}),
      ...(multipart ? { body: { mode: 'formdata', formdata: [{ key: 'file', type: 'file', src: '' }] },
        description: 'Selecione uma imagem JPG/PNG/GIF local de até 5 MB no campo file antes de executar. Use somente banco de demonstração.' } : {}),
    }, event: [{ listen: 'test', script: { type: 'text/javascript', exec } }], response: [] };
  }
  function inserir(prefixo, antes, novo) {
    const pasta = colecao.item.find(p => p.name.startsWith(prefixo));
    if (!pasta.item.some(i => i.name === novo.name)) pasta.item.splice(pasta.item.findIndex(i => i.name.startsWith(antes)), 0, novo);
  }
  inserir('05', 'Atualizar experiência', item('Consultar experiência por ID → 200', 'GET', '/api/experiencias/{{experienciaId}}', 200));
  inserir('05', 'Excluir certificação', item('Consultar certificação por ID → 200', 'GET', '/api/certificacoes/{{certificacaoId}}', 200));
  inserir('07', 'Editar comentário →', item('Consultar comentário por ID → 200', 'GET', '/api/anuncios/{{anuncioId}}/comentarios/{{comentarioId}}', 200, { publico: true }));
  const nome = '10 - Consulta de comentário do portfólio (selecionar imagem antes)';
  if (!colecao.item.some(p => p.name === nome)) colecao.item.push({ name: nome,
    description: 'Roteiro adicional sem respostas salvas. No upload, escolher um arquivo local. Executar em ordem; os IDs são capturados dos retornos reais.',
    item: [
      item('Enviar imagem de teste → 201', 'POST', '/api/uploads', 201, { multipart: true, captura: 'fotoUrl' }),
      item('Criar publicação de teste → 201', 'POST', '/api/publicacoes', 201, { corpo: { legenda: 'Portfólio de demonstração', fotos: ['{{fotoUrl}}'] }, captura: 'publicacaoId' }),
      item('Criar comentário de publicação → 201', 'POST', '/api/publicacoes/{{publicacaoId}}/comentarios', 201, { corpo: { conteudo: 'Comentário de demonstração' }, captura: 'comentarioPublicacaoId' }),
      item('Consultar comentário de publicação por ID → 200', 'GET', '/api/publicacoes/{{publicacaoId}}/comentarios/{{comentarioPublicacaoId}}', 200, { publico: true }),
      item('Excluir comentário de publicação → 204', 'DELETE', '/api/publicacoes/{{publicacaoId}}/comentarios/{{comentarioPublicacaoId}}', 204),
      item('Excluir publicação de teste → 204', 'DELETE', '/api/publicacoes/{{publicacaoId}}', 204),
    ] });
  for (const key of ['fotoUrl', 'publicacaoId', 'comentarioPublicacaoId']) {
    if (!colecao.variable.some(v => v.key === key)) colecao.variable.push({ key, value: '', type: 'string' });
  }
  // Acrescenta asserções aos roteiros históricos sem alterar respostas salvas.
  for (const pasta of colecao.item) for (const i of pasta.item) {
    const code = i.response?.[0]?.code;
    if (!code) continue;
    i.event ??= [];
    if (!i.event.some(e => e.listen === 'test' && e.script.exec.some(s => s.includes('pm.response.to.have.status'))))
      i.event.push({ listen: 'test', script: { type: 'text/javascript', exec: [`pm.test('HTTP ${code}', () => pm.response.to.have.status(${code}));`] } });
  }
  const listaAcordos = colecao.item.flatMap(p => p.item).find(i => i.name === '5. Listar meus acordos → 200');
  if (listaAcordos) {
    for (const evento of listaAcordos.event ?? []) if (evento.listen === 'test') {
      evento.script.exec = evento.script.exec.flatMap(linha => linha.includes('pm.response.json()[0].id') ? [
        "const acordo = pm.response.json().find(a => a.propostaId === Number(pm.collectionVariables.get('propostaId')));",
        "pm.test('Acordo da proposta criada', () => pm.expect(acordo).to.exist);",
        "if (acordo) pm.collectionVariables.set('acordoId', acordo.id);",
      ] : [linha]);
    }
  }
  const nota = 'Auditoria 23/11/2026: exemplos anteriores preservados; novas consultas e pasta 10 aguardam execução e Save Response manual. Ver docs/requisitos-entrega.md.';
  if (!colecao.info.description.includes(nota)) colecao.info.description += '\n' + nota;
  return colecao;
}
