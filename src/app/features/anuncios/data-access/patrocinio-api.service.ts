import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';

export type PlanoPatrocinio = 'SEMANA' | 'QUINZENA' | 'MES';
export type StatusPatrocinio = 'AGUARDANDO_PAGAMENTO' | 'ATIVO' | 'RECUSADO' | 'CANCELADO';

export interface PlanoPatrocinioApi {
  plano: PlanoPatrocinio;
  rotulo: string;
  dias: number;
  valor: number;
}

export interface PatrocinioApi {
  id: number;
  anuncioId: number;
  anuncioTitulo: string;
  usuarioId: number;
  usuarioNome: string;
  plano: PlanoPatrocinio;
  planoRotulo: string;
  dias: number;
  valor: number;
  status: StatusPatrocinio;
  vigente: boolean;
  criadoEm: string;
  decididoEm: string | null;
  inicioEm: string | null;
  fimEm: string | null;
}

export interface PaginaPatrocinios {
  itens: readonly PatrocinioApi[];
  pagina: number;
  tamanho: number;
  totalItens: number;
  totalPaginas: number;
}

/** Destaque pago de anúncios na busca (pedido do profissional e confirmação do pagamento pela moderação). */
@Injectable({ providedIn: 'root' })
export class PatrocinioApiService {
  private readonly http = inject(HttpClient);

  planos() {
    return this.http.get<PlanoPatrocinioApi[]>('/api/patrocinios/planos');
  }

  meus() {
    return this.http.get<PaginaPatrocinios>('/api/patrocinios', { params: { tamanho: 50 } });
  }

  solicitar(anuncioId: number, plano: PlanoPatrocinio) {
    return this.http.post<PatrocinioApi>(`/api/anuncios/${anuncioId}/patrocinios`, { plano });
  }

  cancelar(id: number) {
    return this.http.delete<void>(`/api/patrocinios/${id}`);
  }

  paraModeracao(status: StatusPatrocinio, pagina = 0) {
    const params = new HttpParams().set('status', status).set('pagina', pagina).set('tamanho', 20);
    return this.http.get<PaginaPatrocinios>('/api/moderacao/patrocinios', { params });
  }

  decidir(id: number, acao: 'CONFIRMAR_PAGAMENTO' | 'RECUSAR') {
    return this.http.patch<PatrocinioApi>(`/api/moderacao/patrocinios/${id}`, { acao });
  }
}
