<script setup>
// RF02 + RNF01 — Gabriel: classificação do nível de competência via ml-service (REST síncrono)
import { computed, ref } from 'vue'
import { api } from '../api.js'

const perfil = ref({ colaboradorId: 1, notaTecnica: 7.5, notaComportamental: 8, horasTreinamento: 60, anosExperiencia: 3, cursosConcluidos: 4 })
const resultado = ref(null)
const modelo = ref(null)
const erro = ref('')
const carga = ref(null)
const executandoCarga = ref(false)

const probabilidades = computed(() =>
  resultado.value ? Object.entries(resultado.value.probabilidades).sort((a, b) => b[1] - a[1]) : [])

async function classificar() {
  erro.value = ''
  try {
    resultado.value = await api('/api/ml/v1/classificacoes', { method: 'POST', body: perfil.value })
    modelo.value = await api('/api/ml/v1/modelo')
  } catch (e) {
    erro.value = e.message
  }
}

// Mini teste de carga no navegador (o teste oficial do RNF01 é o k6 com 300 usuários)
async function testeCarga() {
  executandoCarga.value = true
  const tempos = []
  let falhas = 0
  const requisicoes = Array.from({ length: 100 }, async () => {
    const corpo = {
      notaTecnica: +(Math.random() * 10).toFixed(1), notaComportamental: +(Math.random() * 10).toFixed(1),
      horasTreinamento: Math.floor(Math.random() * 150), anosExperiencia: Math.floor(Math.random() * 12),
      cursosConcluidos: Math.floor(Math.random() * 10),
    }
    const inicio = performance.now()
    try { await api('/api/ml/v1/classificacoes', { method: 'POST', body: corpo }) } catch { falhas++ }
    tempos.push(performance.now() - inicio)
  })
  await Promise.all(requisicoes)
  tempos.sort((a, b) => a - b)
  carga.value = {
    total: tempos.length, falhas,
    p50: tempos[Math.floor(tempos.length * 0.5)].toFixed(0),
    p95: tempos[Math.floor(tempos.length * 0.95)].toFixed(0),
  }
  executandoCarga.value = false
}
</script>

<template>
  <section class="cartao">
    <h2>Classificação de competência por ML <span class="autor">RF02 · RNF01 — Gabriel</span></h2>
    <p class="legenda">Modelo scikit-learn em memória no ml-service (FastAPI), com cache LRU e 2 workers. Meta: 95% das respostas em até 2 s com 300 usuários.</p>
    <div class="grade">
      <div><label>Colaborador (id)</label><input v-model.number="perfil.colaboradorId" type="number" /></div>
      <div><label>Nota técnica (0–10)</label><input v-model.number="perfil.notaTecnica" type="number" min="0" max="10" step="0.1" /></div>
      <div><label>Nota comportamental (0–10)</label><input v-model.number="perfil.notaComportamental" type="number" min="0" max="10" step="0.1" /></div>
      <div><label>Horas de treinamento (12 meses)</label><input v-model.number="perfil.horasTreinamento" type="number" min="0" /></div>
      <div><label>Anos de experiência</label><input v-model.number="perfil.anosExperiencia" type="number" min="0" step="0.5" /></div>
      <div><label>Cursos concluídos</label><input v-model.number="perfil.cursosConcluidos" type="number" min="0" /></div>
    </div>
    <div class="linha-acoes">
      <button @click="classificar">Classificar</button>
      <button class="secundario" :disabled="executandoCarga" @click="testeCarga">{{ executandoCarga ? 'Disparando…' : 'Mini teste de carga (100 requisições)' }}</button>
    </div>
    <div v-if="erro" class="mensagem erro">{{ erro }}</div>

    <div v-if="resultado" class="duas-colunas" style="margin-top:16px">
      <div>
        <h3>Resultado</h3>
        <p style="font-size:1.6rem;margin:0"><strong>{{ resultado.nivel }}</strong></p>
        <p class="legenda">Confiança {{ (resultado.confianca * 100).toFixed(1) }}% · modelo v{{ resultado.versaoModelo }} ({{ resultado.algoritmo }})</p>
        <p class="legenda">Tempo no serviço: <strong>{{ resultado.tempoProcessamentoMs }} ms</strong>
          <span :class="['selo', resultado.emCache ? 'ok' : 'info']">{{ resultado.emCache ? 'cache' : 'modelo' }}</span></p>
      </div>
      <div>
        <h3>Probabilidades por nível</h3>
        <div v-for="[nivel, p] in probabilidades" :key="nivel" style="margin-bottom:8px">
          <div class="legenda" style="margin:0 0 3px">{{ nivel }} — {{ (p * 100).toFixed(1) }}%</div>
          <div class="barra"><div :style="{ width: (p * 100) + '%' }"></div></div>
        </div>
      </div>
    </div>
    <p v-if="modelo" class="legenda">Modelo ativo: v{{ modelo.versao }} · acurácia {{ (modelo.acuracia * 100).toFixed(1) }}% · cache {{ (modelo.cache.taxaAcerto * 100).toFixed(0) }}% de acerto (por processo)</p>
    <div v-if="carga" :class="['mensagem', carga.p95 < 2000 && !carga.falhas ? 'ok' : 'alerta']">
      {{ carga.total }} requisições simultâneas · p50 {{ carga.p50 }} ms · p95 {{ carga.p95 }} ms · falhas {{ carga.falhas }}
    </div>
  </section>
</template>
