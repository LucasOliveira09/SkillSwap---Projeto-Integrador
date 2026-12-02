import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { catchError, combineLatest, forkJoin, map, Observable, of, startWith, Subject, switchMap, tap } from 'rxjs';
import { PADRAO_NOME_USUARIO, rotaPerfil } from '../../../../shared/rota-perfil';

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;
import { AnunciosApiService } from '../../../anuncios/data-access/anuncios-api.service';
import { AnuncioApi } from '../../../anuncios/models/anuncio-api.model';
import { PerfilApiService } from '../../data-access/perfil-api.service';
import { CertificacaoProfissional, EstadoSeguindo, ExperienciaProfissional, PerfilProfissional, PublicacaoPortfolio } from '../../models/perfil.model';
import { Avaliacao } from '../../../negociacao/models/negociacao.model';
import { SessaoService } from '../../../conta/data-access/sessao.service';
import { ConversasApiService } from '../../../negociacao/data-access/conversas-api.service';

interface EstadoPerfil {
  carregando: boolean;
  erro: boolean;
  erroOfertas: boolean;
  erroAvaliacoes: boolean;
  perfil: PerfilProfissional | null;
  ofertas: readonly AnuncioApi[];
  paginaOfertas: number;
  totalPaginasOfertas: number;
  totalOfertas: number;
  publicacoes: readonly PublicacaoPortfolio[];
  erroPublicacoes: boolean;
  paginaPublicacoes: number;
  totalPaginasPublicacoes: number;
  totalPublicacoes: number;
  experiencias: readonly ExperienciaProfissional[];
  certificacoes: readonly CertificacaoProfissional[];
  erroHistorico: boolean;
  avaliacoes: readonly Avaliacao[];
  seguidores: EstadoSeguindo | null;
}

/** Item do feed: publicações do portfólio intercaladas com os anúncios do profissional. */
export type ItemFeed =
  | { tipo: 'publicacao'; chave: string; publicacao: PublicacaoPortfolio }
  | { tipo: 'oferta'; chave: string; oferta: AnuncioApi };

const estadoInicial: EstadoPerfil = {
  carregando: true,
  erro: false,
  erroOfertas: false,
  erroAvaliacoes: false,
  perfil: null,
  ofertas: [],
  paginaOfertas: 0,
  totalPaginasOfertas: 0,
  totalOfertas: 0,
  publicacoes: [],
  erroPublicacoes: false,
  paginaPublicacoes: 0,
  totalPaginasPublicacoes: 0,
  totalPublicacoes: 0,
  experiencias: [],
  certificacoes: [],
  erroHistorico: false,
  avaliacoes: [],
  seguidores: null,
};

@Component({
  standalone: false,
  selector: 'app-perfil-publico',
  templateUrl: './perfil-publico.component.html',
  styleUrl: './perfil-publico.component.scss',
})
export class PerfilPublicoComponent {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly perfilApi = inject(PerfilApiService);
  private readonly anunciosApi = inject(AnunciosApiService);
  private readonly conversasApi = inject(ConversasApiService);
  protected readonly sessao = inject(SessaoService);
  /** 'suave' recarrega sem trocar a página pelo estado de carregamento (após publicar, editar ou excluir). */
  private readonly atualizacao = new Subject<'suave' | void>();
  private readonly estadoSeguindoAtual = signal<EstadoSeguindo | null>(null);
  protected readonly alterandoSeguimento = signal(false);
  protected readonly abrindoConversa = signal(false);
  protected readonly erroSeguimento = signal('');
  protected readonly mensagemCompartilhamento = signal('');
  protected readonly linkCompartilhamento = signal('');

  protected readonly estado = toSignal(
    combineLatest([
      this.route.paramMap,
      this.route.queryParamMap,
      this.atualizacao.pipe(startWith(undefined)),
    ]).pipe(
      switchMap(([params, query, gatilho]) => {
        const identificador = (params.get('nomeUsuario') ?? params.get('id') ?? '').toLowerCase();
        const porUuid = UUID.test(identificador);
        if (!porUuid && !PADRAO_NOME_USUARIO.test(identificador)) {
          return of({ ...estadoInicial, carregando: false, erro: true });
        }
        this.estadoSeguindoAtual.set(null);
        this.erroSeguimento.set('');
        const numeroPagina = Number(query.get('portfolioPagina') || 0);
        const pagina = Number.isSafeInteger(numeroPagina) && numeroPagina >= 0 && numeroPagina <= 1_000_000
          ? numeroPagina
          : 0;
        const numeroPaginaOfertas = Number(query.get('ofertasPagina') || 0);
        const paginaOfertas = Number.isSafeInteger(numeroPaginaOfertas) && numeroPaginaOfertas >= 0 && numeroPaginaOfertas <= 1_000_000
          ? numeroPaginaOfertas
          : 0;
        return this.perfilApi.publico(identificador).pipe(
          tap((perfil) => {
            // Link antigo por UUID: troca a URL pela do nome de usuário, sem nova entrada no histórico.
            if (!params.get('nomeUsuario') && perfil.nomeUsuario) {
              void this.router.navigate(rotaPerfil(perfil.nomeUsuario), { replaceUrl: true, queryParamsHandling: 'preserve' });
            }
          }),
          switchMap((perfil) =>
            forkJoin({
              ofertas: this.anunciosApi.listarDoUsuario(perfil.uuid, paginaOfertas).pipe(catchError(() => of(null))),
              publicacoes: this.perfilApi.publicacoes(perfil.uuid, pagina).pipe(catchError(() => of(null))),
              avaliacoes: this.perfilApi.avaliacoes(perfil.uuid).pipe(catchError(() => of(null))),
              experiencias: this.perfilApi.experiencias(perfil.uuid).pipe(catchError(() => of(null))),
              certificacoes: this.perfilApi.certificacoes(perfil.uuid).pipe(catchError(() => of(null))),
              seguidores: this.sessao.autenticado()
                ? this.perfilApi.estadoSeguindo(perfil.uuid).pipe(catchError(() => of(null)))
                : of(null),
            }).pipe(
              map(({ ofertas, publicacoes, avaliacoes, experiencias, certificacoes, seguidores }) => ({
                carregando: false,
                erro: false,
                erroOfertas: ofertas === null,
                erroAvaliacoes: avaliacoes === null,
                perfil,
                ofertas: ofertas?.itens ?? [],
                paginaOfertas: ofertas?.pagina ?? 0,
                totalPaginasOfertas: ofertas?.totalPaginas ?? 0,
                totalOfertas: ofertas?.totalItens ?? 0,
                publicacoes: publicacoes?.itens ?? [],
                erroPublicacoes: publicacoes === null,
                paginaPublicacoes: publicacoes?.pagina ?? 0,
                totalPaginasPublicacoes: publicacoes?.totalPaginas ?? 0,
                totalPublicacoes: publicacoes?.totalItens ?? 0,
                experiencias: experiencias ?? [],
                certificacoes: certificacoes ?? [],
                erroHistorico: experiencias === null || certificacoes === null,
                avaliacoes: avaliacoes ?? [],
                seguidores,
              })),
            ),
          ),
          catchError(() => of({ ...estadoInicial, carregando: false, erro: true })),
          (fonte: Observable<EstadoPerfil>) => gatilho === 'suave' ? fonte : fonte.pipe(startWith(estadoInicial)),
        );
      }),
    ),
    { initialValue: estadoInicial },
  );

  protected readonly perfil = computed(() => this.estado().perfil);
  protected readonly ofertas = computed(() => this.estado().ofertas);
  protected readonly publicacoes = computed(() => this.estado().publicacoes);
  protected readonly experiencias = computed(() => this.estado().experiencias);
  protected readonly certificacoes = computed(() => this.estado().certificacoes);
  protected readonly avaliacoes = computed(() => this.estado().avaliacoes);
  protected readonly seguidores = computed(() => this.estadoSeguindoAtual() ?? this.estado().seguidores);
  protected readonly totalSeguidores = computed(() =>
    this.seguidores()?.totalSeguidores ?? this.perfil()?.totalSeguidores ?? null,
  );

  /** Um anúncio a cada duas publicações, só na primeira página, sem repetir anúncios. */
  protected readonly feed = computed<ItemFeed[]>(() => {
    const ofertas = this.estado().paginaPublicacoes === 0 ? this.ofertas() : [];
    const itens: ItemFeed[] = [];
    let proxima = 0;
    this.publicacoes().forEach((publicacao, indice) => {
      itens.push({ tipo: 'publicacao', chave: 'p' + publicacao.id, publicacao });
      if (indice % 2 === 1 && proxima < ofertas.length) {
        const oferta = ofertas[proxima++];
        itens.push({ tipo: 'oferta', chave: 'o' + oferta.id, oferta });
      }
    });
    return itens;
  });

  protected readonly especialidades = computed(() =>
    (this.perfil()?.especialidades ?? '').split(/[,;\n]/).map(item => item.trim()).filter(Boolean).slice(0, 12),
  );

  protected readonly habilidadesProcuradas = computed(() => [
    ...new Set(this.ofertas().filter(o => o.modalidade === 'troca' && o.habilidadeDesejada)
      .map(o => o.habilidadeDesejada!.trim())),
  ]);

  protected partesLegenda(legenda: string | null): { texto: string; tags: string[] } {
    const valor = legenda ?? '';
    const tags = [...new Set(valor.match(/#[\p{L}\p{N}_]+/gu) ?? [])];
    return { texto: valor.replace(/#[\p{L}\p{N}_]+/gu, '').replace(/[ \t]{2,}/g, ' ').trim(), tags };
  }

  protected iniciais(nome: string | null | undefined): string {
    const partes = (nome ?? '').trim().split(/\s+/).filter(Boolean);
    return ((partes[0]?.[0] ?? '') + (partes.length > 1 ? partes[partes.length - 1][0] : '')).toUpperCase() || '?';
  }

  protected readonly proprioPerfil = computed(() => !!this.seguidores()?.proprioPerfil);
  protected readonly compositor = signal<{ publicacao: PublicacaoPortfolio | null; fotos: boolean } | null>(null);
  protected readonly menuPublicacaoId = signal<number | null>(null);
  protected readonly avisoPublicacao = signal('');
  protected readonly excluindoPublicacaoId = signal<number | null>(null);

  protected abrirCompositor(fotos = false): void {
    this.menuPublicacaoId.set(null);
    this.compositor.set({ publicacao: null, fotos });
  }

  protected editarPublicacao(publicacao: PublicacaoPortfolio): void {
    this.menuPublicacaoId.set(null);
    this.compositor.set({ publicacao, fotos: false });
  }

  protected alternarMenuPublicacao(id: number): void {
    this.menuPublicacaoId.set(this.menuPublicacaoId() === id ? null : id);
  }

  protected aoConcluirPublicacao(edicao: boolean): void {
    this.compositor.set(null);
    this.avisoPublicacao.set(edicao ? 'Publicação atualizada.' : 'Publicado no seu perfil.');
    if (!edicao && this.estado().paginaPublicacoes > 0) {
      void this.router.navigate([], { relativeTo: this.route, queryParams: { portfolioPagina: null }, queryParamsHandling: 'merge' });
    }
    this.atualizacao.next('suave');
  }

  protected excluirPublicacao(publicacao: PublicacaoPortfolio): void {
    this.menuPublicacaoId.set(null);
    if (this.excluindoPublicacaoId() !== null) return;
    if (!window.confirm('Excluir esta publicação? Curtidas e comentários também serão removidos.')) return;
    this.excluindoPublicacaoId.set(publicacao.id);
    this.perfilApi.excluirPublicacao(publicacao.id).subscribe({
      next: () => {
        this.excluindoPublicacaoId.set(null);
        this.avisoPublicacao.set('Publicação excluída.');
        this.atualizacao.next('suave');
      },
      error: () => {
        this.excluindoPublicacaoId.set(null);
        this.avisoPublicacao.set('Não foi possível excluir a publicação. Tente novamente.');
      },
    });
  }

  protected alternarSeguimento(): void {
    const perfil = this.perfil();
    const estado = this.seguidores();
    if (!perfil || !estado || estado.proprioPerfil || this.alterandoSeguimento()) return;

    this.alterandoSeguimento.set(true);
    this.erroSeguimento.set('');
    const requisicao = estado.seguindo
      ? this.perfilApi.deixarDeSeguir(perfil.uuid)
      : this.perfilApi.seguir(perfil.uuid);
    requisicao.subscribe({
      next: (novoEstado) => {
        this.estadoSeguindoAtual.set(novoEstado);
        this.alterandoSeguimento.set(false);
      },
      error: () => {
        this.erroSeguimento.set('Não foi possível atualizar o seguimento. Tente novamente.');
        this.alterandoSeguimento.set(false);
      },
    });
  }

  protected async compartilharPerfil(): Promise<void> {
    const perfil = this.perfil();
    if (!perfil) return;
    const link = new URL(this.router.serializeUrl(this.router.createUrlTree(rotaPerfil(perfil.nomeUsuario))), window.location.origin).href;
    this.linkCompartilhamento.set('');
    try {
      if (!navigator.clipboard) throw new Error('Área de transferência indisponível');
      await navigator.clipboard.writeText(link);
      this.mensagemCompartilhamento.set('Link do perfil copiado.');
    } catch {
      this.linkCompartilhamento.set(link);
      this.mensagemCompartilhamento.set('Copie o link do perfil abaixo.');
    }
  }

  protected iniciarConversa(): void {
    const perfil = this.perfil();
    if (!perfil || this.abrindoConversa()) return;
    if (!this.sessao.autenticado()) {
      void this.router.navigate(['/conta'], { queryParams: { retorno: '/@' + perfil.nomeUsuario } });
      return;
    }
    this.abrindoConversa.set(true);
    this.conversasApi.abrirConversa(perfil.id).subscribe({
      next: conversa => {
        void this.router.navigate(['/mensagens'], { queryParams: { conversa: `chat-${conversa.id}` } });
        this.abrindoConversa.set(false);
      },
      error: () => {
        this.erroSeguimento.set('Não foi possível abrir a conversa. Tente novamente.');
        this.abrindoConversa.set(false);
      },
    });
  }

  protected tentarNovamente(): void {
    this.atualizacao.next();
  }

  protected mudarPaginaPublicacoes(pagina: number): void {
    const atual = this.estado();
    if (pagina < 0 || pagina >= atual.totalPaginasPublicacoes || atual.carregando) return;
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { portfolioPagina: pagina === 0 ? null : pagina },
      queryParamsHandling: 'merge',
    });
  }

  protected mudarPaginaOfertas(pagina: number): void {
    const atual = this.estado();
    if (pagina < 0 || pagina >= atual.totalPaginasOfertas || atual.carregando) return;
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { ofertasPagina: pagina === 0 ? null : pagina },
      queryParamsHandling: 'merge',
    });
  }

  protected estrelas(nota: number): string {
    return '★'.repeat(nota) + '☆'.repeat(5 - nota);
  }
}
