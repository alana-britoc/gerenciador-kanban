import { req } from './http'

const BASE = '/api/quadros'

// [{ id, nome, cartoes }, ...] em ordem de criação
export const listar = () => req(BASE)
export const criar = (nome) => req(BASE, { method: 'POST', body: JSON.stringify({ nome }) })
export const remover = (id) => req(`${BASE}/${id}`, { method: 'DELETE' })
