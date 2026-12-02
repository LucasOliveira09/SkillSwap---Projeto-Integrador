import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs';
import {
  PatrocinioApi, PatrocinioApiService, StatusPatrocinio,
} from '../../../anuncios/data-access/patrocinio-api.service';

/** Fila de pedidos de destaque pago: a equipe confirma o pagamento e o anúncio sobe na busca. */
@Component({
  standalone: false,
  selector: 'app-patrocinios-moderacao',
  templateUrl: './patrocinios.component.html',
  styleUrls: ['../denuncias/denuncias.component.scss', './patrocinios.component.scss'],
})
export class PatrociniosComponent {
  private readonly api = inject(PatrocinioApiService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly status = signal<StatusPatrocinio>('AGUARDANDO_PAGAMENTO');
  protected readonly pedidos = signal<readonly PatrocinioApi[]>([]);
  protected readonly carregando = signal(true);
  protected readonly erro = signal('');
  protected readonly semAcesso = signal(false);
  protected readonly decidindoId = signal<number | null>(null);
  protected readonly filtros: readonly { valor: StatusPatrocinio; rotulo: string }[] = [
    { valor: 'AGUARDANDO_PAGAMENTO', rotulo: 'Aguardando pagamento' },
    { valor: 'ATIVO', rotulo: 'Confirmados' },
    { valor: 'RECUSADO', rotulo: 'Recusados' },
    { valor: 'CANCELADO', rotulo: 'Cancelados' },
  ];

  constructor() {
    this.carregar();
  }

  protected filtrar(status: StatusPatrocinio): void {
    this.status.set(status);
    this.carregar();
  }

  protected carregar(): void {
    this.carregando.set(true);
    this.erro.set('');
    this.api.paraModeracao(this.status()).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.carregando.set(false)),
    ).subscribe({
      next: pagina => this.pedidos.set(pagina.itens),
      error: (erro: unknown) => {
        if (erro instanceof HttpErrorResponse && (erro.status === 401 || erro.status === 403)) this.semAcesso.set(true);
        else this.erro.set('Não foi possível carregar os pedidos de destaque.');
      },
    });
  }

  protected decidir(pedido: PatrocinioApi, acao: 'CONFIRMAR_PAGAMENTO' | 'RECUSAR'): void {
    if (this.decidindoId() !== null) return;
    this.decidindoId.set(pedido.id);
    this.erro.set('');
    this.api.decidir(pedido.id, acao).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.decidindoId.set(null)),
    ).subscribe({
      next: () => this.pedidos.update(lista => lista.filter(p => p.id !== pedido.id)),
      error: (erro: unknown) => this.erro.set(
        erro instanceof HttpErrorResponse && erro.error?.mensagem ? erro.error.mensagem : 'Não foi possível registrar a decisão.'),
    });
  }
}
