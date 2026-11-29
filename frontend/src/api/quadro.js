import { req } from './http'

// A tela inteira numa chamada só (Facade no back):
// { cartoes, colunas, historico, notificacoes }
export const visaoGeral = () => req('/api/quadro')
