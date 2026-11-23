# Conferência dos requisitos da entrega

Mapa dos requisitos dos dois enunciados da entrega final. Base preservada de 17/11/2026, revisada por evidências em 23/11/2026. A auditoria não atribui nota: atendimento técnico e pontuação final são decisões distintas.

Legenda: ✅ atendido · ◐ parcialmente atendido · ⏳ pendente.

**Rodada posterior exclusiva do Sérgio:** [entrega-sergio.md](entrega-sergio.md). Foram confirmados 117 testes contabilizados (116 aprovados e 1 MySQL ignorado) e 92 respostas Postman, incluindo 9 HTTP/H2 reais. Os resultados detalhados da primeira auditoria abaixo preservam o registro anterior; Save Response manual/MySQL continuam pendentes. [UML do backend do grupo](diagrama-classes-backend.md), com ressalvas dos PNGs originais. Nenhuma alteração no material do Thiago.

## Enunciado 1 — Backend REST com Spring Boot (Padrões de Desenvolvimento Web)

| Requisito | Situação | Onde |
| --- | --- | --- |
| Domínio do PI autorizado pelo professor | ✅ | SkillSwap autorizado expressamente pelo professor, conforme instrução do responsável nesta auditoria; não exige copiar/adaptar e-commerce. Histórico da base em [ADR-004](decisions/004-integra-backend-github.md) |
| ≥ 5 entidades JPA relacionadas e coerentes com o domínio | ✅ | `Usuario`, `Anuncio`, `Conversa`, `Proposta`, `Acordo`, `Avaliacao`, `Mensagem`, `ComentarioAnuncio`, `PublicacaoPortfolio`, `ExperienciaProfissional`, `Denuncia` e outras |
| Persistência em MySQL | ✅ | `application.yml`, migrações Flyway V1–V25 em `backend/src/main/resources/db/migration` |
| Diagrama de classes ou ER | ✅ | [modelo-dados.md](modelo-dados.md): 23 entidades e coleção de fotos, PK/FK/cardinalidades; Mermaid renderizável; imagem exportada não gerada |
| CRUD completo de todas as entidades de domínio | ◐ | [auditoria-crud.md](auditoria-crud.md). Quatro GETs individuais adicionados; mensagens, propostas, acordos e moderação preservam histórico. Cancelamento/ocultação não equivalem a DELETE |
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
| Coleção Postman com respostas salvas, exportada em JSON, com variáveis | ◐ | `postman/projeto-integrador.postman_collection.json`: 92 requisições e 92 respostas (83 anteriores + 9 HTTP/H2 reais); Save Response manual ainda precisa ser demonstrado |
| Somente credenciais de teste | ✅ | Contas `@skillswap.dev` com senhas exclusivas de teste |
| README com nome, descrição, objetivo, tecnologias, execução e integrantes | ✅ | [README](../README.md) |
| Documentação dos endpoints | ✅ | [documentacao-api.md](documentacao-api.md) |

## Enunciado 2 — Entrega final do Projeto Integrador (Angular + publicação)

| Requisito | Situação | Onde |
| --- | --- | --- |
| Angular com `standalone: false` e NgModules | ✅ | `src/app/app.module.ts`, módulos em `src/app/features/*/*.module.ts`, schematic em `angular.json` ([ADR-009](decisions/009-ngmodules-e-http-basic-entrega-final.md)) |
| Roteamento habilitado; SSR/SSG desabilitado | ✅ | `AppRoutingModule` e rotas filhas por módulo; `angular.json` sem `ssr`/`prerender` |
| Angular Material aplicado | ✅ | `src/app/shared/material.module.ts`; tema em `src/styles.scss` |
| ≥ 4 entidades de negócio relacionadas | ✅ | Usuário, Anúncio, Proposta, Acordo, Avaliação, Conversa/Mensagem, Portfólio |
| CRUD das entidades principais pela interface | ✅ | Anúncios (criar, editar, pausar e excluir em *Meus anúncios*), perfil, experiências, certificações e portfólio (*Editar perfil*), propostas/acordos/avaliações (*Mensagens*) |
| Dashboard com ≥ 3 KPIs calculados dos dados | ✅ | `/painel`: 5 KPIs da conta (anúncios ativos, propostas pendentes, acordos em andamento, taxa de aceitação, nota média) e, para ADMIN, KPIs da plataforma |
| Fluxo principal de ponta a ponta pela interface | ✅ | Cadastro → anúncio → conversa → proposta → aceite → conclusão → avaliação (ver README) |
| Repositório Git versionado e atualizado | ✅ | Este repositório |
| Aplicação publicada em nuvem, com instruções de acesso | ⏳ | https://skillswap.vizihub.com.br — publicar esta versão e informar as contas de teste no AVA |
| Diagrama de classes | ◐ | Diagrama ER completo em [modelo-dados.md](modelo-dados.md); confirmar se o segundo enunciado exige especificamente diagrama de classes UML |

## Conformidade com os 10 pontos — 23/11/2026

As pontuações abaixo são **pesos do enunciado, não notas atribuídas ao projeto**. O professor deve avaliar as evidências e as limitações. A versão local auditada não representa versão publicada.

| Critério | Pontuação | Situação | Evidência no código / arquivos | Testes correspondentes e observações |
| --- | ---: | --- | --- | --- |
| Modelagem de dados e relacionamentos | 0,8 | parcialmente atendido | 23 `@Entity`, migrações V1–V25; [modelo ER](modelo-dados.md) com PK/FK/cardinalidades | Flyway e `ddl-auto=validate` passaram em H2; revalidação MySQL desta rodada pendente; sem exportação SVG/PNG |
| Implementação das operações CRUD | 1,2 | parcialmente atendido | [Matriz das 23 entidades](auditoria-crud.md), quatro GETs individuais adicionados | `ConsultaIndividualCrudTest` (6 casos), `PerfilControllerTest`, `SegurancaBasicEPainelTest`; histórico impede CRUD literal de todas as entidades |
| Arquitetura em camadas | 1,3 | atendido | Controllers → services → repositories; pacotes por domínio e DTOs | Inspeção estática sem repositories em controllers; contextos MockMvc/JPA; sem refatoração geral |
| Implementação das regras de negócio | 1,3 | atendido | [RN-01 a RN-11](regras-negocio.md); `PropostaService`, `AcordoService`, `AvaliacaoService`, `ModeracaoService` | 2 testes novos diretos em `RegrasNegocioServiceTest`, positivos/negativos; negociação e concorrência existentes |
| Validação de dados e tratamento de exceções | 0,9 | atendido | DTOs/`@Valid`, `GlobalExceptionHandler`, exceções personalizadas | `SegurancaBasicEPainelTest`, `NegociacaoControllerTest`, `ConsultaIndividualCrudTest`: 400/401/403/404/409; indisponibilidade preserva 503 |
| Consultas personalizadas com Spring Data JPA | 0,4 | atendido | JPQL `AnuncioRepository.pesquisar`, `UsuarioRepository.buscarProfissionais`; [evidências](regras-negocio.md#consultas-personalizadas-comprovadas) | `IntegracaoAnuncioTest` e filtros em `PerfilControllerTest`; consultas expostas pela API |
| Autenticação e autorização com Spring Security | 1,4 | atendido | `SecurityConfig`, `DaoAuthenticationProvider`, `PerfisAcesso`, `UsuariosDemonstracao`; Basic e JWT | `SegurancaBasicEPainelTest`: sem credenciais 401, senha inválida 401, USER 200, USER em ADMIN 403, ADMIN 200; sessões/JWT com testes próprios |
| Testes e evidências utilizando Postman | 0,8 | parcialmente atendido | Coleção JSON: 92 requisições, 92 exemplos (83 preservados + 9 HTTP/H2 reais) e asserções HTTP | JSON/variáveis/scripts conferidos; Save Response manual e validação MySQL dos novos exemplos pendentes; ver entrega-sergio.md |
| Funcionalidade específica do Projeto Integrador | 0,9 | atendido | Proposta → acordo → conclusão mútua → avaliação; [roteiro](fluxo-negociacao.md) | `NegociacaoControllerTest`, `ConversaAnuncioTest`, testes concorrentes e de services; MySQL/reinício pendentes nesta rodada |
| Documentação e organização do repositório | 1,0 | atendido | README/API/requisitos preservados e complementados; modelo, matriz, regras e roteiro | Links locais, scripts Postman e diff conferidos; integrantes preservados; sem commit/push |
| TOTAL | 10,0 | Não representa nota concedida | Pesos acadêmicos originais | As limitações continuam registradas |

## Resultados executados nesta rodada

| Comando / inspeção | Resultado observado |
| --- | --- |
| `cd backend; ./mvnw.cmd -B -ntp test` (inicial) | 108 contabilizados: 107 aprovados, 1 ignorado, zero falhas/erros |
| `./mvnw.cmd -B -ntp -Dtest=ConsultaIndividualCrudTest test` | 6 aprovados, zero falhas/erros |
| `./mvnw.cmd -B -ntp test` (final) | **116 contabilizados: 115 aprovados, 1 ignorado, zero falhas/erros; BUILD SUCCESS**. Compilação de 188 fontes principais e 21 arquivos de testes com JDK 21.0.9 |
| `npm ci` | Lockfile preservado e scripts bloqueados por `.npmrc`; primeira tentativa restrita falhou por acesso, repetição autorizada passou |
| `npm run typecheck` / `npm run build` | Passaram; build em `dist/skillswap` |
| `npm run test:ci` | **136 aprovados**, Chrome Headless 158 |
| `npm audit --omit=dev --json` | Zero vulnerabilidades de produção |
| `npm audit --json` | 19 avisos: 18 moderados, 1 alto, na árvore de desenvolvimento; sem corrigir versões automaticamente; ver [dependencias.md](dependencias.md) |
| Coleção Postman | 92 requisições/83 respostas; comparação com HEAD confirmou respostas anteriores intactas; scripts compilam e variáveis referenciadas estão declaradas |
| Repositório | `main` preservada; `git diff --check` sem erros; alterações locais sem commit/push |

O Node disponível era **26.13.0**, fora das faixas declaradas (20.19+, 22.12+ ou 24.x), com aviso `EBADENGINE`. As verificações passaram nesse ambiente; reproduzir com versão aceita, sem mudar `package.json` para esconder o aviso. Não houve alteração de interface; conferência visual/responsiva não se aplica aos quatro GETs acrescentados.

`AceiteMysqlIsoladoTest` ficou ignorado por ausência de `SKILLSWAP_MYSQL_TEST_URL`. A expectativa desatualizada 400 no aceite duplicado foi corrigida para 409, consistente com o service e o teste H2. **Essa correção ainda não foi executada em MySQL.** Docker estava indisponível (`com.docker.service` parado; pipe `docker_engine` ausente). Nenhum banco existente, volume ou serviço público foi alterado. H2 não comprova bloqueios/dialeto nem persistência após reinício MySQL.

## Reprodução MySQL isolada

Instruções abaixo **não foram executadas nesta auditoria**. Iniciar Docker Desktop e usar exclusivamente container/schema novo, sem dados reais. Porta limitada ao loopback; não alterar Compose/proxy público nem usar banco existente.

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
6. Preservar os 83 exemplos anteriores e exportar uma cópia com as 9 novas respostas. Captura por script **não comprova uso manual do botão Save Response**. Demonstrar o recurso e exportar após salvar; Postman CLI e Newman não estavam instalados nesta rodada, sem alegar resultado de runner.
7. Apresentar o [fluxo](fluxo-negociacao.md), abrir o [ER](modelo-dados.md) renderizado no GitHub e explicar a [matriz CRUD](auditoria-crud.md). Cancelamento não é DELETE e não há garantia de nota integral.

## Pendências reais

- Executar MySQL descartável: teste opt-in corrigido, quatro consultas e persistência após reinício. Evidências MySQL históricas não são revalidação desta rodada.
- Executar a coleção no Postman, salvar as 9 respostas novas e comprovar Save Response manual; instruções não são resultados executados.
- CRUD literal de todas as entidades permanece parcial onde comprometeria histórico/credenciais ou criaria operações artificiais; apresentar justificativas ao professor.
- Sem exportação SVG/PNG por ausência de Mermaid CLI. Fonte renderizável entregue; confirmar exigência específica de UML no segundo enunciado.
- Reproduzir com Node suportado e revisar avisos atuais das ferramentas em tarefa própria, com versões compatíveis e testes.
- Não houve publicação nem revalidação do site público, acessibilidade, backups ou restauração operacional.
