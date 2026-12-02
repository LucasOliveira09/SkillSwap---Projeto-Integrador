# Conferência dos requisitos da entrega

Mapa dos dois trabalhos autorizados pelos respectivos professores: **Sérgio — Padrões de Desenvolvimento Web (backend REST)** e **Thiago — Projeto Integrador (Angular e aplicação publicada)**. Base preservada de 17/11/2026, conciliada com o código, README e registros mais recentes em 23/11/2026. Esta atualização documental não executou testes nem validou o site. A auditoria não atribui nota: atendimento técnico e pontuação final são decisões distintas.

Legenda: ✅ atendido · ◐ parcialmente atendido · ⏳ pendente.

**Evidência atual do Sérgio:** [entrega-sergio.md](entrega-sergio.md) registrou em 23/11 a suíte Maven com 117 testes; após o CRUD completo de 02/12 a suíte tem 124 testes contabilizados (123 aprovados e 1 ignorado), sem falhas/erros, e a execução adicional manual de `AceiteMysqlIsoladoTest` em MySQL 8.4/Docker isolado em 23/11/2026: 1 teste, 0 falhas, 0 erros, 0 ignorados e BUILD SUCCESS. São execuções separadas, não uma suíte somada. A coleção tem 130 requisições e 130 exemplos de resposta (121 gerados contra MySQL 8.0.46 em 02/12/2026 e 9 HTTP/H2 reais); a demonstração manual do Save Response não foi realizada. Persistência após reinicialização da API não foi verificada independentemente nessa validação adicional.

## Professor Sérgio — Backend REST com Spring Boot (Padrões de Desenvolvimento Web)

| Requisito | Situação | Onde |
| --- | --- | --- |
| Domínio do PI autorizado pelo professor | ✅ | SkillSwap autorizado expressamente pelo professor, conforme instrução do responsável nesta auditoria; não exige copiar/adaptar e-commerce. Histórico da base em [ADR-004](decisions/004-integra-backend-github.md) |
| ≥ 5 entidades JPA relacionadas e coerentes com o domínio | ✅ | `Usuario`, `Anuncio`, `Conversa`, `Proposta`, `Acordo`, `Avaliacao`, `Mensagem`, `ComentarioAnuncio`, `PublicacaoPortfolio`, `ExperienciaProfissional`, `Denuncia` e outras |
| Persistência em MySQL | ✅ | `application.yml`, Spring Data JPA, Flyway V1–V25 e `ddl-auto=validate`; teste MySQL 8.4 isolado aprovado pelo responsável em 23/11/2026 (1 teste, 0 falhas/erros/ignorados); sem comprovação independente de persistência após reinício |
| Diagrama de classes ou ER | ✅ | [ER completo](modelo-dados.md), com 23 entidades, coleção de fotos e PK/FK/cardinalidades; [classes do backend](diagrama-classes-backend.md) e PNGs em [diagramas/](diagramas/). PNGs são snapshots do grupo; ressalvas de multiplicidade no fonte UML |
| CRUD completo de todas as entidades de domínio | ✅ | [auditoria-crud.md](auditoria-crud.md). Quatro GETs individuais (23/11) e, em 02/12, edição e exclusão de proposta, conversa, mensagem, avaliação, contestação, denúncia e notificação, cada uma com regra de domínio que responde 409 quando apagar quebraria o histórico. Acordo nasce do aceite e é encerrado por cancelamento; eventos e histórico de edição são trilhas de auditoria |
| Métodos HTTP e códigos corretos | ✅ | 201 + `Location` na criação, 204 em exclusões, PATCH para mudança de estado |
| Arquitetura Entity → Repository → Service → Controller; controllers sem repositories | ✅ | Pacotes por domínio; controllers dependem apenas de services |
| ≥ 2 regras de negócio no Service | ✅ | [Regras de negócio](documentacao-api.md#regras-de-negócio-camada-service) (11 regras) |
| Bean Validation com `@Valid` | ✅ | DTOs `record` com `@NotBlank`, `@Size`, `@Email`, `@Min`, `@Max`, `@DecimalMin`, `@Digits`, `@PastOrPresent`, `@Pattern`, `@Positive` |
| Exceção personalizada + `@RestControllerAdvice` | ✅ | `infra/exception/` (`ConflitoException`, `NaoEncontradoException`, `NaoAutorizadoException`, `GlobalExceptionHandler`) |
| Demonstrar 400, 404 e 409 com mensagens claras | ✅ | Pastas 02, 03, 06, 07 e 09 da coleção Postman |
| ≥ 2 consultas personalizadas | ✅ | [Consultas personalizadas](documentacao-api.md#consultas-personalizadas-spring-data-jpa) (JPQL, método derivado e nativa) |
| Spring Security com HTTP Basic | ✅ | `infra/security/SecurityConfig.java` (`httpBasic`) |
| ≥ 2 usuários e ≥ 2 perfis | ✅ | `UsuariosDemonstracao` (admin, profissional, cliente) e `PerfisAcesso` (`USER`, `ADMIN`) |
| Operação restrita a um perfil | ✅ | `GET/DELETE /api/usuarios`, `/api/moderacao/**`, `/api/painel/plataforma` exigem `ADMIN` |
| Diferença entre 401 e 403 | ✅ | Pasta 01 da coleção; teste `SegurancaBasicEPainelTest` |
| Funcionalidade específica do PI | ✅ | Negociação: conversa → proposta → aceite (acordo) → conclusão mútua → avaliação verificada (pasta 06) |
| Coleção Postman com respostas salvas, exportada em JSON, com variáveis | ◐ | `postman/projeto-integrador.postman_collection.json`: 130 requisições e 130 respostas (121 MySQL + 9 HTTP/H2 reais); Save Response manual ainda precisa ser demonstrado |
| Somente credenciais de teste | ✅ | Contas `@skillswap.dev` com senhas exclusivas de teste |
| README com nome, descrição, objetivo, tecnologias, execução e integrantes | ✅ | [README](../README.md) |
| Documentação dos endpoints | ✅ | [documentacao-api.md](documentacao-api.md) |

## Professor Thiago — Projeto Integrador (Angular + publicação)

Implementação presente e testes locais não comprovam, sozinhos, funcionamento integral da versão publicada. Há registros históricos de fluxos e publicação em [backend.md](backend.md) e [tasks/plan.md](../tasks/plan.md), mas eles não identificam uma validação prática completa dos três itens abaixo na versão atual da entrega. Essas evidências históricas são preservadas, sem estender seu alcance.

| Requisito | Situação | Onde |
| --- | --- | --- |
| Angular com `standalone: false` e NgModules | ✅ | `src/app/app.module.ts`, módulos em `src/app/features/*/*.module.ts`, schematic em `angular.json` ([ADR-009](decisions/009-ngmodules-e-http-basic-entrega-final.md)) |
| Roteamento habilitado; SSR/SSG desabilitado | ✅ | `AppRoutingModule` e rotas filhas por módulo; `angular.json` sem `ssr`/`prerender` |
| Angular Material aplicado | ✅ | `src/app/shared/material.module.ts`; tema em `src/styles.scss` |
| ≥ 4 entidades de negócio relacionadas | ✅ | Usuário, Anúncio, Proposta, Acordo, Avaliação, Conversa/Mensagem, Portfólio |
| CRUD das entidades principais pela interface | ⏳ validação prática | Telas implementadas em *Meus anúncios*, *Editar perfil* e *Mensagens*. Validar operações, permissões e persistência na aplicação publicada; código existente não comprova CRUD integral pela interface |
| Dashboard com ≥ 3 KPIs calculados dos dados | ⏳ validação prática | `/painel` e API de indicadores implementados, com testes locais do backend. Conferir na aplicação publicada pelo menos três KPIs contra registros reais, incluindo acesso USER/ADMIN |
| Fluxo principal de ponta a ponta pela interface | ⏳ validação prática | Percorrer cadastro → anúncio → conversa → proposta → aceite → confirmação mútua → avaliação na versão publicada; testes de API e registros históricos não substituem essa demonstração atual |
| Repositório Git versionado e atualizado | ✅ | Este repositório |
| Aplicação publicada em nuvem, com instruções de acesso | ◐ | Endereço indicado no [README](../README.md): [SkillSwap publicado](https://skillswap.vizihub.com.br). Publicação tem registros históricos; disponibilidade atual, correspondência com a versão local e acesso de apresentação precisam de conferência. A URL não comprova o fluxo completo |
| Diagrama de classes | ✅ | [Classes do frontend](diagrama-classes-frontend.md), [classes do backend](diagrama-classes-backend.md) e imagens `fe-*`/`be-*` em [diagramas/](diagramas/); [ER](modelo-dados.md) complementar. Materiais do grupo presentes e preservados; ressalvas dos PNGs de backend documentadas |

## Professor Sérgio — Conformidade com os 10 pontos — 23/11/2026

As pontuações abaixo são **pesos do enunciado, não notas atribuídas ao projeto**. O professor deve avaliar as evidências e as limitações. A versão local auditada não representa versão publicada.

| Critério | Pontuação | Situação | Evidência no código / arquivos | Testes correspondentes e observações |
| --- | ---: | --- | --- | --- |
| Modelagem de dados e relacionamentos | 0,8 | atendido | 23 `@Entity`, migrações V1–V25; [ER](modelo-dados.md), [UML backend](diagrama-classes-backend.md) e PNGs do grupo | Flyway e `ddl-auto=validate` em testes; `AceiteMysqlIsoladoTest` aprovado em MySQL real em 23/11/2026. Fonte UML corrige multiplicidades antigas ainda presentes em PNGs |
| Implementação das operações CRUD | 1,2 | atendido | [Matriz das 23 entidades](auditoria-crud.md): GETs individuais e edição/exclusão com regras nas entidades de negociação e moderação | `CrudCompletoEntidadesTest` (7 casos), `ConsultaIndividualCrudTest` (6 casos), `PerfilControllerTest`, `SegurancaBasicEPainelTest`; pasta 11 do Postman |
| Arquitetura em camadas | 1,3 | atendido | Controllers → services → repositories; pacotes por domínio e DTOs | Inspeção estática sem repositories em controllers; contextos MockMvc/JPA; sem refatoração geral |
| Implementação das regras de negócio | 1,3 | atendido | [RN-01 a RN-11](regras-negocio.md); `PropostaService`, `AcordoService`, `AvaliacaoService`, `ModeracaoService` | 2 testes novos diretos em `RegrasNegocioServiceTest`, positivos/negativos; negociação e concorrência existentes |
| Validação de dados e tratamento de exceções | 0,9 | atendido | DTOs/`@Valid`, `GlobalExceptionHandler`, exceções personalizadas | `SegurancaBasicEPainelTest`, `NegociacaoControllerTest`, `ConsultaIndividualCrudTest`: 400/401/403/404/409; indisponibilidade preserva 503 |
| Consultas personalizadas com Spring Data JPA | 0,4 | atendido | JPQL `AnuncioRepository.pesquisar`, `UsuarioRepository.buscarProfissionais`; [evidências](regras-negocio.md#consultas-personalizadas-comprovadas) | `IntegracaoAnuncioTest` e filtros em `PerfilControllerTest`; consultas expostas pela API |
| Autenticação e autorização com Spring Security | 1,4 | atendido | `SecurityConfig`, `DaoAuthenticationProvider`, `PerfisAcesso`, `UsuariosDemonstracao`; Basic e JWT | `SegurancaBasicEPainelTest`: sem credenciais 401, senha inválida 401, USER 200, USER em ADMIN 403, ADMIN 200; sessões/JWT com testes próprios |
| Testes e evidências utilizando Postman | 0,8 | parcialmente atendido | Coleção JSON: 130 requisições, 130 exemplos (121 MySQL + 9 HTTP/H2 reais) e asserções HTTP | JSON/variáveis/scripts conferidos; Save Response manual e validação MySQL dos novos exemplos pendentes; ver entrega-sergio.md |
| Funcionalidade específica do Projeto Integrador | 0,9 | atendido | Proposta → acordo → conclusão mútua → avaliação; [roteiro](fluxo-negociacao.md) | `NegociacaoControllerTest`, `ConversaAnuncioTest`, testes concorrentes e de services; aceite concorrente aprovado em MySQL real. O teste adicional não comprova sozinho toda a API, reinício nem fluxo pela interface publicada |
| Documentação e organização do repositório | 1,0 | atendido | README/API/requisitos preservados e complementados; modelo, matriz, regras e roteiro | Links locais, scripts Postman e diff conferidos; integrantes preservados; sem commit/push |
| TOTAL | 10,0 | Não representa nota concedida | Pesos acadêmicos originais | As limitações continuam registradas |

## Resultados registrados — execuções anteriores, sem nova execução nesta atualização

Os comandos abaixo foram executados nas auditorias anteriores, conforme [entrega-sergio.md](entrega-sergio.md), README e [dependencias.md](dependencias.md). Não se somam execuções de testes isolados à suíte geral. Resultados de Angular/auditoria npm são registros locais históricos e não prova dos requisitos práticos do Thiago na publicação.

| Comando / inspeção | Resultado observado |
| --- | --- |
| `cd backend; ./mvnw.cmd -B -ntp test` (inicial) | 108 contabilizados: 107 aprovados, 1 ignorado, zero falhas/erros |
| `./mvnw.cmd -B -ntp -Dtest=ConsultaIndividualCrudTest test` | 6 aprovados, zero falhas/erros |
| `./mvnw.cmd -B -ntp test` (antes da captura HTTP) | Registro anterior: 116 contabilizados, 115 aprovados, 1 ignorado, zero falhas/erros; BUILD SUCCESS |
| `./mvnw.cmd -B -ntp test` (suíte de 23/11) | 117 contabilizados: 116 aprovados, 1 ignorado, zero falhas/erros; BUILD SUCCESS, com JDK 21.0.9; ver entrega-sergio.md |
| `./mvnw test` (suíte final, 02/12/2026, após o CRUD completo) | **124 contabilizados: 123 aprovados, 1 ignorado, zero falhas/erros; BUILD SUCCESS** |
| `.\mvnw.cmd -B -ntp "-Dtest=AceiteMysqlIsoladoTest" test` (adicional manual, 23/11/2026) | **1 teste, 0 falhas, 0 erros e 0 ignorados; BUILD SUCCESS**, MySQL 8.4 em Docker isolado. Resultado fornecido pelo responsável, separado da suíte anterior |
| `npm ci` | Lockfile preservado e scripts bloqueados por `.npmrc`; primeira tentativa restrita falhou por acesso, repetição autorizada passou |
| `npm run typecheck` / `npm run build` | Passaram; build em `dist/skillswap` |
| `npm run test:ci` | **136 aprovados**, Chrome Headless 158 |
| `npm audit --omit=dev --json` | Zero vulnerabilidades de produção |
| `npm audit --json` | 19 avisos: 18 moderados, 1 alto, na árvore de desenvolvimento; sem corrigir versões automaticamente; ver [dependencias.md](dependencias.md) |
| Coleção Postman | 130 requisições/130 exemplos de resposta: 121 gerados contra MySQL 8.0.46 em 02/12/2026 + 9 HTTP/H2 reais; scripts e variáveis conferidos na rodada de captura. Save Response manual não realizado |
| Repositório | `main` preservada; `git diff --check` sem erros; alterações locais sem commit/push |

O Node disponível era **26.13.0**, fora das faixas declaradas (20.19+, 22.12+ ou 24.x), com aviso `EBADENGINE`. As verificações passaram nesse ambiente; reproduzir com versão aceita, sem mudar `package.json` para esconder o aviso. Não houve alteração de interface; conferência visual/responsiva não se aplica aos quatro GETs acrescentados.

O teste MySQL estava ignorado na suíte geral por falta de configuração naquele ambiente; essa é a razão histórica do único ignorado. Posteriormente, o responsável executou `AceiteMysqlIsoladoTest` separadamente com sucesso em MySQL 8.4/Docker isolado em 23/11/2026, incluindo a expectativa corrigida de 409 no aceite duplicado. Portanto, a execução isolada não permanece pendente. O resultado não altera retroativamente a contagem da suíte geral nem comprova verificação independente de persistência após reinicialização da aplicação.

## Reprodução MySQL isolada

Receita de reprodução preservada; os comandos de preparação abaixo não são apresentados como transcrição da execução manual do responsável. O teste adicional aprovado está registrado acima. Para reproduzir, iniciar Docker Desktop e usar exclusivamente container/schema novo, sem dados reais. Porta limitada ao loopback; não alterar Compose/proxy público nem usar banco existente.

```powershell
docker run --name skillswap-auditoria-mysql --rm --tmpfs /var/lib/mysql -p 127.0.0.1:33317:3306 -e MYSQL_DATABASE=skillswap_auditoria -e MYSQL_USER=skillswap_teste -e MYSQL_PASSWORD=Teste@Mysql2026 -e MYSQL_ROOT_PASSWORD=Root@TesteMysql2026 -d mysql:8.4
# Aguarde o MySQL ficar pronto; repita o ping até responder que está ativo:
docker exec skillswap-auditoria-mysql mysqladmin ping -h 127.0.0.1 -u skillswap_teste -pTeste@Mysql2026
$env:JAVA_HOME = 'C:/Program Files/Eclipse Adoptium/jdk-21.0.9.10-hotspot'
$env:SKILLSWAP_MYSQL_TEST_URL = 'jdbc:mysql://127.0.0.1:33317/skillswap_auditoria?serverTimezone=America/Sao_Paulo'
$env:SKILLSWAP_MYSQL_TEST_USER = 'skillswap_teste'
$env:SKILLSWAP_MYSQL_TEST_PASSWORD = 'Teste@Mysql2026'
cd backend
./mvnw.cmd -B -ntp '-Dtest=AceiteMysqlIsoladoTest' test
```

São credenciais exclusivas de teste descartável. Esse teste aplica Flyway, cria dados sintéticos e exercita aceite concorrente; não valida sozinho toda a API ou reinício. Para persistência após reinício, usar outro ambiente dedicado seguindo [backend.md](backend.md), criar dados pela API, reiniciar somente a API e conferir os mesmos IDs/conteúdos. Nunca usar o público para essa evidência.

## Evidências Postman e apresentação

1. Usar JDK 21 e Node aceito. Em banco local de demonstração, iniciar MySQL/API pelos scripts do README com `DEMO_USERS_ENABLED=true`; conferir `GET /actuator/health`.
2. Importar `postman/projeto-integrador.postman_collection.json`; definir `baseUrl=http://127.0.0.1:8080` e senhas de teste. A pasta 01 demonstra os cinco casos exigidos de Basic/USER/ADMIN/401/403.
3. Executar pastas 01–09 em ordem. Elas criam e excluem dados de demonstração. IDs são capturados; o acordo agora é selecionado por `propostaId`, sem depender do primeiro item. Para repetir integralmente, preferir banco descartável novo: conversa reutilizada responde 200 em vez de 201 do primeiro contato e acordos encerrados não reabrem.
4. Nas pastas 05/07, executar e usar **Save Response** nas três novas consultas antes de excluir registros: `Consultar experiência por ID`, `Consultar certificação por ID`, `Consultar comentário por ID`.
5. Na pasta 10, escolher uma imagem JPG/PNG/GIF de até 5 MB no campo multipart `file`. Executar em ordem upload, criar publicação, criar comentário, consultar comentário, excluir comentário, excluir publicação. Salvar as seis respostas reais; `fotoUrl`, `publicacaoId` e `comentarioPublicacaoId` são capturados. O arquivo órfão segue a retenção do serviço de uploads.
6. Preservar os 92 exemplos já disponíveis (83 anteriores + 9 HTTP/H2) e exportar uma cópia com os exemplos da demonstração manual, após realizá-la. Captura por script **não comprova uso manual do botão Save Response**, que ainda não foi realizado. Postman CLI e Newman não estavam disponíveis na rodada de captura; não há resultado de runner alegado.
7. Para o Sérgio, apresentar o [fluxo pela API](fluxo-negociacao.md), o [ER](modelo-dados.md), o [UML backend](diagrama-classes-backend.md) e a [matriz CRUD](auditoria-crud.md). Para o Thiago, demonstrar separadamente interface, KPIs e fluxo na aplicação publicada, com o [UML frontend](diagrama-classes-frontend.md). Cancelamento não é DELETE e não há garantia de nota integral.

## Pendências reais

- **Sérgio — MySQL:** `AceiteMysqlIsoladoTest` concluído em 23/11/2026; permanecem sem comprovação por esse teste a validação MySQL dos novos exemplos HTTP/H2 e a verificação independente de persistência após reinício da aplicação.
- **Sérgio — Postman:** demonstrar Save Response manual e exportar a rodada. Os 92 exemplos já existem; não confundir captura HTTP/H2 com execução manual no Postman.
- CRUD: as entidades de domínio têm criar, consultar, atualizar e excluir; onde a exclusão comprometeria histórico, a API responde 409 com a regra. Continuam sem CRUD público apenas credenciais (`SessaoPersistente`), arquivos (`UploadUsuario`), configuração (`ItemVitrine`) e trilhas de auditoria (`EventoAcordo`, `AvaliacaoHistorico`); apresentar essa justificativa ao professor.
- **Diagramas:** ER, UML backend/frontend e onze PNGs presentes. Eventuais ajustes dos rótulos antigos dos PNGs de backend permanecem com o autor, conforme entrega-sergio.md; usar o fonte UML corrigido/ER. Não há pendência de criação dos diagramas do Thiago.
- **Thiago — validação prática:** comprovar CRUD pela interface, fluxo ponta a ponta e pelo menos três KPIs na versão publicada. Registrar versão/data, contas de teste e resultados; URL e testes locais não bastam.
- Reproduzir com Node suportado e revisar avisos atuais das ferramentas em tarefa própria, com versões compatíveis e testes.
- Esta atualização não publicou nem revalidou o site público, acessibilidade, backups ou restauração operacional. Os nomes completos e IDs acadêmicos dos integrantes permanecem no README, sem alterações.
