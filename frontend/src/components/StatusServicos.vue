<script setup>
import { onMounted, onUnmounted, ref } from 'vue'

// RNF04: cada componente tem ciclo de vida próprio; a faixa mostra isso em tempo real
const status = ref(null)
let timer

async function atualizar() {
  try {
    const r = await fetch('/status')
    status.value = r.ok ? await r.json() : null
  } catch {
    status.value = null
  }
}
const componentes = [
  { chave: 'gateway', nome: 'API Gateway' },
  { chave: 'core', nome: 'Core (cadastro)' },
  { chave: 'mlService', nome: 'ml-service (FastAPI)' },
  { chave: 'aiOrchestrator', nome: 'ai-orchestrator (Spring AI)' },
]
const cor = (v) => (v === 'UP' ? 'var(--ok)' : 'var(--erro)')

onMounted(() => { atualizar(); timer = setInterval(atualizar, 5000) })
onUnmounted(() => clearInterval(timer))
</script>

<template>
  <section class="cartao status-faixa">
    <strong>Componentes:</strong>
    <template v-if="status">
      <span v-for="c in componentes" :key="c.chave" class="selo">
        <span class="ponto" :style="{ background: cor(status[c.chave]) }"></span>{{ c.nome }} · {{ status[c.chave] }}
      </span>
    </template>
    <span v-else class="selo erro">API Gateway indisponível</span>
    <span style="margin-left:auto" class="legenda">RabbitMQ: <a href="http://localhost:15672" target="_blank">painel ↗</a></span>
  </section>
</template>
