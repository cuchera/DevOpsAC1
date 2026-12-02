# TrilhaIA — Plataforma Inteligente de Formação Corporativa

> **Avaliação Final (AF) — DevOps e QA · Estudo de Caso 1 · Facens**
> Extensão da aplicação da AC1/AC2 (Educação Continuada Gamificada) com **Spring Boot, Spring AI, FastAPI, RabbitMQ e API Gateway**.
> Data da apresentação: **__/12/2026**

| Integrante (nome completo) | RA | Requisitos implementados | Branch |
|---|---|---|---|
| Gabriel _(sobrenome)_ | _RA_ | **RF02** Classificação por ML · **RNF01** Desempenho da classificação | `feature/gabriel-rf02-rnf01` |
| Leonardo de Arruda Macedo | _RA_ | **RF03** Recomendação com RAG · **RNF04** Evolução independente da IA | `feature/leonardo-base-rf03-rnf04` |
| Ariane Rosetti | _RA_ | **RF05** Acompanhamento de treinamentos · **RNF02** Aceitar solicitações com ML indisponível | `feature/ariane-rf05-rnf02` |
| Luiz _(sobrenome)_ | _RA_ | **RF04** Agentes de IA com autorização · **RNF03** Proteção de dados e acesso dos agentes | `feature/luiz-rf04-rnf03` |

**Tech lead (aprova os pull requests para a `main`):** Leonardo de Arruda Macedo · o PR do próprio tech lead é aprovado por outro integrante (o GitHub não deixa o autor aprovar o próprio PR).

---

## Sumário

1. [O problema](#1-o-problema)
2. [Requisitos e divisão da equipe](#2-requisitos-e-divisão-da-equipe)
3. [Como executar](#3-como-executar)
4. [Arquitetura C4](#4-arquitetura-c4)
5. [Serviços e módulos implementados](#5-serviços-e-módulos-implementados)
6. [Microsserviços e API Gateway](#6-microsserviços-e-api-gateway)
7. [Arquitetura hexagonal](#7-arquitetura-hexagonal)
8. [Comunicação síncrona e assíncrona](#8-comunicação-síncrona-e-assíncrona)
9. [ASRs e ADRs](#9-asrs-e-adrs)
10. [Roteiro de demonstração por requisito](#10-roteiro-de-demonstração-por-requisito)
11. [Limitações](#11-limitações)
12. [Considerações finais](#12-considerações-finais)
13. [Fluxo de trabalho no Git](#13-fluxo-de-trabalho-no-git)

---

## 1. O problema

Uma empresa de educação corporativa quer uma plataforma que permita a colaboradores **avaliar competências**, **receber recomendações personalizadas de cursos** e **acompanhar sua evolução**. A proposta técnica combina Spring Boot (negócio), Python (Machine Learning), RabbitMQ (mensageria), REST, **RAG** sobre documentos institucionais e **agentes de IA** que coordenam orientação e acompanhamento.

Restrições que guiam a arquitetura:

- equipe **reduzida**, que precisa evitar complexidade operacional;
- crescimento previsto de usuários e necessidade de **evolução independente** dos componentes de IA;
- dados pessoais que precisam ser protegidos, inclusive do acesso dos agentes.

A AC1/AC2 já entregou o **core** (monólito modular em Spring Boot com cadastro e consulta de alunos/colaboradores, TDD/BDD, Docker, observabilidade). A AF estende a aplicação com os requisitos de IA.

## 2. Requisitos e divisão da equipe

Cada integrante implementou **2 requisitos inéditos** (não realizados na AC1/AC2). O RF01 (cadastro e consulta) é a base herdada do core da AC1, agora exposta pelo gateway; o RNF05 (custo compatível com equipe reduzida) é uma restrição transversal, atendida pela decisão arquitetural do ADR-007.

| ID | Requisito (AF) | Responsável | Onde está no código | Como é atendido |
|---|---|---|---|---|
| **RF02** | Classificar o nível de competência com ML | Gabriel | `ml-service/app/` (`domain/competencia.py`, `application/classificador.py`, `api/routes.py`) | Modelo scikit-learn (Random Forest) treinado e versionado; `POST /api/ml/v1/classificacoes` |
| **RNF01** | 95% das classificações em até 2 s com 300 usuários | Gabriel | `application/classificador.py`, `adapters/model_registry.py`, `ml-service/Dockerfile`, `loadtest/classificacao.js` | Modelo em memória, cache LRU, 2 workers uvicorn, rota direta no gateway, teste k6 com limiar `p(95)<2000` |
| **RF03** | Recomendar cursos com RAG sobre documentos institucionais | Leonardo | `ai-orchestrator/.../rag/` | Spring AI `VectorStore` + `EmbeddingModel` + `ChatClient`; recuperação → regras da política → geração com citações `[n]` |
| **RNF04** | Evolução independente da IA sem afetar cadastro/consulta | Leonardo | `api-gateway/.../roteamento/`, `compartilhado/llm/GeradorTextoPort.java` | Serviços de IA com deploy próprio; circuit breaker e fallback **por rota**; LLM atrás de porta (troca de provedor só no adapter) |
| **RF05** | Acompanhar o andamento das solicitações de treinamento | Ariane | `ai-orchestrator/.../treinamento/`, `ml-service/app/adapters/rabbitmq_worker.py` | Solicitação com status, progresso e linha do tempo; ml-service publica eventos de status |
| **RNF02** | Aceitar solicitações de treinamento com o ML indisponível | Ariane | `TreinamentoService`, `RabbitTreinamentoConfig`, `ReenvioPendentesScheduler` | Persistência antes da integração (HTTP 202), fila durável com DLQ, publisher confirms e outbox de reenvio |
| **RF04** | Agentes de IA coordenam orientação e acompanhamento com autorização do usuário | Luiz | `ai-orchestrator/.../agente/` | Coordenador + 2 agentes especialistas; plano proposto → usuário autoriza ações → execução de **Spring AI Tools** |
| **RNF03** | Proteger dados pessoais e controlar o acesso dos agentes | Luiz | `api-gateway/.../seguranca/`, `ai-orchestrator/.../seguranca/` | JWT no gateway, propagação de identidade com token interno, política de ferramentas *deny by default*, mascaramento antes do LLM, auditoria |

## 3. Como executar

Pré-requisito: Docker Desktop (recomendado ≥ 8 GB de RAM para o Docker).

```bash
docker compose up --build
```

| Endereço | O que é |
|---|---|
| http://localhost:5173 | **Front-end** (Vue 3) |
| http://localhost:8080 | **API Gateway** (único ponto de entrada da API) · `GET /status` mostra a saúde de cada serviço |
| http://localhost:15672 | Painel do RabbitMQ (guest / guest) |
| http://localhost:8082/swagger-ui.html | Swagger do ai-orchestrator (chamadas diretas são recusadas sem o token interno, ver RNF03) |
| http://localhost:8002/docs | Swagger do ml-service |
| http://localhost:8081 | Core da AC1 (front legado + Swagger) |
| http://localhost:3000 / :9090 | Grafana / Prometheus |

**Usuários de demonstração** (login no front ou `POST /auth/login`):

| Usuário | Senha | Papel | Observação |
|---|---|---|---|
| `ana` | `ana123` | COLABORADOR | vinculada ao colaborador **id 1**, só acessa os próprios dados |
| `gestor` | `gestor123` | GESTOR | cadastra colaboradores, solicita treinamentos, agenda checkpoints |
| `admin` | `admin123` | ADMIN + GESTOR | acesso total e auditoria |

> **LLM opcional:** por padrão o Spring AI roda sem servidor de LLM (`LLM_ENABLED=false`): RAG, agentes e tools funcionam e a justificativa é gerada **por regras** (fallback). Para ligar o LLM local: `LLM_ENABLED=true docker compose --profile llm up --build` (baixa a imagem do Ollama e o modelo `qwen2.5:0.5b`).

Teste de carga do RNF01 (com a aplicação no ar, em outro terminal):

```bash
docker compose --profile carga run --rm k6
```

## 4. Arquitetura C4

### 4.1 Nível 1 — Contexto

```mermaid
flowchart TB
    COL(["👤 Colaborador<br/>avalia competências, recebe recomendações<br/>e autoriza ações dos agentes"])
    GES(["👤 Gestor / RH<br/>cadastra colaboradores, solicita treinamento<br/>de modelos e acompanha a equipe"])
    ADM(["👤 Administrador<br/>gerencia documentos institucionais e auditoria"])

    SIS["🎓 TrilhaIA<br/>Plataforma inteligente de formação corporativa"]

    DOC[("📄 Documentos institucionais<br/>catálogo, políticas de trilha, PDI, LGPD")]
    LLM["🧠 Provedor de LLM<br/>(Ollama local; trocável por OpenAI/Bedrock)"]

    COL -->|"HTTPS"| SIS
    GES -->|"HTTPS"| SIS
    ADM -->|"HTTPS"| SIS
    SIS -->|"indexa e consulta (RAG)"| DOC
    SIS -->|"gera texto (Spring AI)"| LLM
```

### 4.2 Nível 2 — Contêineres

O diagrama mostra os **limites de implantação**: cada caixa é uma imagem Docker com deploy próprio; todas sobem com um único `docker compose up --build`.

```mermaid
flowchart TB
    U(["👤 Usuários<br/>(navegador)"])

    subgraph LIMITE["Limite de implantação — Docker Compose (rede trilhaia)"]
        FE["<b>frontend</b><br/>Vue 3 + Vite servido por Nginx<br/>:5173"]
        GW["<b>api-gateway</b><br/>Spring Cloud Gateway<br/>JWT · roteamento · circuit breaker<br/>:8080"]

        subgraph NEGOCIO["Núcleo de negócio — monólito modular (AC1)"]
            CORE["<b>core (app)</b><br/>Spring Boot 4 · Java 17<br/>cadastro e consulta (RF01)<br/>:8081"]
        end

        subgraph IA["Componentes de IA — evolução independente (RNF04)"]
            ORQ["<b>ai-orchestrator</b><br/>Spring Boot 3.5 + Spring AI<br/>RAG (RF03) · Agentes (RF04)<br/>Treinamento (RF05/RNF02) · Segurança (RNF03)<br/>:8082"]
            ML["<b>ml-service</b><br/>Python · FastAPI · scikit-learn<br/>classificação (RF02/RNF01)<br/>worker de treinamento<br/>:8002"]
            OLL["<b>ollama</b><br/>LLM local qwen2.5:0.5b<br/>:11434"]
        end

        MQ[["<b>rabbitmq</b><br/>filas duráveis + DLQ<br/>:5672 / :15672"]]
        PG[("<b>postgres</b><br/>schema public: core<br/>schema ia: orquestrador")]
        VS[("VectorStore em memória<br/>(SimpleVectorStore)")]
        MOD[("volume ml_models<br/>modelos versionados")]
        OBS["prometheus + grafana<br/>(AC2)"]
    end

    U -->|"HTTPS"| FE
    FE -->|"REST /api, /auth (proxy Nginx)"| GW
    GW -->|"REST /api/core/**"| CORE
    GW -->|"REST /api/ml/** (síncrono)"| ML
    GW -->|"REST /api/ia/** + identidade + token interno"| ORQ
    CORE -->|"JPA"| PG
    ORQ -->|"JPA"| PG
    ORQ --- VS
    ORQ -->|"REST: classificar (síncrono)"| ML
    ORQ -->|"REST: consultar colaborador"| CORE
    ORQ -->|"HTTP: chat (Spring AI)"| OLL
    ORQ -->|"AMQP publica: treinamento.solicitado"| MQ
    MQ -->|"AMQP consome"| ML
    ML -->|"AMQP publica: treinamento.status"| MQ
    MQ -->|"AMQP consome"| ORQ
    ML --- MOD
    OBS -.->|"scrape /metrics"| GW
    OBS -.-> ORQ
    OBS -.-> ML
    OBS -.-> CORE
```

| Contêiner | Tecnologia | Responsabilidade | Dados |
|---|---|---|---|
| frontend | Vue 3, Vite, Nginx | Interface e proxy de mesma origem para a API | — |
| api-gateway | Spring Cloud Gateway, Spring Security, Resilience4j | Entrada única, autenticação JWT, autorização por papel, roteamento, circuit breaker | — |
| core (app) | Spring Boot 4, JPA | Cadastro e consulta (monólito modular da AC1) | PostgreSQL `public` |
| ai-orchestrator | Spring Boot 3.5, **Spring AI 1.0**, Spring AMQP | RAG, agentes, solicitações de treinamento, política de acesso, auditoria | PostgreSQL `ia`, VectorStore |
| ml-service | **FastAPI**, scikit-learn, aio-pika | Classificação síncrona e treinamento assíncrono | volume `ml_models` |
| rabbitmq | RabbitMQ 3.13 | Desacoplamento e retenção de solicitações | filas duráveis |
| ollama | Ollama | Servir o LLM local usado pelo Spring AI | volume `ollama_data` |

### 4.3 Nível 3 — Componentes

#### ai-orchestrator (Spring AI)

```mermaid
flowchart LR
    GW["api-gateway"] -->|"REST + X-Internal-Token + X-User-*"| F

    subgraph ORQ["ai-orchestrator"]
        F["GatewayAuthFilter<br/>+ UsuarioAutenticado<br/>(seguranca · RNF03)"]

        subgraph RAG["Módulo rag (RF03)"]
            RC["RecomendacaoController<br/>DocumentoController"] --> RS["RecomendacaoCursosService<br/>«RecomendarCursosUseCase»"]
            RS --> BP["«BaseConhecimentoPort»"]
            BP -. implementa .- VA["VectorStoreBaseConhecimentoAdapter<br/>SimpleVectorStore + LocalHashingEmbeddingModel"]
        end

        subgraph AG["Módulo agente (RF04)"]
            AC["AgenteController"] --> CO["CoordenadorAgentesService"]
            CO --> A1["AgenteAcompanhamento"]
            CO --> A2["AgenteOrientador"]
            CO --> CF["CatalogoFerramentas<br/>(Spring AI ToolCallbacks)"]
            CF --> FT["FerramentasOrientacao @Tool"]
            CO --> PP["«PlanoOrientacaoRepositoryPort»"]
        end

        subgraph TR["Módulo treinamento (RF05 / RNF02)"]
            TC["TreinamentoController"] --> TS["TreinamentoService"]
            SL["StatusTreinamentoListener<br/>@RabbitListener"] --> TS
            SC["ReenvioPendentesScheduler<br/>(outbox)"] --> TS
            TS --> PUB["«PublicadorSolicitacaoPort»"]
            PUB -. implementa .- RP["RabbitPublicadorSolicitacao<br/>publisher confirms"]
            TS --> TRP["«SolicitacaoTreinamentoRepositoryPort»"]
        end

        subgraph SEG["Módulo seguranca (RNF03)"]
            POL["PoliticaAcessoFerramentas"]
            MAS["MascaradorDadosPessoais"]
            AUD["AuditoriaService"]
        end

        subgraph COMP["compartilhado"]
            LLM["«GeradorTextoPort»<br/>SpringAiGeradorTextoAdapter (ChatClient)"]
            MLP["«ClassificadorCompetenciaPort»<br/>MlServiceRestAdapter"]
            CORE["CorePlataformaRestAdapter"]
        end

        F --> RC
        F --> AC
        F --> TC
        RS --> LLM
        RS --> MLP
        RS --> MAS
        CO --> POL
        CO --> MAS
        CO --> AUD
        CO --> LLM
        FT --> CORE
        FT --> MLP
        FT --> RS
    end

    LLM -->|HTTP| OLL["ollama"]
    MLP -->|REST| MLS["ml-service"]
    CORE -->|REST| CR["core"]
    RP -->|AMQP| MQ[["rabbitmq"]]
    MQ -->|AMQP| SL
```

#### ml-service (FastAPI)

```mermaid
flowchart LR
    subgraph MLS["ml-service"]
        R["api/routes.py<br/>POST /api/v1/classificacoes<br/>GET /api/v1/modelo"] --> C["application/classificador.py<br/>ClassificadorCompetencias + CacheLRU"]
        W["adapters/rabbitmq_worker.py<br/>TreinamentoWorker (aio-pika)"] --> T["application/treinador.py<br/>treinar()"]
        C --> REG["adapters/model_registry.py<br/>ModelRegistry (versões + ponteiro ativo)"]
        T --> REG
        C --> D["domain/competencia.py<br/>PerfilCompetencia · níveis · regra de rótulo"]
        T --> D
    end
    GW["api-gateway"] -->|REST| R
    ORQ["ai-orchestrator"] -->|REST| R
    MQ[["rabbitmq"]] -->|"ml.treinamento.solicitacoes"| W
    W -->|"treinamento.status"| MQ
    REG --- VOL[("volume /models")]
```

#### api-gateway

```mermaid
flowchart LR
    REQ["Requisição"] --> SEC["SegurancaConfig<br/>valida JWT · regras por papel"]
    SEC --> AUTH["AuthController<br/>/auth/login · /auth/me"]
    SEC --> PROP["PropagacaoIdentidadeFilter<br/>remove X-User-* do cliente<br/>injeta identidade + token interno"]
    PROP --> ROT["RotasConfig<br/>rewritePath + circuit breaker por rota"]
    ROT -->|"/api/core/**"| CORE["core"]
    ROT -->|"/api/ml/**"| ML["ml-service"]
    ROT -->|"/api/ia/**"| IA["ai-orchestrator"]
    ROT -.->|"circuito aberto / falha"| FB["FallbackController<br/>503 degradado"]
    ST["StatusController /status"] -.-> CORE & ML & IA
```

### 4.4 Nível 4 — Código

Exemplo do módulo **treinamento** (RF05/RNF02): o domínio não conhece Spring, JPA nem RabbitMQ.

```mermaid
classDiagram
    direction LR
    class SolicitacaoTreinamento {
        -UUID id
        -StatusTreinamento status
        -int progresso
        -List~EventoStatus~ historico
        +nova(algoritmo, amostras, ativar, descricao, solicitante) SolicitacaoTreinamento
        +marcarNaFila()
        +reverterParaPendente(motivo)
        +aplicarAtualizacao(status, progresso, msg, versao, acuracia, quando) boolean
    }
    class StatusTreinamento {
        <<enumeration>>
        PENDENTE_ENVIO
        NA_FILA
        EM_PROCESSAMENTO
        CONCLUIDA
        FALHOU
    }
    class TreinamentoService {
        +solicitar(...) SolicitacaoTreinamento
        +tentarPublicar(s)
        +reenviarPendentes()
        +atualizarStatus(...)
    }
    class SolicitacaoTreinamentoRepositoryPort {
        <<interface>>
    }
    class PublicadorSolicitacaoPort {
        <<interface>>
        +publicar(s)
    }
    class SolicitacaoTreinamentoPersistenceAdapter
    class RabbitPublicadorSolicitacao
    class TreinamentoController
    class StatusTreinamentoListener
    class ReenvioPendentesScheduler

    SolicitacaoTreinamento --> StatusTreinamento
    TreinamentoService --> SolicitacaoTreinamento
    TreinamentoService --> SolicitacaoTreinamentoRepositoryPort
    TreinamentoService --> PublicadorSolicitacaoPort
    SolicitacaoTreinamentoPersistenceAdapter ..|> SolicitacaoTreinamentoRepositoryPort
    RabbitPublicadorSolicitacao ..|> PublicadorSolicitacaoPort
    TreinamentoController --> TreinamentoService
    StatusTreinamentoListener --> TreinamentoService
    ReenvioPendentesScheduler --> TreinamentoService
```

Trecho central do RNF02 (`TreinamentoService`):

```java
public SolicitacaoTreinamento solicitar(...) {
    SolicitacaoTreinamento solicitacao = SolicitacaoTreinamento.nova(...);
    repositorio.salvar(solicitacao);   // 1. aceite garantido: persistido antes de integrar
    tentarPublicar(solicitacao);       // 2. fila durável; se o broker falhar → PENDENTE_ENVIO (outbox)
    return repositorio.buscarPorId(solicitacao.getId()).orElse(solicitacao);
}
```

## 5. Serviços e módulos implementados

### ml-service — Gabriel (RF02, RNF01) e Ariane (worker do RF05/RNF02)
- **Domínio** (`competencia.py`): 5 features de avaliação, 4 níveis e a regra de negócio que rotula a base sintética de treinamento.
- **Classificação** (`classificador.py`): `predict_proba` do modelo ativo, nível + confiança + probabilidades; **cache LRU** por perfil arredondado e versão do modelo.
- **Registro de modelos** (`model_registry.py`): `modelo-vN.joblib` + ponteiro `ativo.json` com troca atômica; os workers recarregam o modelo quando o ponteiro muda (**troca a quente**).
- **Worker de treinamento** (`rabbitmq_worker.py`): consome `ml.treinamento.solicitacoes` (prefetch 1), treina em thread separada e publica `EM_PROCESSAMENTO 10→95%`, `CONCLUIDA` ou `FALHOU`; mensagens malformadas vão para a DLQ.
- Testes: `ml-service/tests/test_ml_service.py` (pytest).

### ai-orchestrator — Spring Boot + Spring AI
- **rag** (Leonardo — RF03): documentos em `resources/documentos/*.md` são divididos por seção (`DocumentoMarkdownParser`), vetorizados pelo `LocalHashingEmbeddingModel` (implementação de `EmbeddingModel` do Spring AI) e guardados no `SimpleVectorStore`. O caso de uso define o nível (informado ou via ml-service), recupera trechos, aplica a política de trilhas (mesmo nível ou um acima, máx. 3 cursos) e pede ao `ChatClient` uma justificativa citando as fontes `[n]`. Gestores podem indexar novos documentos em tempo de execução.
- **agente** (Luiz — RF04): `CoordenadorAgentesService` reúne propostas do `AgenteAcompanhamento` (perfil, classificação, checkpoint em 30 dias) e do `AgenteOrientador` (trilha via RAG, registro do PDI). O plano fica `AGUARDANDO_AUTORIZACAO`; o usuário autoriza todas, algumas ou nenhuma ação. As ações são **Spring AI Tools** (`@Tool`), executadas por `ToolCallback`, com encadeamento (o nível classificado alimenta a recomendação).
- **treinamento** (Ariane — RF05/RNF02): agregado com máquina de estados, linha do tempo, idempotência; publicação com *publisher confirms*; listener de status; agendador de reenvio (outbox).
- **seguranca** (Luiz — RNF03): filtro que exige o token interno do gateway, `UsuarioAutenticado` (dono do dado × gestor), `PoliticaAcessoFerramentas` (*deny by default* + papel + dono do dado), `MascaradorDadosPessoais` (nome, e-mail, CPF, telefone) e `AuditoriaService`.
- Testes unitários de domínio em `ai-orchestrator/src/test`.

### api-gateway — Leonardo (RNF04) e Luiz (RNF03)
- Rotas `/api/core`, `/api/ml`, `/api/ia` com `rewritePath`, **circuit breaker por rota** (Resilience4j) e `FallbackController` (503 com mensagem degradada).
- `/auth/login` emite JWT HS256 com `roles` e `colaboradorId`; `SegurancaConfig` valida o token e aplica regras por papel; `PropagacaoIdentidadeFilter` impede *spoofing* de cabeçalhos.
- `/status` agrega a saúde dos serviços (faixa de status do front).

### frontend
Vue 3 com uma aba por requisito (cada aba identifica o autor): Colaboradores (core), Classificação ML, Recomendações (RAG), Agentes de IA e Treinamento de modelos.

## 6. Microsserviços e API Gateway

**Decisão: arquitetura híbrida** (ver ADR-007). O case pede para escolher entre monólito modular (A) e microsserviços (B). Adotamos uma solução intermediária:

- o **core de negócio continua um monólito modular** (cadastro/consulta), porque é estável, transacional e a equipe é pequena;
- os **componentes de IA são serviços independentes** (`ai-orchestrator`, `ml-service`), porque têm ciclo de vida, tecnologia (Python × Java), perfil de carga e frequência de mudança diferentes do cadastro (RNF04).

Assim temos 4 serviços de aplicação e não 10+: obtemos deploy e escala independentes **onde importa**, sem o custo de operar dezenas de serviços (RNF05).

**Por que o API Gateway é necessário:**

| Responsabilidade | Sem gateway | Com gateway |
|---|---|---|
| Ponto de entrada | front conhece 3 endereços internos | um único endereço (`:8080`) |
| Autenticação | cada serviço valida tokens | JWT validado **uma vez**, identidade propagada |
| Isolamento de falhas | erro na IA trava a tela inteira | circuit breaker por rota: `/api/ia` cai, `/api/core` segue |
| Evolução | mudar a URL de um serviço exige mudar o front | a rota absorve a mudança (versão `/v1` no caminho) |

| Rota pública | Destino interno | Circuit breaker |
|---|---|---|
| `/api/core/**` | `core:8080/api/**` | `core` (timeout 5 s) |
| `/api/ml/**` | `ml-service:8000/api/**` | `ml` (timeout 5 s) |
| `/api/ia/**` | `ai-orchestrator:8082/api/**` | `ia` (timeout 90 s, por causa do LLM em CPU) |

## 7. Arquitetura hexagonal

Cada módulo do `ai-orchestrator` segue **Portas e Adaptadores**:

```
treinamento/
├── domain/                     ← regras puras (SolicitacaoTreinamento, StatusTreinamento)
├── application/
│   ├── TreinamentoService      ← casos de uso
│   └── port/out/               ← interfaces que o caso de uso PRECISA (repositório, publicador)
├── adapter/
│   ├── in/web                  ← REST (controller + DTOs)
│   ├── in/amqp                 ← @RabbitListener de status
│   ├── in/scheduler            ← reenvio periódico (outbox)
│   ├── out/persistence         ← JPA (entidades separadas do domínio + mapeamento)
│   └── out/amqp                ← RabbitTemplate
└── config/                     ← topologia RabbitMQ
```

**Regra de dependência:** `adapter → application → domain`. O domínio não importa Spring, JPA, Jackson nem RabbitMQ (ele foi compilado e testado isoladamente com `javac`). Consequências práticas:

- trocar `SimpleVectorStore` por PGVector, ou Ollama por OpenAI, muda **só o adapter** (`BaseConhecimentoPort`, `GeradorTextoPort`): é isso que viabiliza o RNF04;
- regras críticas (idempotência do status, política de acesso, progressão de nível) têm testes unitários sem subir contexto Spring.

O `ml-service` segue a mesma ideia em Python (`domain/`, `application/`, `adapters/`, `api/`). O core da AC1 já era um monólito modular com porta `AlunoPort` (ADR-001/002).

## 8. Comunicação síncrona e assíncrona

| Interação | Tipo | Protocolo | Justificativa |
|---|---|---|---|
| Front → Gateway → serviços | Síncrona | REST/HTTP | Usuário espera a resposta na tela |
| Classificação de competência (front/orquestrador → ml-service) | **Síncrona** | REST | Inferência leva milissegundos e o usuário precisa do nível na hora (RNF01: ≤ 2 s); timeout curto e circuit breaker tratam a falha |
| Recomendação RAG e criação/decisão de planos | Síncrona | REST | Resposta imediata e interativa; o LLM tem timeout e **fallback por regras** |
| Orquestrador → core (consultar colaborador) | Síncrona | REST | Leitura simples e rápida; o core não depende da IA |
| **Solicitação de treinamento** (orquestrador → ml-service) | **Assíncrona** | AMQP (RabbitMQ) | Treinar leva de segundos a horas; o usuário não deve esperar; **precisa ser aceita com o ML fora** (RNF02); fila durável desacopla produtor e consumidor |
| **Status do treinamento** (ml-service → orquestrador) | **Assíncrona** | AMQP | Eventos de progresso vão chegando; o orquestrador só atualiza o estado (RF05); o front consulta por *polling* |
| Mensagem inválida | Assíncrona | DLQ | Não trava a fila nem é reprocessada para sempre |

```mermaid
sequenceDiagram
    autonumber
    actor G as Gestor
    participant GW as api-gateway
    participant O as ai-orchestrator
    participant DB as PostgreSQL
    participant MQ as RabbitMQ
    participant ML as ml-service

    G->>GW: POST /api/ia/v1/treinamentos (JWT)
    GW->>O: POST /api/v1/treinamentos + identidade
    O->>DB: salva PENDENTE_ENVIO
    O->>MQ: publica treinamento.solicitado (confirm)
    alt broker fora
        O->>DB: volta para PENDENTE_ENVIO (scheduler reenvia a cada 5 s)
    else broker ok
        O->>DB: NA_FILA
    end
    O-->>G: 202 Accepted
    Note over MQ,ML: ml-service fora? a mensagem espera na fila durável (RNF02)
    MQ->>ML: entrega solicitação
    loop etapas do treinamento
        ML->>MQ: treinamento.status (EM_PROCESSAMENTO, %)
        MQ->>O: atualiza status e linha do tempo
    end
    ML->>MQ: CONCLUIDA (versão, acurácia)
    MQ->>O: CONCLUIDA
    G->>GW: GET /api/ia/v1/treinamentos/{id} (polling)
```

```mermaid
sequenceDiagram
    autonumber
    actor C as Colaborador
    participant O as ai-orchestrator (RAG)
    participant ML as ml-service
    participant VS as VectorStore
    participant LLM as Ollama (Spring AI)

    C->>O: objetivo + avaliação
    O->>ML: classificar (REST, ≤ 3 s)
    ML-->>O: nível AVANCADO
    O->>VS: similaritySearch(objetivo + nível)
    VS-->>O: trechos do catálogo e das políticas
    O->>O: aplica política (nível, máx. 3 cursos), mascara dados
    O->>LLM: prompt com CONTEXTO numerado [n]
    LLM-->>O: justificativa com citações
    O-->>C: cursos + justificativa + fontes
```

## 9. ASRs e ADRs

### Requisitos arquiteturalmente significativos

| ASR | Decisão que ele dirige |
|---|---|
| **RNF02** — aceitar treinamento com ML fora | **Integração**: RabbitMQ com fila durável, DLQ, publisher confirms e outbox; HTTP 202 |
| **RNF04** — evolução independente da IA | **Organização**: IA fora do core, em serviços com deploy próprio; gateway com circuit breaker por rota; portas para LLM e vector store |
| **RNF03** — proteção de dados e acesso dos agentes | **Segurança**: JWT no gateway, token interno entre serviços, política de ferramentas, mascaramento antes do LLM, auditoria |
| **RNF01** — 95% em até 2 s com 300 usuários | **Infraestrutura**: classificação síncrona sem LLM, modelo em memória, cache, múltiplos workers, teste de carga automatizado |

### ADR-007 — Arquitetura híbrida: core modular + serviços de IA independentes

| Campo | Registro |
|---|---|
| Status | Aceito |
| Contexto | Equipe reduzida (RNF05), crescimento previsto, IA que precisa evoluir sem afetar o cadastro (RNF04), stack mista Java/Python |
| Decisão | Manter o core como monólito modular e extrair **apenas** os componentes de IA (`ai-orchestrator`, `ml-service`), atrás de um API Gateway; RabbitMQ só onde há processamento longo |
| Justificativa | Modularidade e baixo acoplamento onde há mudança frequente; deploy e escala independentes para a IA; complexidade operacional bem menor que microsserviços completos |
| Consequência / trade-off | Mais contêineres e uma rede a operar; consistência eventual no fluxo de treinamento; banco PostgreSQL compartilhado (schemas separados) ainda acopla a infraestrutura |

### ADR-008 — Solicitações de treinamento por mensageria com outbox

| Campo | Registro |
|---|---|
| Contexto | Treinar é demorado e o RNF02 exige aceitar pedidos com o ML indisponível |
| Decisão | Persistir antes de integrar, publicar em fila durável com confirmação do broker e reenviar pendentes por agendador |
| Consequência | Resposta imediata (202) e nenhuma perda; em contrapartida, status eventual e necessidade de idempotência no consumo de eventos |

### ADR-009 — Gateway como ponto único de autenticação e isolamento de falhas

| Campo | Registro |
|---|---|
| Contexto | RNF03 (controle de acesso) e RNF04 (falha da IA não pode afetar cadastro) |
| Decisão | Spring Cloud Gateway valida JWT, propaga identidade com token interno e aplica circuit breaker por rota |
| Consequência | Segurança e resiliência centralizadas; o gateway vira ponto crítico (mitigável com réplicas) |

### ADR-010 — Spring AI com LLM local (Ollama) e degradação graciosa

| Campo | Registro |
|---|---|
| Contexto | Sem orçamento para API paga (RNF05) e com necessidade de rodar com um único comando |
| Decisão | `ChatClient` do Spring AI sobre Ollama (`qwen2.5:0.5b`), embedding local e `SimpleVectorStore`; o LLM fica atrás de `GeradorTextoPort`, com timeout e fallback por regras |
| Consequência | Custo zero e funcionamento offline; qualidade de texto inferior a modelos grandes, mas a recomendação continua fundamentada nos documentos recuperados |

> As decisões anteriores (ADR-001 a ADR-006, AC2) estão em [`docs/arquitetura/README.md`](docs/arquitetura/README.md).

## 10. Roteiro de demonstração por requisito

| Requisito | Como demonstrar |
|---|---|
| RF02 | Aba **Classificação ML** → preencher avaliação → nível, confiança, probabilidades e versão do modelo |
| RNF01 | Botão **Mini teste de carga** (p95 no navegador) e `docker compose --profile carga run --rm k6` (limiar `p(95)<2000` com 300 VUs) |
| RF03 | Aba **Recomendações (RAG)** → objetivo "microsserviços e mensageria" → cursos + justificativa com `[n]` + tabela de fontes; indexar um novo documento e repetir a consulta |
| RNF04 | `docker compose stop ai-orchestrator` → faixa de status mostra a IA `DOWN`, aba de IA recebe 503 do fallback, **aba Colaboradores continua cadastrando**; `docker compose start ai-orchestrator` |
| RF05 | Aba **Treinamento de modelos** (gestor) → solicitar → acompanhar NA_FILA → EM_PROCESSAMENTO (barra) → CONCLUIDA com versão e acurácia; a aba Classificação passa a usar o novo modelo |
| RNF02 | `docker compose stop ml-service` → solicitar treinamento → **202 e status NA_FILA**; ver a mensagem retida no painel do RabbitMQ → `docker compose start ml-service` → processamento automático. Bônus: `docker compose stop rabbitmq` → status PENDENTE_ENVIO → reenviado ao religar |
| RF04 | (Cadastre antes um colaborador como `gestor`; o primeiro recebe id 1, que é o da `ana`.) Aba **Agentes** → pedir plano → ver ações, ferramentas e dados acessados → desmarcar uma ação → autorizar → resultados das Tools e resumo do coordenador |
| RNF03 | Logar como `ana` e tentar plano para o colaborador 2 (403); ver `agendarCheckpoint` **bloqueada pela política** para colaboradora; chamar `http://localhost:8082/api/v1/treinamentos` direto (401 sem o token interno); auditoria como `gestor`; dados pessoais mascarados no prompt |

## 11. Limitações

- **Base de treinamento sintética:** o modelo aprende uma regra de negócio com ruído; em produção seria treinado com histórico real de avaliações e monitorado contra deriva.
- **Embedding lexical:** o `LocalHashingEmbeddingModel` captura sobreposição de termos, não semântica profunda; a troca por um modelo de embedding real é só a troca do bean.
- **VectorStore em memória:** documentos enviados em tempo de execução se perdem ao reiniciar (os institucionais são reindexados na subida). Próximo passo: PGVector.
- **LLM pequeno em CPU:** `qwen2.5:0.5b` é lento e às vezes impreciso; por isso há timeout, citações obrigatórias e fallback por regras. O planejamento dos agentes é determinístico e o LLM só redige o resumo.
- **Usuários de demonstração:** credenciais em configuração e segredo HS256 compartilhado; em produção, um IdP (Keycloak/Entra ID) com OAuth2/OIDC e chaves assimétricas.
- **Banco compartilhado:** core e orquestrador usam o mesmo PostgreSQL (schemas diferentes), um acoplamento de infraestrutura aceito por custo.
- **Outbox simplificado:** se o processo cair entre marcar `NA_FILA` e publicar, a solicitação precisa de intervenção; um outbox transacional completo (ou Debezium) resolveria.
- **Acompanhamento por polling:** o front consulta a cada 2 s; WebSocket/SSE reduziria tráfego.
- **Gateway único:** sem réplicas, é ponto único de falha no ambiente local.

## 12. Considerações finais

A TrilhaIA mostra que é possível atender requisitos de IA (ML, RAG e agentes) **sem transformar tudo em microsserviços**. As decisões foram dirigidas pelos ASRs: mensageria só onde o processamento é longo e precisa sobreviver a falhas (RNF02), REST síncrono onde o usuário espera a resposta (RNF01), um gateway que concentra segurança e isola falhas (RNF03/RNF04), e arquitetura hexagonal para que provedores de IA possam ser trocados sem reescrever regras de negócio. Os principais próximos passos são PGVector, um IdP real, monitoramento de modelos e outbox transacional.

## 13. Fluxo de trabalho no Git

1. Cada integrante cria sua branch a partir da `main` (tabela no topo) e faz commits apenas dos seus requisitos.
2. Abre um **pull request** para a `main`, descrevendo os requisitos e como testar.
3. O **tech lead** revisa e aprova o merge.

Ordem de merge: 1º `feature/leonardo-base-rf03-rnf04` (base); depois as outras três, em qualquer ordem.

---

Histórico: [AC1 — TDD/BDD](docs/historico-AC1-README.md) · [AC2 — Architecture Lab (ADR-001 a 006)](docs/arquitetura/README.md)
