<script setup>
import { ref } from 'vue'
import { login } from '../api.js'

const usuario = ref('ana')
const senha = ref('ana123')
const erro = ref('')
const carregando = ref(false)

const atalhos = [
  { usuario: 'ana', senha: 'ana123', rotulo: 'Ana (colaboradora, id 1)' },
  { usuario: 'gestor', senha: 'gestor123', rotulo: 'Gestor' },
  { usuario: 'admin', senha: 'admin123', rotulo: 'Admin' },
]

async function entrar() {
  erro.value = ''
  carregando.value = true
  try {
    await login(usuario.value, senha.value)
  } catch (e) {
    erro.value = e.message
  } finally {
    carregando.value = false
  }
}
</script>

<template>
  <section class="cartao login">
    <h2>Entrar</h2>
    <p class="legenda">O api-gateway valida as credenciais e emite um JWT (RNF03).</p>
    <form @submit.prevent="entrar">
      <label>Usuário</label>
      <input v-model="usuario" autocomplete="username" />
      <label style="margin-top:10px">Senha</label>
      <input v-model="senha" type="password" autocomplete="current-password" />
      <div class="linha-acoes"><button :disabled="carregando">{{ carregando ? 'Entrando…' : 'Entrar' }}</button></div>
    </form>
    <div class="linha-acoes atalhos">
      <button v-for="a in atalhos" :key="a.usuario" class="secundario" @click="usuario = a.usuario; senha = a.senha">{{ a.rotulo }}</button>
    </div>
    <div v-if="erro" class="mensagem erro">{{ erro }}</div>
  </section>
</template>
