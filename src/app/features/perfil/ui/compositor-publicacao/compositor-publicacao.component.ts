import {
  AfterViewInit, Component, DestroyRef, ElementRef, OnDestroy, computed, inject, input, output, signal, viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { concatMap, finalize, from, map, toArray } from 'rxjs';
import { PerfilApiService } from '../../data-access/perfil-api.service';
import { PublicacaoPortfolio } from '../../models/perfil.model';
import { AnuncioApi } from '../../../anuncios/models/anuncio-api.model';

const LIMITE_TEXTO = 3000;
const LIMITE_FOTOS = 6;
const TIPOS_ACEITOS = ['image/jpeg', 'image/png', 'image/gif'];
const TAMANHO_MAXIMO = 5 * 1024 * 1024;

/**
 * Janela de publicação no estilo de rede profissional: texto, até 6 fotos e serviço vinculado.
 * Em edição, só o texto muda (as fotos ficam como foram publicadas).
 */
@Component({
  standalone: false,
  selector: 'app-compositor-publicacao',
  templateUrl: './compositor-publicacao.component.html',
  styleUrl: './compositor-publicacao.component.scss',
})
export class CompositorPublicacaoComponent implements AfterViewInit, OnDestroy {
  private readonly api = inject(PerfilApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly nome = input.required<string>();
  readonly fotoUrl = input<string | null>(null);
  readonly ofertas = input<readonly AnuncioApi[]>([]);
  /** Publicação existente: abre em modo de edição. */
  readonly publicacao = input<PublicacaoPortfolio | null>(null);
  /** Abre direto o seletor de fotos (atalho "Foto"). */
  readonly abrirFotos = input(false);
  readonly concluido = output<PublicacaoPortfolio>();
  readonly fechado = output<void>();

  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');
  private readonly campoFotos = viewChild<ElementRef<HTMLInputElement>>('campoFotos');
  private readonly campoTexto = viewChild.required<ElementRef<HTMLTextAreaElement>>('campoTexto');

  protected readonly limiteTexto = LIMITE_TEXTO;
  protected readonly limiteFotos = LIMITE_FOTOS;
  protected readonly texto = signal('');
  protected readonly fotos = signal<readonly { arquivo: File; url: string }[]>([]);
  protected readonly anuncioId = signal('');
  protected readonly enviando = signal(false);
  protected readonly erro = signal('');
  protected readonly edicao = computed(() => this.publicacao() !== null);
  protected readonly podePublicar = computed(() => {
    const texto = this.texto().trim();
    if (this.texto().length > LIMITE_TEXTO || this.enviando()) return false;
    if (this.edicao()) return texto !== (this.publicacao()!.legenda ?? '').trim()
      && (texto.length > 0 || this.publicacao()!.fotos.length > 0);
    return texto.length > 0 || this.fotos().length > 0;
  });
  protected readonly iniciais = computed(() => {
    const partes = this.nome().trim().split(/\s+/).filter(Boolean);
    return ((partes[0]?.[0] ?? '') + (partes.length > 1 ? partes[partes.length - 1][0] : '')).toUpperCase();
  });

  ngAfterViewInit(): void {
    const existente = this.publicacao();
    if (existente) this.texto.set(existente.legenda ?? '');
    this.dialogo().nativeElement.showModal();
    queueMicrotask(() => {
      this.ajustarAltura();
      this.campoTexto().nativeElement.focus();
      if (this.abrirFotos() && !existente) this.campoFotos()?.nativeElement.click();
    });
  }

  ngOnDestroy(): void {
    this.fotos().forEach(foto => URL.revokeObjectURL(foto.url));
  }

  protected digitar(valor: string): void {
    this.texto.set(valor);
    this.ajustarAltura();
  }

  protected selecionarFotos(evento: Event): void {
    const campo = evento.target as HTMLInputElement;
    const novos = Array.from(campo.files ?? []);
    campo.value = '';
    if (!novos.length) return;
    this.erro.set('');
    if (this.fotos().length + novos.length > LIMITE_FOTOS) {
      this.erro.set(`Use até ${LIMITE_FOTOS} fotos por publicação.`);
      return;
    }
    if (novos.some(arquivo => !TIPOS_ACEITOS.includes(arquivo.type))) {
      this.erro.set('Use somente imagens JPG, PNG ou GIF.');
      return;
    }
    if (novos.some(arquivo => arquivo.size > TAMANHO_MAXIMO)) {
      this.erro.set('Cada foto deve ter no máximo 5 MB.');
      return;
    }
    this.fotos.update(atuais => [...atuais, ...novos.map(arquivo => ({ arquivo, url: URL.createObjectURL(arquivo) }))]);
  }

  protected removerFoto(indice: number): void {
    const foto = this.fotos()[indice];
    if (foto) URL.revokeObjectURL(foto.url);
    this.fotos.update(atuais => atuais.filter((_, i) => i !== indice));
  }

  protected publicar(): void {
    if (!this.podePublicar()) return;
    this.enviando.set(true);
    this.erro.set('');
    const texto = this.texto().trim();
    const existente = this.publicacao();
    const requisicao = existente
      ? this.api.atualizarLegendaPublicacao(existente.id, texto)
      : from(this.fotos()).pipe(
          concatMap(foto => this.api.enviarFotoPortfolio(foto.arquivo).pipe(map(upload => upload.url))),
          toArray(),
          concatMap(urls => this.api.criarPublicacao(texto, urls, this.anuncioId() ? Number(this.anuncioId()) : undefined)),
        );
    requisicao.pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.enviando.set(false)),
    ).subscribe({
      next: publicacao => {
        this.dialogo().nativeElement.close();
        this.concluido.emit(publicacao);
      },
      error: (erro: unknown) => this.erro.set(
        erro instanceof HttpErrorResponse && erro.error?.mensagem
          ? erro.error.mensagem
          : 'Não foi possível publicar agora. Confira sua conexão e tente novamente.'),
    });
  }

  /** Fecha pelo X, Esc ou clique fora; pede confirmação se houver rascunho. */
  protected tentarFechar(evento?: Event): void {
    evento?.preventDefault();
    if (this.enviando()) return;
    const temRascunho = this.edicao()
      ? this.texto().trim() !== (this.publicacao()!.legenda ?? '').trim()
      : this.texto().trim().length > 0 || this.fotos().length > 0;
    if (temRascunho && !window.confirm('Descartar esta publicação? O que você escreveu será perdido.')) return;
    this.dialogo().nativeElement.close();
    this.fechado.emit();
  }

  protected cliqueNoFundo(evento: MouseEvent): void {
    if (evento.target === this.dialogo().nativeElement) this.tentarFechar();
  }

  private ajustarAltura(): void {
    const campo = this.campoTexto().nativeElement;
    campo.style.height = 'auto';
    campo.style.height = Math.min(campo.scrollHeight, 360) + 'px';
  }
}
