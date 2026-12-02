# Auditoria CRUD do backend

Revisão em 23/11/2026 das **23 entidades JPA**. O inventário físico e as cardinalidades estão no [modelo de dados](modelo-dados.md); contratos, autenticação e erros em [documentação da API](documentacao-api.md). Não há entidade `Habilidade`: a oferta usa `Anuncio`, categoria enum e habilidade desejada textual. Categoria não é tabela CRUD.

## Matriz de conformidade

Rotas abaixo têm prefixo `/api`. `—` significa operação ausente na API, não sucesso implícito. `Interno` identifica gravação por outro fluxo; **não equivale a POST público nem a CRUD completo**. GET lista/ID são distintos. Cancelamento é atualização de estado, não DELETE nem exclusão lógica genérica.

| Entidade | POST | GET lista | GET ID | PUT/PATCH | DELETE | Situação |
| --- | --- | --- | --- | --- | --- | --- |
| Usuario | `/usuarios` | `/usuarios` ADMIN | `/usuarios/{id}` público | PUT `/usuarios/{id}` próprio | `/usuarios/{id}` ADMIN; 409 com histórico | Completo com restrições |
| Anuncio | `/anuncios` | `/anuncios`, `/anuncios/meus` | `/anuncios/{id}`, `/anuncios/meus/{id}` | PUT e PATCH `/anuncios/{id}` dono | `/anuncios/{id}` dono; 409 com vínculos | Completo com restrições |
| DisponibilidadeAnuncio | Interno ao POST anúncio | No DTO anúncio | — individual | Substituição no PUT anúncio | Retirada no PUT ou exclusão do anúncio | Parte do agregado; sem CRUD independente |
| Conversa | `/conversas` (201/200); alias por anúncio | `/conversas` participante | `/conversas/{id}` participante | PATCH `/conversas/{id}/leitura` | `/conversas/{id}` participante; 409 se houver proposta (02/12) | Completo com restrições; conversa com proposta é histórico |
| Mensagem | `/conversas/{id}/mensagens`; legado por acordo | Mesma coleção | Mesma coleção + `/{mensagemId}` | PUT `/conversas/{id}/mensagens/{mensagemId}` autor (02/12) | Mesma rota, autor (02/12); 409 em mensagem de proposta/acordo | Completo com restrições |
| Proposta | `/conversas/{id}/propostas`; legado por anúncio | `/propostas?direcao=` | `/propostas/{id}` participante | PUT `/propostas/{id}` termos, só pendente (02/12); PATCH por ator e estado | `/propostas/{id}` proponente, pendente ou cancelada (02/12); 409 se aceita ou recusada | Completo com restrições |
| Acordo | Interno ao aceite da proposta | `/acordos` participante | `/acordos/{id}` participante | PATCH `/acordos/{id}` confirmação/cancelamento | — | Parcial; criação derivada e histórico |
| EventoAcordo | Interno às transições | `/acordos/{id}/eventos` participante | — | — | — | Trilha de auditoria imutável |
| Avaliacao | `/acordos/{id}/avaliacoes` cliente | Por acordo, anúncio ou usuário | `/acordos/{id}/avaliacoes/{avaliacaoId}` participante | PUT edição única; PATCH resposta | `/acordos/{id}/avaliacoes/{avaliacaoId}` autor (02/12); 409 se respondida, denunciada, contestada ou ocultada | Completo com restrições |
| AvaliacaoHistorico | Interno à edição | — | `/moderacao/avaliacoes/{id}/historico` ADMIN, por avaliação | — | — | Auditoria privada; não CRUD |
| ContestacaoAvaliacao | `/avaliacoes/{id}/contestacoes` avaliado | Mesma coleção avaliado; `/moderacao/contestacoes` ADMIN | Coleção do avaliado + `/{contestacaoId}` | PUT justificativa antes da análise (02/12); PATCH `/moderacao/contestacoes/{id}` ADMIN | `/avaliacoes/{id}/contestacoes/{contestacaoId}` antes da análise (02/12); 409 depois | Completo com restrições |
| Denuncia | `/denuncias` autenticado | `/denuncias` próprias (02/12); `/moderacao/denuncias` ADMIN | `/denuncias/{id}` autor ou ADMIN | PUT `/denuncias/{id}` autor antes da análise (02/12); PATCH `/moderacao/denuncias/{id}` ADMIN | `/denuncias/{id}` autor antes da análise (02/12); 409 depois | Completo com restrições |
| PublicacaoPortfolio | `/publicacoes` autor | `/publicacoes` próprio; `/perfis/{id}/publicacoes` público | `/publicacoes/{id}` público | PATCH `/publicacoes/{id}` autor | `/publicacoes/{id}` autor | Completo; alteração parcial de legenda |
| ComentarioAnuncio | `/anuncios/{id}/comentarios` autenticado | Mesma coleção público | Mesma coleção + `/{comentarioId}` público (adicionado) | PUT individual autor | Individual autor; 409 se respostas | Completo com restrições |
| ComentarioPublicacao | `/publicacoes/{id}/comentarios` autenticado | Mesma coleção público | Mesma coleção + `/{comentarioId}` público (adicionado) | PUT individual autor | Individual autor; 409 se respostas | Completo com restrições |
| CurtidaPublicacao | —; criação por PUT idempotente | Contagem no DTO publicação | Estado no DTO publicação | PUT `/publicacoes/{id}/curtida` | Mesma rota próprio | Associação; sem listagem de pessoas |
| Seguidor | —; criação por PUT idempotente | Só contagem pública | `/perfis/{id}/seguidores/me` próprio | PUT mesma rota | Mesma rota próprio | Associação privada, sem CRUD genérico |
| ExperienciaProfissional | `/experiencias` próprio | Mesma coleção própria; por perfil público | `/experiencias/{id}` próprio (adicionado) | PUT individual próprio | Individual próprio | Completo |
| CertificacaoProfissional | `/certificacoes` próprio | Mesma coleção própria; por perfil público | `/certificacoes/{id}` próprio (adicionado) | PUT individual próprio | Individual próprio | Completo |
| Notificacao | Interno aos eventos de negócio | `/notificacoes` próprio | `/notificacoes/{id}` próprio (02/12) | PATCH `/notificacoes/{id}` leitura própria | `/notificacoes/{id}` próprio (02/12) | Completo; criação pelo sistema |
| UploadUsuario | `/uploads` multipart | — registros; `/uploads/uso` agregado | `/uploads/{nomeArquivo}` acesso condicionado | —; associação pelo recurso | Limpeza interna após retenção | Registro técnico; sem CRUD público de quota |
| SessaoPersistente | Login com header de sessão | — | — segredo não exposto | POST `/sessoes/atual` restaura JWT | `/sessoes/atual` revoga cookie | Ciclo de credencial, sem CRUD de hashes |
| ItemVitrine | Carga inicial idempotente | `/vitrine` público | — | — | — | Configuração editorial; não CRUD público |

## Evidência por camada

## Classificação para a entrega do Sérgio

Classificação por responsabilidade predominante, sem retirar entidades da exigência acadêmica: **principais** — Usuario, Anuncio, PublicacaoPortfolio, ExperienciaProfissional, CertificacaoProfissional, ComentarioAnuncio, ComentarioPublicacao (7, com CRUD completo e restrições); **históricas** — Conversa, Mensagem, Proposta, Acordo, Avaliacao, Denuncia, ContestacaoAvaliacao, EventoAcordo, AvaliacaoHistorico (9, preservam negociações/evidências); **técnicas** — SessaoPersistente, UploadUsuario, ItemVitrine (3, credenciais/armazenamento/configuração); **derivadas ou dependentes** — DisponibilidadeAnuncio, CurtidaPublicacao, Seguidor, Notificacao (4, agregados, associações e avisos do sistema).

Revisão do Sérgio: os quatro GETs acrescentados anteriormente já estão implementados e testados. Não se encontrou outra lacuna nas sete entidades principais que justificasse recriar CRUD. Não há justificativa para habilitar criação arbitrária de avisos/credenciais/auditoria ou apagar histórico apenas para preencher a matriz. O conflito com o CRUD literal permanece documentado em [entrega-sergio.md](entrega-sergio.md); criação por PUT de associações é REST idempotente, mas não deve ser contada como POST existente.

**Atualização de 02/12/2026:** para atender ao requisito literal sem apagar histórico relevante, as entidades de negociação e moderação ganharam edição e exclusão **com regras de domínio** na camada Service: só o autor altera; proposta aceita ou recusada, conversa com proposta, mensagens de proposta/acordo, avaliação respondida/denunciada/contestada/ocultada e denúncias/contestações já analisadas respondem 409. Testes em `CrudCompletoEntidadesTest` (7 casos) e evidências na pasta 11 da coleção Postman. Seguem sem CRUD público apenas `Acordo` (nasce do aceite e é encerrado por cancelamento), as trilhas `EventoAcordo` e `AvaliacaoHistorico` e as técnicas `SessaoPersistente`, `UploadUsuario` e `ItemVitrine`.

### Localização das camadas

Classes em `backend/src/main/java/com/skillswap/api/`. Os nomes abaixo permitem localizar a implementação sem criar uma API administrativa artificial para toda tabela.

| Entidade(s) | Controller | Service | Repository | DTOs de entrada/saída |
| --- | --- | --- | --- | --- |
| Usuario | `UsuarioController`, `PerfilController`, `infra/security/AuthController` | `UsuarioService` | `UsuarioRepository` | `RegisterDTO`, `UpdatePerfilDTO`, `PerfilDTO`, `TokenDTO` |
| Anuncio, DisponibilidadeAnuncio | `AnuncioController` | `AnuncioService` | `AnuncioRepository`, `DisponibilidadeAnuncioRepository` | `AnuncioRequestDTO`, `AtualizarStatusAnuncioDTO`, `AnuncioResponseDTO`, `DisponibilidadeAnuncioDTO` |
| Conversa | `ConversaController` | `ConversaService` | `ConversaRepository` | records `CriarConversa`, `PrimeiroContato`, `Leitura`; `ConversaDTO` |
| Mensagem | `ConversaController`, `MensagemController` | `ConversaService`, `MensagemService` | `MensagemRepository` | `MensagemRequestDTO`, `MensagemConversaDTO`, `MensagemResponseDTO` |
| Proposta | `PropostaController` | `PropostaService` | `PropostaRepository` | `PropostaRequestDTO`, `PropostaConversaRequestDTO`, `AtualizarStatusPropostaDTO`, `PropostaResponseDTO` |
| Acordo, EventoAcordo | `AcordoController` | `AcordoService`, `EventoAcordoService` | `AcordoRepository`, `EventoAcordoRepository` | `AtualizarStatusAcordoDTO`, `AcordoResponseDTO`, `EventoAcordoDTO` |
| Avaliacao, AvaliacaoHistorico | `AvaliacaoController`, `AvaliacaoHistoricoController` | `AvaliacaoService` | `AvaliacaoRepository`, `AvaliacaoHistoricoRepository` | `AvaliacaoRequestDTO`, `EditarAvaliacaoDTO`, `RespostaAvaliacaoDTO`, `AvaliacaoResponseDTO`, `AvaliacaoHistoricoDTO` |
| ContestacaoAvaliacao | `ContestacaoAvaliacaoController` | `ContestacaoAvaliacaoService` | `ContestacaoAvaliacaoRepository` | `CriarContestacaoAvaliacaoDTO`, `DecidirContestacaoAvaliacaoDTO`, `ContestacaoAvaliacaoDTO` |
| Denuncia | `ModeracaoController` | `ModeracaoService` | `DenunciaRepository` | `CriarDenunciaDTO`, `DecisaoModeracaoDTO`, `DenunciaDTO` |
| PublicacaoPortfolio, CurtidaPublicacao | `PerfilController`, `CurtidaPublicacaoController` | `PublicacaoPortfolioService` | `PublicacaoPortfolioRepository`, `CurtidaPublicacaoRepository` | `CriarPublicacaoPortfolioDTO`, `AtualizarLegendaPublicacaoDTO`, `PublicacaoPortfolioDTO`, `CurtidaPublicacaoDTO` |
| ComentarioAnuncio | `ComentarioAnuncioController` | `ComentarioAnuncioService` | `ComentarioAnuncioRepository` | `ComentarioAnuncioRequestDTO`, `EditarComentarioDTO`, `ComentarioAnuncioDTO` |
| ComentarioPublicacao | `ComentarioPublicacaoController` | `ComentarioPublicacaoService` | `ComentarioPublicacaoRepository` | `ComentarioPublicacaoRequestDTO`, `EditarComentarioDTO`, `ComentarioPublicacaoDTO` |
| Seguidor | `SeguidorController` | `SeguidorService` | `SeguidorRepository` | `EstadoSeguindoDTO` |
| ExperienciaProfissional | `ExperienciaProfissionalController` | `ExperienciaProfissionalService` | `ExperienciaProfissionalRepository` | `AtualizarExperienciaProfissionalDTO`, `ExperienciaProfissionalDTO` |
| CertificacaoProfissional | `CertificacaoProfissionalController` | `CertificacaoProfissionalService` | `CertificacaoProfissionalRepository` | `AtualizarCertificacaoProfissionalDTO`, `CertificacaoProfissionalDTO` |
| Notificacao | `NotificacaoController` | `NotificacaoService` | `NotificacaoRepository` | `AtualizarLeituraNotificacaoDTO`, `NotificacaoDTO` |
| UploadUsuario | `UploadController` | `UploadService`, `LimpezaUploadsAgendada` | `UploadUsuarioRepository` | multipart, `UploadResponseDTO`, `UsoArmazenamentoDTO` |
| SessaoPersistente | `infra/security/SessaoController`, `AuthController` | `SessaoPersistenteService` | `SessaoPersistenteRepository` | `LoginDTO`, `TokenDTO`; cookie HttpOnly |
| ItemVitrine | `VitrineController` | `VitrineService`, carga `VitrineInicial` | `ItemVitrineRepository` | records de apresentação de `VitrineService` |

## Validação e acesso

Os controllers dependem de services, sem referências diretas a repositories (busca `rg Repository ... -g '*Controller.java'` sem ocorrências). DTOs usam Bean Validation e `@Valid`; limites de paginação usam `@Min`/`@Max`, IDs novos usam `@Positive`. Preço usa `@DecimalMin`/`@Digits`; datas profissionais usam `@PastOrPresent`; notas usam `@Min(1)`/`@Max(5)`. Regras cruzadas permanecem nos services. Não foi necessário adicionar `@PositiveOrZero` onde o domínio exige valor estritamente positivo.

As novas consultas de experiência/certificação usam `findByIdAndUsuarioId`: outra conta recebe 404, mesmo com perfil público. Consultas públicas de comentários verificam o recurso pai, o ID e `moderadaOculta=false`, sem e-mail ou credenciais. Perfil pausado ou pai indisponível retorna 404. Os contratos existentes permanecem disponíveis.

## Correções e limites

Foram adicionados quatro GETs nos endereços já enviados pelo `Location` do POST. `ConsultaIndividualCrudTest` cobre 6 casos parametrizados/individuais de integração (leitura, exclusão seguida de 404, 400, 401, acesso alheio, moderação e privacidade). `PerfilControllerTest` cobre criação/edição/exclusão profissional; `SegurancaBasicEPainelTest` cobre exclusões de usuário/anúncio. Os fluxos de negociação e moderação têm testes próprios.

**CRUD de todas as entidades permanece parcialmente atendido na leitura literal do enunciado.** Cancelar proposta/acordo, ocultar avaliação e marcar leitura não são exclusões. Não foi introduzido DELETE em histórico comercial, decisões ou mensagens para simular conformidade. Também não foi criado CRUD de credenciais, trilha de auditoria, vitrine ou quota. A avaliação acadêmica deve considerar explicitamente essas justificativas; não há garantia de pontuação integral.

Mensagens imutáveis e recursos derivados seguem ADRs 005–009 e a política de avaliações. Acrescentar edição de termos já enviados, apagar avaliações verificadas ou excluir evidências exigiria uma nova regra de produto e controles históricos; não há justificativa segura para fazê-lo apenas para preencher a tabela.
