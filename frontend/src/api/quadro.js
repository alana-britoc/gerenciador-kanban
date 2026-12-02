import { req } from './http'

// A tela inteira de um quadro numa chamada só (Facade no back):
// { cartoes, colunas, historico, notificacoes }
export const visaoGeral = (quadroId) => req(`/api/quadro?quadroId=${quadroId}`)
