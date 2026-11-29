import { createContext, useContext } from 'react'

// A cor vem do id, para não mudar ao reordenar ou renomear; a coluna de conclusão é sempre verde.
const PALETA = ['var(--col-a-fazer)', 'var(--col-fazendo)', 'var(--col-3)', 'var(--col-4)', 'var(--col-5)', 'var(--col-6)']
const COR_CONCLUSAO = 'var(--col-feito)'
const COR_REMOVIDA = 'var(--claro)'

/** Prepara a lista do GET /api/colunas para a tela: em ordem e com a cor de cada coluna. */
export function prepararColunas(resumo) {
  return [...resumo]
    .sort((a, b) => a.posicao - b.posicao)
    .map((c) => ({ ...c, cor: c.conclusao ? COR_CONCLUSAO : PALETA[(c.id - 1) % PALETA.length] }))
}

const ColunasContext = createContext([])

/** Disponibiliza as colunas do quadro para os componentes abaixo dele. */
export const ColunasProvider = ColunasContext.Provider

export function useColunas() {
  const colunas = useContext(ColunasContext)
  // uma coluna pode ter sido removida em outra aba antes do quadro recarregar
  const colunaDe = (id) =>
    colunas.find((c) => c.id === id) ?? { id, nome: 'Coluna removida', cor: COR_REMOVIDA, conclusao: false, limite: null }
  return {
    colunas,
    colunaDe,
    estaConcluido: (cartao) => colunaDe(cartao.colunaId).conclusao,
  }
}

/**
 * Quantos cartões cada coluna tem e se está cheia, por id da coluna. Recebe todos os
 * cartões, não só os visíveis: com filtro ativo, o limite continua valendo para a coluna inteira.
 */
export function ocupacaoDasColunas(cartoes, colunas) {
  return Object.fromEntries(
    colunas.map(({ id, limite }) => {
      const total = cartoes.filter((c) => c.colunaId === id).length
      return [id, { total, limite, cheia: limite != null && total >= limite }]
    }),
  )
}

export function mensagemColunaCheia(coluna, limite) {
  return `A coluna ${coluna.nome} está cheia (limite de ${limite} ${limite === 1 ? 'cartão' : 'cartões'})`
}
