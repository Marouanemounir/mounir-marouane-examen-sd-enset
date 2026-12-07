# E-Bank POC — Bénéficiaires & Virements (CQRS / Event Sourcing)

Examen *Systèmes Distribués Agentiques* — ENSET Mohammedia — Pr. Mohamed YOUSSFI
Réalisé par : **Marouane MOUNIR**

Application web permettant aux clients d'une banque de gérer leurs **bénéficiaires** et leurs **virements**,
avec un **assistant conversationnel** connecté aux services métier via **MCP**.

## Stack

| Couche | Technologies |
|--------|--------------|
| Backend | Java 21, Spring Boot 3.5, Spring Cloud 2025.0 (Eureka, Gateway réactive, Config Server) |
| CQRS / ES | Axon Framework 4.10, Axon Server (broker + Event Store) |
| IA | Spring AI 1.1 (OpenAI), Model Context Protocol |
| Données | H2 (dev), PostgreSQL (Docker) |
| Frontend | Angular |
| DevOps | Docker, Docker Compose, GitHub Actions |

## Modules

| Module | Port | Rôle |
|--------|------|------|
| `config-service` | 9999 | Configuration centralisée |
| `discovery-service` | 8761 | Annuaire Eureka |
| `gateway-service` | 8888 | Spring Cloud Gateway (réactive) |
| `beneficiary-service` | 8081 | Gestion des bénéficiaires (CQRS + ES) |
| `transfer-service` | 8082 | Gestion des virements (CQRS + ES) |
| `chat-bot-service` | 8083 | Assistant IA, client MCP |
| `ebank-web` | 4200 | Frontend Angular |
| Axon Server | 8024 / 8124 | Broker de messages + Event Store |

Le rapport détaillé se trouve dans [`docs/rapport.md`](docs/rapport.md).
