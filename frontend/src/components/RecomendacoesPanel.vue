<script setup>
// RF03 — Leonardo: recomendação de cursos com RAG (Spring AI) sobre documentos institucionais
import { onMounted, ref } from 'vue'
import { api, sessao, temPapel } from '../api.js'

const form = ref({
  colaboradorId: sessao.usuario?.colaboradorId ?? 1,
  objetivo: 'Quero atuar com arquitetura de microsserviços e mensageria',
  areaInteresse: 'back-end',
  nivel: '',
  usarPerfil: false,
  perfil: { notaTecnica: 7, notaComportamental: 7, horasTreinamento: 50, anosExperiencia: 3, cursosConcluidos: 4 },
})
const resultado = ref(null)
const documentos = ref([])
const novoDoc = ref({ nome: 'politica-mentoria.md', conteudo: '# Programa de Mentoria\n\n## Mentoria para especialistas\nColaboradores ESPECIALISTA devem atuar como mentores e realizar o CUR-401.' })
const carregando = ref(false)
const erro = ref('')

async function recomendar() {
  erro.value = ''
  carregando.value = true
  resultado.value = null
  const f = form.value
  try {
    resultado.value = await api('/api/ia/v1/recomendacoes', {
      method: 'POST',
      body: {
        colaboradorId: f.colaboradorId, objetivo: f.objetivo, areaInteresse: f.areaInteresse,
        nivel: f.nivel || null, perfil: f.usarPerfil ? { colaboradorId: f.colaboradorId, ...f.perfil } : null,
      },
    })
  } catch (e) {
    erro.value = e.message
  } finally {
    carregando.value = false
  }
}
async function carregarDocumentos() {
  try { documentos.value = await api('/api/ia/v1/documentos') } catch { documentos.value = [] }
}
async function indexar() {
  try {
    await api('/api/ia/v1/documentos', { method: 'POST', body: novoDoc.value })
    carregarDocumentos()
  } catch (e) {
    erro.value = e.message
  }
}
onMounted(carregarDocumentos)
</script>

<template>
  <section class="cartao">
    <h2>Recomendação de cursos com RAG <span class="autor">RF03 — Leonardo</span></h2>
    <p class="legenda">Retrieval: busca vetorial (Spring AI VectorStore) no catálogo e nas políticas. Seleção: regra de progressão de nível. Generation: LLM via Spring AI ChatClient, citando as fontes [n].</p>
    <div class="grade">
      <div><label>Colaborador (id)</label><input v-model.number="form.colaboradorId" type="number" :disabled="!temPapel('GESTOR','ADMIN')" /></div>
      <div><label>Nível</label>
        <select v-model="form.nivel" :disabled="form.usarPerfil">
          <option value="">(não informado)</option><option>INICIANTE</option><option>INTERMEDIARIO</option><option>AVANCADO</option><option>ESPECIALISTA</option>
        </select></div>
      <div><label>Área de interesse</label><input v-model="form.areaInteresse" /></div>
      <div><label>Classificar nível com ML?</label>
        <select v-model="form.usarPerfil"><option :value="false">Não</option><option :value="true">Sim (usa ml-service)</option></select></div>
    </div>
    <div style="margin-top:10px"><label>Objetivo de aprendizagem</label><textarea v-model="form.objetivo"></textarea></div>
    <div v-if="form.usarPerfil" class="grade" style="margin-top:10px">
      <div><label>Nota técnica</label><input v-model.number="form.perfil.notaTecnica" type="number" min="0" max="10" step="0.1" /></div>
      <div><label>Nota comportamental</label><input v-model.number="form.perfil.notaComportamental" type="number" min="0" max="10" step="0.1" /></div>
      <div><label>Horas de treinamento</label><input v-model.number="form.perfil.horasTreinamento" type="number" min="0" /></div>
      <div><label>Anos de experiência</label><input v-model.number="form.perfil.anosExperiencia" type="number" min="0" /></div>
      <div><label>Cursos concluídos</label><input v-model.number="form.perfil.cursosConcluidos" type="number" min="0" /></div>
    </div>
    <div class="linha-acoes"><button :disabled="carregando" @click="recomendar">{{ carregando ? 'Consultando documentos e LLM…' : 'Recomendar cursos' }}</button></div>
    <div v-if="erro" class="mensagem erro">{{ erro }}</div>

    <template v-if="resultado">
      <p class="legenda" style="margin-top:14px">Nível considerado: <strong>{{ resultado.nivel }}</strong> ({{ resultado.origemNivel }}) · gerado por: {{ resultado.geradoPor }}</p>
      <div v-for="a in resultado.avisos" :key="a" class="mensagem alerta">{{ a }}</div>
      <div class="grade" style="margin-top:10px">
        <div v-for="c in resultado.cursos" :key="c.codigo" class="curso">
          <strong>{{ c.codigo }} — {{ c.titulo }}</strong>
          <span class="selo info">{{ c.nivel }}</span> <span class="selo">{{ c.cargaHoraria }}</span> <span class="selo">fonte [{{ c.fonte }}]</span>
          <p class="legenda" style="margin:8px 0 0">{{ c.motivo }}</p>
        </div>
      </div>
      <h3>Justificativa</h3>
      <div class="justificativa">{{ resultado.justificativa }}</div>
      <h3>Fontes recuperadas (documentos institucionais)</h3>
      <table>
        <thead><tr><th>#</th><th>Documento › seção</th><th>Similaridade</th><th>Trecho</th></tr></thead>
        <tbody>
          <tr v-for="f in resultado.fontes" :key="f.indice">
            <td>[{{ f.indice }}]</td><td>{{ f.documento }} › {{ f.secao }}</td><td>{{ f.score }}</td><td class="legenda">{{ f.trecho }}</td>
          </tr>
        </tbody>
      </table>
    </template>
  </section>

  <section class="cartao">
    <h2>Base de conhecimento do RAG</h2>
    <table>
      <thead><tr><th>Documento</th><th>Título</th><th>Trechos</th><th>Origem</th></tr></thead>
      <tbody><tr v-for="d in documentos" :key="d.documento"><td>{{ d.documento }}</td><td>{{ d.titulo }}</td><td>{{ d.secoes }}</td><td>{{ d.origem }}</td></tr></tbody>
    </table>
    <template v-if="temPapel('GESTOR', 'ADMIN')">
      <h3>Indexar novo documento (Markdown, seções "## ")</h3>
      <div class="grade"><div><label>Nome</label><input v-model="novoDoc.nome" /></div></div>
      <div style="margin-top:8px"><textarea v-model="novoDoc.conteudo"></textarea></div>
      <div class="linha-acoes"><button class="secundario" @click="indexar">Indexar</button></div>
    </template>
  </section>
</template>
