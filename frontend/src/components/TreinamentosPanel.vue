<script setup>
// RF05 + RNF02 — Ariane: solicitações de treinamento assíncronas (RabbitMQ) com acompanhamento
import { computed, onActivated, onDeactivated, onMounted, onUnmounted, ref } from 'vue'
import { api, temPapel } from '../api.js'

const form = ref({ algoritmo: 'random_forest', quantidadeAmostras: 8000, ativarModelo: true, descricao: '' })
const solicitacoes = ref([])
const selecionadaId = ref(null)
const mensagem = ref(null)
let timer

const selecionada = computed(() => solicitacoes.value.find((s) => s.id === selecionadaId.value))
const corStatus = { PENDENTE_ENVIO: 'alerta', NA_FILA: 'info', EM_PROCESSAMENTO: 'info', CONCLUIDA: 'ok', FALHOU: 'erro' }

async function carregar() {
  try { solicitacoes.value = await api('/api/ia/v1/treinamentos') } catch (e) { mensagem.value = { tipo: 'erro', texto: e.message } }
}
async function solicitar() {
  mensagem.value = null
  try {
    const s = await api('/api/ia/v1/treinamentos', { method: 'POST', body: form.value })
    selecionadaId.value = s.id
    mensagem.value = { tipo: 'ok', texto: `Solicitação aceita (HTTP 202) com status ${s.status}. O processamento é assíncrono.` }
    carregar()
  } catch (e) {
    mensagem.value = { tipo: 'erro', texto: e.message }
  }
}
const iniciar = () => { carregar(); clearInterval(timer); timer = setInterval(carregar, 2000) }
const parar = () => clearInterval(timer)
onMounted(iniciar); onActivated(iniciar); onDeactivated(parar); onUnmounted(parar)
const data = (v) => (v ? new Date(v).toLocaleTimeString('pt-BR') : '')
</script>

<template>
  <section class="cartao">
    <h2>Treinamento de modelos <span class="autor">RF05 · RNF02 — Ariane</span></h2>
    <p class="legenda">A solicitação é gravada e publicada numa fila durável do RabbitMQ. Com o ml-service fora, ela fica NA_FILA e é processada quando ele volta; com o broker fora, fica PENDENTE_ENVIO e é reenviada automaticamente.</p>
    <form v-if="temPapel('GESTOR', 'ADMIN')" class="grade" @submit.prevent="solicitar">
      <div><label>Algoritmo</label>
        <select v-model="form.algoritmo">
          <option value="random_forest">Random Forest</option><option value="decision_tree">Árvore de decisão</option>
          <option value="logistic_regression">Regressão logística</option>
        </select></div>
      <div><label>Amostras</label><input v-model.number="form.quantidadeAmostras" type="number" min="500" max="200000" step="500" /></div>
      <div><label>Ativar ao concluir</label><select v-model="form.ativarModelo"><option :value="true">Sim</option><option :value="false">Não</option></select></div>
      <div><label>Descrição</label><input v-model="form.descricao" placeholder="Ex.: retreino mensal" /></div>
      <div style="align-self:end"><button>Solicitar treinamento</button></div>
    </form>
    <p v-else class="mensagem alerta">Solicitar treinamento exige GESTOR ou ADMIN. Você pode acompanhar o andamento.</p>
    <div v-if="mensagem" :class="['mensagem', mensagem.tipo]">{{ mensagem.texto }}</div>

    <div class="duas-colunas" style="margin-top:14px">
      <div>
        <h3>Solicitações (atualiza a cada 2 s)</h3>
        <table>
          <thead><tr><th>Criada</th><th>Algoritmo</th><th>Status</th><th style="width:30%">Progresso</th></tr></thead>
          <tbody>
            <tr v-for="s in solicitacoes" :key="s.id" style="cursor:pointer" :style="{ background: s.id === selecionadaId ? '#f3f6ff' : '' }" @click="selecionadaId = s.id">
              <td>{{ data(s.criadaEm) }}</td><td>{{ s.algoritmo }}</td>
              <td><span :class="['selo', corStatus[s.status]]">{{ s.status }}</span></td>
              <td><div class="barra"><div :style="{ width: s.progresso + '%' }"></div></div></td>
            </tr>
            <tr v-if="!solicitacoes.length"><td colspan="4" class="legenda">Nenhuma solicitação.</td></tr>
          </tbody>
        </table>
      </div>
      <div v-if="selecionada">
        <h3>Linha do tempo</h3>
        <p class="legenda">{{ selecionada.id }}<br>
          <template v-if="selecionada.versaoModelo">Modelo v{{ selecionada.versaoModelo }} · acurácia {{ (selecionada.acuracia * 100).toFixed(1) }}%</template></p>
        <div v-for="(ev, i) in selecionada.historico" :key="i" style="display:flex;gap:10px;margin-bottom:8px">
          <span class="legenda" style="margin:0;min-width:70px">{{ data(ev.ocorridoEm) }}</span>
          <span :class="['selo', corStatus[ev.status]]">{{ ev.status }}</span>
          <span style="font-size:.85rem">{{ ev.mensagem }} <span class="legenda">({{ ev.progresso }}%)</span></span>
        </div>
      </div>
    </div>
  </section>
</template>
