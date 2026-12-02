import { useState } from 'react'
import { Plus, Trash2 } from 'lucide-react'

const TAMANHO_NOME = 60

/** Lista de quadros no topo: escolher, criar e remover o quadro atual. */
export default function SeletorQuadro({ quadros, quadroId, totalCartoes, onEscolher, onCriar, onRemover }) {
  const [criando, setCriando] = useState(false)
  const [nome, setNome] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [confirmando, setConfirmando] = useState(false)
  const atual = quadros.find((q) => q.id === quadroId)
  const unico = quadros.length <= 1

  function fecharCriacao() {
    setCriando(false)
    setNome('')
  }

  async function criar(e) {
    e.preventDefault()
    if (!nome.trim()) return
    setEnviando(true)
    const ok = await onCriar(nome.trim())
    setEnviando(false)
    if (ok) fecharCriacao()
  }

  async function remover() {
    setConfirmando(false)
    await onRemover()
  }

  if (criando) {
    return (
      <form
        className="quadros-barra form-quadro"
        onSubmit={criar}
        onKeyDown={(e) => {
          if (e.key === 'Escape') fecharCriacao()
        }}
      >
        <input
          className="campo"
          value={nome}
          onChange={(e) => setNome(e.target.value)}
          placeholder="Nome do quadro"
          aria-label="Nome do novo quadro"
          maxLength={TAMANHO_NOME}
          required
          autoFocus
        />
        <button type="button" className="botao" onClick={fecharCriacao}>Cancelar</button>
        <button type="submit" className="botao botao-primario" disabled={enviando}>Criar quadro</button>
      </form>
    )
  }

  if (confirmando) {
    return (
      <div className="quadros-barra" role="group" aria-label="Confirmar remoção do quadro">
        <span className="quadros-confirmar">
          Remover {atual?.nome} e {totalCartoes} {totalCartoes === 1 ? 'cartão' : 'cartões'}?
        </span>
        <button type="button" className="botao" onClick={() => setConfirmando(false)}>Cancelar</button>
        <button type="button" className="botao botao-perigo" onClick={remover}>Remover</button>
      </div>
    )
  }

  return (
    <div className="quadros-barra">
      <select
        className="campo"
        aria-label="Quadro"
        value={quadroId ?? ''}
        onChange={(e) => onEscolher(Number(e.target.value))}
      >
        {quadros.map((q) => (
          <option key={q.id} value={q.id}>{q.nome}</option>
        ))}
      </select>
      <button type="button" className="botao-icone" aria-label="Novo quadro" title="Novo quadro" onClick={() => setCriando(true)}>
        <Plus size={16} />
      </button>
      <button
        type="button"
        className="botao-icone"
        aria-label="Remover quadro"
        title={unico ? 'Não dá para remover o único quadro' : 'Remover quadro'}
        disabled={unico}
        onClick={() => setConfirmando(true)}
      >
        <Trash2 size={16} />
      </button>
    </div>
  )
}
