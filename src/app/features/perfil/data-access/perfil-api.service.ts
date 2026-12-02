import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import {
  AtualizacaoPerfil,
  CertificacaoProfissional,
  CurtidaPublicacao,
  ComentarioPublicacao,
  ExperienciaProfissional,
  PaginaComentariosPublicacao,
  EstadoSeguindo,
  FiltrosBuscaProfissionais,
  PaginaPerfisProfissionais,
  PerfilProfissional,
  PaginaPublicacoesPortfolio,
  PublicacaoPortfolio,
  UsoArmazenamento,
} from '../models/perfil.model';
import { Avaliacao } from '../../negociacao/models/negociacao.model';

@Injectable({ providedIn: 'root' })
export class PerfilApiService {
  private readonly http = inject(HttpClient);

  meuPerfil() {
    return this.http.get<PerfilProfissional>('/api/perfil');
  }

  usoArmazenamento() {
    return this.http.get<UsoArmazenamento>('/api/uploads/uso');
  }

  publico(id: number | string) {
    return this.http.get<PerfilProfissional>(`/api/perfis/${encodeURIComponent(id)}`);
  }

  estadoSeguindo(id: number | string) {
    return this.http.get<EstadoSeguindo>(`/api/perfis/${encodeURIComponent(id)}/seguidores/me`);
  }

  seguir(id: number | string) {
    return this.http.put<EstadoSeguindo>(`/api/perfis/${encodeURIComponent(id)}/seguidores/me`, {});
  }

  deixarDeSeguir(id: number | string) {
    return this.http.delete<EstadoSeguindo>(`/api/perfis/${encodeURIComponent(id)}/seguidores/me`);
  }

  buscarProfissionais(
    busca: string,
    cidade: string,
    pagina: number,
    notaMinima?: number,
    filtros: FiltrosBuscaProfissionais = {},
  ) {
    return this.http.get<PaginaPerfisProfissionais>('/api/profissionais', {
      params: {
        busca,
        cidade,
        pagina,
        tamanho: 12,
        ...(notaMinima ? { notaMinima } : {}),
        ...(filtros.categoria ? { categoria: filtros.categoria } : {}),
        ...(filtros.modalidade ? { modalidade: filtros.modalidade } : {}),
        ...(filtros.precoMinimo !== undefined ? { precoMinimo: filtros.precoMinimo } : {}),
        ...(filtros.precoMaximo !== undefined ? { precoMaximo: filtros.precoMaximo } : {}),
      },
    });
  }

  atualizarMeuPerfil(dados: AtualizacaoPerfil) {
    return this.http.patch<PerfilProfissional>('/api/perfil', dados);
  }

  atualizarFoto(arquivo: File) {
    const dados = new FormData();
    dados.append('file', arquivo);
    return this.http.put<PerfilProfissional>('/api/perfil/foto', dados);
  }

  removerFoto() {
    return this.http.delete<void>('/api/perfil/foto');
  }

  atualizarCapa(arquivo: File) {
    const dados = new FormData();
    dados.append('file', arquivo);
    return this.http.put<PerfilProfissional>('/api/perfil/capa', dados);
  }

  removerCapa() {
    return this.http.delete<void>('/api/perfil/capa');
  }

  publicacoes(id: number | string, pagina = 0) {
    return this.http.get<PaginaPublicacoesPortfolio>(
      `/api/perfis/${encodeURIComponent(id)}/publicacoes`,
      { params: { pagina, tamanho: 12 } },
    );
  }

  experiencias(id: number | string) {
    return this.http.get<readonly ExperienciaProfissional[]>(`/api/perfis/${encodeURIComponent(id)}/experiencias`);
  }

  minhasExperiencias() {
    return this.http.get<readonly ExperienciaProfissional[]>('/api/experiencias');
  }

  criarExperiencia(dados: Omit<ExperienciaProfissional, 'id'>) {
    return this.http.post<ExperienciaProfissional>('/api/experiencias', dados);
  }

  atualizarExperiencia(id: number, dados: Omit<ExperienciaProfissional, 'id'>) {
    return this.http.put<ExperienciaProfissional>(`/api/experiencias/${id}`, dados);
  }

  excluirExperiencia(id: number) {
    return this.http.delete<void>(`/api/experiencias/${id}`);
  }

  certificacoes(id: number | string) {
    return this.http.get<readonly CertificacaoProfissional[]>(`/api/perfis/${encodeURIComponent(id)}/certificacoes`);
  }

  minhasCertificacoes() {
    return this.http.get<readonly CertificacaoProfissional[]>('/api/certificacoes');
  }

  criarCertificacao(dados: Omit<CertificacaoProfissional, 'id'>) {
    return this.http.post<CertificacaoProfissional>('/api/certificacoes', dados);
  }

  atualizarCertificacao(id: number, dados: Omit<CertificacaoProfissional, 'id'>) {
    return this.http.put<CertificacaoProfissional>(`/api/certificacoes/${id}`, dados);
  }

  excluirCertificacao(id: number) {
    return this.http.delete<void>(`/api/certificacoes/${id}`);
  }

  minhasPublicacoes(pagina = 0) {
    return this.http.get<PaginaPublicacoesPortfolio>('/api/publicacoes', { params: { pagina, tamanho: 12 } });
  }

  disponibilidadeNomeUsuario(nome: string) {
    return this.http.get<{ nomeUsuario: string; disponivel: boolean; motivo?: string }>(
      '/api/perfil/nome-usuario/disponibilidade', { params: { nome } });
  }

  avaliacoes(id: number | string) {
    return this.http.get<readonly Avaliacao[]>(`/api/perfis/${encodeURIComponent(id)}/avaliacoes`);
  }

  enviarFotoPortfolio(arquivo: File) {
    const dados = new FormData();
    dados.append('file', arquivo);
    return this.http.post<{ url: string }>('/api/uploads', dados);
  }

  criarPublicacao(legenda: string, fotos: readonly string[], anuncioId?: number) {
    return this.http.post<PublicacaoPortfolio>('/api/publicacoes', {
      legenda, fotos, ...(anuncioId ? { anuncioId } : {}),
    });
  }

  excluirPublicacao(id: number) {
    return this.http.delete<void>(`/api/publicacoes/${id}`);
  }

  atualizarLegendaPublicacao(id: number, legenda: string) {
    return this.http.patch<PublicacaoPortfolio>(`/api/publicacoes/${id}`, { legenda });
  }

  curtirPublicacao(id: number) {
    return this.http.put<CurtidaPublicacao>(`/api/publicacoes/${id}/curtida`, {});
  }

  deixarDeCurtirPublicacao(id: number) {
    return this.http.delete<CurtidaPublicacao>(`/api/publicacoes/${id}/curtida`);
  }

  comentariosPublicacao(id: number, pagina = 0) {
    return this.http.get<PaginaComentariosPublicacao>(`/api/publicacoes/${id}/comentarios`, {
      params: { pagina, tamanho: 10 },
    });
  }

  comentarPublicacao(id: number, conteudo: string, respostaAId?: number) {
    return this.http.post<ComentarioPublicacao>(`/api/publicacoes/${id}/comentarios`, {
      conteudo,
      ...(respostaAId ? { respostaAId } : {}),
    });
  }
}
