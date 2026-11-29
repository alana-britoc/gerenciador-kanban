import { useState } from 'react'
import { DndContext, DragOverlay, PointerSensor, TouchSensor, useSensor, useSensors } from '@dnd-kit/core'
import { Plus } from 'lucide-react'
import { mensagemColunaCheia, useColunas } from '../colunas'
import Cartao, { CartaoFlutuante } from './Cartao'
import Coluna from './Coluna'
import FormColuna from './FormColuna'
import NovoCartao from './NovoCartao'

const colunaDoAlvo = (over) => over?.data.current?.colunaId

export default function Quadro({
  cartoes,
  festa,
  filtrando,
  ocupacao,
  onRecusar,
  onAbrir,
  onCriar,
  onMover,
  onRemover,
  onAdicionarExtra,
  onCriarColuna,
  onEditarColuna,
  onReordenarColunas,
  onMarcarConclusao,
  onRemoverColuna,
}) {
  const { colunas, colunaDe } = useColunas()
  const [criando, setCriando] = useState(false)
  const [criandoColuna, setCriandoColuna] = useState(false)
  const [arrastado, setArrastado] = useState(null)

  const sensores = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 6 } }),
    useSensor(TouchSensor, { activationConstraint: { delay: 250, tolerance: 8 } }),
  )

  const titulo = (id) => cartoes.find((c) => c.id === id)?.titulo ?? 'cartão'
  const nomeDaColuna = (over) => colunaDe(colunaDoAlvo(over)).nome
  // uma coluna cheia só recusa cartões que vêm de outra coluna
  const recusa = (cartaoId, colunaId) =>
    ocupacao[colunaId]?.cheia && cartoes.find((c) => c.id === cartaoId)?.colunaId !== colunaId
  const anuncios = {
    onDragStart: ({ active }) => `Cartão ${titulo(active.id)} pego.`,
    onDragOver: ({ active, over }) =>
      !over
        ? `Cartão ${titulo(active.id)} fora das colunas.`
        : recusa(active.id, colunaDoAlvo(over))
          ? `A coluna ${nomeDaColuna(over)} está cheia e não aceita o cartão.`
          : `Cartão ${titulo(active.id)} sobre a coluna ${nomeDaColuna(over)}.`,
    onDragEnd: ({ active, over }) =>
      !over
        ? `Cartão ${titulo(active.id)} voltou ao lugar.`
        : recusa(active.id, colunaDoAlvo(over))
          ? `A coluna ${nomeDaColuna(over)} está cheia. Cartão ${titulo(active.id)} voltou ao lugar.`
          : `Cartão ${titulo(active.id)} solto em ${nomeDaColuna(over)}.`,
    onDragCancel: ({ active }) => `Movimento do cartão ${titulo(active.id)} cancelado.`,
  }

  function soltar({ active, over }) {
    setArrastado(null)
    const cartao = cartoes.find((c) => c.id === active.id)
    const destino = colunaDoAlvo(over)
    if (!cartao || destino === undefined || destino === cartao.colunaId) return
    if (recusa(cartao.id, destino)) {
      onRecusar(mensagemColunaCheia(colunaDe(destino), ocupacao[destino].limite))
      return
    }
    onMover(cartao.id, destino)
  }

  // troca a coluna de lugar com a vizinha (delta -1: esquerda, +1: direita)
  function moverColuna(id, delta) {
    const ids = colunas.map((c) => c.id)
    const i = ids.indexOf(id)
    const j = i + delta
    if (i < 0 || j < 0 || j >= ids.length) return
    ;[ids[i], ids[j]] = [ids[j], ids[i]]
    onReordenarColunas(ids)
  }

  return (
    <DndContext
      sensors={sensores}
      accessibility={{ announcements: anuncios }}
      onDragStart={({ active }) => setArrastado(cartoes.find((c) => c.id === active.id) ?? null)}
      onDragEnd={soltar}
      onDragCancel={() => setArrastado(null)}
    >
      <div className="quadro-acoes">
        {criandoColuna ? (
          <FormColuna
            textoSalvar="Criar coluna"
            onSalvar={(nome, limite) => onCriarColuna({ nome, limite })}
            onCancelar={() => setCriandoColuna(false)}
          />
        ) : (
          <button type="button" className="botao botao-com-icone" onClick={() => setCriandoColuna(true)}>
            <Plus size={14} /> Nova coluna
          </button>
        )}
      </div>

      <div className="quadro">
        {colunas.map((coluna, posicao) => {
          const daColuna = cartoes.filter((c) => c.colunaId === coluna.id)
          const comFormulario = posicao === 0 && criando
          return (
            <Coluna
              key={coluna.id}
              coluna={coluna}
              posicao={posicao}
              totalColunas={colunas.length}
              quantidade={daColuna.length}
              ocupacao={ocupacao[coluna.id]}
              arrastado={arrastado}
              criando={criando}
              festa={coluna.conclusao ? festa : 0}
              filtrando={filtrando}
              onAlternarCriacao={() => setCriando((v) => !v)}
              formulario={comFormulario && <NovoCartao onCriar={onCriar} onFechar={() => setCriando(false)} />}
              onEditar={(nome, limite) => onEditarColuna(coluna.id, { nome, limite })}
              onMoverColuna={(delta) => moverColuna(coluna.id, delta)}
              onMarcarConclusao={() => onMarcarConclusao(coluna.id)}
              onRemover={() => onRemoverColuna(coluna.id)}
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
