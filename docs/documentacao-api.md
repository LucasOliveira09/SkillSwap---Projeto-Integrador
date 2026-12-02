# Documentação da API REST

Base local: `http://localhost:8080` (o Angular acessa por `/api` via proxy). Respostas de dados usam JSON e datas ISO 8601; imagens retornam bytes e respostas 204 não têm corpo. Listagens paginadas devolvem `{ itens, pagina, tamanho, totalItens, totalPaginas }`.

A coleção [`postman/projeto-integrador.postman_collection.json`](../postman/projeto-integrador.postman_collection.json) contém 130 requisições e 130 respostas em 11 pastas: 121 geradas contra MySQL 8.0.46 em 02/12/2026 e 9 capturadas por HTTP real em H2 descartável. Save Response manual permanece pendente; veja [entrega-sergio.md](entrega-sergio.md). Auditoria em 23/11/2026: [matriz CRUD](auditoria-crud.md), [modelo ER](modelo-dados.md), [testes das regras](regras-negocio.md) e [roteiro de negociação](fluxo-negociacao.md). Os exemplos JSON nesta documentação são ilustrativos do contrato, não evidências capturadas.

## Autenticação e autorização

| Mecanismo | Uso | Como enviar |
| --- | --- | --- |
| HTTP Basic | Postman e clientes de API | `Authorization: Basic base64(email:senha)` |
| Bearer JWT | Frontend Angular | `POST /api/sessoes` devolve `{ token }`; enviar `Authorization: Bearer <token>` |

Perfis de acesso:

| Perfil | Quem recebe | Permissões exclusivas |
| --- | --- | --- |
| `USER` | Toda conta autenticada | Anunciar, negociar, comentar, avaliar, denunciar, ver o próprio painel |
| `ADMIN` | E-mails em `MODERATOR_EMAILS` e o administrador de teste | Listar e excluir usuários, fila de moderação, decidir denúncias e contestações, painel da plataforma |

Contas de teste (criadas com `DEMO_USERS_ENABLED=true`; senhas configuráveis por ambiente):

| E-mail | Senha padrão local | Perfil |
| --- | --- | --- |
| `admin@skillswap.dev` | `Admin@Teste2026` | ADMIN + USER |
| `profissional@skillswap.dev` | `Usuario@Teste2026` | USER |
| `cliente@skillswap.dev` | `Usuario@Teste2026` | USER |

- **401 Unauthorized**: sem credenciais, senha incorreta ou token inválido em rota protegida.
- **403 Forbidden**: autenticado, mas sem o perfil exigido (ex.: `USER` em `GET /api/usuarios`) ou sem ser dono do recurso (ex.: editar anúncio de outra pessoa).

## Formato de erro

```json
{ "codigo": "DADOS_INVALIDOS", "mensagem": "Revise os campos informados.",
  "campos": { "email": "Email inválido", "senha": "Senha deve ter entre 6 e 100 caracteres" } }
```

| Status | `codigo` | Quando |
| --- | --- | --- |
| 400 | `DADOS_INVALIDOS` | Bean Validation (`@Valid`), JSON malformado, parâmetro inválido, regra de entrada |
| 401 | `NAO_AUTENTICADO` | Falta de autenticação ou credenciais inválidas |
| 403 | `ACESSO_NEGADO` | Perfil ou propriedade insuficiente |
| 404 | `NAO_ENCONTRADO` | Recurso inexistente (`NaoEncontradoException`) |
| 409 | `CONFLITO` | Regra de negócio ou estado atual (`ConflitoException`) |

O tratamento é centralizado em `infra/exception/GlobalExceptionHandler` (`@RestControllerAdvice`). As exceções personalizadas são `NaoEncontradoException`, `ConflitoException` e `NaoAutorizadoException`.

## Endpoints por recurso

Legenda: 🔓 público · 🔑 autenticado (USER) · 🛡️ ADMIN.

### Sessão e usuários

| Método | Caminho | Acesso | Descrição |
| --- | --- | --- | --- |
| POST | `/api/usuarios` | 🔓 | Cria conta (201 + `Location`); 409 se o e-mail já existir |
| POST | `/api/sessoes` | 🔓 | Login JWT; `DELETE /api/sessoes/atual` encerra a sessão persistente |
| GET | `/api/usuarios` | 🛡️ | Lista usuários; `?busca=` filtra por nome ou e-mail |
| GET | `/api/usuarios/{id}` | 🔓 | Perfil público |
| PUT | `/api/usuarios/{id}` | 🔑 | Atualiza o próprio perfil; 403 para outra conta |
| DELETE | `/api/usuarios/{id}` | 🛡️ | Exclui conta sem histórico (204); 409 se houver anúncios, negociações ou conteúdo |
| GET / PATCH | `/api/perfil` | 🔑 | Perfil da conta autenticada |
| PUT / DELETE | `/api/perfil/foto`, `/api/perfil/capa` | 🔑 | Envio (multipart) e remoção de imagens |

### Anúncios

| Método | Caminho | Acesso | Descrição |
| --- | --- | --- | --- |
| GET | `/api/anuncios` | 🔓 | Catálogo paginado com filtros (ver consultas personalizadas) |
| GET | `/api/anuncios/{id}` | 🔓 | Detalhe |
| POST | `/api/anuncios` | 🔑 | Cria (201); valida preço, categoria, modalidade e disponibilidade |
| PUT | `/api/anuncios/{id}` | 🔑 dono | Atualiza todos os campos |
| PATCH | `/api/anuncios/{id}` | 🔑 dono | Altera status (`ATIVO`/`INATIVO`) |
| DELETE | `/api/anuncios/{id}` | 🔑 dono | Exclui (204); 409 se houver negociações, conversas ou comentários — nesse caso, pausar com PATCH |
| GET | `/api/anuncios/meus`, `/api/anuncios/meus/{id}` | 🔑 | Anúncios da conta, inclusive pausados |
| GET / POST / PUT / DELETE | `/api/anuncios/{id}/comentarios[/{comentarioId}]` | 🔓 leitura / 🔑 autor | Comentários e respostas; 409 ao excluir comentário com respostas |
| GET | `/api/anuncios/{id}/avaliacoes` | 🔓 | Avaliações verificadas do anúncio |
| GET | `/api/categorias`, `/api/vitrine` | 🔓 | Categorias e coleções da página inicial |

### Negociação (funcionalidade específica do PI)

| Método | Caminho | Acesso | Descrição |
| --- | --- | --- | --- |
| POST | `/api/conversas` | 🔑 | Abre/reutiliza conversa canônica por par (201/200); recebe `destinatarioId` e `anuncioId` opcional |
| POST | `/api/anuncios/{id}/conversas` | 🔑 | Alias de primeiro contato pelo anúncio (201/200); preservado por compatibilidade |
| GET | `/api/conversas`, `/api/conversas/{id}` | 🔑 participante | Conversas e resumo de não lidas (`/resumo`) |
| DELETE | `/api/conversas/{id}` | 🔑 participante | Exclui a conversa e suas mensagens (204); 409 se já houver proposta nela |
| GET / POST | `/api/conversas/{id}/mensagens[/{mensagemId}]` | 🔑 participante | Lista, consulta e envia mensagens |
| PUT / DELETE | `/api/conversas/{id}/mensagens/{mensagemId}` | 🔑 autor | Edita ou apaga a própria mensagem; 409 para mensagens de proposta ou acordo (histórico da negociação) |
| PATCH | `/api/conversas/{id}/leitura` | 🔑 participante | Marca leitura (204) |
| POST | `/api/conversas/{id}/propostas` | 🔑 | Proposta à vista, parcelada (2–12), por hora, por dia, assinatura mensal ou por troca, com validade |
| GET | `/api/propostas?direcao=ENVIADAS\|RECEBIDAS`, `/api/propostas/{id}` | 🔑 | Consulta |
| PUT | `/api/propostas/{id}` | 🔑 proponente | Edita os termos de proposta pendente (mesmo anúncio); 409 se já respondida |
| PATCH | `/api/propostas/{id}` | 🔑 por ator | Anunciante aceita/recusa; proponente cancela, somente pendente |
| DELETE | `/api/propostas/{id}` | 🔑 proponente | Exclui proposta pendente ou cancelada (204); 409 se aceita (virou acordo) ou recusada (histórico do anunciante) |
| PATCH | `/api/propostas/{id}/aceitar` · `/recusar` | 🔑 anunciante | Aceite gera o acordo; 409 se não estiver pendente |
| GET | `/api/acordos`, `/api/acordos/meus`, `/api/acordos/{id}`, `/api/acordos/{id}/eventos` | 🔑 participante | Acordos e linha do tempo |
| PATCH | `/api/acordos/{id}/concluir` · `/cancelar` | 🔑 participante | Conclusão exige confirmação das duas partes |
| POST | `/api/acordos/{id}/avaliacoes` | 🔑 cliente proponente | Avaliação verificada (1–5) após conclusão; 409 antes ou em duplicidade; profissional não avalia cliente |
| GET | `/api/acordos/{id}/avaliacoes[/{avaliacaoId}]` | 🔑 participante | Consulta |
| PUT | `/api/acordos/{id}/avaliacoes/{avaliacaoId}` | 🔑 autor | Edição única |
| DELETE | `/api/acordos/{id}/avaliacoes/{avaliacaoId}` | 🔑 autor | Exclui (204); 409 se respondida, denunciada, contestada ou ocultada |
| PATCH | `/api/acordos/{id}/avaliacoes/{avaliacaoId}/resposta` | 🔑 avaliado | Resposta profissional |

### Perfil profissional e portfólio

| Método | Caminho | Acesso | Descrição |
| --- | --- | --- | --- |
| GET / POST / PUT / DELETE | `/api/experiencias[/{id}]` | 🔑 dono | CRUD de experiências (datas não podem ser futuras) |
| GET / POST / PUT / DELETE | `/api/certificacoes[/{id}]` | 🔑 dono | CRUD de certificações |
| GET / POST / PATCH / DELETE | `/api/publicacoes[/{id}]` | 🔑 dono | Portfólio com fotos enviadas em `/api/uploads` |
| PUT / DELETE | `/api/publicacoes/{id}/curtida` | 🔑 | Curtir e desfazer |
| GET / POST / PUT / DELETE | `/api/publicacoes/{id}/comentarios[/{comentarioId}]` | 🔓 leitura / 🔑 autor | Comentários do portfólio |
| PUT / DELETE | `/api/perfis/{id}/seguidores/me` | 🔑 | Seguir e deixar de seguir |
| GET | `/api/perfis/{id}`, `/anuncios`, `/publicacoes`, `/experiencias`, `/certificacoes` | 🔓 | Perfil público |

### Destaque pago na busca (patrocínio)

Profissionais pagam para que um anúncio apareça **antes dos demais** na busca (`GET /api/anuncios`), com o selo "Patrocinado" (`patrocinado: true` na resposta). Enquanto não há gateway de pagamento, o pedido fica aguardando até a equipe confirmar o pagamento; o período começa na confirmação (ou no fim do destaque vigente, em renovações).

| Método | Caminho | Acesso | Descrição |
| --- | --- | --- | --- |
| GET | `/api/patrocinios/planos` | 🔑 | Planos: 7 dias (R$ 19,90), 15 dias (R$ 34,90), 30 dias (R$ 59,90) |
| POST | `/api/anuncios/{id}/patrocinios` | 🔑 dono | `{"plano":"SEMANA"}` cria pedido `AGUARDANDO_PAGAMENTO` (201); 403 para outra conta; 409 se anúncio pausado ou já houver pedido aguardando |
| GET | `/api/patrocinios` | 🔑 | Pedidos da conta, com `vigente` e o período |
| DELETE | `/api/patrocinios/{id}` | 🔑 dono | Cancela pedido aguardando pagamento (204); 409 depois da decisão |
| GET | `/api/moderacao/patrocinios?status=` | ADMIN | Fila de pedidos por status |
| PATCH | `/api/moderacao/patrocinios/{id}` | ADMIN | `{"acao":"CONFIRMAR_PAGAMENTO"}` ativa o destaque; `"RECUSAR"` recusa; 409 se já decidido |

Anúncio com destaque pago confirmado não pode ser excluído (409), só pausado: o pagamento faz parte do histórico. Testes: `PatrocinioAnuncioTest`.

### Endereço público do perfil

Perfis abrem pelo **nome de usuário único** (`/@paula.profissional`, como numa rede social) ou pelo **UUID** público; o id sequencial não abre perfis (404), para não permitir percorrer contas por número. Todas as rotas `/api/perfis/{identificador}` (perfil, anúncios, publicações, avaliações, experiências, certificações e seguidores) aceitam o nome de usuário, com ou sem `@`, ou o UUID.

- Nome de usuário: 3 a 30 caracteres, letras minúsculas, números, ponto e sublinhado, com pelo menos uma letra; sem ponto no início, no fim ou repetido; nomes de rotas e do sistema são reservados.
- Gerado no cadastro a partir do nome ("Ana Lima" → `ana.lima`, depois `ana.lima2`); a pessoa troca em *Editar perfil* (`PATCH /api/perfil` com `nomeUsuario`; 400 se inválido, 409 se em uso).
- `GET /api/perfil/nome-usuario/disponibilidade?nome=` responde se o nome pode ser usado.
- Migração Java `V28` cria `uuid_publico` e `nome_usuario` (únicos) e preenche as contas existentes. Testes: `PerfilNomeUsuarioTest`.

**Sem id sequencial de usuário na API (02/12/2026):** todos os campos que identificam pessoas nas respostas (`id` do perfil, `usuarioId`, `anuncianteId`, `proponenteId`, `remetenteId`, `avaliadorId`, `avaliadoId`, `outroParticipanteId`, `atorId`, `autorId`, `profissionalId`) trazem o **UUID público**. As entradas também: `POST /api/conversas` recebe `destinatarioId` com UUID ou nome de usuário, e `GET/PUT/DELETE /api/usuarios/{uuid}` usam o UUID (número → 404). Ids de anúncios, propostas, acordos e mensagens continuam numéricos.

### Publicações no perfil

O profissional publica pelo próprio perfil público, numa janela no estilo de rede profissional ("Começar uma publicação"): texto de até 3000 caracteres, até 6 fotos e serviço vinculado opcional. Publicação só de texto é aceita; vazia responde 400 ("Escreva um texto ou adicione pelo menos uma foto"). Editar e excluir ficam no menu "…" de cada post; a página *Editar perfil* cuida só dos dados do perfil. Migração V27 amplia a legenda para 3000 caracteres. Teste: `PublicacaoTextoTest`.

### Notificações

| Método | Caminho | Acesso | Descrição |
| --- | --- | --- | --- |
| GET | `/api/notificacoes[/{id}]` | 🔑 destinatário | Lista paginada e consulta individual (geradas pelo sistema a cada proposta, resposta, mensagem e etapa do acordo) |
| PATCH | `/api/notificacoes/{id}` | 🔑 destinatário | `{"lida":true}` marca como lida ou não lida |
| DELETE | `/api/notificacoes/{id}` | 🔑 destinatário | Remove (204); 404 para notificação de outra conta |

### Dashboard

| Método | Caminho | Acesso | KPIs |
| --- | --- | --- | --- |
| GET | `/api/painel` | 🔑 | Anúncios ativos e pausados, propostas pendentes recebidas e enviadas, acordos em andamento e concluídos, taxa de aceitação (%), nota média e total de avaliações |
| GET | `/api/painel/plataforma` | 🛡️ | Usuários, anúncios ativos, propostas e acordos por situação, taxa de conclusão dos acordos (%), média geral e anúncios por categoria |

### Moderação

| Método | Caminho | Acesso | Descrição |
| --- | --- | --- | --- |
| POST | `/api/denuncias` | 🔑 | Denuncia publicação, avaliação ou comentário; 409 em duplicidade |
| GET | `/api/denuncias`, `/api/denuncias/{id}` | 🔑 autor | Lista e acompanha as próprias denúncias |
| PUT / DELETE | `/api/denuncias/{id}` | 🔑 autor | Altera motivo/descrição ou retira a denúncia; 409 depois da análise |
| POST / GET | `/api/avaliacoes/{id}/contestacoes[/{contestacaoId}]` | 🔑 avaliado | Contesta avaliação em até 7 dias; 409 em duplicidade |
| PUT / DELETE | `/api/avaliacoes/{id}/contestacoes/{contestacaoId}` | 🔑 avaliado | Altera ou retira a contestação; 409 depois da análise |
| GET | `/api/moderacao/acesso` | 🔑 | Informa se a conta é ADMIN (usado pelo Angular) |
| GET / PATCH | `/api/moderacao/denuncias[/{id}]` | 🛡️ | Fila e decisão `OCULTAR`, `DESCARTAR` ou `REEXIBIR`; 409 se já decidida |
| GET / PATCH | `/api/moderacao/contestacoes[/{id}]` | 🛡️ | Contestações de avaliações |
| GET | `/api/moderacao/avaliacoes/{id}/historico` | 🛡️ | Versões anteriores de avaliações editadas |

## Regras de negócio (camada Service)

| Regra | Onde | Resposta |
| --- | --- | --- |
| Anúncio de venda exige preço maior que zero; de troca exige habilidade desejada | `AnuncioService` + Bean Validation | 400 |
| Ninguém negocia o próprio anúncio | `PropostaService`, `ConversaService` | 400 |
| Uma proposta ativa por cliente e anúncio | `PropostaService` | 409 |
| Parcelado: 2 a 12 parcelas; demais formas de cobrança sem parcelas; troca só em anúncio de troca; validade não pode estar no passado | `PropostaService` | 400 |
| Somente o anunciante aceita ou recusa, e só propostas pendentes; aceite concorrente gera um único acordo (bloqueio pessimista) | `PropostaService` | 403 / 409 |
| Conclusão do acordo exige confirmação das duas partes | `AcordoService` | 409 se não estiver em andamento |
| Avaliação somente pelo cliente proponente após a conclusão, uma por acordo/cliente, nota 1–5 | `AvaliacaoService` | 403 / 409 / 400 |
| Anúncio com negociações, conversas ou comentários não pode ser excluído (deve ser pausado) | `AnuncioService` | 409 |
| Comentário com respostas não pode ser excluído | `ComentarioAnuncioService`, `ComentarioPublicacaoService` | 409 |
| Conta com histórico de negócio não pode ser excluída; ADMIN não exclui a si mesmo | `UsuarioService` | 409 |
| Denúncia única por autor e conteúdo; decisão apenas sobre denúncia aberta | `ModeracaoService` | 409 |
| Proposta só é editada ou excluída por quem enviou e enquanto não foi aceita; recusada fica no histórico | `PropostaService` | 403 / 409 |
| Conversa com proposta e mensagens de proposta/acordo são histórico da negociação | `ConversaService` | 409 |
| Avaliação respondida, denunciada, contestada ou ocultada não pode ser excluída | `AvaliacaoService` | 409 |
| Denúncia e contestação só são alteradas ou retiradas pelo autor antes da análise | `ModeracaoService`, `ContestacaoAvaliacaoService` | 403 / 409 |

## Consultas personalizadas (Spring Data JPA)

| Consulta | Repositório | Tipo |
| --- | --- | --- |
| Catálogo por categoria, cidade, modalidade, faixa de preço, dia/período e termo | `AnuncioRepository.pesquisar` | `@Query` JPQL |
| Profissionais por termo, cidade, categoria, modalidade, preço e nota mínima | `UsuarioRepository.buscarProfissionais` | `@Query` JPQL |
| Usuários por nome ou e-mail | `UsuarioRepository.findByNomeContainingIgnoreCaseOrEmailContainingIgnoreCase` | Método derivado |
| Indicadores do dashboard (contagens, médias e agrupamentos) | `PainelRepository` | `@Query` JPQL |
| Vínculos que impedem excluir uma conta ou um anúncio | `UsuarioRepository.contarVinculosDeNegocio`, `AnuncioRepository.contarVinculos` | `@Query` nativa |
| Resumo de avaliações por profissional e por anúncio | `AvaliacaoRepository` | `@Query` JPQL |

## Consultas individuais acrescentadas na auditoria

As rotas abaixo agora permitem consultar o endereço devolvido em `Location` na criação, sem mudar POST/PUT/DELETE existentes.

| Método e rota | Finalidade / acesso | Resposta | Erros |
| --- | --- | --- | --- |
| GET `/api/experiencias/{id}` | Consultar experiência própria; Basic ou Bearer, USER | 200 `ExperienciaProfissionalDTO`, inclusive com perfil pausado | 400 ID não positivo; 401 sem credenciais; 404 inexistente ou de outra conta |
| GET `/api/certificacoes/{id}` | Consultar certificação própria; Basic ou Bearer, USER | 200 `CertificacaoProfissionalDTO`, inclusive com perfil pausado | 400 ID não positivo; 401 sem credenciais; 404 inexistente ou de outra conta |
| GET `/api/anuncios/{anuncioId}/comentarios/{comentarioId}` | Consultar comentário público no anúncio correto | 200 `ComentarioAnuncioDTO` | 400 ID inválido; 404 comentário oculto, pai indisponível, perfil pausado ou vínculo incorreto |
| GET `/api/publicacoes/{publicacaoId}/comentarios/{comentarioId}` | Consultar comentário público e respostas visíveis do tópico | 200 `ComentarioPublicacaoDTO` | 400 ID inválido; 404 comentário oculto, pai indisponível, perfil pausado ou vínculo incorreto |

Exemplo de chamada autenticada (credenciais exclusivamente locais de demonstração):

```sh
curl -i -u 'profissional@skillswap.dev:Usuario@Teste2026' http://127.0.0.1:8080/api/experiencias/123
```

O ID `123` é ilustrativo e deve ser substituído pelo criado no POST. O JSON de experiência contém `id`, `cargo`, `organizacao`, `cidade`, `dataInicio`, `dataFim` e `descricao`; não contém e-mail/senha. Comentários retornam nomes públicos ou autoria genérica para perfil privado. As seis execuções em `ConsultaIndividualCrudTest` comprovam os comportamentos documentados, sem representar respostas salvas no Postman.

## Exemplos dos recursos principais

Os exemplos são corpos mínimos ilustrativos. Não reutilizar IDs literais; obter IDs/Location das respostas reais. GET não recebe corpo; DELETE retorna 204 sem corpo quando autorizado e sem conflitos. Falhas seguem o envelope de erro descrito no início. Rotas públicas podem devolver 404 para conteúdo indisponível/privado. Toda rota privada pode devolver 401; autorização insuficiente retorna 403, salvo consultas próprias de experiência/certificação que preservam 404.

| Recurso / método principal | Corpo de requisição ilustrativo | Resposta esperada / erros específicos |
| --- | --- | --- |
| POST `/api/usuarios` | `{"nome":"Aluno Teste","email":"aluno@skillswap.invalid","senha":"Teste@Aluno2026"}` | 201 + Location e `{token}`; 400 dados inválidos, 409 e-mail duplicado |
| POST `/api/sessoes` | `{"email":"cliente@skillswap.dev","senha":"Usuario@Teste2026"}` | 200 `{token}`; 400 entrada inválida, 401 credenciais erradas; não salvar tokens pessoais em exportações |
| PUT `/api/usuarios/{id}`; PATCH `/api/perfil` | `{"nome":"Aluno Teste","cidade":"Florianópolis","bio":"Aulas e serviços"}` | 200 `PerfilDTO`; somente titular, 400 validação, 404 conta ausente |
| POST/PUT `/api/anuncios[/{id}]` | `{"titulo":"Aulas","descricao":"Aulas individuais","categoria":"AULAS","cidade":"Florianópolis","modalidade":"VENDA","preco":80}` | 201 + Location ou 200 `AnuncioResponseDTO`; 400 preço/modalidade inválidos; edição somente dono |
| PATCH `/api/anuncios/{id}` | `{"status":"INATIVO"}` | 200 anúncio; GET público passa a 404; DELETE com histórico retorna 409 |
| POST/PUT `/api/experiencias[/{id}]` | `{"cargo":"Professor","organizacao":"Escola","dataInicio":"2022-01-01"}` | 201 + Location ou 200 `ExperienciaProfissionalDTO`; 400 datas, 404 fora da conta |
| POST/PUT `/api/certificacoes[/{id}]` | `{"nome":"Música","emissor":"Escola","dataEmissao":"2022-01-01"}` | 201 + Location ou 200 `CertificacaoProfissionalDTO`; 400 datas/URL não HTTPS, 404 fora da conta |
| POST `/api/uploads` | multipart: campo `file` com JPG/PNG/GIF local | 201 `{url,nomeArquivo,tamanhoBytes,usoBytes,limiteBytes}`; 400 arquivo/quota inválidos; GET do arquivo depende de referência pública ou proprietário |
| POST `/api/publicacoes` | `{"legenda":"Trabalho realizado","fotos":["<url devolvida pelo upload>"]}` | 201 + Location `PublicacaoPortfolioDTO`; 400 foto externa/inexistente ou quantidade inválida |
| PATCH `/api/publicacoes/{id}` | `{"legenda":"Legenda atualizada"}` | 200 publicação; autor; 400 limite de texto; DELETE remove dependentes de apresentação, preserva arquivos sob retenção |
| POST/PUT `/api/anuncios/{id}/comentarios[/{comentarioId}]` ou `/api/publicacoes/{id}/comentarios[/{comentarioId}]` | `{"conteudo":"Informação sobre o serviço"}` | 201 + Location ou 200 DTO; 400 texto/resposta inválida; 403 edição alheia; DELETE com respostas retorna 409 |
| PUT/DELETE `/api/publicacoes/{id}/curtida` | Sem corpo | 200 `{publicacaoId,totalCurtidas,curtidaPeloUsuario}`; idempotente e autenticado |
| PUT/DELETE `/api/perfis/{id}/seguidores/me` | Sem corpo | 200 `EstadoSeguindoDTO`; autenticado; não expõe lista de pessoas; seguir a si mesmo é inválido |
| POST `/api/denuncias` | `{"tipoConteudo":"COMENTARIO_ANUNCIO","recursoId":123,"motivo":"SPAM"}` | 201 + Location `DenunciaDTO`; 400 motivo/conteúdo inválido, 409 duplicidade; GET individual autor/ADMIN |
| PATCH `/api/moderacao/denuncias/{id}` | `{"acao":"DESCARTAR"}` | 200 denúncia; ADMIN; 409 decisão incompatível com status |
| POST `/api/avaliacoes/{id}/contestacoes` | `{"justificativa":"O serviço foi realizado conforme os termos do acordo."}` | 201 + Location `ContestacaoAvaliacaoDTO`; somente profissional avaliado, 409 prazo/duplicidade |
| PATCH `/api/moderacao/contestacoes/{id}` | `{"acao":"MANTER","decisao":"A análise do conteúdo manteve a avaliação publicada."}` | 200 contestação; ADMIN; 400 justificativa curta, 409 já decidida |
| PATCH `/api/notificacoes/{id}` | `{"lida":true}` | 200 `NotificacaoDTO`; titular; 404 ausente ou de outra conta |
| GET `/api/painel` e `/api/painel/plataforma` | Sem corpo | 200 DTO de indicadores reais; plataforma exige ADMIN; USER recebe 403 |

Os exemplos completos de conversa/proposta/acordo/avaliação, os atores, os retornos de cada confirmação e os casos inválidos estão em [fluxo-negociacao.md](fluxo-negociacao.md), evitando repetir o mesmo roteiro aqui. Para sessão persistente, `POST /api/sessoes/atual` restaura JWT e `DELETE` revoga; ambos exigem `X-SkillSwap-Session: 1` e usam cookie HttpOnly. Sem cookie a restauração retorna 204; cookie inválido retorna 401. Nunca ler ou mover esse segredo para JavaScript.
