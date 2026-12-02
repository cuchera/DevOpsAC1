<script setup>
import { computed, ref } from 'vue'
import { sessao, logout } from './api.js'
import LoginPanel from './components/LoginPanel.vue'
import StatusServicos from './components/StatusServicos.vue'

// Cada integrante adiciona o seu *Panel.vue em components/ e a aba aparece sozinha
const modulos = import.meta.glob('./components/*Panel.vue', { eager: true })
const ordem = ['Colaboradores', 'Classificacao', 'Recomendacoes', 'Agentes', 'Treinamentos']
const titulos = {
  Colaboradores: 'Colaboradores', Classificacao: 'Classificação ML', Recomendacoes: 'Recomendações (RAG)',
  Agentes: 'Agentes de IA', Treinamentos: 'Treinamento de modelos',
}
const abas = computed(() => Object.entries(modulos)
  .map(([caminho, mod]) => ({ id: caminho.match(/\/(\w+)Panel\.vue$/)[1], componente: mod.default }))
  .filter((a) => a.id !== 'Login')
  .sort((a, b) => ordem.indexOf(a.id) - ordem.indexOf(b.id))
  .map((a) => ({ ...a, titulo: titulos[a.id] || a.id })))
const abaAtiva = ref('Colaboradores')
</script>

<template>
  <div class="container">
    <header class="topo">
      <div class="marca">
        <h1>Trilha<span>IA</span></h1>
        <p>Plataforma inteligente de formação corporativa · avaliação, recomendação e acompanhamento</p>
      </div>
      <div v-if="sessao.usuario" class="linha-acoes" style="margin-top:0">
        <span class="selo info">{{ sessao.usuario.nome }} · {{ sessao.usuario.papeis.join(', ') }}</span>
        <button class="secundario" @click="logout">Sair</button>
      </div>
    </header>

    <StatusServicos />
    <LoginPanel v-if="!sessao.token" />

    <template v-else>
      <nav class="abas">
        <button v-for="aba in abas" :key="aba.id" :class="{ ativa: abaAtiva === aba.id }" @click="abaAtiva = aba.id">{{ aba.titulo }}</button>
      </nav>
      <KeepAlive>
        <component :is="(abas.find((a) => a.id === abaAtiva) || abas[0]).componente" />
      </KeepAlive>
    </template>
  </div>
</template>
