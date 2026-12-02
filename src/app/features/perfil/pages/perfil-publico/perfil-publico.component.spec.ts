import { TestBed } from '@angular/core/testing';
import { RouterTestingHarness } from '@angular/router/testing';
import { Router } from '@angular/router';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { appConfig } from '../../../../app.config';
import { PerfilPublicoComponent } from './perfil-publico.component';
import { SessaoService } from '../../../conta/data-access/sessao.service';

describe('PerfilPublicoComponent', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [...appConfig.providers, provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  function flushHistorico(experiencias: readonly unknown[] = [], certificacoes: readonly unknown[] = []): void {
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/experiencias').flush(experiencias);
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/certificacoes').flush(certificacoes);
  }

  it('persiste seguir e deixar de seguir com a contagem devolvida pela API', async () => {
    TestBed.inject(SessaoService).entrar('cliente@teste.invalid', 'senha').subscribe();
    http.expectOne('/api/sessoes').flush({ token: 'token-de-teste' });
    const harness = await RouterTestingHarness.create('/@ana.profissional');
    http.expectOne('/api/perfis/ana.profissional').flush({
      id: 12, uuid: '7c9e6679-7425-40de-944b-e07fc1f90ae7', nomeUsuario: 'ana.profissional', nome: 'Ana Profissional', tituloProfissional: null, bio: null, cidade: null,
      fotoUrl: null, capaUrl: null, especialidades: 'Elétrica', criadoEm: '2026-10-01T10:00:00',
      mediaNotas: null, quantidadeAvaliacoes: 0, disponivelTrabalhos: true, totalSeguidores: 0, trabalhosConcluidos: 0,
    });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/seguidores/me').flush({ seguindo: false, proprioPerfil: false, totalSeguidores: 0 });
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/anuncios')
      .flush({ itens: [], pagina: 0, tamanho: 6, totalItens: 0, totalPaginas: 0 });
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/publicacoes')
      .flush({ itens: [], pagina: 0, tamanho: 12, totalItens: 0, totalPaginas: 0 });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/avaliacoes').flush([]);
    flushHistorico();
    harness.detectChanges();

    expect(harness.routeNativeElement?.textContent).toContain('Disponível para trabalhos');
    const seguir = harness.routeNativeElement?.querySelector<HTMLButtonElement>('.botao-seguir');
    expect(seguir?.textContent).toContain('Seguir');
    seguir?.click();
    const gravar = http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/seguidores/me');
    expect(gravar.request.method).toBe('PUT');
    gravar.flush({ seguindo: true, proprioPerfil: false, totalSeguidores: 1 });
    harness.detectChanges();
    expect(harness.routeNativeElement?.querySelector('.total-seguidores')?.textContent).toContain('1');
    expect(harness.routeNativeElement?.querySelector('.botao-seguir')?.textContent).toContain('Deixar de seguir');

    harness.routeNativeElement!.querySelector<HTMLButtonElement>('.botao-seguir')!.click();
    const remover = http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/seguidores/me');
    expect(remover.request.method).toBe('DELETE');
    remover.flush({ seguindo: false, proprioPerfil: false, totalSeguidores: 0 });
    harness.detectChanges();
    expect(harness.routeNativeElement?.querySelector('.total-seguidores')?.textContent).toContain('0');
  });

  it('publica pelo próprio perfil numa janela no estilo rede profissional e recarrega o feed', async () => {
    TestBed.inject(SessaoService).entrar('profissional@teste.invalid', 'senha').subscribe();
    http.expectOne('/api/sessoes').flush({ token: 'token-de-teste' });
    const harness = await RouterTestingHarness.create('/@ana.profissional');
    const perfil = {
      id: 12, uuid: '7c9e6679-7425-40de-944b-e07fc1f90ae7', nomeUsuario: 'ana.profissional', nome: 'Ana Profissional', tituloProfissional: null, bio: null, cidade: 'Florianópolis',
      fotoUrl: null, capaUrl: null, especialidades: null, criadoEm: '2026-10-01T10:00:00',
      mediaNotas: null, quantidadeAvaliacoes: 0, disponivelTrabalhos: false, totalSeguidores: 0, trabalhosConcluidos: 0,
    };
    const carregar = (publicacoes: unknown[]) => {
      http.expectOne('/api/perfis/ana.profissional').flush(perfil);
      http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/seguidores/me').flush({ seguindo: false, proprioPerfil: true, totalSeguidores: 0 });
      http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/anuncios')
        .flush({ itens: [], pagina: 0, tamanho: 6, totalItens: 0, totalPaginas: 0 });
      http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/publicacoes')
        .flush({ itens: publicacoes, pagina: 0, tamanho: 12, totalItens: publicacoes.length, totalPaginas: 1 });
      http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/avaliacoes').flush([]);
      flushHistorico();
    };
    carregar([]);
    harness.detectChanges();

    const raiz = harness.routeNativeElement!;
    raiz.querySelector<HTMLButtonElement>('.campo-iniciar')!.click();
    harness.detectChanges();
    await harness.fixture.whenStable();
    const dialogo = raiz.querySelector<HTMLDialogElement>('dialog.compositor')!;
    expect(dialogo.open).toBeTrue();
    const publicar = () => dialogo.querySelector<HTMLButtonElement>('button.publicar')!;
    expect(publicar().disabled).toBeTrue();

    const texto = dialogo.querySelector<HTMLTextAreaElement>('textarea')!;
    texto.value = 'Terminei a reforma elétrica de uma cozinha. #Eletrica';
    texto.dispatchEvent(new Event('input'));
    harness.detectChanges();
    expect(publicar().disabled).toBeFalse();
    publicar().click();

    const criar = http.expectOne('/api/publicacoes');
    expect(criar.request.method).toBe('POST');
    expect(criar.request.body).toEqual({ legenda: 'Terminei a reforma elétrica de uma cozinha. #Eletrica', fotos: [] });
    const publicada = {
      id: 40, profissionalId: 12, profissionalNome: 'Ana Profissional', anuncioId: null, anuncioTitulo: null,
      legenda: 'Terminei a reforma elétrica de uma cozinha. #Eletrica', fotos: [], criadoEm: '2026-12-02T10:00:00',
      totalCurtidas: 0, curtidaPeloUsuario: false,
    };
    criar.flush(publicada);
    harness.detectChanges();
    // Recarrega sem trocar a página pelo carregamento.
    expect(raiz.textContent).not.toContain('Carregando perfil profissional');
    carregar([publicada]);
    harness.detectChanges();
    expect(raiz.querySelector('dialog.compositor')).toBeNull();
    expect(raiz.textContent).toContain('Publicado no seu perfil.');
    expect(raiz.textContent).toContain('Terminei a reforma elétrica de uma cozinha.');
    expect(raiz.querySelector('.post-tags')?.textContent).toContain('#Eletrica');
    expect(raiz.querySelector('.post-fotos')).toBeNull();

    raiz.querySelector<HTMLButtonElement>('.botao-menu')!.click();
    harness.detectChanges();
    expect(raiz.querySelector('.menu-opcoes')?.textContent).toContain('Editar publicação');
    expect(raiz.querySelector('.menu-opcoes')?.textContent).toContain('Excluir publicação');
  });

  it('não oferece iniciar conversa quando o perfil público é do próprio usuário', async () => {
    TestBed.inject(SessaoService).entrar('profissional@teste.invalid', 'senha').subscribe();
    http.expectOne('/api/sessoes').flush({ token: 'token-de-teste' });
    const harness = await RouterTestingHarness.create('/@ana.profissional');
    http.expectOne('/api/perfis/ana.profissional').flush({
      id: 12, uuid: '7c9e6679-7425-40de-944b-e07fc1f90ae7', nomeUsuario: 'ana.profissional', nome: 'Ana Profissional', tituloProfissional: null, bio: null, cidade: null,
      fotoUrl: null, capaUrl: null, especialidades: 'Elétrica', criadoEm: '2026-10-01T10:00:00',
      mediaNotas: null, quantidadeAvaliacoes: 0, disponivelTrabalhos: false, totalSeguidores: 0, trabalhosConcluidos: 0,
    });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/seguidores/me').flush({ seguindo: false, proprioPerfil: true, totalSeguidores: 0 });
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/anuncios')
      .flush({ itens: [], pagina: 0, tamanho: 6, totalItens: 0, totalPaginas: 0 });
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/publicacoes')
      .flush({ itens: [], pagina: 0, tamanho: 12, totalItens: 0, totalPaginas: 0 });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/avaliacoes').flush([]);
    flushHistorico();
    harness.detectChanges();

    expect(harness.routeNativeElement?.textContent).not.toContain('Conversar');
    expect(harness.routeNativeElement?.querySelector('a[href="/meu-perfil"]')).not.toBeNull();
    expect(harness.routeNativeElement?.querySelector('button[aria-label="Compartilhar perfil"]')).not.toBeNull();
    expect(harness.routeNativeElement?.textContent).toContain('Publicar meu primeiro trabalho');

    const copiar = jasmine.createSpy('writeText').and.rejectWith(new Error('indisponível'));
    spyOnProperty(navigator, 'clipboard', 'get').and.returnValue({ writeText: copiar } as unknown as Clipboard);
    const compartilhar = harness.routeNativeElement!.querySelector('button[aria-label="Compartilhar perfil"]') as HTMLButtonElement;
    compartilhar.click();
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(copiar).toHaveBeenCalledWith(`${window.location.origin}/@ana.profissional`);
    expect(harness.routeNativeElement?.querySelector<HTMLInputElement>('#link-perfil')?.value)
      .toBe(`${window.location.origin}/@ana.profissional`);

    copiar.and.resolveTo();
    compartilhar.click();
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Link do perfil copiado.');
    expect(harness.routeNativeElement?.querySelector('#link-perfil')).toBeNull();
  });

  it('atualiza a curtida do portfólio somente após a confirmação da API', async () => {
    TestBed.inject(SessaoService).entrar('cliente@teste.invalid', 'senha').subscribe();
    http.expectOne('/api/sessoes').flush({ token: 'token-de-teste' });
    const harness = await RouterTestingHarness.create('/@ana.profissional');
    http.expectOne('/api/perfis/ana.profissional').flush({
      id: 12, uuid: '7c9e6679-7425-40de-944b-e07fc1f90ae7', nomeUsuario: 'ana.profissional', nome: 'Ana Profissional', tituloProfissional: null, bio: null, cidade: null,
      fotoUrl: null, capaUrl: null, especialidades: 'Elétrica', criadoEm: '2026-10-01T10:00:00',
      mediaNotas: null, quantidadeAvaliacoes: 0, disponivelTrabalhos: false, totalSeguidores: 0, trabalhosConcluidos: 0,
    });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/seguidores/me').flush({ seguindo: false, proprioPerfil: false, totalSeguidores: 0 });
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/anuncios')
      .flush({ itens: [], pagina: 0, tamanho: 6, totalItens: 0, totalPaginas: 0 });
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/publicacoes').flush({
      itens: [{ id: 4, profissionalId: 12, profissionalNome: 'Ana Profissional', anuncioId: null,
        anuncioTitulo: null, legenda: 'Um trabalho', fotos: ['/api/uploads/4.png'], criadoEm: '2026-10-02T10:00:00',
        totalCurtidas: 2, curtidaPeloUsuario: false }],
      pagina: 0, tamanho: 12, totalItens: 1, totalPaginas: 1,
    });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/avaliacoes').flush([]);
    flushHistorico();
    harness.detectChanges();

    const botao = harness.routeNativeElement!.querySelector<HTMLButtonElement>('.botao-curtida')!;
    expect(botao.textContent).toContain('2 curtidas');
    botao.click();
    const curtir = http.expectOne('/api/publicacoes/4/curtida');
    expect(curtir.request.method).toBe('PUT');
    expect(harness.routeNativeElement!.querySelector('.botao-curtida')?.textContent).toContain('2 curtidas');
    curtir.flush({ publicacaoId: 4, totalCurtidas: 3, curtidaPeloUsuario: true });
    harness.detectChanges();
    expect(harness.routeNativeElement!.querySelector('.botao-curtida')?.textContent).toContain('3 curtidas');
    expect(harness.routeNativeElement!.querySelector('.botao-curtida')?.getAttribute('aria-pressed')).toBe('true');

    harness.routeNativeElement!.querySelector<HTMLButtonElement>('.botao-curtida')!.click();
    const remover = http.expectOne('/api/publicacoes/4/curtida');
    expect(remover.request.method).toBe('DELETE');
    remover.flush({ publicacaoId: 4, totalCurtidas: 2, curtidaPeloUsuario: false });
    harness.detectChanges();
    expect(harness.routeNativeElement!.querySelector('.botao-curtida')?.textContent).toContain('2 curtidas');
  });

  it('mostra dados públicos, reputação com amostra e ofertas ativas', async () => {
    const harness = await RouterTestingHarness.create('/@ana.profissional');
    expect(harness.routeNativeElement?.textContent).toContain('Carregando perfil profissional');

    http.expectOne('/api/perfis/ana.profissional').flush({
      id: 12,
      uuid: '7c9e6679-7425-40de-944b-e07fc1f90ae7',
      nomeUsuario: 'ana.profissional',
      nome: 'Ana Profissional',
      tituloProfissional: 'Eletricista residencial',
      bio: 'Atendo residências em Florianópolis.',
      cidade: 'Florianópolis',
      fotoUrl: null,
      capaUrl: '/api/uploads/capa-profissional.png',
      linkedinUrl: 'https://www.linkedin.com/in/ana-lima',
      instagramUrl: null,
      siteUrl: 'https://ana-profissional.com.br',
      especialidades: 'Elétrica residencial',
      criadoEm: '2026-10-01T10:00:00',
      mediaNotas: 4.8,
      quantidadeAvaliacoes: 5,
    });
    const ofertas = http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/anuncios');
    expect(ofertas.request.params.get('pagina')).toBe('0');
    expect(ofertas.request.params.get('tamanho')).toBe('6');
    ofertas.flush({
      itens: [
        {
          id: 81,
          titulo: 'Instalação de luminária',
          descricao: 'Instalação residencial',
          categoria: 'MANUTENCAO',
          cidade: 'Florianópolis',
          modalidade: 'VENDA',
          preco: 120,
          habilidadeDesejada: '',
          status: 'ATIVO',
          usuarioId: 12,
          usuarioNome: 'Ana Profissional',
          criadoEm: '2026-10-01T10:00:00',
          categoriaRotulo: 'Manutenção',
          imagem: null,
          unidade: '/visita',
          autor: 'Ana Profissional',
          avatar: null,
          estrelas: null,
          exemplo: false,
        },
      ],
      pagina: 0,
      tamanho: 6,
      totalItens: 1,
      totalPaginas: 1,
    });
    const publicacoes = http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/publicacoes');
    expect(publicacoes.request.params.get('tamanho')).toBe('12');
    publicacoes.flush({
      itens: [{
        id: 4,
        profissionalId: 12,
        profissionalNome: 'Ana Profissional',
        anuncioId: null,
        anuncioTitulo: null,
        legenda: 'Instalação concluída',
        fotos: ['/api/uploads/foto.png'],
        criadoEm: '2026-10-02T10:00:00',
        totalCurtidas: 3, curtidaPeloUsuario: false,
      }],
      pagina: 0,
      tamanho: 12,
      totalItens: 1,
      totalPaginas: 1,
    });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/avaliacoes').flush([{
      id: 9,
      acordoId: 2,
      avaliadorId: 18,
      avaliadorNome: 'Bruno Cliente',
      avaliadoId: 12,
      avaliadoNome: 'Ana Profissional',
      nota: 5,
      notaAnuncio: 4,
      depoimento: 'Serviço pontual e bem executado.',
      criadoEm: '2026-10-03T10:00:00',
      respostaProfissional: 'Agradeço a confiança.',
      respondidaEm: '2026-10-04T10:00:00',
    }]);
    flushHistorico([
      { id: 31, cargo: 'Designer', organizacao: 'Estúdio', cidade: null, dataInicio: '2022-01-01', dataFim: null, descricao: null },
    ], [
      { id: 42, nome: 'UX', emissor: 'Escola', dataEmissao: '2024-05-01', dataValidade: null, urlCredencial: null },
    ]);
    harness.detectChanges();

    expect(harness.routeNativeElement?.querySelector('.capa-perfil img')?.getAttribute('src'))
      .toBe('/api/uploads/capa-profissional.png');
    const linkedin = harness.routeNativeElement?.querySelector<HTMLAnchorElement>('.links-publicos a');
    expect(linkedin?.href).toBe('https://www.linkedin.com/in/ana-lima');
    expect(linkedin?.rel).toContain('noopener');

    const texto = harness.routeNativeElement?.textContent || '';
    expect(texto).toContain('Ana Profissional');
    expect(texto).toContain('Atendo residências em Florianópolis.');
    expect(texto).toContain('4,8');
    expect(texto).toContain('5 avaliações');
    const reputacao = harness.routeNativeElement?.querySelector('.reputacao');
    expect(reputacao?.hasAttribute('aria-label')).toBeFalse();
    expect(reputacao?.textContent).toContain('5 avaliações');
    expect(
      harness.routeNativeElement?.querySelector(
        '[role="img"][aria-label="Nota do profissional: 5 de 5 estrelas"]',
      ),
    ).not.toBeNull();
    expect(
      harness.routeNativeElement?.querySelector(
        '[role="img"][aria-label="Nota do serviço: 4 de 5 estrelas"]',
      ),
    ).not.toBeNull();
    expect(texto).toContain('Instalação de luminária');
    expect(texto).toContain('Portfólio');
    expect(texto).toContain('Instalação concluída');
    expect(texto).toContain('Avaliações publicadas após trabalhos concluídos.');
    expect(texto).toContain('Bruno Cliente');
    expect(texto).toContain('Serviço pontual e bem executado.');
    expect(texto).toContain('Agradeço a confiança.');
    expect(texto).toContain('Links profissionais');
    expect(texto).toContain('Designer');
    expect(texto).toContain('UX');
    expect(texto).toContain('não verificadas pelo SkillSwap');
    expect(texto).toContain('Serviço:');
    expect(texto).not.toContain('ana@');

    const navegacao = harness.routeNativeElement?.querySelector(
      '[aria-label="Navegação do perfil profissional"]',
    );
    expect(navegacao).not.toBeNull();
    expect(navegacao?.querySelector('a[href="/@ana.profissional#secao-sobre"]')).not.toBeNull();
    expect(navegacao?.querySelector('a[href="/@ana.profissional#secao-trajetoria"]')).not.toBeNull();
    expect(navegacao?.querySelector('a[href="/@ana.profissional#secao-portfolio"]')).not.toBeNull();
    expect(navegacao?.querySelector('a[href="/@ana.profissional#secao-servicos"]')).not.toBeNull();
    expect(navegacao?.querySelector('a[href="/@ana.profissional#secao-avaliacoes"]')).not.toBeNull();
    expect(harness.routeNativeElement?.querySelector('#secao-sobre')).not.toBeNull();
    expect(harness.routeNativeElement?.querySelector('#secao-portfolio')).not.toBeNull();
    expect(harness.routeNativeElement?.querySelector('#secao-servicos')).not.toBeNull();
    expect(harness.routeNativeElement?.querySelector('#secao-avaliacoes')).not.toBeNull();
  });

  it('trata perfil ausente sem inventar dados', async () => {
    const harness = await RouterTestingHarness.create('/@nao.existe');
    http.expectOne('/api/perfis/nao.existe').flush({}, { status: 404, statusText: 'Not Found' });
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Perfil não encontrado');
  });

  it('não abre perfil pelo id sequencial e troca link antigo por UUID pelo nome de usuário', async () => {
    const harness = await RouterTestingHarness.create('/profissionais/999');
    http.expectNone((request) => request.url.startsWith('/api/perfis'));
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Perfil não encontrado');

    await harness.navigateByUrl('/profissionais/7c9e6679-7425-40de-944b-e07fc1f90ae7');
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7').flush({
      id: 12, uuid: '7c9e6679-7425-40de-944b-e07fc1f90ae7', nomeUsuario: 'ana.profissional', nome: 'Ana Profissional',
      tituloProfissional: null, bio: null, cidade: null, fotoUrl: null, capaUrl: null, especialidades: null,
      criadoEm: '2026-10-01T10:00:00', mediaNotas: null, quantidadeAvaliacoes: 0, disponivelTrabalhos: false,
      totalSeguidores: 0, trabalhosConcluidos: 0,
    });
    await harness.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/@ana.profissional');
    http.match(() => true).filter((pendente) => !pendente.cancelled)
      .forEach((pendente) => pendente.flush(null, { status: 404, statusText: 'Not Found' }));
  });

  it('mantém o perfil público disponível quando as ofertas falham e permite tentar novamente', async () => {
    const harness = await RouterTestingHarness.create('/@ana.profissional');
    http.expectOne('/api/perfis/ana.profissional').flush({
      id: 12, uuid: '7c9e6679-7425-40de-944b-e07fc1f90ae7', nomeUsuario: 'ana.profissional', nome: 'Ana Profissional', tituloProfissional: 'Eletricista', bio: null, cidade: 'Florianópolis',
      fotoUrl: null, capaUrl: null, especialidades: 'Elétrica', criadoEm: '2026-10-01T10:00:00',
      mediaNotas: null, quantidadeAvaliacoes: 0,
    });
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/anuncios')
      .flush({}, { status: 503, statusText: 'Service Unavailable' });
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/publicacoes')
      .flush({}, { status: 503, statusText: 'Service Unavailable' });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/avaliacoes')
      .flush({}, { status: 503, statusText: 'Service Unavailable' });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/experiencias').flush([], { status: 503, statusText: 'Service Unavailable' });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/certificacoes').flush([], { status: 503, statusText: 'Service Unavailable' });
    harness.detectChanges();

    expect(harness.routeNativeElement?.querySelector('h1')?.textContent).toContain('Ana Profissional');
    expect(harness.routeNativeElement?.textContent).toContain('Não foi possível carregar as ofertas');
    expect(harness.routeNativeElement?.textContent).toContain('Não foi possível carregar o portfólio');
    expect(harness.routeNativeElement?.textContent).toContain('Não foi possível carregar as avaliações');
    expect(harness.routeNativeElement?.textContent).not.toContain('0 ofertas');
    expect(harness.routeNativeElement?.textContent).not.toContain('Ainda não publicou fotos de trabalhos');
    expect(harness.routeNativeElement?.textContent).not.toContain('Ainda não há avaliações de trabalhos concluídos');

    harness.routeNativeElement!.querySelector<HTMLButtonElement>('.erro-ofertas button')!.click();
    const perfil = http.expectOne('/api/perfis/ana.profissional');
    perfil.flush({
      id: 12, uuid: '7c9e6679-7425-40de-944b-e07fc1f90ae7', nomeUsuario: 'ana.profissional', nome: 'Ana Profissional', tituloProfissional: 'Eletricista', bio: null, cidade: 'Florianópolis',
      fotoUrl: null, capaUrl: null, especialidades: 'Elétrica', criadoEm: '2026-10-01T10:00:00',
      mediaNotas: null, quantidadeAvaliacoes: 0,
    });
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/anuncios').flush({
      itens: [], pagina: 0, tamanho: 6, totalItens: 0, totalPaginas: 0,
    });
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/publicacoes').flush({
      itens: [], pagina: 0, tamanho: 12, totalItens: 0, totalPaginas: 0,
    });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/avaliacoes').flush([]);
    flushHistorico();
    await harness.fixture.whenStable();
    harness.detectChanges();

    expect(harness.routeNativeElement?.textContent).not.toContain('Não foi possível carregar as ofertas');
    expect(harness.routeNativeElement?.textContent).not.toContain('Não foi possível carregar o portfólio');
    expect(harness.routeNativeElement?.textContent).not.toContain('Não foi possível carregar as avaliações');
    expect(harness.routeNativeElement?.textContent).toContain('Este profissional ainda não tem ofertas ativas.');
    expect(harness.routeNativeElement?.textContent).toContain('Este profissional ainda não publicou fotos de trabalhos.');
    expect(harness.routeNativeElement?.textContent).toContain('Ainda não há avaliações de trabalhos concluídos.');
  });

  it('navega pelas páginas do portfólio usando a página solicitada pela API', async () => {
    const harness = await RouterTestingHarness.create('/@ana.profissional');
    const perfil = {
      id: 12, uuid: '7c9e6679-7425-40de-944b-e07fc1f90ae7', nomeUsuario: 'ana.profissional', nome: 'Ana Profissional', tituloProfissional: null, bio: null, cidade: 'Florianópolis', fotoUrl: null, capaUrl: null,
      especialidades: 'Eletricista', criadoEm: '2026-10-01T10:00:00', mediaNotas: null,
      quantidadeAvaliacoes: 0,
    };
    http.expectOne('/api/perfis/ana.profissional').flush(perfil);
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/anuncios').flush({
      itens: [], pagina: 0, tamanho: 6, totalItens: 0, totalPaginas: 0,
    });
    const primeira = http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/publicacoes');
    expect(primeira.request.params.get('pagina')).toBe('0');
    primeira.flush({
      itens: [{ id: 1, profissionalId: 12, profissionalNome: 'Ana Profissional', anuncioId: null,
        anuncioTitulo: null, legenda: 'Primeira página', fotos: ['/api/uploads/1.png'], criadoEm: '2026-10-02T10:00:00',
        totalCurtidas: 0, curtidaPeloUsuario: false }],
      pagina: 0, tamanho: 12, totalItens: 13, totalPaginas: 2,
    });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/avaliacoes').flush([]);
    flushHistorico();
    harness.detectChanges();

    Array.from(harness.routeNativeElement!.querySelectorAll('button'))
      .find((button) => button.textContent?.includes('Próximas'))?.click();
    await harness.fixture.whenStable();
    const perfilAtualizado = http.expectOne('/api/perfis/ana.profissional');
    perfilAtualizado.flush(perfil);
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/anuncios').flush({
      itens: [], pagina: 0, tamanho: 6, totalItens: 0, totalPaginas: 0,
    });
    const segunda = http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/publicacoes');
    expect(segunda.request.params.get('pagina')).toBe('1');
    segunda.flush({
      itens: [{ id: 13, profissionalId: 12, profissionalNome: 'Ana Profissional', anuncioId: null,
        anuncioTitulo: null, legenda: 'Décima terceira publicação', fotos: ['/api/uploads/13.png'], criadoEm: '2026-10-14T10:00:00',
        totalCurtidas: 0, curtidaPeloUsuario: false }],
      pagina: 1, tamanho: 12, totalItens: 13, totalPaginas: 2,
    });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/avaliacoes').flush([]);
    flushHistorico();
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Décima terceira publicação');
    expect(harness.routeNativeElement?.textContent).toContain('13 publicações');
    expect(TestBed.inject(Router).url).toContain('portfolioPagina=1');
  });

  it('pagina todas as ofertas do profissional e mostra a quantidade total', async () => {
    const harness = await RouterTestingHarness.create('/@ana.profissional');
    const perfil = {
      id: 12, uuid: '7c9e6679-7425-40de-944b-e07fc1f90ae7', nomeUsuario: 'ana.profissional', nome: 'Ana Profissional', tituloProfissional: null, bio: null, cidade: 'Florianópolis', fotoUrl: null, capaUrl: null,
      especialidades: 'Eletricista', criadoEm: '2026-10-01T10:00:00', mediaNotas: null,
      quantidadeAvaliacoes: 0,
    };
    const oferta = {
      titulo: 'Manutenção residencial', descricao: 'Atendimento local', categoria: 'MANUTENCAO',
      categoriaRotulo: 'Manutenção', cidade: 'Florianópolis', modalidade: 'VENDA', preco: 80,
      habilidadeDesejada: '', status: 'ATIVO', usuarioId: 12, criadoEm: '2026-10-01T10:00:00',
      imagem: null, unidade: '/visita', autor: 'Ana Profissional', avatar: null, estrelas: null, exemplo: false,
    };
    http.expectOne('/api/perfis/ana.profissional').flush(perfil);
    const primeira = http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/anuncios');
    expect(primeira.request.params.get('pagina')).toBe('0');
    primeira.flush({ itens: Array.from({ length: 6 }, (_, i) => ({ ...oferta, id: 81 + i })), pagina: 0, tamanho: 6, totalItens: 7, totalPaginas: 2 });
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/publicacoes').flush({
      itens: [], pagina: 0, tamanho: 12, totalItens: 0, totalPaginas: 0,
    });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/avaliacoes').flush([]);
    flushHistorico();
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('7 serviços ativos');

    const proxima = Array.from(harness.routeNativeElement!.querySelectorAll('.paginacao-ofertas button'))
      .find((button) => button.textContent?.includes('Próximas')) as HTMLButtonElement;
    proxima.click();
    await harness.fixture.whenStable();
    http.expectOne('/api/perfis/ana.profissional').flush(perfil);
    const segunda = http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/anuncios');
    expect(segunda.request.params.get('pagina')).toBe('1');
    segunda.flush({ itens: [{ ...oferta, id: 87 }], pagina: 1, tamanho: 6, totalItens: 7, totalPaginas: 2 });
    http.expectOne((request) => request.url === '/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/publicacoes').flush({
      itens: [], pagina: 0, tamanho: 12, totalItens: 0, totalPaginas: 0,
    });
    http.expectOne('/api/perfis/7c9e6679-7425-40de-944b-e07fc1f90ae7/avaliacoes').flush([]);
    flushHistorico();
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Página 2 de 2');
    expect(harness.routeNativeElement?.textContent).toContain('Manutenção residencial');
    expect(TestBed.inject(Router).url).toContain('ofertasPagina=1');
  });
});
