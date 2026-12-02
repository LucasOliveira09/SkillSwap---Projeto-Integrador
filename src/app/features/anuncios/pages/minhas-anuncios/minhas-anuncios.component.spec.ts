import { TestBed } from '@angular/core/testing';
import { RouterTestingHarness } from '@angular/router/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { appConfig } from '../../../../app.config';
import { SessaoService } from '../../../conta/data-access/sessao.service';

describe('Meus anúncios', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [...appConfig.providers, provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
  });

  const paginaVazia = { itens: [], pagina: 0, tamanho: 50, totalItens: 0, totalPaginas: 0 };

  afterEach(() => {
    http.match('/api/patrocinios/planos').forEach(r => r.flush([]));
    http.match(r => r.url === '/api/patrocinios').forEach(r => r.flush(paginaVazia));
    http.verify();
  });

  it('pede destaque pago na busca e mostra o pedido aguardando pagamento', async () => {
    TestBed.inject(SessaoService).entrar('ana@teste.invalid', 'senha').subscribe();
    http.expectOne('/api/sessoes').flush({ token: 'token-de-teste' });
    const harness = await RouterTestingHarness.create('/anuncios/minhas');
    http.expectOne('/api/patrocinios/planos').flush([
      { plano: 'SEMANA', rotulo: '7 dias', dias: 7, valor: 19.9 },
      { plano: 'MES', rotulo: '30 dias', dias: 30, valor: 59.9 },
    ]);
    http.expectOne(r => r.url === '/api/patrocinios').flush(paginaVazia);
    http.expectOne('/api/anuncios/meus?pagina=0&tamanho=20').flush({
      itens: [{
        id: 21, titulo: 'Conserto de bicicletas', descricao: 'Revisão completa', categoria: 'manutencao',
        categoriaRotulo: 'Manutenção', cidade: 'Florianópolis', modalidade: 'venda', preco: 50, unidade: '',
        habilidadeDesejada: '', status: 'ATIVO', usuarioId: 12, criadoEm: '2026-10-20T12:00:00', imagem: null,
        autor: 'Ana', avatar: null, estrelas: null, exemplo: false,
      }],
      pagina: 0, tamanho: 20, totalItens: 1, totalPaginas: 1,
    });
    harness.detectChanges();

    harness.routeNativeElement!.querySelector<HTMLButtonElement>('.botao-destacar')!.click();
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('antes dos outros na busca');
    const planos = harness.routeNativeElement!.querySelectorAll<HTMLButtonElement>('.plano');
    expect(planos.length).toBe(2);
    planos[1].click();

    const pedido = http.expectOne('/api/anuncios/21/patrocinios');
    expect(pedido.request.method).toBe('POST');
    expect(pedido.request.body).toEqual({ plano: 'MES' });
    pedido.flush({
      id: 5, anuncioId: 21, anuncioTitulo: 'Conserto de bicicletas', usuarioId: 12, usuarioNome: 'Ana',
      plano: 'MES', planoRotulo: '30 dias', dias: 30, valor: 59.9, status: 'AGUARDANDO_PAGAMENTO', vigente: false,
      criadoEm: '2026-12-02T10:00:00', decididoEm: null, inicioEm: null, fimEm: null,
    });
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('aguardando confirmação do pagamento');
    expect(harness.routeNativeElement?.querySelector('.botao-destacar')).toBeNull();
  });

  it('lista as ofertas da conta e pausa uma oferta persistida', async () => {
    TestBed.inject(SessaoService).entrar('ana@teste.invalid', 'senha').subscribe();
    http.expectOne('/api/sessoes').flush({ token: 'token-de-teste' });
    const harness = await RouterTestingHarness.create('/anuncios/minhas');
    const item = {
      id: 17, titulo: 'Aula de violão', descricao: 'Para iniciantes', categoria: 'aulas',
      categoriaRotulo: 'Aulas e instrução', cidade: 'Florianópolis', modalidade: 'venda',
      preco: 90, unidade: '/hora', habilidadeDesejada: '', status: 'ATIVO', usuarioId: 12,
      criadoEm: '2026-10-20T12:00:00', imagem: null, autor: 'Ana', avatar: null,
      estrelas: null, exemplo: false, mediaAvaliacoesAnuncio: null, quantidadeAvaliacoesAnuncio: 0,
    };
    http.expectOne('/api/anuncios/meus?pagina=0&tamanho=20').flush({
      itens: [item], pagina: 0, tamanho: 20, totalItens: 1, totalPaginas: 1,
    });
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Aula de violão');
    expect(harness.routeNativeElement?.textContent).toContain('Publicado');

    (harness.routeNativeElement?.querySelector('button:not([disabled])') as HTMLButtonElement).click();
    const atualizar = http.expectOne('/api/anuncios/17');
    expect(atualizar.request.method).toBe('PATCH');
    expect(atualizar.request.body).toEqual({ status: 'INATIVO' });
    atualizar.flush({ ...item, status: 'INATIVO' });
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Pausado');
    expect(harness.routeNativeElement?.textContent).toContain('Anúncio pausado.');
  });

  it('explica quando o anúncio com negociações não pode ser excluído', async () => {
    TestBed.inject(SessaoService).entrar('ana@teste.invalid', 'senha').subscribe();
    http.expectOne('/api/sessoes').flush({ token: 'token-de-teste' });
    const harness = await RouterTestingHarness.create('/anuncios/minhas');
    const item = {
      id: 18, titulo: 'Aula de canto', descricao: 'Para iniciantes', categoria: 'aulas',
      categoriaRotulo: 'Aulas e instrução', cidade: 'Florianópolis', modalidade: 'venda',
      preco: 90, unidade: '/hora', habilidadeDesejada: '', status: 'ATIVO', usuarioId: 12,
      criadoEm: '2026-10-20T12:00:00', imagem: null, autor: 'Ana', avatar: null,
      estrelas: null, exemplo: false, mediaAvaliacoesAnuncio: null, quantidadeAvaliacoesAnuncio: 0,
    };
    http.expectOne('/api/anuncios/meus?pagina=0&tamanho=20').flush({
      itens: [item], pagina: 0, tamanho: 20, totalItens: 1, totalPaginas: 1,
    });
    harness.detectChanges();
    spyOn(window, 'confirm').and.returnValue(true);

    (harness.routeNativeElement?.querySelector('button.excluir') as HTMLButtonElement).click();
    const exclusao = http.expectOne('/api/anuncios/18');
    expect(exclusao.request.method).toBe('DELETE');
    exclusao.flush({ codigo: 'CONFLITO', mensagem: 'O anúncio possui 1 negociação(ões). Pause o anúncio.', campos: {} },
      { status: 409, statusText: 'Conflict' });
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Pause o anúncio.');
  });
});
