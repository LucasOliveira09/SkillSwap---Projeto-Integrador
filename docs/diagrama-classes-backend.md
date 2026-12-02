# Diagrama de classes — Backend (Spring Boot)

Diagramas de classes da API REST do SkillSwap (`backend/src/main/java/com/skillswap/api`), desenhados a partir do código do commit `2cf1ba3` (19/11/2026). O modelo tem **23 entidades JPA** e **14 enumerações** persistidas no MySQL; os nomes de classes, atributos, tipos e multiplicidades são os mesmos do código.

Os diagramas estão em Mermaid, que o GitHub desenha nesta página. As mesmas figuras estão em imagem, com layout otimizado, na pasta [`diagramas/`](diagramas/).

**Conferência para o Sérgio (23/11/2026):** classes, atributos persistidos e tabelas conferidos contra o código atual; as 23 entidades não mudaram desde `2cf1ba3`. As associações representam os campos de referência, sem repeti-los nos compartimentos de atributos. O fonte abaixo recebeu somente correções de multiplicidade física e duas associações omitidas na visão geral. `Acordo.proposta` e `Avaliacao.acordo` são `@ManyToOne`, sem limite físico de um/dois filhos. A aplicação permite um acordo por aceite e somente o cliente proponente avalia (até uma avaliação por acordo novo). Em 02/12/2026 os sete PNGs do backend foram regenerados a partir deste Mermaid (mermaid-cli 11.4.2), com as multiplicidades corrigidas e os métodos de edição/exclusão do CRUD completo na arquitetura em camadas; imagem e fonte agora coincidem. Detalhes em [entrega-sergio.md](entrega-sergio.md).

## Sumário

1. [Visão geral do modelo de domínio](#1-visão-geral-do-modelo-de-domínio)
2. [Núcleo da negociação](#2-núcleo-da-negociação)
3. [Perfil profissional, portfólio e comentários](#3-perfil-profissional-portfólio-e-comentários)
4. [Reputação e moderação](#4-reputação-e-moderação)
5. [Sessão, uploads e vitrine](#5-sessão-uploads-e-vitrine)
6. [Arquitetura em camadas](#6-arquitetura-em-camadas)
7. [Segurança e tratamento de erros](#7-segurança-e-tratamento-de-erros)
8. [Entidades e tabelas](#8-entidades-e-tabelas)

### Como ler os diagramas

| Símbolo | Significado |
| --- | --- |
| `-` `+` `#` `~` | Visibilidade: privado, público, protegido e pacote |
| Método sublinhado ou com `$` | Membro estático |
| `A --> B` com `0..*` e `1` | Associação navegável de A para B, com multiplicidade em cada ponta |
| `A *-- B` (losango cheio) | Composição: B pertence a A e não existe sem ele |
| `A ..> B` (tracejada) | Dependência: A usa B (injeção, parâmetro ou retorno) |
| `A --\|> B` / `A ..\|> B` | Herança / implementação de interface |
| `<<enumeration>>`, `<<Service>>` etc. | Estereótipo da classe |

## 1. Visão geral do modelo de domínio

Todas as 23 entidades e seus relacionamentos, sem atributos. `Usuario` é o centro do modelo: anuncia, conversa, propõe, avalia, publica, segue e denuncia. O caminho principal da negociação é `Anuncio` → `Conversa`/`Mensagem` → `Proposta` → `Acordo` → `Avaliacao`.

Imagem: [diagramas/be-visao-geral.png](diagramas/be-visao-geral.png)

```mermaid
classDiagram
    direction LR
    class Usuario
    class Anuncio
    class DisponibilidadeAnuncio
    class Conversa
    class Mensagem
    class Proposta
    class Acordo
    class EventoAcordo
    class Avaliacao
    class AvaliacaoHistorico
    class ContestacaoAvaliacao
    class ComentarioAnuncio
    class PublicacaoPortfolio
    class CurtidaPublicacao
    class ComentarioPublicacao
    class ExperienciaProfissional
    class CertificacaoProfissional
    class Seguidor
    class Denuncia
    class Notificacao
    class SessaoPersistente
    class UploadUsuario
    class ItemVitrine

    Anuncio "0..*" --> "1" Usuario : anunciante
    Anuncio "1" *-- "0..*" DisponibilidadeAnuncio : disponibilidades
    Conversa "0..*" --> "2" Usuario : participantes
    Conversa "0..*" --> "0..1" Anuncio : anuncioContexto
    Mensagem "0..*" --> "0..1" Conversa : conversa
    Mensagem "0..*" --> "1" Usuario : remetente
    Mensagem "0..*" --> "0..1" Anuncio : anuncioContexto
    Mensagem "0..*" --> "0..1" Proposta : proposta
    Mensagem "0..*" --> "0..1" Acordo : acordo
    Proposta "0..*" --> "1" Anuncio : anuncio
    Proposta "0..*" --> "1" Usuario : proponente
    Proposta "0..*" --> "0..1" Conversa : conversa
    Acordo "0..*" --> "1" Proposta : proposta
    EventoAcordo "0..*" --> "1" Acordo : acordo
    EventoAcordo "0..*" --> "1" Usuario : ator
    Avaliacao "0..*" --> "1" Acordo : acordo
    Avaliacao "0..*" --> "1" Usuario : avaliador / avaliado
    AvaliacaoHistorico "0..1" --> "1" Avaliacao : avaliacao
    AvaliacaoHistorico "0..*" --> "1" Usuario : editor
    ContestacaoAvaliacao "0..1" --> "1" Avaliacao : avaliacao
    ContestacaoAvaliacao "0..*" --> "1" Usuario : contestador
    ComentarioAnuncio "0..*" --> "1" Anuncio : anuncio
    ComentarioAnuncio "0..*" --> "1" Usuario : autor
    ComentarioAnuncio "0..*" --> "0..1" ComentarioAnuncio : respostaA
    PublicacaoPortfolio "0..*" --> "1" Usuario : profissional
    PublicacaoPortfolio "0..*" --> "0..1" Anuncio : anuncio
    CurtidaPublicacao "0..*" --> "1" PublicacaoPortfolio : publicacao
    CurtidaPublicacao "0..*" --> "1" Usuario : usuario
    ComentarioPublicacao "0..*" --> "1" PublicacaoPortfolio : publicacao
    ComentarioPublicacao "0..*" --> "1" Usuario : autor
    ComentarioPublicacao "0..*" --> "0..1" ComentarioPublicacao : respostaA
    ExperienciaProfissional "0..*" --> "1" Usuario : usuario
    CertificacaoProfissional "0..*" --> "1" Usuario : usuario
    Seguidor "0..*" --> "1" Usuario : seguidor
    Seguidor "0..*" --> "1" Usuario : seguido
    Denuncia "0..*" --> "1" Usuario : autor
    Notificacao "0..*" --> "1" Usuario : destinatario
    SessaoPersistente "0..*" --> "1" Usuario : usuario
    UploadUsuario "0..*" --> "1" Usuario : usuario
```

## 2. Núcleo da negociação

Entidades e enumerações do fluxo principal, com todos os atributos persistidos e os métodos de ciclo de vida JPA (`@PrePersist`, `@PreUpdate`).

- Um `Anuncio` pertence a um `Usuario` e é dono das suas `DisponibilidadeAnuncio` (composição com `cascade = ALL` e `orphanRemoval`); a combinação anúncio + dia + período é única.
- `Conversa` liga exatamente dois usuários (`participanteMenor` e `participanteMaior`, par único) e guarda o anúncio de contexto.
- `Proposta` referencia o anúncio negociado, o proponente e a conversa onde foi enviada. A `Mensagem` pode apontar para a proposta que carrega.
- O aceite de uma proposta cria no máximo um `Acordo`. Cada mudança do acordo gera um `EventoAcordo` com o usuário que agiu.
- O banco garante unicidade de `acordo_id` + `avaliador_id`, sem limitar fisicamente o número de avaliadores diferentes. No fluxo atual, `AvaliacaoService.criar` autoriza somente o cliente proponente; o profissional não avalia o cliente. A multiplicidade física é `0..*`, com limite de uma avaliação por acordo novo imposto pelo service.

Imagem: [diagramas/be-negociacao.png](diagramas/be-negociacao.png)

```mermaid
classDiagram
    direction TB
    class Usuario {
        -Long id
        -String nome
        -String email
        -String senha
        -String bio
        -String tituloProfissional
        -String cidade
        -String fotoUrl
        -String capaUrl
        -String linkedinUrl
        -String instagramUrl
        -String siteUrl
        -boolean perfilPublico
        -boolean disponivelTrabalhos
        -String especialidades
        -LocalDateTime criadoEm
        #onCreate() void
    }
    class Anuncio {
        -Long id
        -String titulo
        -String descricao
        -CategoriaAnuncio categoria
        -String cidade
        -ModalidadeAnuncio modalidade
        -BigDecimal preco
        -String habilidadeDesejada
        -StatusAnuncio status
        -LocalDateTime criadoEm
        -String imagem
        -String codigoLegado
        -String categoriaExibicao
        -String unidade
        -String autorExibicao
        -String avatar
        -Integer estrelas
        -boolean exemplo
        -String textoBusca
        -Set~DisponibilidadeAnuncio~ disponibilidades
        +substituirDisponibilidades(Set~DisponibilidadeAnuncio~ novas) void
        +normalizar(String texto)$ String
        #indexar() void
        #onCreate() void
    }
    class DisponibilidadeAnuncio {
        -Long id
        -DiaSemana diaSemana
        -PeriodoDia periodo
    }
    class Conversa {
        -Long id
        -LocalDateTime criadoEm
        -LocalDateTime ultimaAtividadeEm
        -long ultimaLidaMenor
        -LocalDateTime ultimaLeituraMenorEm
        -long ultimaLidaMaior
        -LocalDateTime ultimaLeituraMaiorEm
        #aoCriar() void
    }
    class Mensagem {
        -Long id
        -String conteudo
        -LocalDateTime enviadoEm
        #onCreate() void
    }
    class Proposta {
        -Long id
        -String mensagemInicial
        -String servico
        -String escopo
        -FormaPagamentoProposta formaPagamento
        -BigDecimal valor
        -Integer parcelas
        -String duracao
        -LocalDate validadeEm
        -StatusProposta status
        -LocalDateTime criadoEm
        -long ultimaLidaAnunciante
        -long ultimaLidaProponente
        -LocalDateTime ultimaLeituraAnuncianteEm
        -LocalDateTime ultimaLeituraProponenteEm
        #onCreate() void
    }
    class Acordo {
        -Long id
        -StatusAcordo status
        -LocalDateTime criadoEm
        -LocalDateTime concluidoEm
        -Boolean conclusaoConfirmadaAnunciante
        -Boolean conclusaoConfirmadaProponente
        #onCreate() void
    }
    class EventoAcordo {
        -Long id
        -TipoEventoAcordo tipo
        -LocalDateTime criadoEm
        #onCreate() void
    }
    class Avaliacao {
        -Long id
        -int nota
        -Integer notaAnuncio
        -String depoimento
        -String respostaProfissional
        -LocalDateTime respondidaEm
        -LocalDateTime criadoEm
        -boolean moderadaOculta
        -boolean edicaoRealizada
        -LocalDateTime editadaEm
        #onCreate() void
    }
    class CategoriaAnuncio {
        <<enumeration>>
        MANUTENCAO
        AULAS
        TRANSPORTE
    }
    class ModalidadeAnuncio {
        <<enumeration>>
        VENDA
        TROCA
    }
    class StatusAnuncio {
        <<enumeration>>
        ATIVO
        INATIVO
    }
    class DiaSemana {
        <<enumeration>>
        SEGUNDA
        TERCA
        QUARTA
        QUINTA
        SEXTA
        SABADO
        DOMINGO
    }
    class PeriodoDia {
        <<enumeration>>
        MANHA
        TARDE
        NOITE
    }
    class FormaPagamentoProposta {
        <<enumeration>>
        A_VISTA
        PARCELADO
        POR_HORA
        POR_DIA
        ASSINATURA
        TROCA
    }
    class StatusProposta {
        <<enumeration>>
        PENDENTE
        ACEITA
        RECUSADA
        CANCELADA
    }
    class StatusAcordo {
        <<enumeration>>
        EM_ANDAMENTO
        CONCLUIDO
        CANCELADO
    }
    class TipoEventoAcordo {
        <<enumeration>>
        ACORDO_INICIADO
        CONCLUSAO_CONFIRMADA
        ACORDO_CONCLUIDO
        ACORDO_CANCELADO
    }

    Anuncio "0..*" --> "1" Usuario : usuario (anunciante)
    Anuncio "1" *-- "0..*" DisponibilidadeAnuncio : disponibilidades
    Conversa "0..*" --> "1" Usuario : participanteMenor
    Conversa "0..*" --> "1" Usuario : participanteMaior
    Conversa "0..*" --> "0..1" Anuncio : anuncioContexto
    Mensagem "0..*" --> "0..1" Conversa : conversa
    Mensagem "0..*" --> "1" Usuario : remetente
    Mensagem "0..*" --> "0..1" Anuncio : anuncioContexto
    Mensagem "0..*" --> "0..1" Proposta : proposta
    Mensagem "0..*" --> "0..1" Acordo : acordo
    Proposta "0..*" --> "1" Anuncio : anuncio
    Proposta "0..*" --> "1" Usuario : proponente
    Proposta "0..*" --> "0..1" Conversa : conversa
    Acordo "0..*" --> "1" Proposta : proposta aceita
    EventoAcordo "0..*" --> "1" Acordo : acordo
    EventoAcordo "0..*" --> "1" Usuario : ator
    Avaliacao "0..*" --> "1" Acordo : acordo
    Avaliacao "0..*" --> "1" Usuario : avaliador
    Avaliacao "0..*" --> "1" Usuario : avaliado

    Anuncio ..> CategoriaAnuncio
    Anuncio ..> ModalidadeAnuncio
    Anuncio ..> StatusAnuncio
    DisponibilidadeAnuncio ..> DiaSemana
    DisponibilidadeAnuncio ..> PeriodoDia
    Proposta ..> FormaPagamentoProposta
    Proposta ..> StatusProposta
    Acordo ..> StatusAcordo
    EventoAcordo ..> TipoEventoAcordo
```

## 3. Perfil profissional, portfólio e comentários

Classes que formam o perfil público e as interações sociais. `Usuario` e `Anuncio` aparecem reduzidos aos atributos relevantes aqui.

- `Seguidor` usa chave composta embutida (`SeguidorId`, `@EmbeddedId` + `@MapsId`).
- `PublicacaoPortfolio.fotos` é uma coleção de valores (`@ElementCollection`, tabela `publicacao_portfolio_fotos`, ordenada).
- `ComentarioAnuncio` e `ComentarioPublicacao` têm autorrelacionamento `respostaA` para uma camada de respostas.
- `CurtidaPublicacao` é única por publicação e usuário.

Imagem: [diagramas/be-perfil-portfolio.png](diagramas/be-perfil-portfolio.png)

```mermaid
classDiagram
    direction TB
    class Usuario {
        -Long id
        -String nome
        -String tituloProfissional
        -String especialidades
        -boolean perfilPublico
    }
    class Anuncio {
        -Long id
        -String titulo
        -StatusAnuncio status
    }
    class ExperienciaProfissional {
        -Long id
        -String cargo
        -String organizacao
        -String cidade
        -LocalDate dataInicio
        -LocalDate dataFim
        -String descricao
        -LocalDateTime criadoEm
        ~criarData() void
    }
    class CertificacaoProfissional {
        -Long id
        -String nome
        -String emissor
        -LocalDate dataEmissao
        -LocalDate dataValidade
        -String urlCredencial
        -LocalDateTime criadoEm
        ~criarData() void
    }
    class Seguidor {
        -SeguidorId id
        -LocalDateTime criadoEm
        +Seguidor(Usuario seguidor, Usuario seguido)
    }
    class SeguidorId {
        <<Embeddable>>
        -Long seguidorId
        -Long seguidoId
    }
    class PublicacaoPortfolio {
        -Long id
        -String legenda
        -List~String~ fotos
        -LocalDateTime criadoEm
        -boolean moderadaOculta
        #aoCriar() void
    }
    class CurtidaPublicacao {
        -Long id
        -LocalDateTime criadoEm
        ~aoCriar() void
    }
    class ComentarioPublicacao {
        -Long id
        -String conteudo
        -boolean moderadaOculta
        -LocalDateTime criadoEm
        ~aoCriar() void
    }
    class ComentarioAnuncio {
        -Long id
        -String conteudo
        -boolean moderadaOculta
        -LocalDateTime criadoEm
        #aoCriar() void
    }

    ExperienciaProfissional "0..*" --> "1" Usuario : usuario
    CertificacaoProfissional "0..*" --> "1" Usuario : usuario
    Seguidor *-- "1" SeguidorId : id
    Seguidor "0..*" --> "1" Usuario : seguidor
    Seguidor "0..*" --> "1" Usuario : seguido
    PublicacaoPortfolio "0..*" --> "1" Usuario : usuario
    PublicacaoPortfolio "0..*" --> "0..1" Anuncio : anuncio
    CurtidaPublicacao "0..*" --> "1" PublicacaoPortfolio : publicacao
    CurtidaPublicacao "0..*" --> "1" Usuario : usuario
    ComentarioPublicacao "0..*" --> "1" PublicacaoPortfolio : publicacao
    ComentarioPublicacao "0..*" --> "1" Usuario : autor
    ComentarioPublicacao "0..*" --> "0..1" ComentarioPublicacao : respostaA
    ComentarioAnuncio "0..*" --> "1" Anuncio : anuncio
    ComentarioAnuncio "0..*" --> "1" Usuario : autor
    ComentarioAnuncio "0..*" --> "0..1" ComentarioAnuncio : respostaA
```

## 4. Reputação e moderação

- `AvaliacaoHistorico` guarda a versão anterior de uma avaliação editada (no máximo uma por avaliação).
- `ContestacaoAvaliacao` tem relação um-para-um com a avaliação contestada (`@OneToOne`).
- `Denuncia` identifica o conteúdo denunciado por `tipoConteudo` + `recursoId`, sem chave estrangeira, porque pode apontar para quatro entidades diferentes.

Imagem: [diagramas/be-reputacao-moderacao.png](diagramas/be-reputacao-moderacao.png)

```mermaid
classDiagram
    direction TB
    class Usuario {
        -Long id
        -String nome
        -String email
    }
    class Acordo {
        -Long id
        -StatusAcordo status
    }
    class Avaliacao {
        -Long id
        -int nota
        -Integer notaAnuncio
        -String depoimento
        -String respostaProfissional
        -LocalDateTime respondidaEm
        -boolean moderadaOculta
        -boolean edicaoRealizada
        -LocalDateTime editadaEm
        -LocalDateTime criadoEm
    }
    class AvaliacaoHistorico {
        -Long id
        -int notaAnterior
        -Integer notaAnuncioAnterior
        -String depoimentoAnterior
        -LocalDateTime registradaEm
        ~aoCriar() void
    }
    class ContestacaoAvaliacao {
        -Long id
        -String justificativa
        -StatusContestacaoAvaliacao status
        -String decisao
        -LocalDateTime criadaEm
        -LocalDateTime analisadaEm
        -String analisadaPor
        #onCreate() void
    }
    class Denuncia {
        -Long id
        -TipoConteudoDenunciado tipoConteudo
        -Long recursoId
        -MotivoDenuncia motivo
        -String descricao
        -String trechoConteudo
        -StatusDenuncia status
        -LocalDateTime criadaEm
        -LocalDateTime analisadaEm
        -String analisadaPor
        ~aoCriar() void
    }
    class Notificacao {
        -Long id
        -TipoNotificacao tipo
        -String titulo
        -String mensagem
        -String recursoUrl
        -LocalDateTime lidaEm
        -LocalDateTime criadaEm
        #onCreate() void
    }
    class StatusContestacaoAvaliacao {
        <<enumeration>>
        ABERTA
        MANTIDA
        OCULTADA
    }
    class TipoConteudoDenunciado {
        <<enumeration>>
        PUBLICACAO
        AVALIACAO
        COMENTARIO_ANUNCIO
        COMENTARIO_PUBLICACAO
    }
    class MotivoDenuncia {
        <<enumeration>>
        SPAM
        ASSEDIO
        FRAUDE
        DADOS_PESSOAIS
        CONTEUDO_INADEQUADO
        OUTRO
    }
    class StatusDenuncia {
        <<enumeration>>
        ABERTA
        OCULTADA
        DESCARTADA
        REEXIBIDA
    }
    class TipoNotificacao {
        <<enumeration>>
        PROPOSTA_RECEBIDA
        PROPOSTA_RESPONDIDA
        NOVA_MENSAGEM
        ACORDO_ATUALIZADO
    }

    Avaliacao "0..*" --> "1" Acordo : acordo
    Avaliacao "0..*" --> "1" Usuario : avaliador
    Avaliacao "0..*" --> "1" Usuario : avaliado
    AvaliacaoHistorico "0..1" --> "1" Avaliacao : avaliacao
    AvaliacaoHistorico "0..*" --> "1" Usuario : editor
    ContestacaoAvaliacao "0..1" --> "1" Avaliacao : avaliacao
    ContestacaoAvaliacao "0..*" --> "1" Usuario : contestador
    Denuncia "0..*" --> "1" Usuario : autor
    Notificacao "0..*" --> "1" Usuario : destinatario
    ContestacaoAvaliacao ..> StatusContestacaoAvaliacao
    Denuncia ..> TipoConteudoDenunciado
    Denuncia ..> MotivoDenuncia
    Denuncia ..> StatusDenuncia
    Notificacao ..> TipoNotificacao
    note for Denuncia "tipoConteudo + recursoId apontam para PublicacaoPortfolio,<br>Avaliacao, ComentarioAnuncio ou ComentarioPublicacao<br>(referência lógica, sem chave estrangeira)"
```

## 5. Sessão, uploads e vitrine

Entidades de suporte: sessão persistente por cookie, controle de quota de uploads e itens da página inicial.

Imagem: [diagramas/be-suporte.png](diagramas/be-suporte.png)

```mermaid
classDiagram
    direction LR
    class Usuario {
        -Long id
        -String email
    }
    class SessaoPersistente {
        -Long id
        -String tokenHash
        -LocalDateTime expiraEm
    }
    class UploadUsuario {
        -Long id
        -String nomeArquivo
        -long tamanhoBytes
        -LocalDateTime enviadoEm
        #onCreate() void
    }
    class ItemVitrine {
        -Integer id
        -String codigo
        -String grupo
        -String titulo
        -String imagem
        -String busca
        -String categoria
        -int ordem
    }
    SessaoPersistente "0..*" --> "1" Usuario : usuario
    UploadUsuario "0..*" --> "1" Usuario : usuario
    note for ItemVitrine "Coleções da página inicial (categorias, destaques e serviços),<br>carregadas de vitrine-inicial.json; sem relacionamentos"
```

## 6. Arquitetura em camadas

Classes do fluxo principal em cada camada: `Controller` → `Service` → `Repository` → `Entity`. Os controllers dependem apenas de services; as regras de negócio e as transações ficam nos services; os repositories estendem `JpaRepository` (exceto `PainelRepository`, que estende `Repository` e só tem consultas JPQL de leitura). As respostas usam DTOs (`record`). Os demais domínios (perfil, portfólio, comentários, moderação, notificações, uploads) seguem o mesmo padrão.

Imagem: [diagramas/be-camadas.png](diagramas/be-camadas.png)

```mermaid
classDiagram
    direction LR
    class AnuncioController {
        <<RestController>>
        +listar(filtros, pagina, tamanho) ResponseEntity~PaginaDTO~
        +buscar(identificador) ResponseEntity~AnuncioResponseDTO~
        +criar(AnuncioRequestDTO) ResponseEntity~AnuncioResponseDTO~
        +listarMeus(pagina, tamanho) ResponseEntity~PaginaDTO~
        +buscarMeu(id) ResponseEntity~AnuncioResponseDTO~
        +atualizarStatus(id, AtualizarStatusAnuncioDTO) ResponseEntity~AnuncioResponseDTO~
        +atualizar(id, AnuncioRequestDTO) ResponseEntity~AnuncioResponseDTO~
        +excluir(id) ResponseEntity~Void~
    }
    class ConversaController {
        <<RestController>>
        +criar(CriarConversa) ResponseEntity~ConversaDTO~
        +abrir(id, PrimeiroContato) ResponseEntity~ConversaDTO~
        +listar(pagina, tamanho) ResponseEntity~PaginaDTO~
        +resumo() Resumo
        +buscar(id) ConversaDTO
        +mensagens(id, pagina, tamanho) PaginaDTO~MensagemConversaDTO~
        +enviar(id, MensagemRequestDTO) ResponseEntity~MensagemConversaDTO~
        +ler(id, Leitura) ResponseEntity~Void~
        +editarMensagem(id, mensagemId, EditarMensagem) MensagemConversaDTO
        +excluirMensagem(id, mensagemId) ResponseEntity~Void~
        +excluir(id) ResponseEntity~Void~
    }
    class PropostaController {
        <<RestController>>
        +criarNaConversa(conversaId, PropostaConversaRequestDTO) ResponseEntity~PropostaResponseDTO~
        +listar(direcao, pagina, tamanho) ResponseEntity~PaginaDTO~
        +buscar(id) ResponseEntity~PropostaResponseDTO~
        +atualizarStatus(id, AtualizarStatusPropostaDTO) ResponseEntity~PropostaResponseDTO~
        +aceitar(id) ResponseEntity~PropostaResponseDTO~
        +recusar(id) ResponseEntity~PropostaResponseDTO~
        +editar(id, PropostaConversaRequestDTO) ResponseEntity~PropostaResponseDTO~
        +excluir(id) ResponseEntity~Void~
    }
    class AcordoController {
        <<RestController>>
        +listar(pagina, tamanho) ResponseEntity~PaginaDTO~
        +buscar(id) ResponseEntity~AcordoResponseDTO~
        +listarEventos(id) ResponseEntity~List~
        +concluir(id) ResponseEntity~AcordoResponseDTO~
        +cancelar(id) ResponseEntity~AcordoResponseDTO~
    }
    class AvaliacaoController {
        <<RestController>>
        +criar(acordoId, AvaliacaoRequestDTO) ResponseEntity~AvaliacaoResponseDTO~
        +listarPorAcordo(acordoId) ResponseEntity~List~
        +editar(acordoId, avaliacaoId, EditarAvaliacaoDTO) ResponseEntity~AvaliacaoResponseDTO~
        +responder(acordoId, avaliacaoId, RespostaAvaliacaoDTO) ResponseEntity~AvaliacaoResponseDTO~
        +listarPorAnuncio(anuncioId) ResponseEntity~List~
        +excluir(acordoId, avaliacaoId) ResponseEntity~Void~
    }
    class PainelController {
        <<RestController>>
        +meuPainel() ResponseEntity~PainelUsuarioDTO~
        +plataforma() ResponseEntity~PainelPlataformaDTO~
    }
    class AnuncioService {
        <<Service>>
        +criar(AnuncioRequestDTO, email) Anuncio
        +pesquisar(filtros, Pageable) Page~AnuncioResponseDTO~
        +atualizar(id, AnuncioRequestDTO, email) Anuncio
        +atualizarStatus(id, StatusAnuncio, email) Anuncio
        +excluir(id, email) void
    }
    class ConversaService {
        <<Service>>
        +abrirPorAnuncio(anuncioId, conteudo, email) Abertura
        +obterOuCriar(Usuario, Usuario) ResultadoAbertura
        +enviar(id, conteudo, anuncioId, email) MensagemConversaDTO
        +ler(id, ultimaMensagemId, email) void
        +exigirParticipante(id, email) Conversa
        +editarMensagem(id, mensagemId, conteudo, email) MensagemConversaDTO
        +excluirMensagem(id, mensagemId, email) void
        +excluir(id, email) void
    }
    class PropostaService {
        <<Service>>
        +criarNaConversa(conversaId, dto, email) Proposta
        +aceitar(propostaId, email) Proposta
        +recusar(propostaId, email) Proposta
        +cancelar(propostaId, email) Proposta
        +editar(propostaId, dto, email) Proposta
        +excluir(propostaId, email) void
    }
    class AcordoService {
        <<Service>>
        +listarMeus(email, Pageable) Page~AcordoResponseDTO~
        +concluir(id, email) Acordo
        +cancelar(id, email) Acordo
    }
    class EventoAcordoService {
        <<Service>>
        +registrar(Acordo, Usuario, TipoEventoAcordo) void
        +listar(acordoId, email) List~EventoAcordoDTO~
    }
    class AvaliacaoService {
        <<Service>>
        +criar(acordoId, AvaliacaoRequestDTO, email) Avaliacao
        +editar(acordoId, avaliacaoId, dto, email) AvaliacaoResponseDTO
        +responder(acordoId, avaliacaoId, dto, email) AvaliacaoResponseDTO
        +excluir(acordoId, avaliacaoId, email) void
    }
    class PainelService {
        <<Service>>
        +doUsuario(email) PainelUsuarioDTO
        +daPlataforma() PainelPlataformaDTO
    }
    class NotificacaoService {
        <<Service>>
        +criar(Usuario, TipoNotificacao, titulo, mensagem, url) void
    }
    class UsuarioService {
        <<Service>>
        +findByEmail(email) Usuario
        +register(RegisterDTO) Usuario
    }
    class AnuncioRepository {
        <<Repository>>
        +pesquisar(status, categoria, cidade, modalidade, ...) Page~Anuncio~
        +contarVinculos(id) long
    }
    class ConversaRepository {
        <<Repository>>
        +findByParticipanteMenorIdAndParticipanteMaiorId(menorId, maiorId) Optional~Conversa~
        +listarPorParticipante(usuario, Pageable) Page~Conversa~
    }
    class PropostaRepository {
        <<Repository>>
        +findByIdForUpdate(id) Optional~Proposta~
        +existsByAnuncioIdAndProponenteIdAndStatusIn(...) boolean
    }
    class AcordoRepository {
        <<Repository>>
        +findByIdForUpdate(id) Optional~Acordo~
        +findByPropostaId(propostaId) Optional~Acordo~
    }
    class AvaliacaoRepository {
        <<Repository>>
        +existsByAcordoIdAndAvaliadorId(acordoId, avaliadorId) boolean
        +resumirProfissionais(ids) List~ResumoAvaliacaoProfissionalDTO~
    }
    class PainelRepository {
        <<Repository>>
        +contarAnunciosDoUsuario(email, status) long
        +contarPropostasRecebidas(email, status) long
        +mediaNotasRecebidas(email) Double
        +acordosPorStatus() List~ContagemPorChave~
    }
    class JpaRepository~T, ID~ {
        <<interface>>
    }

    AnuncioController ..> AnuncioService
    ConversaController ..> ConversaService
    PropostaController ..> PropostaService
    AcordoController ..> AcordoService
    AcordoController ..> EventoAcordoService
    AvaliacaoController ..> AvaliacaoService
    PainelController ..> PainelService

    AnuncioService ..> AnuncioRepository
    ConversaService ..> ConversaRepository
    ConversaService ..> NotificacaoService
    PropostaService ..> PropostaRepository
    PropostaService ..> AcordoRepository
    PropostaService ..> ConversaService
    PropostaService ..> EventoAcordoService
    PropostaService ..> NotificacaoService
    AcordoService ..> AcordoRepository
    AcordoService ..> EventoAcordoService
    AcordoService ..> NotificacaoService
    AvaliacaoService ..> AvaliacaoRepository
    AvaliacaoService ..> AcordoService
    PainelService ..> PainelRepository
    AnuncioService ..> UsuarioService
    AcordoService ..> UsuarioService

    AnuncioRepository --|> JpaRepository~T, ID~
    ConversaRepository --|> JpaRepository~T, ID~
    PropostaRepository --|> JpaRepository~T, ID~
    AcordoRepository --|> JpaRepository~T, ID~
    AvaliacaoRepository --|> JpaRepository~T, ID~
```

## 7. Segurança e tratamento de erros

- `SecurityConfig` monta a cadeia do Spring Security com **HTTP Basic** (Postman) e o filtro **JWT** (Angular) autenticando as mesmas contas, mais o filtro de limite de tentativas.
- `PerfisAcesso` atribui `USER` a toda conta e `ADMIN` aos e-mails de moderação; rotas de moderação, listagem/exclusão de usuários e painel da plataforma exigem `ADMIN`.
- `GlobalExceptionHandler` (`@RestControllerAdvice`) converte as exceções no formato `{ codigo, mensagem, campos }`: 400 (validação), 401, 403, 404 e 409.

Imagem: [diagramas/be-seguranca-erros.png](diagramas/be-seguranca-erros.png)

```mermaid
classDiagram
    direction LR
    class SecurityConfig {
        <<Configuration>>
        +securityFilterChain(HttpSecurity) SecurityFilterChain
        +corsConfigurationSource() CorsConfigurationSource
        +passwordEncoder() PasswordEncoder
        +daoAuthenticationProvider(PasswordEncoder) DaoAuthenticationProvider
        +authenticationManager(AuthenticationConfiguration) AuthenticationManager
    }
    class JwtAuthFilter {
        <<Component>>
        #doFilterInternal(request, response, chain) void
    }
    class AuthRateLimitFilter {
        #shouldNotFilter(request) boolean
        #doFilterInternal(request, response, chain) void
    }
    class OncePerRequestFilter {
        <<abstract>>
    }
    class JwtService {
        <<Service>>
        +generateToken(email) String
        +extractEmail(token) String
        +validateToken(token) boolean
    }
    class UserDetailsServiceImpl {
        <<Service>>
        +loadUserByUsername(email) UserDetails
    }
    class UserDetailsService {
        <<interface>>
    }
    class PerfisAcesso {
        <<Component>>
        +USER$ String
        +ADMIN$ String
        +administrador(email) boolean
        +autoridades(email) List~GrantedAuthority~
    }
    class LimitadorTentativasAuth {
        <<Component>>
        +registrar(TipoTentativaAuth, enderecoCliente) Resultado
    }
    class UsuariosDemonstracao {
        <<Component>>
        +run(args) void
    }
    class CommandLineRunner {
        <<interface>>
    }
    class AuthController {
        <<RestController>>
        +registrar(RegisterDTO) ResponseEntity~TokenDTO~
        +login(LoginDTO) ResponseEntity~TokenDTO~
    }
    class SessaoController {
        <<RestController>>
        +renovar(token) ResponseEntity~TokenDTO~
        +sair(token) ResponseEntity~Void~
    }
    class SessaoCookie {
        <<Component>>
        +iniciar(email, request, response) void
        +limpar(response) void
    }
    class SessaoPersistenteService {
        <<Service>>
        +criar(email) String
        +email(token) String
        +revogar(token) void
    }
    class GlobalExceptionHandler {
        <<RestControllerAdvice>>
        +Erro(codigo, mensagem, campos)
    }
    class ConflitoException
    class NaoEncontradoException
    class NaoAutorizadoException
    class RuntimeException

    JwtAuthFilter --|> OncePerRequestFilter
    AuthRateLimitFilter --|> OncePerRequestFilter
    UserDetailsServiceImpl ..|> UserDetailsService
    UsuariosDemonstracao ..|> CommandLineRunner
    SecurityConfig ..> JwtAuthFilter : registra
    SecurityConfig ..> AuthRateLimitFilter : registra
    SecurityConfig ..> UserDetailsServiceImpl : HTTP Basic
    SecurityConfig ..> PerfisAcesso : hasRole(ADMIN)
    JwtAuthFilter ..> JwtService
    JwtAuthFilter ..> UserDetailsService
    UserDetailsServiceImpl ..> PerfisAcesso
    AuthRateLimitFilter ..> LimitadorTentativasAuth
    AuthController ..> JwtService
    AuthController ..> SessaoCookie
    SessaoController ..> SessaoPersistenteService
    SessaoController ..> SessaoCookie
    SessaoCookie ..> SessaoPersistenteService
    ConflitoException --|> RuntimeException
    NaoEncontradoException --|> RuntimeException
    NaoAutorizadoException --|> RuntimeException
    GlobalExceptionHandler ..> ConflitoException : 409 CONFLITO
    GlobalExceptionHandler ..> NaoEncontradoException : 404 NAO_ENCONTRADO
    GlobalExceptionHandler ..> NaoAutorizadoException : 403 ACESSO_NEGADO
```

## 8. Entidades e tabelas

| Entidade | Tabela MySQL | Pacote `domain.` | Responsabilidade |
| --- | --- | --- | --- |
| `Usuario` | `usuarios` | `usuario` | Conta, credenciais (senha em BCrypt) e perfil profissional público |
| `Anuncio` | `anuncios` | `anuncio` | Oferta de venda (com preço) ou de troca (com habilidade desejada) |
| `DisponibilidadeAnuncio` | `anuncio_disponibilidades` | `anuncio` | Dia da semana e período em que o anúncio atende; composição do anúncio |
| `Conversa` | `conversas` | `conversa` | Conversa única por par de usuários, com controle de leitura de cada lado |
| `Mensagem` | `mensagens` | `mensagem` | Mensagem imutável da conversa; pode carregar uma proposta |
| `Proposta` | `propostas` | `proposta` | Termos da negociação: forma de cobrança, valor, parcelas, duração e validade |
| `Acordo` | `acordos` | `acordo` | Nasce do aceite de uma proposta; exige confirmação de conclusão das duas partes |
| `EventoAcordo` | `eventos_acordo` | `acordo` | Linha do tempo do acordo (iniciado, conclusão confirmada, concluído, cancelado) |
| `Avaliacao` | `avaliacoes` | `avaliacao` | Nota de 1 a 5 do profissional e do anúncio, depoimento e resposta do profissional |
| `AvaliacaoHistorico` | `historico_avaliacao` | `avaliacao` | Versão anterior da avaliação (edição única) |
| `ContestacaoAvaliacao` | `contestacoes_avaliacao` | `avaliacao` | Contestação do profissional, decidida pela moderação |
| `ComentarioAnuncio` | `comentarios_anuncio` | `comentario` | Comentário público no anúncio, com uma camada de respostas |
| `PublicacaoPortfolio` | `publicacoes_portfolio` | `portfolio` | Publicação com legenda e até seis fotos, opcionalmente ligada a um anúncio |
| `CurtidaPublicacao` | `curtidas_publicacao` | `portfolio` | Curtida única por usuário e publicação |
| `ComentarioPublicacao` | `comentarios_publicacao` | `comentario` | Comentário na publicação, com uma camada de respostas |
| `ExperienciaProfissional` | `experiencias_profissionais` | `usuario` | Histórico profissional autodeclarado |
| `CertificacaoProfissional` | `certificacoes_profissionais` | `usuario` | Certificações com emissor e validade |
| `Seguidor` | `usuario_seguidores` | `usuario` | Relação seguir/seguido com chave composta (SeguidorId) |
| `Denuncia` | `denuncias` | `moderacao` | Denúncia de publicação, avaliação ou comentário; única por autor e conteúdo |
| `Notificacao` | `notificacoes` | `notificacao` | Aviso in-app de proposta, resposta, mensagem ou acordo |
| `SessaoPersistente` | `sessoes_persistentes` | `sessao` | Hash do token do cookie de sessão e validade |
| `UploadUsuario` | `uploads_usuario` | `upload` | Arquivo enviado e tamanho, para a quota de 100 MiB por conta |
| `ItemVitrine` | `item_vitrine` | `vitrine` | Itens das coleções da página inicial |

Enumerações persistidas como texto (`@Enumerated(EnumType.STRING)`): `CategoriaAnuncio`, `ModalidadeAnuncio`, `StatusAnuncio`, `DiaSemana`, `PeriodoDia`, `FormaPagamentoProposta`, `StatusProposta`, `StatusAcordo`, `TipoEventoAcordo`, `StatusContestacaoAvaliacao`, `TipoConteudoDenunciado`, `MotivoDenuncia`, `StatusDenuncia` e `TipoNotificacao`.
