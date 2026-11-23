# Diagrama de classes — Frontend (Angular)

Diagramas de classes da aplicação Angular do SkillSwap (`src/app`), desenhados a partir do código do commit `2cf1ba3` (19/11/2026). A aplicação usa Angular 20 com **NgModules** (`standalone: false`), roteamento com módulos carregados sob demanda, SSR desabilitado e Angular Material. São 21 componentes, 9 serviços, 1 guard e 1 interceptor.

Os diagramas estão em Mermaid, que o GitHub desenha nesta página. As mesmas figuras estão em imagem na pasta [`diagramas/`](diagramas/).

## Sumário

1. [Módulos e roteamento](#1-módulos-e-roteamento)
2. [Componentes de anúncios, conta, painel e moderação](#2-componentes-de-anúncios-conta-painel-e-moderação)
3. [Componentes de perfil e negociação](#3-componentes-de-perfil-e-negociação)
4. [Serviços, guard, interceptor e modelos](#4-serviços-guard-interceptor-e-modelos)
5. [Módulos, rotas e componentes](#5-módulos-rotas-e-componentes)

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

No frontend, `*--` também indica um componente declarado no módulo ou usado no template de outro componente, e `..>` indica um serviço obtido por injeção de dependência (`inject()` ou construtor). `Signal` e `InputSignal` são os sinais do Angular (`signal()`, `computed()`, `input()`).

## 1. Módulos e roteamento

`AppModule` inicializa a aplicação e importa só o necessário ao layout (botões, menu lateral e ícones), mantendo o bundle inicial abaixo de 500 kB. `AppRoutingModule` carrega cada área funcional sob demanda com `loadChildren`. Os módulos com mais de um endereço de topo (`PerfilModule` e `NegociacaoModule`) são montados pelo `UrlMatcher` `prefixos()`, que não consome segmentos. Todos os módulos de funcionalidade importam o `SharedModule`, que reexporta `CommonModule`, `FormsModule`, `RouterModule`, `MaterialModule` e `IconesModule`.

Imagem: [diagramas/fe-modulos.png](diagramas/fe-modulos.png)

```mermaid
classDiagram
    direction TB
    class AppModule {
        <<NgModule raiz>>
        declarations: App
        imports: BrowserModule, AppRoutingModule, MatButtonModule, MatSidenavModule, IconesModule
        providers: appProviders, provideAppInitializer
        bootstrap: App
    }
    class App {
        <<Component app-root>>
        #mensagens: IndicadorMensagensService
        #sessao: SessaoService
        #pesquisar(event, termo) void
        #abrirPerfil() void
        #abrirConta() void
        #informar(titulo, mensagem) Promise~void~
    }
    class AppRoutingModule {
        <<NgModule>>
        RouterModule.forRoot(routes, anchorScrolling)
        +prefixos(nomes)$ UrlMatcher
    }
    class SharedModule {
        <<NgModule>>
        RecursoPlanejadoComponent
        DenunciarComponent
        exports: CommonModule, FormsModule, RouterModule, MaterialModule, IconesModule
    }
    class MaterialModule {
        <<NgModule>>
        MatButtonModule
        MatCardModule
        MatCheckboxModule
        MatDialogModule
        MatFormFieldModule
        MatInputModule
        MatProgressBarModule
        MatSelectModule
        MatSidenavModule
    }
    class IconesModule {
        <<NgModule>>
        IconeComponent
    }
    class AnunciosModule {
        <<NgModule lazy>>
        rotas: /anuncios, /novo, /minhas, /:id, /:id/editar
        CatalogoComponent
        CadastroAnuncioComponent
        DetalheAnuncioComponent
        MinhasAnunciosComponent
        AnuncioCardComponent
        BannerDestaquesComponent
        ColecaoVisualComponent
    }
    class AnunciosRoutingModule {
        <<NgModule>>
        RouterModule.forChild(routes)
    }
    class ContaModule {
        <<NgModule lazy>>
        rotas: /conta
        ContaComponent
    }
    class PerfilModule {
        <<NgModule lazy>>
        rotas: /meu-perfil, /profissionais, /profissionais/:id
        BuscaProfissionaisComponent
        MeuPerfilComponent
        PerfilPublicoComponent
        HistoricoProfissionalEditorComponent
        PublicacaoInteracoesComponent
    }
    class NegociacaoModule {
        <<NgModule lazy>>
        rotas: /mensagens, /acordos/:id
        CaixaMensagensComponent
        AcordoDetalheComponent
    }
    class ModeracaoModule {
        <<NgModule lazy>>
        rotas: /moderacao/denuncias
        DenunciasComponent
    }
    class PainelModule {
        <<NgModule lazy>>
        rotas: /painel
        PainelComponent
    }

    AppModule *-- App : declara
    AppModule --> AppRoutingModule : importa
    AppModule --> IconesModule : importa
    AppRoutingModule ..> AnunciosModule : loadChildren
    AppRoutingModule ..> ContaModule : loadChildren
    AppRoutingModule ..> PerfilModule : loadChildren
    AppRoutingModule ..> NegociacaoModule : loadChildren
    AppRoutingModule ..> ModeracaoModule : loadChildren
    AppRoutingModule ..> PainelModule : loadChildren
    SharedModule --> MaterialModule : importa e exporta
    SharedModule --> IconesModule : importa e exporta
    AnunciosModule --> SharedModule : importa
    AnunciosModule --> AnunciosRoutingModule : importa
    ContaModule --> SharedModule : importa
    PerfilModule --> SharedModule : importa
    NegociacaoModule --> SharedModule : importa
    ModeracaoModule --> SharedModule : importa
    PainelModule --> SharedModule : importa
```

## 2. Componentes de anúncios, conta, painel e moderação

Componentes dos módulos `AnunciosModule`, `ContaModule`, `PainelModule` e `ModeracaoModule`, com os serviços que cada um injeta. `PainelComponent` calcula os KPIs exibidos a partir de `PainelUsuario` e, para `ADMIN`, de `PainelPlataforma`.

Imagem: [diagramas/fe-componentes-anuncios.png](diagramas/fe-componentes-anuncios.png)

```mermaid
classDiagram
    direction LR
    class CatalogoComponent {
        <<Component app-catalogo>>
        #erroFiltro: Signal~string~
        #recarregar() void
        #irPara(pagina) void
        #mover(direcao) void
        -cartao(AnuncioApi) CartaoAnuncio
    }
    class CadastroAnuncioComponent {
        <<Component app-cadastro-anuncio>>
        #salvar(NgForm) void
        #carregarCategorias() void
        #selecionarArquivo(event) void
        #removerImagem() void
        #alternarDisponibilidade(dia, periodo, selecionado) void
        #limpar(NgForm) void
        -carregarAnuncio(id) void
    }
    class DetalheAnuncioComponent {
        <<Component app-detalhe-anuncio>>
        #entrarEmContato() void
        #carregarInteracoes(AnuncioApi) void
        #enviarComentario() void
        #responderComentario(ComentarioAnuncioApi) void
        #carregarMaisComentarios() void
    }
    class MinhasAnunciosComponent {
        <<Component app-minhas-anuncios>>
        #carregar(numero) void
        #alternarStatus(AnuncioApi) void
        #excluir(AnuncioApi) void
        #mudarPagina(pagina) void
    }
    class AnuncioCardComponent {
        <<Component app-anuncio-card>>
        +anuncio: InputSignal~CartaoAnuncio~
        #estrelas(quantidade) string
    }
    class BannerDestaquesComponent {
        <<Component app-banner-destaques>>
        #mover(direcao) void
    }
    note for BannerDestaquesComponent "Declarado no AnunciosModule;<br>não usado em nenhum template"

    class ColecaoVisualComponent {
        <<Component app-colecao-visual>>
        +titulo: InputSignal~string~
        +itens: InputSignal~ItemColecao[]~
        +formato: InputSignal~circulo|banner|servico~
        #rolar(linha, direcao) void
    }
    class ContaComponent {
        <<Component app-conta>>
        #enviar(NgForm) void
        #carregarNotificacoes() void
        #abrirNotificacao(event, Notificacao) void
        #carregarPropostas() void
        #aceitarProposta(id) void
        #recusarProposta(id) void
        #cancelarProposta(id) void
    }
    class PainelComponent {
        <<Component app-painel>>
        #painel: Signal~PainelUsuario~
        #plataforma: Signal~PainelPlataforma~
        #indicadores: Signal~Indicador[]~
        #carregar() void
        #linhas(mapa) Linha[]
    }
    class DenunciasComponent {
        <<Component app-denuncias>>
        #carregar() void
        #filtrar(StatusDenuncia) void
        #decidir(Denuncia, acao) void
        #carregarContestacoes() void
        #decidirContestacao(ContestacaoAvaliacao, acao) void
        #carregarHistoricoAvaliacao(avaliacaoId) void
    }
    class DenunciarComponent {
        <<Component app-denunciar>>
        +tipoConteudo: InputSignal~TipoConteudoDenunciado~
        +recursoId: InputSignal~number~
        #enviar() void
    }
    class AnunciosApiService {
        <<Injectable root>>
    }
    class ConversasApiService {
        <<Injectable root>>
    }
    class NegociacaoApiService {
        <<Injectable root>>
    }
    class NotificacoesApiService {
        <<Injectable root>>
    }
    class PainelApiService {
        <<Injectable root>>
    }
    class ModeracaoApiService {
        <<Injectable root>>
    }
    class SessaoService {
        <<Injectable root>>
    }

    CatalogoComponent *-- ColecaoVisualComponent : template
    CatalogoComponent *-- AnuncioCardComponent : template
    CatalogoComponent ..> AnunciosApiService
    CadastroAnuncioComponent ..> AnunciosApiService
    CadastroAnuncioComponent ..> SessaoService
    DetalheAnuncioComponent ..> AnunciosApiService
    DetalheAnuncioComponent ..> ConversasApiService
    DetalheAnuncioComponent ..> SessaoService
    MinhasAnunciosComponent ..> AnunciosApiService
    MinhasAnunciosComponent ..> SessaoService
    ContaComponent ..> SessaoService
    ContaComponent ..> NegociacaoApiService
    ContaComponent ..> NotificacoesApiService
    PainelComponent ..> PainelApiService
    PainelComponent ..> ModeracaoApiService
    DenunciasComponent ..> ModeracaoApiService
    DenunciarComponent ..> ModeracaoApiService
    DenunciarComponent ..> SessaoService
    DetalheAnuncioComponent *-- DenunciarComponent : template
```

## 3. Componentes de perfil e negociação

Componentes de `PerfilModule` e `NegociacaoModule` e o componente raiz `App`. `CaixaMensagensComponent` concentra o fluxo principal (conversa, proposta, aceite) e `AcordoDetalheComponent` a conclusão, a avaliação, a resposta e a contestação.

Imagem: [diagramas/fe-componentes-perfil-negociacao.png](diagramas/fe-componentes-perfil-negociacao.png)

```mermaid
classDiagram
    direction LR
    class App {
        <<Component app-root>>
        #pesquisar(event, termo) void
        #abrirPerfil() void
        #abrirConta() void
    }
    class BuscaProfissionaisComponent {
        <<Component app-busca-profissionais>>
        #pesquisar() void
        #mudarPagina(pagina) void
        #resumoPreco(ResumoOfertaProfissional) string
    }
    class MeuPerfilComponent {
        <<Component app-meu-perfil>>
        #salvar(NgForm) void
        #enviarFoto() void
        #enviarCapa() void
        #removerFoto() void
        #removerCapa() void
        #publicarPortfolio() void
        #salvarEdicaoPublicacao(PublicacaoPortfolio) void
        #removerPublicacao(PublicacaoPortfolio) void
        #carregarUsoArmazenamento() void
    }
    class PerfilPublicoComponent {
        <<Component app-perfil-publico>>
        #alternarSeguimento() void
        #compartilharPerfil() Promise~void~
        #iniciarConversa() void
        #mudarPaginaPublicacoes(pagina) void
        #mudarPaginaOfertas(pagina) void
    }
    class HistoricoProfissionalEditorComponent {
        <<Component app-historico-profissional-editor>>
        #salvarExperiencia(NgForm) void
        #excluirExperiencia(ExperienciaProfissional) void
        #salvarCertificacao(NgForm) void
        #excluirCertificacao(CertificacaoProfissional) void
    }
    class PublicacaoInteracoesComponent {
        <<Component app-publicacao-interacoes>>
        +publicacao: InputSignal~PublicacaoPortfolio~
        #alternarCurtida() void
        #carregar(pagina) void
        #responder(ComentarioPublicacao) void
        #enviar() void
    }
    class CaixaMensagensComponent {
        <<Component app-caixa-mensagens>>
        #conversas: Signal~Conversa[]~
        #conversaSelecionada: Signal~Conversa~
        #mensagens: Signal~MensagemConversa[]~
        #selecionar(Conversa) void
        #enviar() void
        #abrirFormularioProposta(Conversa) void
        #revisarProposta() void
        #enviarProposta() void
        #responderProposta(PropostaMensagem, status) void
        #carregarMensagensAnteriores() void
    }
    class AcordoDetalheComponent {
        <<Component app-acordo-detalhe>>
        #carregar() void
        #enviarMensagem() void
        #concluirAcordo() void
        #cancelarAcordo() void
        #avaliar() void
        #responderAvaliacao(Avaliacao) void
        #salvarEdicaoAvaliacao(Avaliacao) void
        #contestarAvaliacao(Avaliacao) void
    }
    class PerfilApiService {
        <<Injectable root>>
    }
    class AnunciosApiService {
        <<Injectable root>>
    }
    class ConversasApiService {
        <<Injectable root>>
    }
    class NegociacaoApiService {
        <<Injectable root>>
    }
    class ModeracaoApiService {
        <<Injectable root>>
    }
    class IndicadorMensagensService {
        <<Injectable root>>
    }
    class SessaoService {
        <<Injectable root>>
    }
    class DenunciarComponent {
        <<Component app-denunciar>>
    }
    class RecursoPlanejadoComponent {
        <<Component app-recurso-planejado>>
    }
    class MatDialog {
        <<Angular Material>>
    }

    App ..> SessaoService
    App ..> IndicadorMensagensService
    App ..> PerfilApiService
    App ..> ModeracaoApiService
    App ..> RecursoPlanejadoComponent : abre em MatDialog
    PerfilPublicoComponent *-- DenunciarComponent : template
    PublicacaoInteracoesComponent *-- DenunciarComponent : template
    BuscaProfissionaisComponent ..> PerfilApiService
    BuscaProfissionaisComponent ..> AnunciosApiService
    MeuPerfilComponent *-- HistoricoProfissionalEditorComponent : template
    MeuPerfilComponent ..> PerfilApiService
    MeuPerfilComponent ..> AnunciosApiService
    MeuPerfilComponent ..> SessaoService
    PerfilPublicoComponent *-- PublicacaoInteracoesComponent : template
    PerfilPublicoComponent ..> PerfilApiService
    PerfilPublicoComponent ..> AnunciosApiService
    PerfilPublicoComponent ..> ConversasApiService
    PerfilPublicoComponent ..> SessaoService
    HistoricoProfissionalEditorComponent ..> PerfilApiService
    PublicacaoInteracoesComponent ..> PerfilApiService
    PublicacaoInteracoesComponent ..> SessaoService
    CaixaMensagensComponent ..> ConversasApiService
    CaixaMensagensComponent ..> NegociacaoApiService
    CaixaMensagensComponent ..> AnunciosApiService
    CaixaMensagensComponent ..> PerfilApiService
    CaixaMensagensComponent ..> IndicadorMensagensService
    CaixaMensagensComponent ..> SessaoService
    CaixaMensagensComponent ..> MatDialog
    AcordoDetalheComponent ..> NegociacaoApiService
    AcordoDetalheComponent ..> PerfilApiService
    AcordoDetalheComponent ..> SessaoService
```

## 4. Serviços, guard, interceptor e modelos

Serviços de acesso à API (`@Injectable({ providedIn: 'root' })`, todos sobre `HttpClient`) e as interfaces TypeScript que eles devolvem. `SessaoService` guarda o JWT num `signal`; `sessaoInterceptor` acrescenta `Authorization: Bearer` às chamadas `/api/` e renova o token após um 401; `sessaoGuard` protege as rotas que exigem login. Os modelos se referem uns aos outros por identificadores (`acordoId`, `propostaId`), como a API devolve; `Conversa` traz a última `MensagemConversa`, que pode trazer a `PropostaMensagem`.

Imagem: [diagramas/fe-servicos-modelos.png](diagramas/fe-servicos-modelos.png)

```mermaid
classDiagram
    direction LR
    class SessaoService {
        <<Injectable root>>
        -jwt: WritableSignal~string~
        +autenticado: Signal~boolean~
        +credencial() string
        +restaurar() Observable~void~
        +renovar() Observable~void~
        +entrar(email, senha) Observable~void~
        +registrar(nome, email, senha) Observable~void~
        +sair() void
    }
    class sessaoGuard {
        <<CanActivateFn>>
        redireciona para /conta?retorno=url
    }
    class sessaoInterceptor {
        <<HttpInterceptorFn>>
        Authorization: Bearer JWT
        renova o token em 401
    }
    class IndicadorMensagensService {
        <<Injectable root>>
        +total: Signal~number~
        +iniciar() void
        +atualizar() void
    }
    class AnunciosApiService {
        <<Injectable root>>
        +listar(FiltrosAnuncios) Observable~PaginaAnuncios~
        +listarMeus(pagina) Observable~PaginaAnuncios~
        +obter(id) Observable~AnuncioApi~
        +criar(DadosAnuncio) Observable~AnuncioApi~
        +atualizar(id, DadosAnuncio) Observable~AnuncioApi~
        +atualizarStatus(id, StatusAnuncioApi) Observable~AnuncioApi~
        +excluir(id) Observable~void~
        +comentarios(anuncioId, pagina) Observable
        +comentar(anuncioId, conteudo, respostaAId) Observable
        +categorias() Observable~CategoriaApi[]~
        +vitrine() Observable~VitrineApi~
        +uploadImagem(File) Observable
    }
    class ConversasApiService {
        <<Injectable root>>
        +abrir(anuncioId, conteudo) Observable~Conversa~
        +abrirConversa(destinatarioId, anuncioId) Observable~Conversa~
        +listar(pagina) Observable~Pagina~
        +mensagens(id, pagina) Observable~Pagina~
        +enviarMensagem(id, conteudo, anuncioId) Observable~MensagemConversa~
        +criarProposta(id, NovaPropostaConversa) Observable
        +ler(id, ultimaMensagemId) Observable~void~
    }
    class NegociacaoApiService {
        <<Injectable root>>
        +propostas(direcao, pagina) Observable~Pagina~
        +atualizarProposta(id, status) Observable~Proposta~
        +acordos(pagina) Observable~Pagina~
        +acordo(id) Observable~Acordo~
        +eventos(acordoId) Observable~EventoAcordo[]~
        +atualizarAcordo(id, status) Observable~Acordo~
        +avaliar(acordoId, nota, notaAnuncio, depoimento) Observable~Avaliacao~
        +responderAvaliacao(acordoId, avaliacaoId, resposta) Observable~Avaliacao~
        +editarAvaliacao(acordoId, avaliacaoId, ...) Observable~Avaliacao~
        +contestarAvaliacao(avaliacaoId, justificativa) Observable~ContestacaoAvaliacao~
    }
    class PerfilApiService {
        <<Injectable root>>
        +meuPerfil() Observable~PerfilProfissional~
        +publico(id) Observable~PerfilProfissional~
        +buscarProfissionais(...) Observable~PaginaPerfisProfissionais~
        +atualizarMeuPerfil(AtualizacaoPerfil) Observable~PerfilProfissional~
        +atualizarFoto(File) / atualizarCapa(File) Observable~PerfilProfissional~
        +seguir(id) / deixarDeSeguir(id) Observable~EstadoSeguindo~
        +criarExperiencia(dados) / atualizarExperiencia(id, dados) / excluirExperiencia(id) Observable
        +criarCertificacao(dados) / atualizarCertificacao(id, dados) / excluirCertificacao(id) Observable
        +criarPublicacao(legenda, fotos, anuncioId) Observable~PublicacaoPortfolio~
        +curtirPublicacao(id) Observable~CurtidaPublicacao~
        +comentarPublicacao(id, conteudo, respostaAId) Observable~ComentarioPublicacao~
    }
    class PainelApiService {
        <<Injectable root>>
        +meuPainel() Observable~PainelUsuario~
        +plataforma() Observable~PainelPlataforma~
    }
    class ModeracaoApiService {
        <<Injectable root>>
        +acesso() Observable
        +denunciar(tipo, recursoId, motivo, descricao) Observable~Denuncia~
        +listar(status, pagina) Observable~PaginaDenuncias~
        +decidir(id, acao) Observable~Denuncia~
        +listarContestacoes(status, pagina) Observable~PaginaContestacoes~
        +decidirContestacao(id, acao, decisao) Observable~ContestacaoAvaliacao~
        +historicoAvaliacao(avaliacaoId) Observable~HistoricoAvaliacao~
    }
    class NotificacoesApiService {
        <<Injectable root>>
        +listar() Observable~PaginaNotificacoes~
        +atualizarLeitura(id, lida) Observable~Notificacao~
    }

    class DadosAnuncio {
        <<interface>>
        titulo: string
        descricao: string
        categoria: string
        cidade: string
        modalidade: venda | troca
        preco: number
        habilidadeDesejada: string
        imagem: string
        disponibilidades: DisponibilidadeAnuncio[]
    }
    class AnuncioApi {
        <<interface>>
        id: number
        status: ATIVO | INATIVO
        usuarioId: number
        categoriaRotulo: string
        autor: string
        mediaAvaliacoesAnuncio: number
        quantidadeAvaliacoesAnuncio: number
    }
    class DisponibilidadeAnuncio {
        <<interface>>
        diaSemana: DiaSemana
        periodo: PeriodoDia
    }
    class Conversa {
        <<interface>>
        id: number
        outroParticipanteNome: string
        anuncioId: number
        status: StatusProposta
        acordoId: number
        acordoStatus: StatusAcordo
        naoLidas: number
    }
    class MensagemConversa {
        <<interface>>
        id: number
        conversaId: number
        remetenteNome: string
        conteudo: string
        enviadoEm: string
    }
    class PropostaMensagem {
        <<interface>>
        id: number
        status: StatusProposta
        formaPagamento: FormaPagamentoProposta
        valor: number
        parcelas: number
        validadeEm: string
    }
    class Proposta {
        <<interface>>
        id: number
        anuncioId: number
        proponenteId: number
        status: StatusProposta
    }
    class Acordo {
        <<interface>>
        id: number
        propostaId: number
        anuncianteId: number
        proponenteId: number
        status: StatusAcordo
        conclusaoConfirmadaAnunciante: boolean
        conclusaoConfirmadaProponente: boolean
    }
    class EventoAcordo {
        <<interface>>
        id: number
        tipo: TipoEventoAcordo
        atorNome: string
        criadoEm: string
    }
    class Avaliacao {
        <<interface>>
        id: number
        acordoId: number
        nota: number
        notaAnuncio: number
        depoimento: string
        respostaProfissional: string
    }
    class PerfilProfissional {
        <<interface>>
        id: number
        nome: string
        tituloProfissional: string
        cidade: string
        mediaNotas: number
        quantidadeAvaliacoes: number
        totalSeguidores: number
        trabalhosConcluidos: number
    }
    class PublicacaoPortfolio {
        <<interface>>
        id: number
        profissionalId: number
        legenda: string
        fotos: string[]
        totalCurtidas: number
    }
    class ExperienciaProfissional {
        <<interface>>
        id: number
        cargo: string
        organizacao: string
        dataInicio: string
    }
    class CertificacaoProfissional {
        <<interface>>
        id: number
        nome: string
        emissor: string
        dataEmissao: string
    }
    class PainelUsuario {
        <<interface>>
        anunciosAtivos: number
        propostasRecebidasPendentes: number
        acordosEmAndamento: number
        taxaAceitacao: number
        notaMedia: number
    }
    class PainelPlataforma {
        <<interface>>
        usuarios: number
        propostasPorStatus: Record
        acordosPorStatus: Record
        taxaConclusaoAcordos: number
        anunciosAtivosPorCategoria: Record
    }
    class Denuncia {
        <<interface>>
        id: number
        tipoConteudo: TipoConteudoDenunciado
        motivo: MotivoDenuncia
        status: StatusDenuncia
    }
    class Notificacao {
        <<interface>>
        id: number
        tipo: TipoNotificacao
        titulo: string
        lida: boolean
    }

    sessaoGuard ..> SessaoService
    sessaoInterceptor ..> SessaoService
    IndicadorMensagensService ..> SessaoService
    AnuncioApi --|> DadosAnuncio
    DadosAnuncio "1" *-- "0..*" DisponibilidadeAnuncio
    Conversa "1" --> "0..1" MensagemConversa : ultimaMensagem
    MensagemConversa "1" --> "0..1" PropostaMensagem : proposta
    Avaliacao "0..2" ..> "1" Acordo : acordoId
    Acordo ..> Proposta : propostaId
    AnunciosApiService ..> AnuncioApi
    AnunciosApiService ..> DadosAnuncio
    ConversasApiService ..> Conversa
    ConversasApiService ..> MensagemConversa
    NegociacaoApiService ..> Proposta
    NegociacaoApiService ..> Acordo
    NegociacaoApiService ..> EventoAcordo
    NegociacaoApiService ..> Avaliacao
    PerfilApiService ..> PerfilProfissional
    PerfilApiService ..> PublicacaoPortfolio
    PerfilApiService ..> ExperienciaProfissional
    PerfilApiService ..> CertificacaoProfissional
    PainelApiService ..> PainelUsuario
    PainelApiService ..> PainelPlataforma
    ModeracaoApiService ..> Denuncia
    NotificacoesApiService ..> Notificacao
```

## 5. Módulos, rotas e componentes

| Módulo | Rotas | Componentes declarados | Rota protegida por `sessaoGuard` |
| --- | --- | --- | --- |
| `AppModule` | — | `App` | — |
| `AnunciosModule` | `/anuncios`, `/anuncios/novo`, `/anuncios/minhas`, `/anuncios/:id`, `/anuncios/:id/editar` | `CatalogoComponent`, `CadastroAnuncioComponent`, `DetalheAnuncioComponent`, `MinhasAnunciosComponent`, `AnuncioCardComponent`, `BannerDestaquesComponent`, `ColecaoVisualComponent` | `/anuncios/novo` |
| `ContaModule` | `/conta` | `ContaComponent` | — |
| `PerfilModule` | `/meu-perfil`, `/profissionais`, `/profissionais/:id` | `BuscaProfissionaisComponent`, `MeuPerfilComponent`, `PerfilPublicoComponent`, `HistoricoProfissionalEditorComponent`, `PublicacaoInteracoesComponent` | — |
| `NegociacaoModule` | `/mensagens`, `/acordos/:id` | `CaixaMensagensComponent`, `AcordoDetalheComponent` | `/mensagens` |
| `ModeracaoModule` | `/moderacao/denuncias` | `DenunciasComponent` | — (acesso `ADMIN` verificado pela API) |
| `PainelModule` | `/painel` | `PainelComponent` | `/painel` |
| `SharedModule` | — | `RecursoPlanejadoComponent`, `DenunciarComponent` | — |
| `IconesModule` | — | `IconeComponent` | — |

A rota vazia redireciona para `/anuncios`, e qualquer rota desconhecida (`**`) também.

Componentes do Angular Material usados (`MaterialModule`): `MatButtonModule`, `MatCardModule`, `MatCheckboxModule`, `MatDialogModule`, `MatFormFieldModule`, `MatInputModule`, `MatProgressBarModule`, `MatSelectModule` e `MatSidenavModule`.
