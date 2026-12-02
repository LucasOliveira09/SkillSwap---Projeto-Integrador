import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { map } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { DadosAnuncio } from '../models/anuncio.model';
import {
  AnuncioApi,
  CategoriaApi,
  FiltrosAnuncios,
  PaginaAnuncios,
  StatusAnuncioApi,
  VitrineApi,
  ComentarioAnuncioApi,
  AvaliacaoAnuncioApi,
} from '../models/anuncio-api.model';

@Injectable({ providedIn: 'root' })
export class AnunciosApiService {
  private readonly http = inject(HttpClient);

  listar(filtros: FiltrosAnuncios) {
    const params = new HttpParams({
      fromObject: {
        ...filtros,
        pagina: String(filtros.pagina),
        tamanho: String(filtros.tamanho ?? 5),
      },
    });
    return this.http
      .get<PaginaAnuncios>(environment.apiUrl + '/anuncios', { params })
      .pipe(
        map((pagina) => ({
          ...pagina,
          itens: pagina.itens.map((anuncio) => this.converter(anuncio)),
        })),
      );
  }

  /** Ofertas públicas de um perfil, pelo nome de usuário ou UUID. */
  listarDoUsuario(usuarioId: string, pagina = 0, tamanho = 6) {
    return this.http
      .get<PaginaAnuncios>(`/api/perfis/${encodeURIComponent(usuarioId)}/anuncios`, {
        params: { pagina, tamanho },
      })
      .pipe(
        map((resultado) => ({
          ...resultado,
          itens: resultado.itens.map((anuncio) => this.converter(anuncio)),
        })),
      );
  }

  listarMeus(pagina = 0) {
    return this.http
      .get<PaginaAnuncios>('/api/anuncios/meus', { params: { pagina, tamanho: 20 } })
      .pipe(
        map((resultado) => ({
          ...resultado,
          itens: resultado.itens.map((anuncio) => this.converter(anuncio)),
        })),
      );
  }

  obterMeu(id: number) {
    return this.http
      .get<AnuncioApi>(`/api/anuncios/meus/${id}`)
      .pipe(map((anuncio) => this.converter(anuncio)));
  }

  obter(id: string | number) {
    return this.http
      .get<AnuncioApi>(`${environment.apiUrl}/anuncios/${id}`)
      .pipe(map((anuncio) => this.converter(anuncio)));
  }

  comentarios(anuncioId: number, pagina = 0) {
    return this.http.get<{ itens: readonly ComentarioAnuncioApi[]; pagina: number; totalPaginas: number; totalItens: number }>(
      `/api/anuncios/${anuncioId}/comentarios`, { params: { pagina, tamanho: 30 } },
    );
  }

  comentar(anuncioId: number, conteudo: string, respostaAId?: number) {
    return this.http.post<ComentarioAnuncioApi>(`/api/anuncios/${anuncioId}/comentarios`, {
      conteudo,
      ...(respostaAId ? { respostaAId } : {}),
    });
  }

  avaliacoesAnuncio(anuncioId: number) {
    return this.http.get<readonly AvaliacaoAnuncioApi[]>(`/api/anuncios/${anuncioId}/avaliacoes`);
  }

  categorias() {
    return this.http.get<readonly CategoriaApi[]>('/api/categorias');
  }
  vitrine() {
    return this.http.get<VitrineApi>('/api/vitrine');
  }
  criar(dados: DadosAnuncio) {
    return this.http
      .post<AnuncioApi>(environment.apiUrl + '/anuncios', this.payload(dados))
      .pipe(map((anuncio) => this.converter(anuncio)));
  }

  atualizar(id: number, dados: DadosAnuncio) {
    return this.http
      .put<AnuncioApi>(`${environment.apiUrl}/anuncios/${id}`, this.payload(dados))
      .pipe(map((anuncio) => this.converter(anuncio)));
  }

  atualizarStatus(id: number, status: StatusAnuncioApi) {
    return this.http.patch<AnuncioApi>(`${environment.apiUrl}/anuncios/${id}`, { status })
      .pipe(map((anuncio) => this.converter(anuncio)));
  }

  /** Exclusão definitiva; a API responde 409 se o anúncio já tiver negociações ou comentários. */
  excluir(id: number) {
    return this.http.delete<void>(`${environment.apiUrl}/anuncios/${id}`);
  }

  uploadImagem(arquivo: File) {
    const formData = new FormData();
    formData.append('file', arquivo);
    return this.http.post<{ url: string; nomeArquivo: string }>('/api/uploads', formData);
  }

  enviarProposta(anuncioId: number | string, mensagemInicial: string) {
    return this.http.post<{ id: number; mensagemInicial: string; status: string }>(
      `${environment.apiUrl}/anuncios/${anuncioId}/propostas`,
      { mensagemInicial },
    );
  }

  private converter(anuncio: AnuncioApi): AnuncioApi {
    return {
      ...anuncio,
      categoria: anuncio.categoria.toLowerCase(),
      modalidade: anuncio.modalidade.toLowerCase() as DadosAnuncio['modalidade'],
    };
  }

  private payload(dados: DadosAnuncio) {
    return {
      ...dados,
      categoria: dados.categoria.toUpperCase(),
      modalidade: dados.modalidade.toUpperCase(),
      preco: dados.modalidade === 'venda' ? dados.preco : null,
      imagem: dados.imagem || null,
    };
  }
}
