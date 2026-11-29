import { useState } from 'react'

const TAMANHO_NOME = 60

/** Nome e limite de uma coluna; serve para criar e para editar. Limite vazio = sem limite. */
export default function FormColuna({ inicial = { nome: '', limite: null }, textoSalvar, onSalvar, onCancelar }) {
  const [nome, setNome] = useState(inicial.nome)
  const [limite, setLimite] = useState(inicial.limite == null ? '' : String(inicial.limite))
  const [enviando, setEnviando] = useState(false)

  async function enviar(e) {
    e.preventDefault()
    if (!nome.trim()) return
    setEnviando(true)
    const ok = await onSalvar(nome.trim(), limite === '' ? null : Number(limite))
    setEnviando(false)
    if (ok) onCancelar()
  }

  return (
    <form
      className="form-cartao form-coluna"
      onSubmit={enviar}
      onKeyDown={(e) => {
        if (e.key === 'Escape') onCancelar()
      }}
    >
      <label className="rotulo">
        Nome da coluna
        <input
          className="campo"
          value={nome}
          onChange={(e) => setNome(e.target.value)}
          maxLength={TAMANHO_NOME}
          required
          autoFocus
        />
      </label>
      <label className="rotulo">
        Limite de cartões
        <input
          className="campo"
          type="number"
          min={1}
          step={1}
          inputMode="numeric"
          value={limite}
          onChange={(e) => setLimite(e.target.value)}
          placeholder="Sem limite"
        />
      </label>
      <div className="form-acoes">
        <button type="button" className="botao" onClick={onCancelar}>Cancelar</button>
        <button type="submit" className="botao botao-primario" disabled={enviando}>{textoSalvar}</button>
      </div>
    </form>
  )
}
