import { TestBed } from '@angular/core/testing';
import { RouterTestingHarness } from '@angular/router/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { appConfig } from '../../../../app.config';
import { SessaoService } from '../../../conta/data-access/sessao.service';
import { AtualizacaoPerfil } from '../../models/perfil.model';
import { MeuPerfilComponent } from './meu-perfil.component';

describe('MeuPerfilComponent', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [...appConfig.providers, provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  function flushHistorico(): void {
    http.expectOne('/api/experiencias').flush([]);
    http.expectOne('/api/certificacoes').flush([]);
  }

  it('carrega e salva os dados do próprio perfil', async () => {
    TestBed.inject(SessaoService).entrar('ana@teste.invalid', 'senha').subscribe();
    http.expectOne('/api/sessoes').flush({ token: 'token-de-teste' });

    const harness = await RouterTestingHarness.create('/meu-perfil');
    http.expectOne('/api/perfil').flush({
      id: 12,
      nome: 'Ana Profissional',
      tituloProfissional: 'Eletricista residencial',
      bio: 'Experiência com instalações residenciais.',
      cidade: 'Florianópolis',
      fotoUrl: null,
      capaUrl: null,
      perfilPublico: true,
      especialidades: 'Elétrica residencial',
      criadoEm: '2026-10-01T10:00:00',
      mediaNotas: null,
      quantidadeAvaliacoes: 0,
    });
    http.expectOne('/api/uploads/uso').flush({ usoBytes: 4096, limiteBytes: 104857600, limitePorArquivoBytes: 5242880 });
    harness.detectChanges();
    flushHistorico();

    const raiz = harness.routeNativeElement!;
    const componente = harness.routeDebugElement!.componentInstance as unknown as {
      dados: AtualizacaoPerfil;
      salvar(form: { invalid: boolean; control: { markAllAsTouched(): void } }): void;
    };
    componente.dados.nome = 'Ana Lima';
    componente.dados.tituloProfissional = 'Eletricista autônoma';
    componente.dados.disponivelTrabalhos = true;
    componente.salvar({ invalid: false, control: { markAllAsTouched: () => undefined } });

    const requisicao = http.expectOne('/api/perfil');
    expect(requisicao.request.method).toBe('PATCH');
    expect(requisicao.request.body.nome).toBe('Ana Lima');
    expect(requisicao.request.body.tituloProfissional).toBe('Eletricista autônoma');
    expect(requisicao.request.body.perfilPublico).toBeTrue();
    expect(requisicao.request.body.disponivelTrabalhos).toBeTrue();
    requisicao.flush({
      id: 12,
      nome: 'Ana Lima',
      tituloProfissional: 'Eletricista autônoma',
      bio: 'Experiência com instalações residenciais.',
      cidade: 'Florianópolis',
      fotoUrl: null,
      capaUrl: null,
      especialidades: 'Elétrica residencial',
      criadoEm: '2026-10-01T10:00:00',
      mediaNotas: null,
      quantidadeAvaliacoes: 0,
    });
    await harness.fixture.whenStable();
    harness.detectChanges();

    expect(harness.routeNativeElement?.textContent).toContain('Perfil salvo e visível publicamente.');
    expect(componente.dados.nome).toBe('Ana Lima');
  });

  it('encaminha pessoa sem sessão para entrar com destino de retorno', async () => {
    const harness = await RouterTestingHarness.create('/meu-perfil');
    expect(TestBed.inject(SessaoService).autenticado()).toBeFalse();
    expect(harness.routeNativeElement?.textContent).toContain('Entrar');
    expect(TestBed.inject(HttpTestingController).match('/api/perfil')).toHaveSize(0);
  });

  it('envia a foto selecionada e atualiza a prévia persistida pelo servidor', async () => {
    TestBed.inject(SessaoService).entrar('ana@teste.invalid', 'senha').subscribe();
    http.expectOne('/api/sessoes').flush({ token: 'token-de-teste' });
    const harness = await RouterTestingHarness.create('/meu-perfil');
    http.expectOne('/api/perfil').flush({
      id: 12,
      nome: 'Ana Profissional',
      tituloProfissional: null,
      bio: null,
      cidade: null,
      fotoUrl: null,
      capaUrl: null,
      especialidades: null,
      criadoEm: '2026-10-01T10:00:00',
      mediaNotas: null,
      quantidadeAvaliacoes: 0,
    });
    http.expectOne('/api/uploads/uso').flush({ usoBytes: 0, limiteBytes: 104857600, limitePorArquivoBytes: 5242880 });
    harness.detectChanges();
    flushHistorico();

    const componente = harness.routeDebugElement!.componentInstance as unknown as {
      arquivoFoto: File | null;
      selecionarFoto(evento: Event): void;
      selecionarCapa(evento: Event): void;
      enviarFoto(): void;
      enviarCapa(): void;
      removerFoto(): void;
      removerCapa(): void;
      perfil(): { fotoUrl: string | null } | null;
    };
    const arquivo = new File(['imagem'], 'perfil.png', { type: 'image/png' });
    const campo = { files: [arquivo], value: 'perfil.png' } as unknown as HTMLInputElement;
    componente.selecionarFoto({ target: campo } as unknown as Event);
    expect(componente.arquivoFoto).toBe(arquivo);
    componente.enviarFoto();
    harness.detectChanges();

    expect(harness.routeNativeElement!.querySelector('.foto-editor [role="status"]')?.textContent)
      .toContain('Enviando foto profissional...');

    const requisicao = http.expectOne('/api/perfil/foto');
    expect(requisicao.request.method).toBe('PUT');
    expect(requisicao.request.body instanceof FormData).toBeTrue();
    requisicao.flush({
      id: 12,
      nome: 'Ana Profissional',
      tituloProfissional: null,
      bio: null,
      cidade: null,
      fotoUrl: '/api/uploads/0123456789abcdef0123456789abcdef.png',
      capaUrl: null,
      especialidades: null,
      criadoEm: '2026-10-01T10:00:00',
      mediaNotas: null,
      quantidadeAvaliacoes: 0,
    });
    http.expectOne('/api/uploads/uso').flush({ usoBytes: 1024, limiteBytes: 104857600, limitePorArquivoBytes: 5242880 });
    harness.detectChanges();

    expect(componente.perfil()?.fotoUrl).toBe('/api/uploads/0123456789abcdef0123456789abcdef.png');
    expect(harness.routeNativeElement?.textContent).toContain('Foto do perfil atualizada.');

    componente.removerFoto();
    harness.detectChanges();
    expect(harness.routeNativeElement!.querySelector('.foto-editor [role="status"]')?.textContent)
      .toContain('Removendo foto profissional...');
    const removerFoto = http.expectOne('/api/perfil/foto');
    expect(removerFoto.request.method).toBe('DELETE');
    removerFoto.flush(null);
    harness.detectChanges();

    const arquivoCapa = new File(['capa'], 'capa.png', { type: 'image/png' });
    const campoCapa = { files: [arquivoCapa], value: 'capa.png' } as unknown as HTMLInputElement;
    componente.selecionarCapa({ target: campoCapa } as unknown as Event);
    componente.enviarCapa();
    harness.detectChanges();
    expect(harness.routeNativeElement!.querySelector('.capa-editor [role="status"]')?.textContent)
      .toContain('Enviando capa profissional...');

    const enviarCapa = http.expectOne('/api/perfil/capa');
    expect(enviarCapa.request.method).toBe('PUT');
    enviarCapa.flush({
      id: 12, nome: 'Ana Profissional', tituloProfissional: null, bio: null, cidade: null,
      fotoUrl: null, capaUrl: '/api/uploads/capa.png', especialidades: null,
      criadoEm: '2026-10-01T10:00:00', mediaNotas: null, quantidadeAvaliacoes: 0,
    });
    http.expectOne('/api/uploads/uso').flush({ usoBytes: 2048, limiteBytes: 104857600, limitePorArquivoBytes: 5242880 });
    harness.detectChanges();

    componente.removerCapa();
    harness.detectChanges();
    expect(harness.routeNativeElement!.querySelector('.capa-editor [role="status"]')?.textContent)
      .toContain('Removendo capa profissional...');
    const removerCapa = http.expectOne('/api/perfil/capa');
    expect(removerCapa.request.method).toBe('DELETE');
    removerCapa.flush(null);
  });
});
