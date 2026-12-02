# Roteiro da apresentação — SkillSwap

Preparado em 02/12/2026 para a apresentação do Projeto Integrador. Versão publicada: `46c3b94` (branch `main`).

## Links

| O quê | Onde |
| --- | --- |
| Aplicação publicada | https://skillswap.vizihub.com.br |
| Repositório | https://github.com/LucasOliveira09/SkillSwap---Projeto-Integrador |
| Requisitos × evidências | [requisitos-entrega.md](requisitos-entrega.md) |
| Diagramas | [modelo-dados.md](modelo-dados.md) (ER), [diagrama-classes-backend.md](diagrama-classes-backend.md), [diagrama-classes-frontend.md](diagrama-classes-frontend.md) |
| API, CRUD e regras | [documentacao-api.md](documentacao-api.md), [auditoria-crud.md](auditoria-crud.md), [regras-negocio.md](regras-negocio.md) |
| Coleção Postman | [postman/projeto-integrador.postman_collection.json](../postman/projeto-integrador.postman_collection.json) — 130 requisições com resposta salva |

## Contas de demonstração

| Conta | Perfil | Uso na apresentação |
| --- | --- | --- |
| `admin@skillswap.dev` | ADMIN | Moderação, lista de usuários e painel da plataforma |
| `profissional@skillswap.dev` (Paula Profissional) | USER | Anunciante: aceita propostas, conclui acordos |
| `cliente@skillswap.dev` (Carlos Cliente) | USER | Cliente: conversa, propõe, conclui e avalia |

**No site publicado as senhas são diferentes das do repositório** e não ficam no Git. Para consultar, no PC do Lucas:

```powershell
.\fluxo-galuzera\ferramentas\vps\vps.ps1 -Comando "grep DEMO_ ~/skillswap-publicacao/.env"
```

Localmente e no Postman valem as senhas de teste do README.

## Dados já preparados no site

- Paula tem 3 anúncios: **Aulas de violão para iniciantes** (venda, R$ 80), **Formatação e manutenção de computadores** (venda, R$ 120) e **Aulas de inglês em troca de design** (troca).
- Negociação completa do violão: conversa → proposta parcelada (2× de R$ 160) → aceite → duas confirmações → avaliação 5 estrelas. É o que alimenta os KPIs do painel.
- **Proposta pendente** de Carlos para a formatação de computadores, na mesma conversa, para aceitar ao vivo.

KPIs esperados hoje: Paula — 3 anúncios ativos, 1 proposta pendente recebida, 1 acordo concluído, taxa de aceitação 100%, nota média 5,0. Plataforma (ADMIN) — 10 usuários, 9 anúncios ativos, 1 acordo concluído, taxa de conclusão 100%, média 5,0.

## Preparação (antes de começar)

1. Abrir **duas janelas**: uma normal com Paula e uma anônima com Carlos. O fluxo de acordo exige as duas partes.
2. Testar login das três contas no site com as senhas do servidor.
3. Importar a coleção no Postman e deixar uma pasta aberta.
4. Plano B sem internet: respostas salvas na coleção, testes (`cd backend; ./mvnw test`) e prints.
5. Combinar com o grupo se os anúncios de teste com títulos informais (contas do Gabriel) ficam visíveis ou se são pausados em *Meus anúncios* antes da reunião.

## Sequência sugerida (≈ 15 min)

| # | Tema | O que mostrar | Onde |
| --- | --- | --- | --- |
| 1 | Problema e proposta | Serviços e aulas locais por venda ou troca; quem é o público | Página inicial |
| 2 | Catálogo e busca | Filtros por categoria, cidade, preço e disponibilidade (consulta JPQL) | `/anuncios` |
| 3 | Perfil profissional | Perfil da Paula com avaliação verificada 5,0 | Detalhe do anúncio → *Ver perfil* |
| 4 | Negociação ao vivo | Paula abre *Mensagens*, aceita a proposta de formatação; as duas partes confirmam a conclusão; Carlos avalia | Duas janelas |
| 5 | Painel (KPIs) | `/painel` da Paula antes/depois do passo 4; painel da plataforma como ADMIN | `/painel` |
| 6 | CRUD pela interface | Criar, editar, pausar e excluir anúncio em *Meus anúncios* (excluir com negociação → aviso 409) | *Meus anúncios* |
| 7 | Backend e segurança | Arquitetura em camadas; HTTP Basic: 401 sem credencial, 403 USER em rota ADMIN, 200 ADMIN | Postman, pasta 01 |
| 8 | Regras e erros | 400 (validação), 404, 409 (proposta já aceita, avaliação antes da conclusão, conversa com proposta) | Postman, pastas 03, 06 e 11 |
| 9 | Modelo de dados | ER e UML do backend; 23 entidades JPA, Flyway V1–V25 | Diagramas |
| 10 | Encerramento | Testes (124, 123 aprovados), publicação em VPS com Docker e Caddy | README |

## Perguntas prováveis

| Pergunta | Resposta curta | Onde está |
| --- | --- | --- |
| Por que HTTP Basic e JWT juntos? | Basic atende ao enunciado e ao Postman; o Angular usa JWT. Mesmas contas, perfis `USER`/`ADMIN` | `infra/security/SecurityConfig.java`, `PerfisAcesso.java` |
| Diferença entre 401 e 403? | 401: não autenticado ou senha errada. 403: autenticado sem permissão | Pasta 01 do Postman, `SegurancaBasicEPainelTest` |
| Onde ficam as regras de negócio? | Só nos services; controllers não acessam repositories | `PropostaService`, `AcordoService`, `AvaliacaoService` |
| Dê dois exemplos de regra | Ninguém negocia o próprio anúncio; avaliação só depois da confirmação das duas partes | [regras-negocio.md](regras-negocio.md) |
| Como o CRUD trata histórico? | Excluir é permitido quando não apaga evidência; proposta aceita, conversa com proposta ou avaliação contestada respondem 409 | [auditoria-crud.md](auditoria-crud.md) |
| Consultas personalizadas? | JPQL do catálogo e da busca de profissionais; método derivado de usuários | `AnuncioRepository`, `UsuarioRepository` |
| Como evitam dois aceites ao mesmo tempo? | Bloqueio pessimista no anúncio; teste concorrente | `AceiteConcorrentePropostaTest` |
| Tratamento de erros? | `@RestControllerAdvice` com exceções próprias e mensagem por campo | `GlobalExceptionHandler` |

## Pendências conhecidas

- *Save Response* manual no Postman ainda precisa ser demonstrado (a coleção tem respostas geradas por script).
- Os PNGs de backend são de 19/11 e têm multiplicidades antigas; o Mermaid em `diagrama-classes-backend.md` está corrigido.
- Não houve teste do fluxo pela interface com login no site publicado; o fluxo foi exercitado pela API publicada com as contas de teste.
