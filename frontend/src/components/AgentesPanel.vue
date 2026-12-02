<script setup>
// RF04 + RNF03 — Luiz: agentes de IA coordenados, com autorização do usuário e controle de acesso
import { onMounted, ref } from 'vue'
import { api, sessao, temPapel } from '../api.js'

const form = ref({
  colaboradorId: sessao.usuario?.colaboradorId ?? 1,
  objetivo: 'Quero me desenvolver em IA generativa e agentes',
  nivel: '',
  incluirPerfil: true,
  perfil: { notaTecnica: 7.5, notaComportamental: 8, horasTreinamento: 80, anosExperiencia: 4, cursosConcluidos: 5 },
})
const plano = ref(null)
const marcadas = ref([])
const ferramentas = ref([])
const auditoria = ref([])
const carregando = ref(false)
const erro = ref('')
const corStatus = { PROPOSTA: 'info', EXECUTADA: 'ok', NAO_AUTORIZADA: '', BLOQUEADA_POLITICA: 'erro', FALHOU: 'alerta' }

async function proporPlano() {
  erro.value = ''
  carregando.value = true
  try {
    const f = form.value
    plano.value = await api('/api/ia/v1/agentes/planos', {
      method: 'POST',
      body: { colaboradorId: f.colaboradorId, objetivo: f.objetivo, nivel: f.nivel || null,
              perfil: f.incluirPerfil ? { colaboradorId: f.colaboradorId, ...f.perfil } : null },
    })
    marcadas.value = plano.value.acoes.map((a) => a.codigo)
  } catch (e) {
    erro.value = e.message
  } finally {
    carregando.value = false
  }
}
async function decidir(autorizado) {
  carregando.value = true
  try {
    plano.value = await api(`/api/ia/v1/agentes/planos/${plano.value.id}/decisao`, {
      method: 'POST', body: { autorizado, acoesAutorizadas: marcadas.value },
    })
    carregarAuditoria()
  } catch (e) {
    erro.value = e.message
  } finally {
    carregando.value = false
  }
}
async function carregarAuditoria() {
  if (!temPapel('GESTOR', 'ADMIN')) return
  try { auditoria.value = await api('/api/ia/v1/auditoria') } catch { auditoria.value = [] }
}
const formatar = (texto) => { try { return JSON.stringify(JSON.parse(texto), null, 2) } catch { return texto } }
onMounted(async () => {
  try { ferramentas.value = await api('/api/ia/v1/agentes/ferramentas') } catch { ferramentas.value = [] }
  carregarAuditoria()
})
</script>

<template>
  <section class="cartao">
    <h2>Agentes de orientação e acompanhamento <span class="autor">RF04 · RNF03 — Luiz</span></h2>
    <p class="legenda">O agente coordenador reúne propostas do AgenteAcompanhamento e do AgenteOrientador. Nada é executado sem sua autorização; cada ação ainda passa pela política de acesso a ferramentas e é auditada. Dados pessoais são mascarados antes de chegar ao LLM.</p>
    <div class="grade">
      <div><label>Colaborador (id)</label><input v-model.number="form.colaboradorId" type="number" /></div>
      <div><label>Nível (opcional)</label>
        <select v-model="form.nivel"><option value="">(classificar/sem nível)</option><option>INICIANTE</option><option>INTERMEDIARIO</option><option>AVANCADO</option><option>ESPECIALISTA</option></select></div>
      <div><label>Incluir avaliação para classificação ML</label>
        <select v-model="form.incluirPerfil"><option :value="true">Sim</option><option :value="false">Não</option></select></div>
    </div>
    <div style="margin-top:10px"><label>Objetivo</label><textarea v-model="form.objetivo"></textarea></div>
    <div class="linha-acoes"><button :disabled="carregando" @click="proporPlano">Pedir plano aos agentes</button></div>
    <div v-if="erro" class="mensagem erro">{{ erro }}</div>
  </section>

  <section v-if="plano" class="cartao">
    <h2>Plano {{ plano.status === 'AGUARDANDO_AUTORIZACAO' ? 'proposto' : 'decidido' }}
      <span :class="['selo', plano.status === 'EXECUTADO' ? 'ok' : plano.status === 'REJEITADO' ? 'erro' : 'alerta']">{{ plano.status }}</span></h2>
    <p class="legenda">{{ plano.id }} · solicitado por {{ plano.solicitanteId }}</p>
    <div v-for="a in plano.acoes" :key="a.codigo" :class="['acao', { bloqueada: a.avisoPolitica }]">
      <div style="display:flex;gap:10px;align-items:flex-start">
        <input v-if="plano.status === 'AGUARDANDO_AUTORIZACAO'" v-model="marcadas" type="checkbox" :value="a.codigo" style="width:auto;margin-top:4px" />
        <div style="flex:1">
          <strong>{{ a.codigo }} · {{ a.descricao }}</strong>
          <div class="linha-acoes" style="margin-top:6px">
            <span class="selo">{{ a.agente }}</span><span class="selo info">tool: {{ a.ferramenta }}</span>
            <span :class="['selo', a.natureza === 'ESCRITA' ? 'alerta' : '']">{{ a.natureza }}</span>
            <span :class="['selo', corStatus[a.status]]">{{ a.status }}</span>
          </div>
          <p class="legenda" style="margin:6px 0 0">Dados acessados: {{ a.dadosAcessados }}</p>
          <p v-if="a.avisoPolitica && plano.status === 'AGUARDANDO_AUTORIZACAO'" class="mensagem erro" style="margin-top:6px">Será bloqueada pela política: {{ a.avisoPolitica }}</p>
          <div v-if="a.resultado && a.status !== 'NAO_AUTORIZADA'" class="mono" style="margin-top:6px">{{ formatar(a.resultado) }}</div>
        </div>
      </div>
    </div>
    <div v-if="plano.status === 'AGUARDANDO_AUTORIZACAO'" class="linha-acoes">
      <button :disabled="carregando" @click="decidir(true)">Autorizar {{ marcadas.length }} ação(ões) selecionada(s)</button>
      <button class="perigo" :disabled="carregando" @click="decidir(false)">Rejeitar plano</button>
    </div>
    <template v-if="plano.resumo">
      <h3>Resumo do coordenador <span class="legenda">({{ plano.geradoPor }})</span></h3>
      <div class="justificativa">{{ plano.resumo }}</div>
    </template>
  </section>

  <section class="cartao">
    <div class="duas-colunas">
      <div>
        <h3>Ferramentas (Spring AI Tools) e papéis autorizados</h3>
        <table>
          <thead><tr><th>Ferramenta</th><th>Papéis</th></tr></thead>
          <tbody><tr v-for="f in ferramentas" :key="f.nome"><td><strong>{{ f.nome }}</strong><div class="legenda">{{ f.descricao }}</div></td><td>{{ f.papeisPermitidos.join(', ') }}</td></tr></tbody>
        </table>
      </div>
      <div v-if="temPapel('GESTOR', 'ADMIN')">
        <h3>Auditoria de acesso (RNF03) <button class="secundario" @click="carregarAuditoria">Atualizar</button></h3>
        <table>
          <thead><tr><th>Usuário</th><th>Ação</th><th>Decisão</th></tr></thead>
          <tbody><tr v-for="r in auditoria.slice(0, 15)" :key="r.id"><td>{{ r.usuarioId }}</td><td>{{ r.acao }}<div class="legenda">{{ r.recurso }}</div></td><td>{{ r.decisao }}</td></tr></tbody>
        </table>
      </div>
    </div>
  </section>
</template>
