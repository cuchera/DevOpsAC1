// RNF01 (Gabriel) — 95% das classificações em até 2 s com 300 usuários simultâneos.
// Execução (com a aplicação no ar):
//   docker compose --profile carga run --rm k6
// O teste passa pelo api-gateway (autenticação JWT + roteamento), como um usuário real.
import http from 'k6/http';
import { check, sleep } from 'k6';

const GATEWAY = __ENV.GATEWAY_URL || 'http://api-gateway:8080';

export const options = {
  scenarios: {
    usuarios_simultaneos: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: '20s', target: 300 },  // rampa até 300 usuários
        { duration: '60s', target: 300 },  // sustenta 300 usuários
        { duration: '10s', target: 0 },
      ],
    },
  },
  thresholds: {
    'http_req_duration{endpoint:classificacao}': ['p(95)<2000'], // critério do RNF01
    'checks': ['rate>0.99'],
  },
};

export function setup() {
  const res = http.post(`${GATEWAY}/auth/login`,
    JSON.stringify({ usuario: 'gestor', senha: 'gestor123' }),
    { headers: { 'Content-Type': 'application/json' } });
  return { token: res.json('accessToken') };
}

export default function (data) {
  const corpo = {
    colaboradorId: Math.ceil(Math.random() * 1000),
    notaTecnica: Math.round(Math.random() * 100) / 10,
    notaComportamental: Math.round(Math.random() * 100) / 10,
    horasTreinamento: Math.floor(Math.random() * 160),
    anosExperiencia: Math.floor(Math.random() * 15),
    cursosConcluidos: Math.floor(Math.random() * 12),
  };
  const res = http.post(`${GATEWAY}/api/ml/v1/classificacoes`, JSON.stringify(corpo), {
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${data.token}` },
    tags: { endpoint: 'classificacao' },
  });
  check(res, {
    'status 200': (r) => r.status === 200,
    'retornou nível': (r) => !!r.json('nivel'),
  });
  sleep(1); // tempo de "pensar" do usuário
}
