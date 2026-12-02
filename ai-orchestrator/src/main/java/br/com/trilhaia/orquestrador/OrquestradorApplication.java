package br.com.trilhaia.orquestrador;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * ai-orchestrator — serviço de IA da plataforma TrilhaIA.
 *
 * Módulos (cada um com arquitetura hexagonal: domain / application / adapter):
 *  - rag         → RF03  (Leonardo)  recomendação de cursos com RAG sobre documentos institucionais
 *  - agente      → RF04  (Luiz)      agentes de IA com autorização do usuário
 *  - treinamento → RF05 + RNF02 (Ariane) solicitações de treinamento assíncronas via RabbitMQ
 *  - seguranca   → RNF03 (Luiz)      identidade propagada pelo gateway, política de ferramentas, mascaramento, auditoria
 */
@SpringBootApplication
@EnableScheduling
public class OrquestradorApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrquestradorApplication.class, args);
    }
}
