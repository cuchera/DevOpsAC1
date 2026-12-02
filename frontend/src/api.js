import { reactive } from 'vue'

// Sessão do usuário: o JWT emitido pelo api-gateway vai em todas as chamadas (RNF03)
export const sessao = reactive({
  token: localStorage.getItem('trilhaia.token'),
  usuario: JSON.parse(localStorage.getItem('trilhaia.usuario') || 'null'),
})

export function temPapel(...papeis) {
  return !!sessao.usuario && papeis.some((p) => sessao.usuario.papeis.includes(p))
}

export async function login(usuario, senha) {
  const dados = await api('/auth/login', { method: 'POST', body: { usuario, senha }, publico: true })
  sessao.token = dados.accessToken
  sessao.usuario = dados.usuario
  localStorage.setItem('trilhaia.token', dados.accessToken)
  localStorage.setItem('trilhaia.usuario', JSON.stringify(dados.usuario))
}

export function logout() {
  sessao.token = null
  sessao.usuario = null
  localStorage.removeItem('trilhaia.token')
  localStorage.removeItem('trilhaia.usuario')
}

export async function api(caminho, { method = 'GET', body, publico = false } = {}) {
  const headers = { 'Content-Type': 'application/json' }
  if (!publico && sessao.token) headers.Authorization = `Bearer ${sessao.token}`
  const resposta = await fetch(caminho, { method, headers, body: body ? JSON.stringify(body) : undefined })
  const texto = await resposta.text()
  let dados = null
  try { dados = texto ? JSON.parse(texto) : null } catch { dados = { mensagem: texto } }
  if (resposta.status === 401 && !publico) logout()
  if (!resposta.ok) {
    const detalhe = Array.isArray(dados?.detail) ? dados.detail.map((d) => d.msg).join('; ') : dados?.detail
    const erro = new Error(dados?.mensagem || detalhe || dados?.error || `Erro HTTP ${resposta.status}`)
    erro.status = resposta.status
    throw erro
  }
  return dados
}
