# Modelo de dados do SkillSwap

Auditoria estática em 23/11/2026: **23 entidades JPA e uma tabela de coleção de valores**. Fontes: classes `@Entity` em `backend/src/main/java/com/skillswap/api/domain/` e migrações Flyway V1–V25. MySQL é o banco de execução; Spring Data JPA realiza a persistência. H2 em modo MySQL é exclusivo dos testes e não comprova comportamento idêntico ao MySQL.

## Diagrama entidade-relacionamento

O diagrama inclui todas as colunas persistidas das entidades. PK = chave primária, FK = chave estrangeira, UK = unicidade simples; unicidades compostas estão descritas abaixo. `||` significa exatamente um, `|o` zero ou um, `o{` zero ou muitos, `o|` zero ou um filho. As cardinalidades seguem o schema efetivo, inclusive relações opcionais de compatibilidade. `NOT NULL` identifica colunas explicitamente obrigatórias; PKs também são obrigatórias.

```mermaid
erDiagram
    direction LR
    acordos {
        bigint id PK
        bigint proposta_id FK "NOT NULL"
        varchar status "NOT NULL"
        datetime criado_em "NOT NULL"
        datetime concluido_em
        boolean conclusao_confirmada_anunciante
        boolean conclusao_confirmada_proponente
    }
    eventos_acordo {
        bigint id PK
        bigint acordo_id FK "NOT NULL"
        bigint ator_id FK "NOT NULL"
        varchar tipo "NOT NULL"
        datetime criado_em "NOT NULL"
    }
    anuncios {
        bigint id PK
        varchar titulo "NOT NULL"
        varchar descricao "NOT NULL"
        varchar categoria "NOT NULL"
        varchar cidade "NOT NULL"
        varchar modalidade "NOT NULL"
        decimal preco
        varchar habilidade_desejada
        varchar status "NOT NULL"
        bigint usuario_id FK "NOT NULL"
        datetime criado_em "NOT NULL"
        varchar codigo_legado UK
        varchar imagem
        varchar categoria_exibicao
        varchar unidade
        varchar autor_exibicao
        varchar avatar
        int estrelas
        boolean exemplo "NOT NULL"
        varchar texto_busca
    }
    anuncio_disponibilidades {
        bigint id PK
        bigint anuncio_id FK "NOT NULL"
        varchar dia_semana "NOT NULL"
        varchar periodo "NOT NULL"
    }
    avaliacoes {
        bigint id PK
        bigint acordo_id FK "NOT NULL"
        bigint avaliador_id FK "NOT NULL"
        bigint avaliado_id FK "NOT NULL"
        int nota "NOT NULL"
        int nota_anuncio
        varchar depoimento
        varchar resposta_profissional
        datetime respondida_em
        datetime criado_em "NOT NULL"
        boolean moderada_oculta "NOT NULL"
        boolean edicao_realizada "NOT NULL"
        datetime editada_em
    }
    historico_avaliacao {
        bigint id PK
        bigint avaliacao_id FK "NOT NULL"
        bigint editor_id FK "NOT NULL"
        int nota_anterior "NOT NULL"
        int nota_anuncio_anterior
        varchar depoimento_anterior
        datetime registrada_em "NOT NULL"
    }
    contestacoes_avaliacao {
        bigint id PK
        bigint avaliacao_id FK "NOT NULL"
        bigint contestador_id FK "NOT NULL"
        varchar justificativa "NOT NULL"
        varchar status "NOT NULL"
        varchar decisao
        datetime criada_em "NOT NULL"
        datetime analisada_em
        varchar analisada_por
    }
    comentarios_anuncio {
        bigint id PK
        bigint anuncio_id FK "NOT NULL"
        bigint autor_id FK "NOT NULL"
        bigint resposta_a_id FK
        varchar conteudo "NOT NULL"
        boolean moderada_oculta "NOT NULL"
        datetime criado_em "NOT NULL"
    }
    comentarios_publicacao {
        bigint id PK
        bigint publicacao_id FK "NOT NULL"
        bigint autor_id FK "NOT NULL"
        bigint resposta_a_id FK
        varchar conteudo "NOT NULL"
        boolean moderada_oculta "NOT NULL"
        datetime criado_em "NOT NULL"
    }
    conversas {
        bigint id PK
        bigint participante_menor_id FK "NOT NULL"
        bigint participante_maior_id FK "NOT NULL"
        bigint anuncio_contexto_id FK
        datetime criado_em "NOT NULL"
        datetime ultima_atividade_em "NOT NULL"
        bigint ultima_lida_menor "NOT NULL"
        datetime ultima_leitura_menor_em
        bigint ultima_lida_maior "NOT NULL"
        datetime ultima_leitura_maior_em
    }
    mensagens {
        bigint id PK
        bigint conversa_id FK
        bigint anuncio_contexto_id FK
        bigint acordo_id FK
        bigint proposta_id FK
        bigint remetente_id FK "NOT NULL"
        varchar conteudo "NOT NULL"
        datetime enviado_em "NOT NULL"
    }
    denuncias {
        bigint id PK
        bigint autor_id FK "NOT NULL"
        varchar tipo_conteudo "NOT NULL"
        bigint recurso_id "NOT NULL"
        varchar motivo "NOT NULL"
        varchar descricao
        varchar trecho_conteudo
        varchar status "NOT NULL"
        datetime criada_em "NOT NULL"
        datetime analisada_em
        varchar analisada_por
    }
    notificacoes {
        bigint id PK
        bigint destinatario_id FK "NOT NULL"
        varchar tipo "NOT NULL"
        varchar titulo "NOT NULL"
        varchar mensagem "NOT NULL"
        varchar recurso_url "NOT NULL"
        datetime lida_em
        datetime criada_em "NOT NULL"
    }
    curtidas_publicacao {
        bigint id PK
        bigint publicacao_id FK "NOT NULL"
        bigint usuario_id FK "NOT NULL"
        datetime criado_em "NOT NULL"
    }
    publicacoes_portfolio {
        bigint id PK
        varchar legenda
        bigint usuario_id FK "NOT NULL"
        bigint anuncio_id FK
        datetime criado_em "NOT NULL"
        boolean moderada_oculta "NOT NULL"
    }
    propostas {
        bigint id PK
        bigint conversa_id FK
        bigint anuncio_id FK "NOT NULL"
        bigint proponente_id FK "NOT NULL"
        varchar mensagem_inicial "NOT NULL"
        varchar servico
        varchar escopo
        varchar forma_pagamento
        decimal valor
        int parcelas
        varchar duracao
        date validade_em
        varchar status "NOT NULL"
        datetime criado_em "NOT NULL"
        bigint ultima_lida_anunciante "NOT NULL"
        bigint ultima_lida_proponente "NOT NULL"
        datetime ultima_leitura_anunciante_em
        datetime ultima_leitura_proponente_em
    }
    sessoes_persistentes {
        bigint id PK
        bigint usuario_id FK "NOT NULL"
        varchar token_hash UK "NOT NULL"
        datetime expira_em "NOT NULL"
    }
    uploads_usuario {
        bigint id PK
        bigint usuario_id FK "NOT NULL"
        varchar nome_arquivo "NOT NULL"
        bigint tamanho_bytes "NOT NULL"
        datetime enviado_em "NOT NULL"
    }
    certificacoes_profissionais {
        bigint id PK
        bigint usuario_id FK "NOT NULL"
        varchar nome "NOT NULL"
        varchar emissor "NOT NULL"
        date data_emissao "NOT NULL"
        date data_validade
        varchar url_credencial
        datetime criado_em "NOT NULL"
    }
    experiencias_profissionais {
        bigint id PK
        bigint usuario_id FK "NOT NULL"
        varchar cargo "NOT NULL"
        varchar organizacao "NOT NULL"
        varchar cidade
        date data_inicio "NOT NULL"
        date data_fim
        varchar descricao
        datetime criado_em "NOT NULL"
    }
    usuario_seguidores {
        bigint seguidor_id PK,FK
        bigint seguido_id PK,FK
        datetime criado_em "NOT NULL"
    }
    usuarios {
        bigint id PK
        varchar nome "NOT NULL"
        varchar email UK "NOT NULL"
        varchar senha "NOT NULL"
        varchar bio
        varchar titulo_profissional
        varchar cidade
        varchar foto_url
        varchar capa_url
        varchar linkedin_url
        varchar instagram_url
        varchar site_url
        boolean perfil_publico "NOT NULL"
        boolean disponivel_trabalhos "NOT NULL"
        varchar especialidades
        datetime criado_em "NOT NULL"
    }
    item_vitrine {
        int id PK
        varchar codigo UK "NOT NULL"
        varchar grupo "NOT NULL"
        varchar titulo "NOT NULL"
        varchar imagem "NOT NULL"
        varchar busca
        varchar categoria
        int ordem "NOT NULL"
    }
    publicacao_portfolio_fotos {
        bigint publicacao_id PK,FK
        int ordem PK
        varchar foto_url "NOT NULL"
    }
    propostas ||--o{ acordos : "proposta_id"
    acordos ||--o{ eventos_acordo : "acordo_id"
    usuarios ||--o{ eventos_acordo : "ator_id"
    usuarios ||--o{ anuncios : "usuario_id"
    anuncios ||--o{ anuncio_disponibilidades : "anuncio_id"
    acordos ||--o{ avaliacoes : "acordo_id"
    usuarios ||--o{ avaliacoes : "avaliador_id"
    usuarios ||--o{ avaliacoes : "avaliado_id"
    avaliacoes ||--o| historico_avaliacao : "avaliacao_id"
    usuarios ||--o{ historico_avaliacao : "editor_id"
    avaliacoes ||--o| contestacoes_avaliacao : "avaliacao_id"
    usuarios ||--o{ contestacoes_avaliacao : "contestador_id"
    anuncios ||--o{ comentarios_anuncio : "anuncio_id"
    usuarios ||--o{ comentarios_anuncio : "autor_id"
    comentarios_anuncio |o--o{ comentarios_anuncio : "resposta_a_id"
    publicacoes_portfolio ||--o{ comentarios_publicacao : "publicacao_id"
    usuarios ||--o{ comentarios_publicacao : "autor_id"
    comentarios_publicacao |o--o{ comentarios_publicacao : "resposta_a_id"
    usuarios ||--o{ conversas : "participante_menor_id"
    usuarios ||--o{ conversas : "participante_maior_id"
    anuncios |o--o{ conversas : "anuncio_contexto_id"
    conversas |o--o{ mensagens : "conversa_id"
    anuncios |o--o{ mensagens : "anuncio_contexto_id"
    acordos |o--o{ mensagens : "acordo_id"
    propostas |o--o{ mensagens : "proposta_id"
    usuarios ||--o{ mensagens : "remetente_id"
    usuarios ||--o{ denuncias : "autor_id"
    usuarios ||--o{ notificacoes : "destinatario_id"
    publicacoes_portfolio ||--o{ curtidas_publicacao : "publicacao_id"
    usuarios ||--o{ curtidas_publicacao : "usuario_id"
    usuarios ||--o{ publicacoes_portfolio : "usuario_id"
    anuncios |o--o{ publicacoes_portfolio : "anuncio_id"
    conversas |o--o{ propostas : "conversa_id"
    anuncios ||--o{ propostas : "anuncio_id"
    usuarios ||--o{ propostas : "proponente_id"
    usuarios ||--o{ sessoes_persistentes : "usuario_id"
    usuarios ||--o{ uploads_usuario : "usuario_id"
    usuarios ||--o{ certificacoes_profissionais : "usuario_id"
    usuarios ||--o{ experiencias_profissionais : "usuario_id"
    usuarios ||--o{ usuario_seguidores : "seguidor_id"
    usuarios ||--o{ usuario_seguidores : "seguido_id"
    publicacoes_portfolio ||--o{ publicacao_portfolio_fotos : "publicacao_id"
```

## Inventário JPA

| Entidade | Tabela | PK | Dependências (FKs) |
| --- | --- | --- | --- |
| [Acordo](../backend/src/main/java/com/skillswap/api/domain/acordo/Acordo.java) | `acordos` | `id` (`IDENTITY`) | `proposta_id` → Proposta |
| [EventoAcordo](../backend/src/main/java/com/skillswap/api/domain/acordo/EventoAcordo.java) | `eventos_acordo` | `id` (`IDENTITY`) | `acordo_id` → Acordo; `ator_id` → Usuario |
| [Anuncio](../backend/src/main/java/com/skillswap/api/domain/anuncio/Anuncio.java) | `anuncios` | `id` (`IDENTITY`) | `usuario_id` → Usuario |
| [DisponibilidadeAnuncio](../backend/src/main/java/com/skillswap/api/domain/anuncio/DisponibilidadeAnuncio.java) | `anuncio_disponibilidades` | `id` (`IDENTITY`) | `anuncio_id` → Anuncio |
| [Avaliacao](../backend/src/main/java/com/skillswap/api/domain/avaliacao/Avaliacao.java) | `avaliacoes` | `id` (`IDENTITY`) | `acordo_id` → Acordo; `avaliador_id` → Usuario; `avaliado_id` → Usuario |
| [AvaliacaoHistorico](../backend/src/main/java/com/skillswap/api/domain/avaliacao/AvaliacaoHistorico.java) | `historico_avaliacao` | `id` (`IDENTITY`) | `avaliacao_id` → Avaliacao; `editor_id` → Usuario |
| [ContestacaoAvaliacao](../backend/src/main/java/com/skillswap/api/domain/avaliacao/ContestacaoAvaliacao.java) | `contestacoes_avaliacao` | `id` (`IDENTITY`) | `avaliacao_id` → Avaliacao; `contestador_id` → Usuario |
| [ComentarioAnuncio](../backend/src/main/java/com/skillswap/api/domain/comentario/ComentarioAnuncio.java) | `comentarios_anuncio` | `id` (`IDENTITY`) | `anuncio_id` → Anuncio; `autor_id` → Usuario; `resposta_a_id` → ComentarioAnuncio |
| [ComentarioPublicacao](../backend/src/main/java/com/skillswap/api/domain/comentario/ComentarioPublicacao.java) | `comentarios_publicacao` | `id` (`IDENTITY`) | `publicacao_id` → PublicacaoPortfolio; `autor_id` → Usuario; `resposta_a_id` → ComentarioPublicacao |
| [Conversa](../backend/src/main/java/com/skillswap/api/domain/conversa/Conversa.java) | `conversas` | `id` (`IDENTITY`) | `participante_menor_id` → Usuario; `participante_maior_id` → Usuario; `anuncio_contexto_id` → Anuncio |
| [Mensagem](../backend/src/main/java/com/skillswap/api/domain/mensagem/Mensagem.java) | `mensagens` | `id` (`IDENTITY`) | `conversa_id` → Conversa; `anuncio_contexto_id` → Anuncio; `acordo_id` → Acordo; `proposta_id` → Proposta; `remetente_id` → Usuario |
| [Denuncia](../backend/src/main/java/com/skillswap/api/domain/moderacao/Denuncia.java) | `denuncias` | `id` (`IDENTITY`) | `autor_id` → Usuario |
| [Notificacao](../backend/src/main/java/com/skillswap/api/domain/notificacao/Notificacao.java) | `notificacoes` | `id` (`IDENTITY`) | `destinatario_id` → Usuario |
| [CurtidaPublicacao](../backend/src/main/java/com/skillswap/api/domain/portfolio/CurtidaPublicacao.java) | `curtidas_publicacao` | `id` (`IDENTITY`) | `publicacao_id` → PublicacaoPortfolio; `usuario_id` → Usuario |
| [PublicacaoPortfolio](../backend/src/main/java/com/skillswap/api/domain/portfolio/PublicacaoPortfolio.java) | `publicacoes_portfolio` | `id` (`IDENTITY`) | `usuario_id` → Usuario; `anuncio_id` → Anuncio |
| [Proposta](../backend/src/main/java/com/skillswap/api/domain/proposta/Proposta.java) | `propostas` | `id` (`IDENTITY`) | `conversa_id` → Conversa; `anuncio_id` → Anuncio; `proponente_id` → Usuario |
| [SessaoPersistente](../backend/src/main/java/com/skillswap/api/domain/sessao/SessaoPersistente.java) | `sessoes_persistentes` | `id` (`IDENTITY`) | `usuario_id` → Usuario |
| [UploadUsuario](../backend/src/main/java/com/skillswap/api/domain/upload/UploadUsuario.java) | `uploads_usuario` | `id` (`IDENTITY`) | `usuario_id` → Usuario |
| [CertificacaoProfissional](../backend/src/main/java/com/skillswap/api/domain/usuario/CertificacaoProfissional.java) | `certificacoes_profissionais` | `id` (`IDENTITY`) | `usuario_id` → Usuario |
| [ExperienciaProfissional](../backend/src/main/java/com/skillswap/api/domain/usuario/ExperienciaProfissional.java) | `experiencias_profissionais` | `id` (`IDENTITY`) | `usuario_id` → Usuario |
| [Seguidor](../backend/src/main/java/com/skillswap/api/domain/usuario/Seguidor.java) | `usuario_seguidores` | `seguidor_id, seguido_id` (`@EmbeddedId`/`@MapsId`) | `seguidor_id` → Usuario; `seguido_id` → Usuario |
| [Usuario](../backend/src/main/java/com/skillswap/api/domain/usuario/Usuario.java) | `usuarios` | `id` (`IDENTITY`) | Nenhuma |
| [ItemVitrine](../backend/src/main/java/com/skillswap/api/domain/vitrine/ItemVitrine.java) | `item_vitrine` | `id` (`IDENTITY`) | Nenhuma |

## Integridade, obrigatoriedade e decisões

- Todas as PKs simples usam `@Id` e `@GeneratedValue(IDENTITY)`. `Seguidor` usa `@EmbeddedId` com dois `@MapsId`; é a associação muitos-para-muitos entre usuários, com data própria, sem `@ManyToMany` direta.
- `@ManyToOne` é unidirecional na maioria das entidades. A disponibilidade é a única coleção `@OneToMany` de entidades: `mappedBy="anuncio"`, `cascade=ALL`, `orphanRemoval=true`. Sua substituição ocorre pelo anúncio; não apaga negociações. Não há cascata JPA de usuário para histórico comercial.
- `PublicacaoPortfolio.fotos` usa `@ElementCollection`, `@CollectionTable` e `@OrderColumn`; `publicacao_portfolio_fotos` não é uma 24ª entidade JPA. A PK composta é `(publicacao_id, ordem)`; `foto_url` é obrigatória.
- Unicidades: usuário/e-mail; anúncio/código legado (opcional); item de vitrine/código; disponibilidade `(anuncio_id,dia_semana,periodo)`; avaliação `(acordo_id,avaliador_id)`; curtida `(publicacao_id,usuario_id)`; denúncia `(autor_id,tipo_conteudo,recurso_id)`; upload `(usuario_id,nome_arquivo)`; sessão/token_hash; conversa/par ordenado; contestação/avaliação; histórico/avaliação.
- Uma avaliação pode ter zero ou uma contestação (`@OneToOne`). O histórico usa `@ManyToOne` no Java, mas a UNIQUE em `avaliacao_id` limita a um registro, conforme edição única. O diagrama reflete essa restrição física.
- Acordo → proposta é `@ManyToOne` e não há UNIQUE no schema. A regra de um acordo por aceite é imposta pelo service com bloqueio pessimista e testes concorrentes. O desenho físico permite vários acordos para uma proposta; não é apresentado como 1:1 de banco. Adicionar UNIQUE exigiria conferir duplicatas em bases existentes; nenhuma base existente foi alterada nesta auditoria.
- `mensagens.acordo_id`, `proposta_id`, `conversa_id` e `anuncio_contexto_id` são opcionais por evolução/compatibilidade (V16–V19). Novos envios associam a conversa no service; reconciliadores preservam mensagens legadas. Os cursores `ultima_lida_*` são números de ordenação/leitura, sem FK.
- `denuncias.recurso_id` é uma referência polimórfica selecionada por `tipo_conteudo`, **sem FK SQL** para o conteúdo. O service verifica o recurso e mantém trecho como evidência, mesmo se o conteúdo for removido. `analisada_por` é texto de auditoria, não FK; `notificacoes.recurso_url` e URLs de imagens também não são FKs.
- CHECKs SQL incluem par canônico menor < maior, proibição de seguir a si mesmo, coerência das datas profissionais e condições de cobrança/parcelamento (V20/V25). Regras adicionais de autorização, visibilidade, nota e transição são aplicadas nos services/DTOs; não são inventadas restrições SQL equivalentes.
- `ON DELETE CASCADE` em V22/V23 remove curtidas/comentários dependentes ao remover uma publicação; V24 remove experiências/certificações ao remover o usuário. São conteúdos dependentes, sem cascata para propostas/acordos/avaliações. Comentário com respostas tem exclusão individual bloqueada pelo service. Exclusão do anúncio e da conta é recusada com 409 quando há vínculos de negócio. Denúncias preservam o trecho independentemente do conteúdo.
- Confirmações de acordo são anuláveis para registros anteriores à V3; `false` é o padrão dos novos acordos. E-mail/senha são obrigatórios no armazenamento, mas não aparecem em DTO público. Hash de sessão nunca é exposto pela API.

## Verificação e apresentação

O contexto de integração aplica as 25 migrações e executa `ddl-auto=validate` contra H2; a evidência de MySQL desta rodada consta em [requisitos da entrega](requisitos-entrega.md). Não foi detectado mapeamento que justificasse alterar schema existente nesta rodada. Não há renderizador Mermaid CLI instalado; o fonte acima permanece renderizável no GitHub. Não foi criada imagem SVG/PNG sem renderização real. Para apresentação, abrir este arquivo no GitHub e ampliar o diagrama.
