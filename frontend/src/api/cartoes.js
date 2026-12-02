import { req } from './http'

const BASE = '/api/cartoes'

export const listar = (quadroId) => req(`${BASE}?quadroId=${quadroId}`)
// o cartão leva o quadroId no corpo
export const criar = (cartao) => req(BASE, { method: 'POST', body: JSON.stringify(cartao) })
export const mover = (id, colunaId) =>
  req(`${BASE}/${id}/coluna`, { method: 'PATCH', body: JSON.stringify({ colunaId }) })
export const remover = (id) => req(`${BASE}/${id}`, { method: 'DELETE' })
export const adicionarExtra = (id, tipo, valor) =>
  req(`${BASE}/${id}/extras`, { method: 'POST', body: JSON.stringify({ tipo, valor }) })
export const editar = (id, dados) => req(`${BASE}/${id}`, { method: 'PATCH', body: JSON.stringify(dados) })
export const removerExtra = (id, tipo, valor) =>
  req(`${BASE}/${id}/extras/${tipo}${valor ? `?valor=${encodeURIComponent(valor)}` : ''}`, { method: 'DELETE' })
