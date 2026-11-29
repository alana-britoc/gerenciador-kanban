import { useState } from 'react'
import { DndContext, DragOverlay, PointerSensor, TouchSensor, useSensor, useSensors } from '@dnd-kit/core'
import { COLUNAS, mensagemColunaCheia } from '../colunas'
import Cartao, { CartaoFlutuante } from './Cartao'
import Coluna from './Coluna'
import NovoCartao from './NovoCartao'

const colunaDe = (id) => COLUNAS.find((c) => c.id === id) ?? { id, nome: id }
const nomeDaColuna = (id) => colunaDe(id).nome

export default function Quadro({ cartoes, festa, filtrando, ocupacao, onRecusar, onAbrir, onCriar, onMover, onRemover, onAdicionarExtra }) {
  const [criando, setCriando] = useState(false)
  const [arrastado, setArrastado] = useState(null)

  const sensores = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 6 } }),
    useSensor(TouchSensor, { activationConstraint: { delay: 250, tolerance: 8 } }),
  )

  const titulo = (id) => cartoes.find((c) => c.id === id)?.titulo ?? 'cartão'
  // uma coluna cheia só recusa cartões que vêm de outra coluna
  const recusa = (cartaoId, colunaId) =>
    ocupacao[colunaId]?.cheia && cartoes.find((c) => c.id === cartaoId)?.coluna !== colunaId
  const anuncios = {
    onDragStart: ({ active }) => `Cartão ${titulo(active.id)} pego.`,
    onDragOver: ({ active, over }) =>
      !over
        ? `Cartão ${titulo(active.id)} fora das colunas.`
        : recusa(active.id, over.id)
          ? `A coluna ${nomeDaColuna(over.id)} está cheia e não aceita o cartão.`
          : `Cartão ${titulo(active.id)} sobre a coluna ${nomeDaColuna(over.id)}.`,
    onDragEnd: ({ active, over }) =>
      !over
        ? `Cartão ${titulo(active.id)} voltou ao lugar.`
        : recusa(active.id, over.id)
          ? `A coluna ${nomeDaColuna(over.id)} está cheia. Cartão ${titulo(active.id)} voltou ao lugar.`
          : `Cartão ${titulo(active.id)} solto em ${nomeDaColuna(over.id)}.`,
    onDragCancel: ({ active }) => `Movimento do cartão ${titulo(active.id)} cancelado.`,
  }

  function soltar({ active, over }) {
    setArrastado(null)
    const cartao = cartoes.find((c) => c.id === active.id)
    if (!cartao || !over || over.id === cartao.coluna) return
    if (recusa(cartao.id, over.id)) {
      onRecusar(mensagemColunaCheia(colunaDe(over.id), ocupacao[over.id].limite))
      return
    }
    onMover(cartao.id, over.id)
  }

  return (
    <DndContext
      sensors={sensores}
      accessibility={{ announcements: anuncios }}
      onDragStart={({ active }) => setArrastado(cartoes.find((c) => c.id === active.id) ?? null)}
      onDragEnd={soltar}
      onDragCancel={() => setArrastado(null)}
    >
      <div className="quadro">
        {COLUNAS.map((coluna) => {
          const daColuna = cartoes.filter((c) => c.coluna === coluna.id)
          const comFormulario = coluna.id === 'A_FAZER' && criando
          return (
            <Coluna
              key={coluna.id}
              coluna={coluna}
              quantidade={daColuna.length}
              ocupacao={ocupacao[coluna.id]}
              arrastado={arrastado}
              criando={criando}
              festa={coluna.id === 'FEITO' ? festa : 0}
              filtrando={filtrando}
              onAlternarCriacao={() => setCriando((v) => !v)}
              formulario={comFormulario && <NovoCartao onCriar={onCriar} onFechar={() => setCriando(false)} />}
            >
              {daColuna.map((c) => (
                <Cartao
                  key={c.id}
                  cartao={c}
                  ocupacao={ocupacao}
                  onAbrir={onAbrir}
                  onMover={onMover}
                  onRemover={onRemover}
                  onAdicionarExtra={onAdicionarExtra}
                />
              ))}
            </Coluna>
          )
        })}
      </div>
      <DragOverlay>{arrastado && <CartaoFlutuante cartao={arrastado} />}</DragOverlay>
    </DndContext>
  )
}
