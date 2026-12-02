import { UrlMatchResult, UrlSegment } from '@angular/router';

/** Nome de usuário público: 3 a 30 caracteres (a-z, 0-9, ponto e sublinhado), com pelo menos uma letra. */
export const PADRAO_NOME_USUARIO = /^(?!\.)(?!.*\.\.)(?!.*\.$)(?=.*[a-z])[a-z0-9._]{3,30}$/;

/** Link do perfil público pelo nome de usuário (ex.: /@paula.profissional), como numa rede social. */
export function rotaPerfil(nomeUsuario: string | null | undefined): string[] {
  return nomeUsuario ? ['/@' + nomeUsuario] : ['/profissionais'];
}

/** Casa um único segmento "@nome" e entrega o nome sem o "@" no parâmetro nomeUsuario. */
export function rotaArroba(segmentos: UrlSegment[]): UrlMatchResult | null {
  if (segmentos.length !== 1 || !segmentos[0].path.startsWith('@')) return null;
  const nome = segmentos[0].path.slice(1).toLowerCase();
  return { consumed: segmentos, posParams: { nomeUsuario: new UrlSegment(nome, {}) } };
}
