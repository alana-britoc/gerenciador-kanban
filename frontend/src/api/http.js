// Faz a chamada à API e transforma o texto de erro do back (400, 404, 409) em Error
export async function req(url, options) {
  const resp = await fetch(url, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  })
  if (!resp.ok) {
    const textoPuro = resp.headers.get('Content-Type')?.startsWith('text/plain')
    const mensagem = textoPuro ? await resp.text() : ''
    throw new Error(mensagem || `erro ${resp.status}`)
  }
  return resp.status === 204 ? null : resp.json()
}
