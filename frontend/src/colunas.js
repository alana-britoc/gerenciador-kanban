export const COLUNAS = [
  { id: 'A_FAZER', nome: 'A fazer', cor: 'var(--col-a-fazer)' },
  { id: 'FAZENDO', nome: 'Fazendo', cor: 'var(--col-fazendo)' },
  { id: 'FEITO', nome: 'Feito', cor: 'var(--col-feito)' },
]

/** Limites vindos do GET /api/colunas, por coluna: { FAZENDO: 3 }. Colunas sem limite ficam de fora. */
export function limitesDe(resumoColunas) {
  return Object.fromEntries(resumoColunas.filter((r) => r.limite != null).map((r) => [r.coluna, r.limite]))
}

/**
 * Quantos cartões cada coluna tem e se está cheia. Recebe todos os cartões, não só os
 * visíveis: com filtro ativo, o limite continua valendo para a coluna inteira.
 */
export function ocupacaoDasColunas(cartoes, limites) {
  return Object.fromEntries(
    COLUNAS.map(({ id }) => {
      const total = cartoes.filter((c) => c.coluna === id).length
      const limite = limites[id] ?? null
      return [id, { total, limite, cheia: limite !== null && total >= limite }]
    }),
  )
}

export function mensagemColunaCheia(coluna, limite) {
  return `A coluna ${coluna.nome} está cheia (limite de ${limite} ${limite === 1 ? 'cartão' : 'cartões'})`
}
