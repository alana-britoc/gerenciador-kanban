// [{ coluna: 'FAZENDO', quantidade: 2, limite: 3 }, ...]; limite é null quando a coluna não tem limite
export async function listar() {
  const resp = await fetch('/api/colunas')
  if (!resp.ok) throw new Error(`erro ${resp.status}`)
  return resp.json()
}
