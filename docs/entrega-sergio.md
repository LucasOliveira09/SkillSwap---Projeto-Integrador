# Entrega do professor Sérgio — backend REST

Conferência local em 23/11/2026. Este documento trata somente de Spring Boot/JPA/MySQL/REST/segurança/Postman. O Angular, dashboard, publicação e diagramas do frontend do professor Thiago não foram modificados. Não representa nota atribuída, publicação ou validação de produção.

## Evidências dos requisitos

| Requisito | Situação e evidência |
| --- | --- |
| Pelo menos cinco entidades relacionadas | 23 entidades JPA; [ER completo](modelo-dados.md) e [UML de backend do grupo](diagrama-classes-backend.md) |
| MySQL e Spring Data JPA | Driver MySQL, repositories JPA, Flyway V1–V25 e `ddl-auto=validate`; `AceiteMysqlIsoladoTest` aprovado em MySQL 8.4/Docker isolado em 23/11/2026: 1 teste, 0 falhas, 0 erros e 0 ignorados, conforme saída Maven fornecida pelo responsável |
| CRUD de todas as entidades de domínio | Atendido com restrições (02/12/2026): sete entidades principais desde 23/11 e, agora, edição/exclusão com regras em proposta, conversa, mensagem, avaliação, contestação, denúncia e notificação; [matriz das 23](auditoria-crud.md) |
| Arquitetura em camadas | Controllers usam services; services usam repositories; DTOs e transações por domínio. Nenhum controller referencia repository diretamente |
| Duas regras reais no Service | Proibir proposta no próprio anúncio e exigir confirmação mútua antes de avaliar; `RegrasNegocioServiceTest`, `NegociacaoControllerTest`; [regras e consultas](regras-negocio.md) |
| Bean Validation e exceções | DTOs com `@Valid`, limites de texto/datas/notas/IDs; exceções personalizadas e `GlobalExceptionHandler` com `@RestControllerAdvice` |
| 400, 404 e 409 | Cobertos por `ConsultaIndividualCrudTest`, `IntegracaoAnuncioTest`, `SegurancaBasicEPainelTest`, `NegociacaoControllerTest` |
| Duas consultas personalizadas | JPQL em `AnuncioRepository.pesquisar` e `UsuarioRepository.buscarProfissionais`, expostas na API e testadas em filtros de anúncios/perfis |
| Spring Security / HTTP Basic | Basic e JWT preservados; autenticação nas mesmas contas persistidas; `SecurityConfig`/`PerfisAcesso` |
| Dois usuários e perfis USER/ADMIN | Contas demonstrativas persistidas, ativação explícita por configuração; `SegurancaBasicEPainelTest` confirma USER e ADMIN |
| Operação exclusiva de ADMIN | GET/DELETE usuários, filas de moderação e painel da plataforma; USER recebe 403 |
| Demonstrar 401 e 403 | Sem credenciais e senha inválida: 401; USER permitido: 200; USER na administração: 403; ADMIN permitido: 200. Testes passaram nesta rodada |
| Funcionalidade do PI | [Negociação](fluxo-negociacao.md): proposta → aceite → acordo → duas confirmações → avaliação; testes positivos, negativos e concorrentes |
| Postman e documentação | 130 requisições/130 respostas: 121 geradas contra MySQL 8.0.46 em 02/12/2026 e 9 HTTP/H2. Save Response manual ainda pendente; [API](documentacao-api.md) e README atualizados |

## CRUD: conclusão segura

Conferidos os controllers/services/repositories reais e os quatro GETs adicionados na auditoria anterior. Não havia outra operação faltante nas sete entidades principais que justificasse recriar a implementação: **Usuario, Anuncio, PublicacaoPortfolio, ExperienciaProfissional, CertificacaoProfissional, ComentarioAnuncio e ComentarioPublicacao**. Exclusões exigem autoria/perfil e ausência dos vínculos impeditivos descritos na matriz.

As nove entidades históricas (Conversa, Mensagem, Proposta, Acordo, Avaliacao, Denuncia, ContestacaoAvaliacao, EventoAcordo e AvaliacaoHistorico) preservam evidências e relacionamentos. Cancelar/ocultar/marcar leitura não equivale a DELETE. Não foram criadas exclusões físicas de histórico nem escrita arbitrária de trilhas de auditoria.

**Atualização de 02/12/2026:** o grupo optou por atender ao requisito literal sem perder evidências. Proposta, conversa, mensagem, avaliação, contestação e denúncia passaram a ter edição e exclusão **somente quando a regra de domínio permite** (autor, estado pendente/aberto, sem vínculos), com 409 nos demais casos; notificação ganhou consulta individual e exclusão. `Acordo`, `EventoAcordo` e `AvaliacaoHistorico` continuam sem exclusão física por serem o registro do negócio fechado e da auditoria. Testes: `CrudCompletoEntidadesTest`.

As três técnicas são SessaoPersistente, UploadUsuario e ItemVitrine; as quatro derivadas/dependentes são DisponibilidadeAnuncio, CurtidaPublicacao, Seguidor e Notificacao. Credenciais não recebem CRUD público; disponibilidade é gerida pelo anúncio; seguir/curtir usam PUT/DELETE idempotentes; notificações são geradas pelo sistema. Essa classificação explica o modelo, mas **não elimina o conflito com o requisito literal de CRUD para todas as entidades**. O professor deve avaliar a justificativa; não declarar conformidade integral.

## Conferência dos diagramas do grupo

Todos os dois Markdown e onze PNGs informados estão presentes. As entidades JPA não tiveram alteração em relação ao commit `2cf1ba3`; as diferenças posteriores de código principal estão em controllers/services de consulta. Nomes, tipos e atributos escalares das 23 entidades foram confrontados com o UML. Referências a entidades são representadas pelas associações; `java.time.LocalDateTime` e `LocalDateTime` são o mesmo tipo. Coleção de fotos é `@ElementCollection`, não uma 24ª entidade. Não foi criado terceiro conjunto de diagramas.

Correções mínimas no fonte `diagrama-classes-backend.md`, mantendo seções e organização:

- `Acordo` → `Proposta`: multiplicidade física `0..*` para uma proposta, conforme `@ManyToOne` sem UNIQUE; o service impede duplicação do aceite com bloqueio e testes concorrentes.
- `Avaliacao` → `Acordo`: a restrição SQL `(acordo_id,avaliador_id)` não limita fisicamente a dois avaliadores; multiplicidade física `0..*`. A regra atual do service permite somente o cliente proponente, portanto até uma avaliação no fluxo novo. O texto anterior sobre ambos os participantes avaliarem estava incorreto.
- Acrescentadas na visão geral as associações já presentes no código e nas vistas detalhadas: `Mensagem.anuncioContexto` e `AvaliacaoHistorico.editor`.

**Preservação:** `modelo-dados.md`, `diagrama-classes-frontend.md` e todos os PNGs permanecem byte a byte iguais aos recebidos (hashes conferidos). Os PNGs de backend eram snapshots de 19/11 com as multiplicidades antigas; em 02/12/2026 foram regenerados a partir do próprio Mermaid corrigido (mesmo renderizador e tema padrão), sem mudar classes nem layout do fonte. As versões de 19/11 continuam no histórico do Git (commit `586acf8`). A seção de métodos é uma seleção arquitetural, não catálogo exaustivo dos endpoints.

## Testes executados nesta rodada

JDK 21.0.9, Maven Wrapper, Spring Boot 4.0.8, sem `skipTests`.

| Execução | Resultado |
| --- | --- |
| `cd backend; ./mvnw.cmd -B -ntp test` antes da captura | 116 contabilizados: 115 aprovados, 1 ignorado, zero falhas/erros |
| `./mvnw.cmd -B -ntp -Dtest=EvidenciasPostmanSergioTest test` | 1 aprovado; nove chamadas HTTP de evidência mais preparação de dados |
| `./mvnw.cmd -B -ntp test` final | **117 contabilizados: 116 aprovados, 1 ignorado, zero falhas/erros; BUILD SUCCESS** |
| `./mvnw test` após o CRUD completo (02/12/2026) | **124 contabilizados: 123 aprovados, 1 ignorado, zero falhas/erros; BUILD SUCCESS** |

O novo `EvidenciasPostmanSergioTest` sobe Tomcat em porta aleatória de loopback, executa requisições com `HttpClient`, Basic real e leitura pública anônima, aplica as migrações e grava as nove respostas em `backend/target/evidencias-postman-sergio.json`. Não usa MockMvc para essas capturas. H2 em memória tem nome exclusivo; armazenamento de upload é temporário exclusivo do teste. Não acessa MySQL existente. Os demais testes cobrem repositories, services, controllers, validação, segurança e negociação. Não foi necessário executar/alterar Angular nesta rodada.

### Validação adicional com MySQL real — 23/11/2026

O responsável executou manualmente `AceiteMysqlIsoladoTest` em 23/11/2026, utilizando MySQL 8.4 em contêiner Docker isolado. Comando executado no PowerShell, dentro da pasta `backend`:

```powershell
.\mvnw.cmd -B -ntp "-Dtest=AceiteMysqlIsoladoTest" test
```

Resultado confirmado pela saída Maven fornecida pelo responsável:

```text
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Essa execução ocorreu separadamente da suíte anterior. Permanecem preservados os resultados daquela suíte: 116 aprovados, 1 ignorado, nenhuma falha/erro e BUILD SUCCESS; as execuções não foram somadas como uma única suíte. A validação adicional comprova a aprovação desse teste em MySQL real, mas não comprova uma verificação independente de persistência após reinicialização da API, que permanece não realizada.

## Postman: captura real e operação manual

Antes da alteração foram confirmadas **92 requisições, 83 respostas e as nove pendências listadas pelo responsável**. A coleção foi copiada para `.runtime/sergio/colecao-antes.json`; o importador também cria backup com timestamp antes de gravar. As nove respostas foram obtidas pelo teste HTTP isolado, com 200/201/204 esperados, e importadas sem modificar as 83 anteriores. Estado atual: **92 requisições, 92 respostas e zero requisições sem exemplo**. Esses nove exemplos são identificados como HTTP/H2 e têm data/hora de captura; não são alegados como MySQL nem como uso manual do Postman.

Os IDs e URLs `Location` dos exemplos pertencem ao banco descartável da captura, não a uma base compartilhada. Ao executar a coleção, os scripts capturam os novos IDs. Variáveis, Basic, scripts e respostas anteriores foram conferidos. Não exportar tokens pessoais. O gerador geral não foi executado sobre a coleção original.

Reproduzir a captura na raiz do repositório (usa JDK 21):

```powershell
cd backend
./mvnw.cmd -B -ntp '-Dtest=EvidenciasPostmanSergioTest' test
cd ..
node postman/importar-evidencias-sergio.mjs
```

O importador só preenche exemplos vazios e preserva os existentes. Para produzir novas evidências de uma rodada posterior sem apagar as atuais, exportar/guardar uma cópia e revisar explicitamente os exemplos no Postman.

**Save Response obrigatório:** importar a coleção, usar API local com banco descartável e contas demonstrativas, executar as pastas 01–09 em ordem. Na pasta 05 consultar experiência/certificação antes de excluir; na pasta 07 consultar comentário. Na pasta 10 selecionar JPG/PNG/GIF no multipart `file`, executar upload → criar publicação → criar comentário → consultar → excluir comentário → excluir publicação. Em cada uma das nove requisições, clicar em **Save Response → Save as example**, conferir o status/body real e exportar uma cópia da coleção. Manter os exemplos atuais, identificar a nova rodada e não tratar IDs antigos como registros existentes. Save Response manual permanece pendente, mesmo com os exemplos HTTP já capturados; o teste MySQL separado foi aprovado conforme a validação adicional acima. Não havia Newman/Postman CLI disponível.

## Compatibilidade e revisão final

Não houve alteração em código principal de backend nesta rodada; os quatro GETs anteriores são aditivos e permanecem. Nenhuma URL, método, DTO, JWT/Basic ou resposta consumida pelo Angular foi alterada. `git diff --name-only` para `src/`, `angular.json`, `package.json`, lockfile e arquivos Compose/proxy não retornou alterações. Diagramas do frontend não foram editados. Hashes dos materiais protegidos foram comparados antes/depois. README atualizado foi complementado, sem importar versões antigas do pacote de diagramas.

`git diff --check`, JSON/scripts da coleção e links locais foram conferidos. Alterações da auditoria anterior permanecem locais e não foram revertidas. Nenhum commit, push, reset ou publicação foi executado.

## Pendências para o responsável

1. **Concluído:** executar `AceiteMysqlIsoladoTest` em MySQL real descartável — aprovado pelo responsável em 23/11/2026, com 1 teste, 0 falhas, 0 erros e 0 ignorados. **Não realizada:** verificação independente de persistência após reinicialização da aplicação.
2. Demonstrar Save Response manual e exportar a rodada do Postman; as nove respostas HTTP/H2 já estão disponíveis.
3. Apresentar justificativas do CRUD parcial ao Sérgio; não afirmar nota integral.
4. Solicitar ao autor somente atualização dos rótulos divergentes nos PNGs de backend, preservando layout; até lá usar fonte Mermaid/ER corrigido. Não alterar material do Thiago.
