import { Component, DestroyRef, inject, signal } from '@angular/core';
import { PADRAO_NOME_USUARIO, rotaPerfil } from '../../../../shared/rota-perfil';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { concatMap, finalize, from, of, switchMap, tap, toArray } from 'rxjs';
import { NgForm } from '@angular/forms';
import { Router } from '@angular/router';
import { SessaoService } from '../../../conta/data-access/sessao.service';
import { AtualizacaoPerfil, PerfilProfissional, UsoArmazenamento } from '../../models/perfil.model';
import { PerfilApiService } from '../../data-access/perfil-api.service';

const formularioVazio: AtualizacaoPerfil = {
  nome: '',
  nomeUsuario: '',
  tituloProfissional: '',
  bio: '',
  cidade: '',
  especialidades: '',
  linkedinUrl: '',
  instagramUrl: '',
  siteUrl: '',
  perfilPublico: true,
  disponivelTrabalhos: false,
};

@Component({
  standalone: false,
  selector: 'app-meu-perfil',
  templateUrl: './meu-perfil.component.html',
  styleUrl: './meu-perfil.component.scss',
})
export class MeuPerfilComponent {
  protected readonly rotaPerfil = rotaPerfil;
  private readonly api = inject(PerfilApiService);
  private readonly sessao = inject(SessaoService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly perfil = signal<PerfilProfissional | null>(null);
  protected readonly situacaoNomeUsuario = signal<{ disponivel: boolean | null; mensagem: string } | null>(null);
  private temporizadorNomeUsuario?: ReturnType<typeof setTimeout>;
  protected readonly usoArmazenamento = signal<UsoArmazenamento | null>(null);
  protected erroArmazenamento = '';
  protected readonly previaFoto = signal<string | null>(null);
  protected readonly previaCapa = signal<string | null>(null);
  protected readonly statusOperacaoFoto = signal('');
  protected readonly statusOperacaoCapa = signal('');
  protected dados: AtualizacaoPerfil = { ...formularioVazio };
  protected arquivoFoto: File | null = null;
  protected arquivoCapa: File | null = null;
  protected carregando = false;
  protected salvando = false;
  protected enviandoFoto = false;
  protected enviandoCapa = false;
  protected erro = '';
  protected sucesso = '';

  private readonly urlsTemporarias = new Set<string>();

  constructor() {
    this.destroyRef.onDestroy(() => {
      for (const url of this.urlsTemporarias) URL.revokeObjectURL(url);
    });
    if (!this.sessao.autenticado()) {
      void this.router.navigate(['/conta'], { queryParams: { retorno: '/meu-perfil' } });
      return;
    }
    this.carregar();
    this.carregarUsoArmazenamento();
  }

  protected carregar(): void {
    this.carregando = true;
    this.erro = '';
    this.api
      .meuPerfil()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => (this.carregando = false)),
      )
      .subscribe({
        next: (perfil) => this.preencher(perfil),
        error: () => (this.erro = 'Não foi possível carregar seu perfil. Tente novamente.'),
      });
  }

  protected salvar(form: NgForm): void {
    if (this.salvando || this.enviandoFoto || this.enviandoCapa || form.invalid) {
      form.control.markAllAsTouched();
      return;
    }

    this.salvando = true;
    this.erro = '';
    this.sucesso = '';
    const dados = {
      nome: this.dados.nome.trim(),
      nomeUsuario: (this.dados.nomeUsuario ?? '').trim().replace(/^@/, '').toLowerCase(),
      tituloProfissional: this.dados.tituloProfissional.trim(),
      bio: this.dados.bio.trim(),
      cidade: this.dados.cidade.trim(),
      especialidades: this.dados.especialidades.trim(),
      linkedinUrl: (this.dados.linkedinUrl ?? '').trim(),
      instagramUrl: (this.dados.instagramUrl ?? '').trim(),
      siteUrl: (this.dados.siteUrl ?? '').trim(),
      perfilPublico: this.dados.perfilPublico !== false,
      disponivelTrabalhos: this.dados.disponivelTrabalhos === true,
    };

    this.api
      .atualizarMeuPerfil(dados)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => (this.salvando = false)),
      )
      .subscribe({
        next: (perfil) => {
          this.preencher(perfil);
          this.sucesso = perfil.perfilPublico !== false
            ? 'Perfil salvo e visível publicamente.'
            : 'Perfil salvo e pausado nas páginas públicas.';
        },
        error: (erro: unknown) => (this.erro = erro instanceof HttpErrorResponse && erro.error?.mensagem
          ? erro.error.mensagem
          : 'Não foi possível salvar. Seus dados continuam neste formulário.'),
      });
  }

  /** Verifica o nome de usuário com atraso curto, para não consultar a cada tecla. */
  protected digitarNomeUsuario(valor: string): void {
    const nome = valor.trim().replace(/^@/, '').toLowerCase();
    this.dados.nomeUsuario = nome;
    clearTimeout(this.temporizadorNomeUsuario);
    if (!nome || nome === this.perfil()?.nomeUsuario) {
      this.situacaoNomeUsuario.set(null);
      return;
    }
    if (!PADRAO_NOME_USUARIO.test(nome)) {
      this.situacaoNomeUsuario.set({ disponivel: false,
        mensagem: 'Use 3 a 30 caracteres: letras minúsculas, números, ponto ou sublinhado (com pelo menos uma letra).' });
      return;
    }
    this.situacaoNomeUsuario.set({ disponivel: null, mensagem: 'Verificando...' });
    this.temporizadorNomeUsuario = setTimeout(() => {
      this.api.disponibilidadeNomeUsuario(nome).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
        next: (r) => {
          if (this.dados.nomeUsuario !== nome) return;
          this.situacaoNomeUsuario.set(r.disponivel
            ? { disponivel: true, mensagem: '@' + nome + ' está disponível.' }
            : { disponivel: false, mensagem: r.motivo ?? 'Este nome não pode ser usado.' });
        },
        error: () => this.situacaoNomeUsuario.set(null),
      });
    }, 400);
  }

  protected selecionarFoto(evento: Event): void {
    const campo = evento.target as HTMLInputElement;
    const arquivo = campo.files?.[0] ?? null;
    campo.value = '';
    this.erro = '';
    this.sucesso = '';

    if (!arquivo) return;
    if (!['image/jpeg', 'image/png', 'image/gif'].includes(arquivo.type)) {
      this.erro = 'Escolha uma imagem JPG, PNG ou GIF.';
      return;
    }
    if (arquivo.size > 5 * 1024 * 1024) {
      this.erro = 'A imagem deve ter no máximo 5 MB.';
      return;
    }

    this.limparPrevia();
    this.arquivoFoto = arquivo;
    const url = URL.createObjectURL(arquivo);
    this.urlsTemporarias.add(url);
    this.previaFoto.set(url);
  }

  protected selecionarCapa(evento: Event): void {
    const campo = evento.target as HTMLInputElement;
    const arquivo = campo.files?.[0] ?? null;
    campo.value = '';
    if (!arquivo) return;
    if (!['image/jpeg', 'image/png', 'image/gif'].includes(arquivo.type)) {
      this.erro = 'Escolha uma capa em JPG, PNG ou GIF.';
      return;
    }
    if (arquivo.size > 5 * 1024 * 1024) {
      this.erro = 'A capa deve ter no máximo 5 MB.';
      return;
    }

    this.limparPreviaCapa();
    this.arquivoCapa = arquivo;
    const url = URL.createObjectURL(arquivo);
    this.urlsTemporarias.add(url);
    this.previaCapa.set(url);
    this.erro = '';
  }

  protected enviarCapa(): void {
    if (!this.arquivoCapa || this.enviandoCapa || this.salvando || this.enviandoFoto) return;

    this.enviandoCapa = true;
    this.statusOperacaoCapa.set('Enviando capa profissional...');
    this.erro = '';
    this.sucesso = '';
    this.api.atualizarCapa(this.arquivoCapa).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => {
        this.enviandoCapa = false;
        this.statusOperacaoCapa.set('');
      }),
    ).subscribe({
      next: (perfil) => {
        this.perfil.set(perfil);
        this.arquivoCapa = null;
        this.limparPreviaCapa();
        this.sucesso = 'Capa do perfil atualizada.';
        this.carregarUsoArmazenamento();
      },
      error: () => (this.erro = 'Não foi possível enviar a capa. Tente novamente.'),
    });
  }

  protected removerCapa(): void {
    if (this.enviandoCapa || this.enviandoFoto || this.salvando || !this.perfil()?.capaUrl) return;

    this.enviandoCapa = true;
    this.statusOperacaoCapa.set('Removendo capa profissional...');
    this.erro = '';
    this.sucesso = '';
    this.api.removerCapa().pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => {
        this.enviandoCapa = false;
        this.statusOperacaoCapa.set('');
      }),
    ).subscribe({
      next: () => {
        this.perfil.update((perfil) => (perfil ? { ...perfil, capaUrl: null } : null));
        this.arquivoCapa = null;
        this.limparPreviaCapa();
        this.sucesso = 'Capa do perfil removida.';
      },
      error: () => (this.erro = 'Não foi possível remover a capa. Tente novamente.'),
    });
  }

  protected enviarFoto(): void {
    if (!this.arquivoFoto || this.enviandoFoto || this.enviandoCapa || this.salvando) return;

    this.enviandoFoto = true;
    this.statusOperacaoFoto.set('Enviando foto profissional...');
    this.erro = '';
    this.sucesso = '';
    this.api
      .atualizarFoto(this.arquivoFoto)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.enviandoFoto = false;
          this.statusOperacaoFoto.set('');
        }),
      )
      .subscribe({
        next: (perfil) => {
          this.perfil.set(perfil);
          this.arquivoFoto = null;
          this.limparPrevia();
          this.sucesso = 'Foto do perfil atualizada.';
          this.carregarUsoArmazenamento();
        },
        error: () => (this.erro = 'Não foi possível enviar a foto. Tente novamente.'),
      });
  }

  protected removerFoto(): void {
    if (this.enviandoFoto || this.enviandoCapa || this.salvando || !this.perfil()?.fotoUrl) return;

    this.enviandoFoto = true;
    this.statusOperacaoFoto.set('Removendo foto profissional...');
    this.erro = '';
    this.sucesso = '';
    this.api
      .removerFoto()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.enviandoFoto = false;
          this.statusOperacaoFoto.set('');
        }),
      )
      .subscribe({
        next: () => {
          this.perfil.update((perfil) => (perfil ? { ...perfil, fotoUrl: null } : null));
          this.arquivoFoto = null;
          this.limparPrevia();
          this.sucesso = 'Foto do perfil removida.';
        },
        error: () => (this.erro = 'Não foi possível remover a foto. Tente novamente.'),
      });
  }



  protected formatarTamanho(bytes: number): string {
    if (bytes < 1024 * 1024) return `${Math.ceil(bytes / 1024)} KB`;
    return `${(bytes / (1024 * 1024)).toLocaleString('pt-BR', { maximumFractionDigits: 1 })} MB`;
  }

  protected carregarUsoArmazenamento(): void {
    this.api.usoArmazenamento().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (uso) => {
        this.usoArmazenamento.set(uso);
        this.erroArmazenamento = '';
      },
      error: () => this.erroArmazenamento = 'Não foi possível consultar o armazenamento de imagens.',
    });
  }






  private preencher(perfil: PerfilProfissional): void {
    this.perfil.set(perfil);
    this.dados = {
      nome: perfil.nome,
      nomeUsuario: perfil.nomeUsuario,
      tituloProfissional: perfil.tituloProfissional ?? '',
      bio: perfil.bio ?? '',
      cidade: perfil.cidade ?? '',
      especialidades: perfil.especialidades ?? '',
      linkedinUrl: perfil.linkedinUrl ?? '',
      instagramUrl: perfil.instagramUrl ?? '',
      siteUrl: perfil.siteUrl ?? '',
      perfilPublico: perfil.perfilPublico !== false,
      disponivelTrabalhos: perfil.disponivelTrabalhos === true,
    };
  }



  private limparPrevia(): void {
    const atual = this.previaFoto();
    if (atual?.startsWith('blob:')) {
      URL.revokeObjectURL(atual);
      this.urlsTemporarias.delete(atual);
    }
    this.previaFoto.set(null);
  }

  private limparPreviaCapa(): void {
    const atual = this.previaCapa();
    if (atual?.startsWith('blob:')) {
      URL.revokeObjectURL(atual);
      this.urlsTemporarias.delete(atual);
    }
    this.previaCapa.set(null);
  }

}
