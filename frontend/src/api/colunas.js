import { req } from './http'

const BASE = '/api/colunas'

// [{ id, nome, posicao, conclusao, limite, quantidade }, ...] em ordem; limite é null quando não há limite
export const listar = () => req(BASE)
export const criar = ({ nome, limite }) => req(BASE, { method: 'POST', body: JSON.stringify({ nome, limite }) })
export const editar = (id, { nome, limite }) =>
  req(`${BASE}/${id}`, { method: 'PATCH', body: JSON.stringify({ nome, limite }) })
export const reordenar = (ids) => req(`${BASE}/ordem`, { method: 'PUT', body: JSON.stringify({ ids }) })
export const marcarConclusao = (id) => req(`${BASE}/${id}/conclusao`, { method: 'PUT' })
export const remover = (id) => req(`${BASE}/${id}`, { method: 'DELETE' })
