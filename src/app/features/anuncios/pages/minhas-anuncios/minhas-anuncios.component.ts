import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs';
import { AnunciosApiService } from '../../data-access/anuncios-api.service';
import { AnuncioApi, PaginaAnuncios } from '../../models/anuncio-api.model';
import { SessaoService } from '../../../conta/data-access/sessao.service';
import { PatrocinioApi, PatrocinioApiService, PlanoPatrocinio, PlanoPatrocinioApi } from '../../data-access/patrocinio-api.service';

@Component({
  standalone: false,
  selector: 'app-minhas-anuncios',
  templateUrl: './minhas-anuncios.component.html',
  styleUrl: './minhas-anuncios.component.scss',
})
export class MinhasAnunciosComponent {
  private readonly api = inject(AnunciosApiService);
  private readonly sessao = inject(SessaoService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly pagina = signal<PaginaAnuncios | null>(null);
  protected readonly carregando = signal(true);
  protected readonly erro = signal('');
  protected readonly sucesso = signal('');
  protected readonly alterandoId = signal<number | null>(null);
  private readonly patrocinioApi = inject(PatrocinioApiService);
  protected readonly planos = signal<readonly PlanoPatrocinioApi[]>([]);
  protected readonly patrocinios = signal<readonly PatrocinioApi[]>([]);
  /** Anúncio com o seletor de planos aberto. */
  protected readonly escolhendoPlanoId = signal<number | null>(null);
  protected readonly enviandoPatrocinio = signal(false);

  /** Destaque vigente e pedido aguardando pagamento de cada anúncio. */
  protected readonly destaquePorAnuncio = computed(() => {
    const mapa = new Map<number, { vigente?: PatrocinioApi; pendente?: PatrocinioApi }>();
    for (const p of this.patrocinios()) {
      const atual = mapa.get(p.anuncioId) ?? {};
      if (p.vigente && (!atual.vigente || (p.fimEm ?? '') > (atual.vigente.fimEm ?? ''))) atual.vigente = p;
      if (p.status === 'AGUARDANDO_PAGAMENTO') atual.pendente = p;
      mapa.set(p.anuncioId, atual);
    }
    return mapa;
  });

  constructor() {
    if (!this.sessao.autenticado()) {
      void this.router.navigate(['/conta'], { queryParams: { retorno: '/anuncios/minhas' } });
      return;
    }
    this.carregar();
    this.carregarPatrocinios();
  }

  protected carregarPatrocinios(): void {
    this.patrocinioApi.planos().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: planos => this.planos.set(planos),
      error: () => this.planos.set([]),
    });
    this.patrocinioApi.meus().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: pagina => this.patrocinios.set(pagina.itens),
      error: () => this.patrocinios.set([]),
    });
  }

  protected abrirPlanos(anuncio: AnuncioApi): void {
    this.escolhendoPlanoId.set(this.escolhendoPlanoId() === anuncio.id ? null : anuncio.id);
  }

  protected solicitarDestaque(anuncio: AnuncioApi, plano: PlanoPatrocinio): void {
    if (this.enviandoPatrocinio()) return;
    this.enviandoPatrocinio.set(true);
    this.erro.set('');
    this.sucesso.set('');
    this.patrocinioApi.solicitar(anuncio.id, plano).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.enviandoPatrocinio.set(false)),
    ).subscribe({
      next: pedido => {
        this.patrocinios.update(lista => [pedido, ...lista]);
        this.escolhendoPlanoId.set(null);
        this.sucesso.set('Pedido de destaque registrado. O anúncio sobe na busca assim que o pagamento for confirmado.');
      },
      error: (erro: unknown) => this.erro.set(
        erro instanceof HttpErrorResponse && erro.error?.mensagem
          ? erro.error.mensagem
          : 'Não foi possível registrar o pedido de destaque. Tente novamente.'),
    });
  }

  protected cancelarDestaque(pedido: PatrocinioApi): void {
    if (this.enviandoPatrocinio()) return;
    this.enviandoPatrocinio.set(true);
    this.patrocinioApi.cancelar(pedido.id).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.enviandoPatrocinio.set(false)),
    ).subscribe({
      next: () => {
        this.patrocinios.update(lista => lista.map(p => p.id === pedido.id ? { ...p, status: 'CANCELADO' } : p));
        this.sucesso.set('Pedido de destaque cancelado.');
      },
      error: () => this.erro.set('Não foi possível cancelar o pedido. Tente novamente.'),
    });
  }

  protected carregar(numero = 0): void {
    this.carregando.set(true);
    this.erro.set('');
    this.api.listarMeus(numero).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.carregando.set(false)),
    ).subscribe({
      next: (resultado) => this.pagina.set(resultado),
      error: () => this.erro.set('Não foi possível carregar seus anúncios. Tente novamente.'),
    });
  }

  protected alternarStatus(anuncio: AnuncioApi): void {
    if (this.alterandoId() !== null) return;
    const status = anuncio.status === 'ATIVO' ? 'INATIVO' : 'ATIVO';
    this.alterandoId.set(anuncio.id);
    this.erro.set('');
    this.sucesso.set('');
    this.api.atualizarStatus(anuncio.id, status).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.alterandoId.set(null)),
    ).subscribe({
      next: (atualizado) => {
        this.pagina.update((pagina) => pagina ? {
          ...pagina,
          itens: pagina.itens.map((item) => item.id === atualizado.id ? atualizado : item),
        } : pagina);
        this.sucesso.set(status === 'ATIVO' ? 'Anúncio reativado.' : 'Anúncio pausado.');
      },
      error: () => this.erro.set('Não foi possível alterar o anúncio. Tente novamente.'),
    });
  }

  protected excluir(anuncio: AnuncioApi): void {
    if (this.alterandoId() !== null) return;
    if (!window.confirm(`Excluir definitivamente "${anuncio.titulo}"? Esta ação não pode ser desfeita.`)) return;
    this.alterandoId.set(anuncio.id);
    this.erro.set('');
    this.sucesso.set('');
    this.api.excluir(anuncio.id).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.alterandoId.set(null)),
    ).subscribe({
      next: () => {
        this.sucesso.set('Anúncio excluído.');
        this.carregar(this.pagina()?.pagina ?? 0);
      },
      error: (erro: unknown) => this.erro.set(
        erro instanceof HttpErrorResponse && erro.status === 409 && erro.error?.mensagem
          ? erro.error.mensagem
          : 'Não foi possível excluir o anúncio. Tente novamente.'),
    });
  }

  protected mudarPagina(pagina: number): void {
    const atual = this.pagina();
    if (!atual || pagina < 0 || pagina >= atual.totalPaginas || this.carregando()) return;
    this.carregar(pagina);
  }
}
