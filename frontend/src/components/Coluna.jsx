import { useEffect, useRef, useState } from 'react'
import { useDroppable } from '@dnd-kit/core'
import { ArrowLeft, ArrowRight, CircleCheck, Ellipsis, Pencil, Plus, Trash2 } from 'lucide-react'
import FormColuna from './FormColuna'

const CORES_FAISCAS = ['#3b5bdb', '#7cc4f0', '#3fa87a', '#f2a33a', '#8ba5ff']
const QUANTIDADE_FAISCAS = 14

function Faiscas() {
  return (
    <span className="faiscas" aria-hidden="true">
      {Array.from({ length: QUANTIDADE_FAISCAS }, (_, i) => {
        const angulo = (i / QUANTIDADE_FAISCAS) * Math.PI * 2
        return (
          <span
            key={i}
            style={{
              '--x': `${Math.round(Math.cos(angulo) * 100)}px`,
              '--y': `${Math.round(Math.sin(angulo) * 55 + 24)}px`,
              '--cor': CORES_FAISCAS[i % CORES_FAISCAS.length],
            }}
          />
        )
      })}
    </span>
  )
}

function Contador({ quantidade, ocupacao }) {
  const { total, limite, cheia } = ocupacao ?? {}
  // sem limite, mostra só os cartões visíveis, como antes do limite existir
  if (limite == null) return <span className="contador">{quantidade}</span>
  return (
    <span
      className={`contador${cheia ? ' contador-cheio' : ''}`}
      aria-label={`${total} de ${limite} ${limite === 1 ? 'cartão' : 'cartões'}${cheia ? ', coluna cheia' : ''}`}
      title={cheia ? 'Coluna cheia' : `Limite de ${limite} ${limite === 1 ? 'cartão' : 'cartões'}`}
    >
      {total}/{limite}
    </span>
  )
}

/** Por que a coluna não pode ser removida, ou null se pode. Mesmas regras do back. */
function impedimentoParaRemover(coluna, ocupacao, unica) {
  if (unica) return 'é a única coluna'
  if (coluna.conclusao) return 'é a de conclusão'
  if (ocupacao?.total > 0) return 'tem cartões'
  return null
}

function MenuColuna({ coluna, ocupacao, primeira, ultima, unica, onEditar, onMoverColuna, onMarcarConclusao, onRemover }) {
  const [aberto, setAberto] = useState(false)
  const [confirmando, setConfirmando] = useState(false)
  const caixa = useRef(null)
  const impedimento = impedimentoParaRemover(coluna, ocupacao, unica)

  useEffect(() => {
    if (!aberto) return
    const clicouFora = (e) => {
      if (!caixa.current?.contains(e.target)) setAberto(false)
    }
    const apertouEsc = (e) => {
      if (e.key === 'Escape') setAberto(false)
    }
    window.addEventListener('pointerdown', clicouFora)
    window.addEventListener('keydown', apertouEsc)
    return () => {
      window.removeEventListener('pointerdown', clicouFora)
      window.removeEventListener('keydown', apertouEsc)
    }
  }, [aberto])

  function escolher(fn) {
    setAberto(false)
    setConfirmando(false)
    fn()
  }

  return (
    <div ref={caixa}>
      <button
        type="button"
        className="botao-coluna-menu"
        aria-label={`Ações da coluna ${coluna.nome}`}
        aria-haspopup="menu"
        aria-expanded={aberto}
        onClick={() => {
          setAberto((v) => !v)
          setConfirmando(false)
        }}
      >
        <Ellipsis size={16} />
      </button>
      {aberto && (
        <div role="menu" className="menu menu-coluna">
          <button type="button" role="menuitem" onClick={() => escolher(onEditar)}>
            <Pencil size={14} /> Renomear e limite
          </button>
          <button type="button" role="menuitem" disabled={primeira} onClick={() => escolher(() => onMoverColuna(-1))}>
            <ArrowLeft size={14} /> Mover para a esquerda
          </button>
          <button type="button" role="menuitem" disabled={ultima} onClick={() => escolher(() => onMoverColuna(1))}>
            <ArrowRight size={14} /> Mover para a direita
          </button>
          <hr />
          {coluna.conclusao ? (
            <p className="menu-titulo">
              <CircleCheck size={12} /> Coluna de conclusão
            </p>
          ) : (
            <button type="button" role="menuitem" onClick={() => escolher(onMarcarConclusao)}>
              <CircleCheck size={14} /> Marcar como conclusão
            </button>
          )}
          <hr />
          {confirmando ? (
            <button type="button" role="menuitem" className="menu-perigo" onClick={() => escolher(onRemover)}>
              <Trash2 size={14} /> Confirmar remoção
            </button>
          ) : (
            <button
              type="button"
              role="menuitem"
              className="menu-perigo"
              disabled={impedimento !== null}
              title={impedimento ? `Não dá para remover: ${impedimento}` : undefined}
              onClick={() => setConfirmando(true)}
            >
              <Trash2 size={14} /> Remover coluna
              {impedimento && <span className="menu-observacao">({impedimento})</span>}
            </button>
          )}
        </div>
      )}
    </div>
  )
}

export default function Coluna({
  coluna,
  posicao,
  totalColunas,
  quantidade,
  ocupacao,
  arrastado,
  criando,
  filtrando,
  onAlternarCriacao,
  formulario,
  festa = 0,
  onEditar,
  onMoverColuna,
  onMarcarConclusao,
  onRemover,
  children,
}) {
  const { setNodeRef, isOver } = useDroppable({ id: `coluna-${coluna.id}`, data: { colunaId: coluna.id } })
  const [editando, setEditando] = useState(false)
  const vemDeOutraColuna = arrastado && arrastado.colunaId !== coluna.id
  const alvo = isOver && vemDeOutraColuna
  const recusa = alvo && ocupacao?.cheia
  // os cartões novos entram na primeira coluna, então é nela que fica o botão de criar
  const podeCriar = posicao === 0

  return (
    <section
      ref={setNodeRef}
      className={`coluna vidro${recusa ? ' coluna-recusa' : alvo ? ' coluna-alvo' : ''}`}
      aria-label={coluna.nome}
      style={{ '--cor-coluna': coluna.cor }}
    >
      <header className="coluna-topo">
        <span className="ponto" />
        <h2>{coluna.nome}</h2>
        {coluna.conclusao && (
          <span className="coluna-conclusao" role="img" aria-label="Coluna de conclusão" title="Coluna de conclusão">
            <CircleCheck size={13} aria-hidden="true" />
          </span>
        )}
        <Contador quantidade={quantidade} ocupacao={ocupacao} />
        <div className="coluna-acoes">
          {podeCriar && (
            <button
              type="button"
              className="botao-adicionar"
              aria-label={criando ? 'Fechar novo cartão' : 'Novo cartão'}
              aria-expanded={criando}
              onClick={onAlternarCriacao}
            >
              <Plus size={14} />
            </button>
          )}
          <MenuColuna
            coluna={coluna}
            ocupacao={ocupacao}
            primeira={posicao === 0}
            ultima={posicao === totalColunas - 1}
            unica={totalColunas === 1}
            onEditar={() => setEditando(true)}
            onMoverColuna={onMoverColuna}
            onMarcarConclusao={onMarcarConclusao}
            onRemover={onRemover}
          />
        </div>
      </header>

      {editando && (
        <FormColuna
          inicial={coluna}
          textoSalvar="Salvar"
          onSalvar={onEditar}
          onCancelar={() => setEditando(false)}
        />
      )}

      {festa > 0 && <Faiscas key={festa} />}

      <div className="coluna-lista">
        {formulario}
        {children}
        {recusa ? (
          <div className="solte-aqui solte-recusado">
            Coluna cheia ({ocupacao.total}/{ocupacao.limite})
          </div>
        ) : (
          alvo && <div className="solte-aqui">Solte para mover para {coluna.nome}</div>
        )}
        {quantidade === 0 && !formulario && !alvo && (
          <p className="coluna-vazia">
            {vemDeOutraColuna
              ? 'Solte um cartão aqui'
              : filtrando
                ? 'Nenhum cartão com esses filtros'
                : podeCriar
                ? 'Nenhum cartão. Use o + para criar.'
                : 'Nenhum cartão aqui'}
          </p>
        )}
      </div>
    </section>
  )
}
