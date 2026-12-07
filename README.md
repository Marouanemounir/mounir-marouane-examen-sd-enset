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

## Architecture

```mermaid
flowchart LR
    web[ebank-web :4200] --> gw[gateway-service :8888]
    gw --> ben[beneficiary-service :8081]
    gw --> trf[transfer-service :8082]
    gw --> bot[chat-bot-service :8083]
    bot -- MCP --> ben
    bot -- MCP --> trf
    ben <--> axon[(Axon Server)]
    trf <--> axon
    bot --> llm[[OpenAI]]
```

## Lancement

Prérequis : Java 21, Docker, Node 24 (pour le développement du frontend).
Créer un fichier `.env` à la racine (il n'est pas versionné) :

```properties
OPENAI_API_KEY=sk-...
```

### Avec Docker Compose

```bash
./mvnw -DskipTests package
docker compose up -d --build --wait
```

Puis ouvrir http://localhost:4200 (frontend), http://localhost:8761 (Eureka),
http://localhost:8024 (Axon Server).

### En local

1. `docker run -d -p 8024:8024 -p 8124:8124 -e AXONIQ_AXONSERVER_STANDALONE=true axoniq/axonserver`
2. Démarrer dans l'ordre : `discovery-service`, `config-service`, `beneficiary-service`,
   `transfer-service`, `chat-bot-service`, `gateway-service` (`java -jar target/*.jar` depuis
   le dossier de chaque module, pour que `../config-repo` et `../.env` soient trouvés).
3. `cd ebank-web && npm install && npx ng serve`

## Principaux endpoints (via la gateway :8888)

| Méthode | Chemin | Rôle |
|---------|--------|------|
| POST | `/commands/beneficiaries` | créer un bénéficiaire (RIB vérifié) |
| PUT / DELETE | `/commands/beneficiaries/{id}` | modifier / supprimer |
| GET | `/query/beneficiaries[/search?keyword=]` | lire la projection |
| POST | `/commands/transfers` | créer un virement (> 100 DH, solde suffisant) |
| PUT | `/commands/transfers/{id}/execute` \| `/reject` \| `/cancel` | changer l'état |
| GET | `/query/transfers[?status=]` | lire les virements |
| GET | `/commands/{beneficiaries\|transfers}/{id}/events` | historique de l'agrégat (Event Store) |
| POST | `/chat` | assistant conversationnel |

## Tests

```bash
./mvnw verify   # 7 tests BeneficiaryAggregate + 16 tests TransferAggregate
```
