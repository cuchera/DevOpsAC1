<script setup>
// RF01 (base herdada da AC1): cadastro e consulta no core, agora atrás do api-gateway
import { onMounted, ref } from 'vue'
import { api, temPapel } from '../api.js'

const colaboradores = ref([])
const form = ref({ nome: '', cursoConcluido: true, mediaFinal: 8 })
const mensagem = ref(null)

async function carregar() {
  try {
    colaboradores.value = await api('/api/core/alunos')
  } catch (e) {
    mensagem.value = { tipo: 'erro', texto: e.message }
  }
}
async function cadastrar() {
  try {
    await api('/api/core/alunos/processar-encerramento', { method: 'POST', body: form.value })
    mensagem.value = { tipo: 'ok', texto: 'Colaborador cadastrado.' }
    form.value = { nome: '', cursoConcluido: true, mediaFinal: 8 }
    carregar()
  } catch (e) {
    mensagem.value = { tipo: 'erro', texto: e.message }
  }
}
onMounted(carregar)
</script>

<template>
  <section class="cartao">
    <h2>Colaboradores <span class="autor">Core · AC1</span></h2>
    <p class="legenda">Cadastro e consulta continuam no core (monólito modular). Funcionam mesmo com os componentes de IA fora do ar (RNF04).</p>
    <form v-if="temPapel('GESTOR', 'ADMIN')" class="grade" @submit.prevent="cadastrar">
      <div><label>Nome</label><input v-model="form.nome" required /></div>
      <div><label>Média final</label><input v-model.number="form.mediaFinal" type="number" min="0" max="10" step="0.1" /></div>
      <div><label>Curso concluído</label>
        <select v-model="form.cursoConcluido"><option :value="true">Sim</option><option :value="false">Não</option></select></div>
      <div style="align-self:end"><button>Cadastrar</button></div>
    </form>
    <p v-else class="mensagem alerta">Perfil colaborador: somente consulta (cadastro exige GESTOR ou ADMIN no gateway).</p>
    <div v-if="mensagem" :class="['mensagem', mensagem.tipo]">{{ mensagem.texto }}</div>
    <h3>Consulta <button class="secundario" style="margin-left:8px" @click="carregar">Atualizar</button></h3>
    <table>
      <thead><tr><th>ID</th><th>Nome</th><th>Concluiu</th><th>Média</th><th>Cursos extras</th><th>Situação</th></tr></thead>
      <tbody>
        <tr v-for="c in colaboradores" :key="c.id">
          <td>{{ c.id }}</td><td>{{ c.nome }}</td><td>{{ c.cursoConcluido ? 'Sim' : 'Não' }}</td>
          <td>{{ c.mediaFinal }}</td><td>{{ c.quantidadeCursosExtras }}</td><td>{{ c.mensagem }}</td>
        </tr>
        <tr v-if="!colaboradores.length"><td colspan="6" class="legenda">Nenhum colaborador cadastrado.</td></tr>
      </tbody>
    </table>
  </section>
</template>
