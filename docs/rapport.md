# Rapport — Projet Systèmes Distribués Agentiques

**ENSET Mohammedia** — Pr. Mohamed YOUSSFI
**Étudiant :** Marouane MOUNIR
**Dépôt :** https://github.com/Marouanemounir/mounir-marouane-examen-sd-enset

---

## 1. Préparation et consignes

- Projet Maven multi-modules : un module par micro-service (`pom.xml` parent `ebank-cqrs-parent`).
- Commits réguliers (environ toutes les 15 minutes), un commit par étape logique.
- Versions retenues :

| Composant | Version |
|-----------|---------|
| Java | 21 |
| Spring Boot | 3.5.16 |
| Spring Cloud | 2025.0.3 |
| Axon Framework | 4.10.3 |
| Axon Server | 2026.1 (image Docker) |
| Spring AI | 1.1.8 |
| Angular | 22 |

---

## 2. Architecture technique et diagramme de classes

### 2.1 Reformulation du besoin

- Un client gère ses **bénéficiaires** (nom, prénom, RIB, type de personne physique ou morale).
  Un bénéficiaire n'est créé que si son **RIB est valide**.
- Un client émet des **virements** vers un bénéficiaire depuis un compte (RIB débité).
  Un virement n'est accepté que si le **montant est > 100 DH** et que le **solde du compte couvre le montant**.
- Un virement suit un **cycle de vie** : `PENDING → EXECUTED | REJECTED | CANCELED`.
- Toute modification d'état est un **événement** stocké dans l'Event Store (Event Sourcing) ;
  les lectures se font sur des **projections** séparées (CQRS).
- Un **chatbot** interroge la partie lecture des services via **MCP**.

### 2.2 Architecture technique

```mermaid
flowchart LR
    user([Client Web / Mobile]) --> web[ebank-web<br/>Angular :4200]
    web --> gw[gateway-service<br/>Spring Cloud Gateway :8888]

    subgraph tech[Services techniques]
        disc[discovery-service<br/>Eureka :8761]
        conf[config-service<br/>Config Server :9999]
    end

    subgraph ben[beneficiary-service :8081]
        bc[Command side<br/>Aggregate] --- bq[Query side<br/>Projection JPA]
    end
    subgraph trf[transfer-service :8082]
        tc[Command side<br/>Aggregate] --- tq[Query side<br/>Projection JPA]
    end
    bot[chat-bot-service :8083]

    gw -->|lb://| ben
    gw -->|lb://| trf
    gw -->|lb://| bot

    bc <-->|Commands / Events| axon[(Axon Server<br/>Broker + Event Store<br/>:8024 / :8124)]
    tc <-->|Commands / Events| axon
    axon -->|Events| bq
    axon -->|Events| tq
    bq --> db1[(DB beneficiaries)]
    tq --> db2[(DB transfers)]

    bot -->|MCP / SSE| bq
    bot -->|MCP / SSE| tq
    bot -->|HTTPS| llm[[OpenAI API]]

    ben -. register / config .-> disc
    trf -.-> disc
    bot -.-> disc
    gw -.-> disc
    ben -.-> conf
    trf -.-> conf
    bot -.-> conf
    gw -.-> conf
```

| Flèche | Protocole |
|--------|-----------|
| Angular → Gateway → services | HTTP REST (JSON) |
| Gateway → services | Découverte Eureka (`lb://SERVICE`) |
| Côté commande ↔ Axon Server | gRPC (Command Bus, Event Store) |
| Axon Server → projections | Event Bus (Tracking Event Processors) |
| Chatbot → services métier | MCP (transport SSE), outils en **lecture seule** |
| Chatbot → LLM | HTTPS (API OpenAI) |
| Services → Config / Eureka | HTTP |

### 2.3 Organisation interne d'un service CQRS (style du cours)

```
ma.enset.ebank.<service>
├── commands
│   ├── aggregates      # Aggregate Axon (@CommandHandler, @EventSourcingHandler)
│   ├── commands        # Commandes (records)
│   └── controllers     # REST : POST / PUT  → CommandGateway
├── events              # Événements (records)
├── enums
├── exceptions          # Exceptions métier
└── query
    ├── entities        # Entités JPA (projection)
    ├── repositories
    ├── handlers        # @EventHandler (projection) + @QueryHandler
    ├── queries         # Requêtes (records)
    ├── controllers     # REST : GET → QueryGateway
    └── mcp             # Outils MCP (@Tool) exposés au chatbot
```

### 2.4 Diagramme de classes global

```mermaid
classDiagram
    direction LR

    class Beneficiary {
        String id
        String firstName
        String lastName
        String rib
        PersonType type
    }
    class PersonType {
        <<enumeration>>
        PHYSICAL
        MORAL
    }
    class Transfer {
        String id
        String beneficiaryId
        String sourceRib
        BigDecimal amount
        String description
        Instant date
        TransferType type
        TransferStatus status
    }
    class TransferType {
        <<enumeration>>
        NORMAL
        INSTANT
    }
    class TransferStatus {
        <<enumeration>>
        PENDING
        EXECUTED
        REJECTED
        CANCELED
        +canTransitionTo(TransferStatus) boolean
    }
    Beneficiary --> PersonType
    Transfer --> TransferType
    Transfer --> TransferStatus
    Transfer "*" ..> "1" Beneficiary : beneficiaryId

    class BeneficiaryAggregate {
        <<Aggregate>>
        String beneficiaryId
        +handle(CreateBeneficiaryCommand)
        +handle(UpdateBeneficiaryCommand)
        -isRibValid(String) boolean
    }
    class TransferAggregate {
        <<Aggregate>>
        String transferId
        +handle(CreateTransferCommand)
        +handle(ChangeTransferStatusCommand)
        -checkBalance(String, BigDecimal) boolean
    }
    BeneficiaryAggregate ..> BeneficiaryCreatedEvent : apply
    BeneficiaryAggregate ..> BeneficiaryUpdatedEvent : apply
    TransferAggregate ..> TransferCreatedEvent : apply
    TransferAggregate ..> TransferStatusChangedEvent : apply

    class BeneficiaryEventHandler {
        <<Projection>>
        +on(BeneficiaryCreatedEvent)
        +on(BeneficiaryUpdatedEvent)
        +on(GetAllBeneficiariesQuery) List
    }
    class TransferEventHandler {
        <<Projection>>
        +on(TransferCreatedEvent)
        +on(TransferStatusChangedEvent)
        +on(GetAllTransfersQuery) List
    }
    BeneficiaryEventHandler --> Beneficiary : persist
    TransferEventHandler --> Transfer : persist
```

### 2.5 Machine à états d'un virement

```mermaid
stateDiagram-v2
    [*] --> PENDING : CreateTransferCommand<br/>(montant > 100, solde suffisant)
    PENDING --> EXECUTED : exécution
    PENDING --> REJECTED : rejet (contrôle banque)
    PENDING --> CANCELED : annulation par le client
    EXECUTED --> [*]
    REJECTED --> [*]
    CANCELED --> [*]
```

Les états `EXECUTED`, `REJECTED` et `CANCELED` sont **terminaux** : toute autre transition est refusée
par l'agrégat (`TransitionNotAllowedException`) et aucun événement n'est émis.

### 2.6 Ports

| Service | Port |
|---------|------|
| config-service | 9999 |
| discovery-service | 8761 |
| gateway-service | 8888 |
| beneficiary-service | 8081 |
| transfer-service | 8082 |
| chat-bot-service | 8083 |
| Axon Server (UI / gRPC) | 8024 / 8124 |
| ebank-web | 4200 |

---

## 3. Service de gestion des bénéficiaires (CQRS + Event Sourcing)

### 3.1 Côté commande (écriture)

| Élément | Classe |
|---------|--------|
| Commandes | `CreateBeneficiaryCommand`, `UpdateBeneficiaryCommand`, `DeleteBeneficiaryCommand` |
| Événements | `BeneficiaryCreatedEvent`, `BeneficiaryUpdatedEvent`, `BeneficiaryDeletedEvent` |
| Agrégat | `BeneficiaryAggregate` (`@Aggregate`, `@AggregateIdentifier`) |
| API REST | `POST /commands/beneficiaries`, `PUT /commands/beneficiaries/{id}`, `DELETE /commands/beneficiaries/{id}`, `GET /commands/beneficiaries/{id}/events` |

L'agrégat ne modifie **jamais** son état dans un `@CommandHandler` : il vérifie les règles métier puis
publie un événement (`AggregateLifecycle.apply`). L'état est mis à jour uniquement dans les
`@EventSourcingHandler`, ce qui permet de reconstruire l'agrégat en rejouant ses événements depuis
l'Event Store d'Axon Server.

**Règles métier vérifiées à la création et à la modification :**

- le nom est obligatoire, le prénom est obligatoire pour une personne **physique** (pas pour une personne morale) ;
- le type de personne est obligatoire ;
- le **RIB doit être valide**. Pour le POC, la méthode privée `isRibValid` simule la réponse du
  service REST de validation : un RIB marocain comporte 24 chiffres et sa clé (2 derniers chiffres)
  rend le nombre complet divisible par 97.

```java
private boolean isRibValid(String rib) {
    if (rib == null || !rib.matches("\d{24}")) return false;
    return new BigInteger(rib).mod(BigInteger.valueOf(97)).intValue() == 0;
}
```

**Tests unitaires de l'agrégat** (`AggregateTestFixture`, sans Axon Server) :

| Test | Résultat attendu |
|------|------------------|
| `shouldCreateBeneficiaryWhenRibIsValid` | `BeneficiaryCreatedEvent` |
| `shouldRejectBeneficiaryWhenRibKeyIsWrong` | `InvalidRibException`, aucun événement |
| `shouldRejectBeneficiaryWhenRibHasWrongFormat` | `InvalidRibException` |
| `shouldRequireFirstNameForPhysicalPerson` | `InvalidBeneficiaryException` |
| `shouldAcceptMoralPersonWithoutFirstName` | `BeneficiaryCreatedEvent` |
| `shouldUpdateBeneficiary` | `BeneficiaryUpdatedEvent` |
| `shouldDeleteBeneficiary` | `BeneficiaryDeletedEvent`, agrégat marqué supprimé |

```
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### 3.2 Côté lecture (requêtes)

| Élément | Classe |
|---------|--------|
| Entité JPA (projection) | `Beneficiary` |
| Repository | `BeneficiaryRepository` (+ recherche par nom / prénom) |
| Requêtes | `GetAllBeneficiariesQuery`, `GetBeneficiaryByIdQuery`, `SearchBeneficiariesQuery` |
| Projection | `BeneficiaryProjection` : `@EventHandler` (met à jour la table) + `@QueryHandler` (répond aux requêtes) |
| DTO | `BeneficiaryResponseDTO`, `BeneficiaryListDTO` — l'entité JPA n'est jamais exposée |
| API REST | `GET /query/beneficiaries`, `GET /query/beneficiaries/{id}`, `GET /query/beneficiaries/search?keyword=` |

Le contrôleur de lecture passe par le `QueryGateway` : il ne connaît ni le repository ni l'entité.

**Problème rencontré et solution.** Avec le sérialiseur Jackson d'Axon, un `@QueryHandler` qui
renvoie `List<BeneficiaryResponseDTO>` produisait l'erreur
`Retrieved response [class java.util.ArrayList] is not convertible to a List of the expected response type`.
En traversant Axon Server, la liste perd le type de ses éléments (Jackson la relit comme une liste
de `LinkedHashMap`). Renvoyer un tableau ne suffit pas, car Axon le reconvertit en `ArrayList`
avant de le sérialiser. Solution retenue : un record enveloppe `BeneficiaryListDTO(List<BeneficiaryResponseDTO> items)`
interrogé avec `ResponseTypes.instanceOf(...)` ; le type générique est porté par le champ du record.

### 3.3 Tests de bout en bout

Les scénarios sont décrits dans `beneficiary-service/requests.http`.

| Scénario | Résultat |
|----------|----------|
| Création de 3 bénéficiaires (2 physiques, 1 morale) | `200`, identifiant UUID renvoyé |
| Création avec une clé RIB fausse | `400 RIB invalide : 007780000123456789012300` |
| Modification du RIB | `200`, `BeneficiaryUpdatedEvent` (séquence 1) |
| Liste / recherche / lecture par id | Projection à jour |
| Id inconnu | `400 Beneficiaire xyz introuvable` |

**Démonstration de l'Event Sourcing.** La base de lecture est une H2 en mémoire. Après un
redémarrage du service, la table est vide, mais le *Tracking Event Processor* rejoue tous les
événements stockés dans Axon Server et la projection est reconstruite à l'identique, avec le RIB modifié.

Eureka : le service est enregistré.

![Eureka](screenshots/01-eureka.png)

Axon Server : le service est connecté au contexte `default`.

![Axon Server](screenshots/02-axon-dashboard.png)

Event Store : les 4 événements (3 créations, 1 modification ; séquences 0 puis 1 pour le même agrégat).

![Event Store](screenshots/03-axon-event-store.png)

Lecture de la projection :

![Liste des bénéficiaires](screenshots/04-query-beneficiaries.png)

Historique d'un agrégat, lu dans l'Event Store :

![Événements d'un bénéficiaire](screenshots/05-beneficiary-events.png)

Recherche :

![Recherche](screenshots/06-search-beneficiaries.png)

Règle métier — RIB invalide :

![RIB invalide](screenshots/07-invalid-rib.png)

---

## 4. Service de gestion des virements (CQRS + Event Sourcing)

### 4.1 Côté commande

| Élément | Classe |
|---------|--------|
| Commandes | `CreateTransferCommand`, `ChangeTransferStatusCommand(id, targetStatus, reason)` |
| Événements | `TransferCreatedEvent` (état initial `PENDING`), `TransferStatusChangedEvent(previousStatus, newStatus, reason, date)` |
| Agrégat | `TransferAggregate` |
| API REST | `POST /commands/transfers`, `PUT /commands/transfers/{id}/execute`, `PUT .../{id}/reject`, `PUT .../{id}/cancel`, `GET .../{id}/events` |

Un seul événement de changement d'état, qui porte l'état précédent et le nouvel état, suffit à
reconstruire tout l'historique du virement. Toutes les transitions passent par la même commande,
donc par la même vérification.

**Règles à la création :**

```java
if (command.amount() == null || command.amount().compareTo(MIN_AMOUNT) <= 0)   // MIN_AMOUNT = 100
    throw new AmountNotAllowedException(command.amount());
if (!checkBalance(command.sourceRib(), command.amount()))
    throw new BalanceNotSufficientException(command.sourceRib());
```

La méthode privée `checkBalance` simule l'appel au service des comptes. Pour la démonstration,
le compte `007780000123456789012396` a un solde de 20 000 DH, le compte `181000000098765432109894`
un solde de 500 DH, et tout autre compte dispose de 50 000 DH. Les montants sont des `BigDecimal`
(jamais de `double` pour de la monnaie).

### 4.2 Transitions d'état autorisées

Les transitions sont définies dans l'énumération elle-même, ce qui les rend testables sans Axon :

```java
public Set<TransferStatus> allowedTransitions() {
    return switch (this) {
        case PENDING -> Set.of(EXECUTED, REJECTED, CANCELED);
        case EXECUTED, REJECTED, CANCELED -> Set.of();
    };
}
```

| Depuis \ Vers | PENDING | EXECUTED | REJECTED | CANCELED |
|---------------|:-------:|:--------:|:--------:|:--------:|
| **PENDING** | ✗ | ✓ | ✓ (motif obligatoire) | ✓ (virement NORMAL uniquement) |
| **EXECUTED** | ✗ | ✗ | ✗ | ✗ |
| **REJECTED** | ✗ | ✗ | ✗ | ✗ |
| **CANCELED** | ✗ | ✗ | ✗ | ✗ |

Règles métier complémentaires appliquées dans l'agrégat :

- un **virement instantané ne peut pas être annulé** par le client : il est traité immédiatement,
  seule la banque peut encore l'exécuter ou le rejeter ;
- un **rejet doit être motivé** (`reason` obligatoire), le motif est conservé dans l'événement et la projection.

Une transition refusée lève `TransitionNotAllowedException` et **aucun événement n'est publié**.

### 4.3 Côté lecture

| Élément | Classe |
|---------|--------|
| Entité JPA | `Transfer` (avec `statusReason` et `lastUpdate`) |
| Requêtes | `GetAllTransfersQuery`, `GetTransferByIdQuery`, `GetTransfersByBeneficiaryQuery`, `GetTransfersByStatusQuery` |
| Projection | `TransferProjection` |
| API REST | `GET /query/transfers[?status=]`, `GET /query/transfers/{id}`, `GET /query/transfers/beneficiary/{beneficiaryId}` |

### 4.4 Tests unitaires de l'agrégat (16 tests)

| Test | Vérifie |
|------|---------|
| `shouldCreatePendingTransferWhenRulesAreRespected` | création → `TransferCreatedEvent` en `PENDING` |
| `shouldRejectAmountEqualTo100` / `shouldRejectAmountLowerThan100` | montant ≤ 100 refusé, aucun événement |
| `shouldAcceptAmountJustAbove100` | 100,01 DH accepté (limite stricte) |
| `shouldRejectWhenBalanceIsNotSufficient` / `shouldAcceptAmountEqualToBalance` | contrôle du solde, cas limite |
| `shouldExecutePendingTransfer`, `shouldRejectPendingTransferWithReason`, `shouldCancelPendingNormalTransfer` | transitions autorisées |
| `shouldRequireReasonToReject` | rejet sans motif refusé |
| `shouldNotCancelInstantTransfer` | règle du virement instantané |
| `shouldNotGoBackToPending` | pas de retour en arrière |
| `terminalStatusesAreFinal` (paramétré × 3) | depuis EXECUTED / REJECTED / CANCELED, toutes les cibles sont refusées |
| `transitionTableMatchesBusinessRules` | table des transitions de l'énumération |

```
[INFO] Tests run: 16, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### 4.5 Tests de bout en bout

Scénarios dans `transfer-service/requests.http` :

| Scénario | Résultat |
|----------|----------|
| 4 virements créés (3 NORMAL, 1 INSTANT) | `200`, état `PENDING` |
| Montant = 100 DH | `400 Le montant doit etre strictement superieur a 100 DH` |
| 800 DH depuis le compte à 500 DH | `400 Solde insuffisant` |
| T1 : `execute` | `200` → `EXECUTED` |
| T1 : `cancel` après exécution | `400 Transition EXECUTED -> CANCELED interdite` |
| T2 : `reject` avec motif | `200` → `REJECTED` |
| T3 (instantané) : `cancel` | `400 ... un virement instantane ne peut pas etre annule` |
| T4 : `cancel` | `200` → `CANCELED` |

Liste des virements (projection) :

![Virements](screenshots/10-query-transfers.png)

Montant non autorisé :

![Montant ≤ 100](screenshots/11-amount-not-allowed.png)

Solde insuffisant :

![Solde insuffisant](screenshots/12-balance-not-sufficient.png)

Transition depuis un état terminal :

![Transition interdite](screenshots/13-transition-terminal.png)

Annulation d'un virement instantané :

![Annulation instantané](screenshots/14-instant-cancel.png)

Historique d'un virement (création puis exécution) :

![Événements d'un virement](screenshots/15-transfer-events.png)

Filtre par état :

![Virements en attente](screenshots/16-transfers-pending.png)

Event Store : événements des deux agrégats (`BeneficiaryAggregate` et `TransferAggregate`) :

![Event Store](screenshots/17-axon-event-store-transfers.png)

---

## 5. Assistant conversationnel (chat-bot-service + MCP)

### 5.1 Principe

```mermaid
sequenceDiagram
    participant U as Client (Angular)
    participant G as gateway-service
    participant C as chat-bot-service
    participant L as OpenAI (gpt-4o-mini)
    participant B as beneficiary-service<br/>(serveur MCP)
    participant T as transfer-service<br/>(serveur MCP)
    C->>B: initialisation MCP (SSE /sse) : liste des outils
    C->>T: initialisation MCP (SSE /sse) : liste des outils
    U->>G: POST /chat {conversationId, message}
    G->>C: lb://CHAT-BOT-SERVICE
    C->>L: prompt + historique + définition des 7 outils
    L-->>C: appel d'outil searchBeneficiaries("Mounir")
    C->>B: tools/call searchBeneficiaries
    B-->>C: [bénéficiaire]
    L-->>C: appel d'outil listTransfersByBeneficiary(id)
    C->>T: tools/call listTransfersByBeneficiary
    T-->>C: [virements]
    L-->>C: réponse finale en français
    C-->>U: {answer}
```

- Chaque service métier est un **serveur MCP** (`spring-ai-starter-mcp-server-webmvc`, transport SSE).
  Ses outils sont des méthodes annotées `@Tool`, enregistrées via un `MethodToolCallbackProvider`.
- Les outils n'utilisent **que le `QueryGateway`** : le chatbot n'a accès qu'à la **partie lecture**
  (CQRS), il ne peut envoyer aucune commande.
- `chat-bot-service` est un **client MCP** (`spring-ai-starter-mcp-client`). Les outils découverts
  sont donnés au `ChatClient` de Spring AI ; c'est le LLM qui décide quel outil appeler et avec quels arguments.
- Une mémoire de conversation (`MessageChatMemoryAdvisor`, indexée par `conversationId`) permet
  les questions de suivi.

### 5.2 Outils MCP exposés

| Serveur MCP | Outil | Requête Axon |
|-------------|-------|--------------|
| beneficiary-service | `listBeneficiaries` | `GetAllBeneficiariesQuery` |
| | `getBeneficiaryById(id)` | `GetBeneficiaryByIdQuery` |
| | `searchBeneficiaries(keyword)` | `SearchBeneficiariesQuery` |
| transfer-service | `listTransfers` | `GetAllTransfersQuery` |
| | `listTransfersByStatus(status)` | `GetTransfersByStatusQuery` |
| | `listTransfersByBeneficiary(beneficiaryId)` | `GetTransfersByBeneficiaryQuery` |
| | `getTransferById(id)` | `GetTransferByIdQuery` |

```java
@Tool(name = "listTransfersByStatus", description = "Liste les virements dans un etat donne")
public List<TransferResponseDTO> listTransfersByStatus(
        @ToolParam(description = "Etat : PENDING, EXECUTED, REJECTED ou CANCELED") TransferStatus status) {
    return queryGateway.query(new GetTransfersByStatusQuery(status),
            ResponseTypes.instanceOf(TransferListDTO.class)).join().items();
}
```

### 5.3 Configuration du client MCP et du modèle

```properties
spring.ai.openai.api-key=${OPENAI_API_KEY}
spring.ai.openai.chat.options.model=${OPENAI_MODEL:gpt-4o-mini}
spring.ai.mcp.client.sse.connections.beneficiary-service.url=${BENEFICIARY_MCP_URL:http://localhost:8081}
spring.ai.mcp.client.sse.connections.transfer-service.url=${TRANSFER_MCP_URL:http://localhost:8082}
```

La clé OpenAI n'est **jamais** dans le code ni dans Git : en développement elle est lue dans un
fichier `.env` non versionné (`spring.config.import=optional:file:../.env[.properties]`), en
Docker elle est passée en variable d'environnement.

Le *system prompt* impose : réponses en français, montants en DH, utilisation systématique des
outils (pas d'invention), accès en lecture seule (refus poli des demandes de modification).

### 5.4 Tests

Outils découverts par le client MCP (`GET /chat/tools`) :

![Outils MCP](screenshots/30-mcp-tools.png)

Conversation passant par la gateway :

![Conversation](screenshots/31-chatbot-conversation.png)

| Question | Comportement observé |
|----------|----------------------|
| « Quels virements ai-je envoyés à Mounir… » | enchaîne `searchBeneficiaries` puis `listTransfersByBeneficiary` ; liste correcte avec états et motif |
| « Et pourquoi celui de 350 DH… » | utilise la **mémoire** de la conversation |
| « Combien de virements sont en attente… » | `listTransfersByStatus(PENDING)` ; total exact (450 + 2000 = 2450 DH) |
| « Annule le virement en attente » | refus : accès en lecture seule |

---

## 6. Services techniques

### 6.1 discovery-service (Eureka Server, port 8761)

```properties
spring.application.name=discovery-service
server.port=8761
# Le serveur Eureka ne s'enregistre pas aupres de lui-meme
eureka.client.register-with-eureka=false
eureka.client.fetch-registry=false
```

Chaque micro-service est client Eureka et lit l'adresse de l'annuaire dans une variable
d'environnement, avec une valeur par défaut pour le développement local :
`eureka.client.service-url.defaultZone=${DISCOVERY_SERVICE_URL:http://localhost:8761/eureka}`.

![Eureka — tous les services](screenshots/20-eureka-all-services.png)

### 6.2 config-service (Spring Cloud Config Server, port 9999)

Le Config Server utilise le profil `native` : les fichiers de configuration sont versionnés dans le
dossier `config-repo/` du dépôt Git du projet.

| Fichier | Contenu |
|---------|---------|
| `config-repo/application.properties` | configuration **commune** : adresse d'Axon Server, sérialiseur Jackson, endpoints Actuator |
| `config-repo/beneficiary-service.properties` | configuration propre au service des bénéficiaires |
| `config-repo/transfer-service.properties` | configuration propre au service des virements |

Les services s'y connectent avec
`spring.config.import=optional:configserver:${CONFIG_SERVICE_URL:http://localhost:9999}`.
L'option `optional:` permet de démarrer un service seul pendant le développement.

Test : `GET http://localhost:9999/beneficiary-service/default` renvoie la fusion des deux fichiers
(`beneficiary-service.properties` prioritaire sur `application.properties`).

### 6.3 gateway-service (Spring Cloud Gateway réactive, port 8888)

Dépendance : `spring-cloud-starter-gateway-server-webflux` (version réactive, basée sur WebFlux et Netty).

**Routes statiques** : les chemins métier sont routés vers le nom Eureka du service. Le préfixe
`lb://` active le load balancing côté client (Spring Cloud LoadBalancer).

```yaml
routes:
  - id: beneficiary-service
    uri: lb://BENEFICIARY-SERVICE
    predicates:
      - Path=/commands/beneficiaries/**, /query/beneficiaries/**
  - id: transfer-service
    uri: lb://TRANSFER-SERVICE
    predicates:
      - Path=/commands/transfers/**, /query/transfers/**
  - id: chat-bot-service
    uri: lb://CHAT-BOT-SERVICE
    predicates:
      - Path=/chat/**
```

**Routes dynamiques** : avec `discovery.locator.enabled=true`, tout service enregistré est
accessible sous la forme `http://localhost:8888/<NOM-EUREKA>/<chemin>`, sans configuration.

**CORS** : déclaré une seule fois, à l'entrée du système (`globalcors`), pour l'origine du frontend
Angular. Le filtre `DedupeResponseHeader` évite les en-têtes en double.

| Test via la gateway | Résultat |
|---------------------|----------|
| `GET :8888/query/beneficiaries` (route statique) | `200`, liste des bénéficiaires |
| `GET :8888/query/transfers?status=PENDING` | `200` |
| `GET :8888/TRANSFER-SERVICE/query/transfers?status=EXECUTED` (route dynamique) | `200` |
| `POST :8888/commands/transfers` | `200`, identifiant du virement |
| `OPTIONS` avec `Origin: http://localhost:4200` | `200`, `Access-Control-Allow-Origin: http://localhost:4200` |

Route statique :

![Route statique](screenshots/21-gateway-static-route.png)

Route dynamique :

![Route dynamique](screenshots/22-gateway-dynamic-route.png)

Routes chargées (`/actuator/gateway/routes`) :

![Routes de la gateway](screenshots/23-gateway-routes.png)

---

## 7. Interface web (Angular)

### 7.1 Structure

Application **Angular 22** standalone (sans `NgModule`), état géré avec des **signals**, nouvelle
syntaxe de contrôle de flux (`@if`, `@for`), Bootstrap 5 et Bootstrap Icons.

```
ebank-web/src
├── environments/environment.ts   # gatewayUrl = http://localhost:8888
└── app
    ├── models/                    # Beneficiary, Transfer (interfaces TypeScript)
    ├── services/                  # BeneficiaryService, TransferService, ChatService, http-error
    ├── pages/
    │   ├── beneficiaries/         # formulaire (création / modification) + liste + recherche
    │   ├── transfers/             # formulaire + liste filtrable + actions d'état
    │   └── chat/                  # assistant conversationnel
    ├── app.routes.ts
    └── app.config.ts              # provideRouter, provideHttpClient
```

**Intégration via la passerelle :** tous les services Angular appellent uniquement
`environment.gatewayUrl` (`http://localhost:8888`). Le frontend ne connaît aucun port de
micro-service ; le CORS est géré une seule fois par la gateway.

Les services Angular respectent la séparation CQRS de l'API : les lectures appellent
`/query/...` et les écritures `/commands/...` (réponse texte : identifiant de l'agrégat).

**Cohérence à terme.** Une commande réussie ne signifie pas que la projection est déjà à jour :
l'événement est traité de façon asynchrone par le côté lecture. Après chaque commande, l'interface
relit donc la liste après un court délai (`refreshSoon()`, 400 ms).

**Règles métier dans l'interface.** Les boutons d'action ne sont affichés que pour un virement
`PENDING`, et le bouton « Annuler » est masqué pour un virement instantané. Ce n'est qu'un confort :
la vérification reste faite par l'agrégat, et les messages d'erreur du backend (`400`) sont
affichés tels quels à l'utilisateur.

### 7.2 Captures

Liste des bénéficiaires :

![Bénéficiaires](screenshots/40-web-beneficiaries.png)

Création refusée (RIB invalide, message renvoyé par l'agrégat) :

![RIB invalide](screenshots/41-web-invalid-rib.png)

Bénéficiaire créé :

![Bénéficiaire créé](screenshots/42-web-beneficiary-created.png)

Virements (badges d'état, motifs, actions sur les virements en attente) :

![Virements](screenshots/43-web-transfers.png)

Montant refusé (≤ 100 DH) :

![Montant refusé](screenshots/44-web-amount-error.png)

Virement créé puis exécuté depuis l'interface :

![Virement exécuté](screenshots/45-web-transfer-executed.png)

Assistant conversationnel :

![Chatbot](screenshots/46-web-chat.png)

Pendant ce test, le chatbot affichait d'abord les identifiants techniques (UUID) des bénéficiaires.
Le *system prompt* a été complété (« n'affiche jamais d'identifiant technique, donne le nom du
bénéficiaire ») : le modèle appelle désormais aussi l'outil des bénéficiaires pour résoudre les noms.

---

## 8. Pipeline DevOps

### 8.1 Dockerfiles

**Services Spring Boot** (même fichier pour les 6 services) : image JRE seule, le jar est construit
en amont par Maven (en local ou dans le pipeline).

```dockerfile
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**Frontend Angular** : build *multi-stage* — Node compile l'application, Nginx sert les fichiers
statiques (l'image finale ne contient ni Node ni les sources).

```dockerfile
FROM node:24-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npx ng build --configuration production

FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/ebank-web/browser /usr/share/nginx/html
```

`nginx.conf` renvoie `index.html` pour toute route inconnue (`try_files $uri $uri/ /index.html`),
nécessaire au routage côté client d'Angular.

### 8.2 Docker Compose

| Conteneur | Image | Rôle |
|-----------|-------|------|
| `ebank-axonserver` | `axoniq/axonserver` | Event Store + bus de commandes / requêtes / événements |
| `ebank-postgres` | `postgres:16-alpine` | une base par service : `beneficiary_db`, `transfer_db` (script `docker/postgres-init.sql`) |
| `ebank-discovery`, `ebank-config`, `ebank-gateway` | build local | services techniques |
| `ebank-beneficiary`, `ebank-transfer`, `ebank-chatbot` | build local | services métier |
| `ebank-web` | build multi-stage | frontend Nginx (port 4200) |

Points importants :

- **Aucun `localhost` dans les conteneurs** : chaque adresse est une variable d'environnement
  résolue sur le nom du service Docker (`DISCOVERY_SERVICE_URL=http://discovery-service:8761/eureka`,
  `AXON_SERVER=axonserver:8124`, `DB_URL=jdbc:postgresql://postgres:5432/transfer_db`,
  `BENEFICIARY_MCP_URL=http://beneficiary-service:8081`…). Les valeurs par défaut des
  `application.properties` restent valables pour le développement local.
- **Ordre de démarrage maîtrisé** : healthcheck `/actuator/health` sur chaque service Spring et
  `depends_on: condition: service_healthy` (discovery → config → services métier → chatbot ; config → gateway → web).
  L'image JRE ne contient pas `curl` : les healthchecks utilisent `wget`.
- **Config Server** : le dossier `config-repo` est monté en lecture seule dans le conteneur
  (`CONFIG_REPO_URI=file:/config-repo/`).
- **Secrets** : `OPENAI_API_KEY` (et éventuellement `POSTGRES_PASSWORD`) sont substitués par
  Docker Compose à partir du fichier `.env`, qui n'est pas versionné.
- **Persistance** : volumes nommés pour Axon Server (événements) et PostgreSQL (projections).

```powershell
./mvnw -DskipTests package
docker compose up -d --build --wait
```

Tous les conteneurs démarrent et passent à l'état `healthy` :

![docker compose ps](screenshots/50-docker-compose-ps.png)

Eureka dans Docker (les instances sont identifiées par l'identifiant de conteneur) :

![Eureka Docker](screenshots/53-docker-eureka.png)

Test de bout en bout sur la stack Docker (via la gateway) : création de bénéficiaires et de
virements, exécution, montant refusé (`400`), lecture des projections stockées dans PostgreSQL :

```
transfer_db=# select description, amount, type, status from transfer;
 description | amount  |  type   |  status
-------------+---------+---------+----------
 Internet    |  300.00 | INSTANT | PENDING
 Loyer       | 2500.00 | NORMAL  | EXECUTED
```

Frontend servi par Nginx :

![Web Docker](screenshots/51-docker-web-transfers.png)

Chatbot dans Docker (client MCP → `beneficiary-service:8081` / `transfer-service:8082`) :

![Chat Docker](screenshots/52-docker-web-chat.png)

### 8.3 Intégration et déploiement continus (GitHub Actions)

Fichier `.github/workflows/ci-cd.yml`, déclenché à chaque `push` et `pull request` sur `main` :

```mermaid
flowchart LR
    push([push / PR sur main]) --> backend[backend<br/>mvnw verify<br/>compilation + 23 tests]
    push --> frontend[frontend<br/>npm ci + ng build]
    backend --> docker[docker<br/>build + push des 7 images<br/>ghcr.io]
    frontend --> docker
    backend --> deploy[deploy-test<br/>docker compose up --wait<br/>smoke test via la gateway]
```

| Job | Étapes |
|-----|--------|
| `backend` | JDK 21 (cache Maven), `./mvnw -B verify` (compilation + tests des agrégats), archivage des jars |
| `frontend` | Node 24 (cache npm), `npm ci`, `ng build --configuration production` |
| `docker` | uniquement sur `push`, une **matrice** de 7 jobs parallèles (un par image) : `docker/build-push-action` publie `ghcr.io/<owner>/ebank-<service>` sur GitHub Container Registry avec `GITHUB_TOKEN`, tags `latest` et SHA du commit |
| `deploy-test` | démarrage de la stack (sans le chatbot, qui exige une clé OpenAI) avec `docker compose up --wait`, puis *smoke test* via la gateway : création d'un bénéficiaire, lecture de la projection, vérification qu'un virement de 50 DH est refusé (`400`). Logs affichés en cas d'échec, `docker compose down -v` dans tous les cas |

Vérification locale de l'étape `backend` :

```
[INFO] Reactor Summary for ebank-cqrs-parent 1.0.0:
[INFO] discovery-service .................................. SUCCESS
[INFO] config-service ..................................... SUCCESS
[INFO] beneficiary-service ................................ SUCCESS   (7 tests)
[INFO] transfer-service ................................... SUCCESS   (16 tests)
[INFO] gateway-service .................................... SUCCESS
[INFO] chat-bot-service ................................... SUCCESS
[INFO] BUILD SUCCESS
```

**Problème rencontré : publication refusée par GHCR.** La première version du job construisait
les images dans une boucle shell (`docker build` puis `docker push`). Les couches étaient envoyées,
mais le registre refusait le manifeste (`error from registry: denied`). Deux corrections :

- le label `org.opencontainers.image.source=<url du dépôt>` relie chaque package GHCR au dépôt,
  ce qui autorise le `GITHUB_TOKEN` du workflow à le créer et à le mettre à jour ;
- `provenance: false` : le moteur Docker récent ajoute un manifeste d'attestation et pousse un
  index multi-manifestes, que l'on désactive.

**Problème rencontré : smoke test trop précoce.** Le premier passage de `deploy-test` a échoué
(`curl` code 22) alors que tous les conteneurs étaient `healthy`. Les logs de la gateway indiquaient
`No servers available for service: BENEFICIARY-SERVICE` : au démarrage, la gateway ne connaissait
qu'une instance, et elle ne rafraîchit son registre Eureka que toutes les 30 s (plus le cache du
load balancer). Un conteneur `healthy` n'est donc pas encore forcément **routable**. Le `sleep`
fixe a été remplacé par une attente active : le script interroge les routes de la gateway toutes
les 5 s (3 min maximum) avant de lancer les tests.

**Remarque :** `mvnw` a été versionné depuis Windows sans bit d'exécution (mode `100644`) ;
le job `backend` exécute `chmod +x mvnw` avant le build.

**Évolution vers Kubernetes.** Les mêmes images peuvent être déployées sur Kubernetes : un
`Deployment` + `Service` par micro-service, les variables d'environnement dans des `ConfigMap`,
la clé OpenAI et les mots de passe dans des `Secret`, les healthchecks Actuator en
`readinessProbe` / `livenessProbe` (`/actuator/health/readiness`, `/actuator/health/liveness`),
et un `Ingress` devant la gateway et le frontend.

---

## 9. Solution de sécurité proposée

### 9.1 Risques à couvrir

| Risque | Exemple dans notre système |
|--------|----------------------------|
| Accès anonyme aux API | n'importe qui peut appeler `POST /commands/transfers` via la gateway |
| Accès aux données d'un autre client | lister les virements de tous les clients avec `GET /query/transfers` |
| Action non autorisée | un client qui exécute lui-même son virement (`PUT /{id}/execute`) |
| Contournement de la gateway | appel direct de `transfer-service:8082` sans passer par l'entrée contrôlée |
| Écoute / falsification du réseau | lecture des événements entre un service et Axon Server |
| Abus du chatbot | *prompt injection* pour obtenir les données d'un autre client, ou coût OpenAI incontrôlé |
| Fuite de secrets | clé OpenAI ou mots de passe dans le code, les images ou les logs |

### 9.2 Architecture proposée

```mermaid
flowchart LR
    user([Client]) -->|1. login OIDC<br/>Authorization Code + PKCE| kc[Keycloak<br/>realm ebank]
    kc -->|2. access token JWT<br/>+ refresh token| web[ebank-web Angular]
    web -->|3. HTTPS<br/>Authorization: Bearer JWT| gw[gateway-service<br/>TLS, rate limiting]
    gw -->|4. relais du JWT<br/>réseau interne| ben[beneficiary-service]
    gw -->|JWT| trf[transfer-service]
    gw -->|JWT| bot[chat-bot-service]
    bot -->|JWT de l'utilisateur<br/>propagé aux appels MCP| ben
    bot -->|JWT| trf
    ben -->|TLS + token d'accès| axon[(Axon Server)]
    trf -->|TLS + token d'accès| axon
    ben -. clés publiques JWKS .-> kc
    trf -.-> kc
    gw -.-> kc
    vault[(Vault / Secrets)] -. clé OpenAI, mots de passe .-> bot
```

### 9.3 Authentification : Keycloak, OAuth2 et OpenID Connect

- **Keycloak** est le fournisseur d'identité (realm `ebank`). Les mots de passe ne transitent
  jamais par nos services ; l'authentification forte (OTP, MFA) se configure dans Keycloak.
- **Frontend Angular** : client **public** `ebank-web`, flux **Authorization Code avec PKCE**
  (le seul recommandé pour une application navigateur ; le flux implicite est abandonné). La
  bibliothèque `keycloak-angular` gère la connexion, le renouvellement du token et ajoute
  l'en-tête `Authorization: Bearer <JWT>` via un intercepteur HTTP.

```typescript
// app.config.ts (proposition)
provideKeycloak({
  config: { url: 'https://auth.ebank.ma', realm: 'ebank', clientId: 'ebank-web' },
  initOptions: { onLoad: 'login-required', pkceMethod: 'S256' },
}),
provideHttpClient(withInterceptors([includeBearerTokenInterceptor])),
```

- **Tokens courts** : access token valable 5 minutes, refresh token rotatif. Un token volé a
  donc une durée de vie limitée.

### 9.4 Contrôle des accès

**Rôles du realm Keycloak :**

| Rôle | Droits |
|------|--------|
| `CUSTOMER` | gérer **ses** bénéficiaires, créer et annuler **ses** virements, consulter ses données, utiliser le chatbot |
| `BANK_AGENT` | exécuter ou rejeter les virements en attente, consulter tous les virements |
| `ADMIN` | consulter l'Event Store, administrer les services (Actuator) |

**Chaque micro-service est un *resource server* OAuth2** : il valide lui-même la signature du JWT
avec les clés publiques de Keycloak (JWKS). La sécurité ne repose donc pas uniquement sur la
gateway (principe de défense en profondeur, *zero trust*).

```properties
spring.security.oauth2.resourceserver.jwt.issuer-uri=${KEYCLOAK_ISSUER:http://localhost:8080/realms/ebank}
```

```java
@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())                 // API sans session ni cookie
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/commands/transfers/*/execute",
                                                         "/commands/transfers/*/reject").hasRole("BANK_AGENT")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRolesConverter())))
                .build();
    }
}
```

Le convertisseur `keycloakRolesConverter()` transforme la *claim* `realm_access.roles` du JWT en
autorités Spring (`ROLE_CUSTOMER`, `ROLE_BANK_AGENT`…).

**Propriété des données (contrôle au niveau de l'objet).** Les rôles ne suffisent pas : un client
ne doit voir que **ses** données. On ajoute l'identifiant du client (`sub` du JWT) dans les
commandes, les événements et les projections :

- le contrôleur de commandes lit `customerId` depuis le JWT (jamais depuis le corps de la requête) ;
- l'agrégat vérifie que la commande `CancelTransfer` vient bien du propriétaire du virement ;
- les requêtes (`GetAllTransfersQuery(customerId)`) filtrent la projection par client.

Ce contrôle est fait **dans l'agrégat**, au même endroit que les autres règles métier.

### 9.5 Sécurité de la gateway

- **Point d'entrée unique**, en **HTTPS** (certificat TLS sur la gateway ou sur un reverse proxy / Ingress).
- La gateway est elle aussi *resource server* : elle rejette les requêtes sans JWT valide avant de
  les router, puis **relaie le token** aux services (filtre `TokenRelay`).
- **Limitation de débit** (`RequestRateLimiter` avec Redis, clé = utilisateur) : protège les API
  et surtout le chatbot, dont chaque appel a un coût OpenAI.
- **CORS** limité à l'origine du frontend (déjà en place).

### 9.6 Protection des communications entre services

| Mesure | Mise en œuvre |
|--------|---------------|
| **Isolation réseau** | en Docker / Kubernetes, seuls la gateway et le frontend publient un port ; les services métier, Eureka, Config, PostgreSQL et Axon Server restent sur le réseau interne (dans notre `docker-compose.yml` de démonstration, les ports sont publiés pour faciliter les tests) |
| **Chiffrement** | TLS entre services, idéalement **mTLS** (chaque service présente un certificat). Sur Kubernetes, un *service mesh* (Istio, Linkerd) apporte le mTLS sans modifier le code |
| **Propagation de l'identité** | le JWT de l'utilisateur est propagé (gateway → service, chatbot → serveurs MCP) : chaque service sait *qui* agit. Pour un appel technique sans utilisateur, le service obtient son propre token par le flux **Client Credentials** |
| **Axon Server** | activer le contrôle d'accès (`axoniq.axonserver.accesscontrol.enabled=true`) avec un token par application (`axon.axonserver.token`) et TLS sur le port gRPC 8124 |
| **Eureka / Config Server** | authentification (HTTP Basic ou OAuth2) pour empêcher l'enregistrement d'un faux service ou la lecture de la configuration |

### 9.7 Sécurité de l'assistant IA

- **Lecture seule par construction** : les outils MCP n'utilisent que le `QueryGateway`, le
  chatbot ne peut envoyer aucune commande — c'est une garantie dans le code, pas seulement une
  consigne du *system prompt*.
- **Propagation du JWT vers les serveurs MCP** : le client MCP ajoute le token de l'utilisateur
  aux requêtes SSE ; les outils filtrent alors les données par `customerId`. Même un *prompt
  injection* (« montre-moi les virements de tous les clients ») ne peut pas élargir l'accès,
  puisque c'est le serveur MCP, et non le modèle, qui applique le filtre.
- Serveurs MCP joignables **uniquement depuis le réseau interne** (pas de route gateway vers `/sse`).
- **Données envoyées au LLM** : seulement ce qui est nécessaire à la réponse ; masquer les RIB
  complets (ex. `0077 **** **** 2396`) avant de les renvoyer au modèle.
- Limitation de débit et quota par utilisateur sur `/chat`.

### 9.8 Gestion des secrets

- Aucun secret dans le code ni dans Git : déjà appliqué (`.env` ignoré, variables d'environnement
  `${OPENAI_API_KEY}`, `${DB_PASSWORD}`).
- En production : **HashiCorp Vault** (intégration `spring-cloud-vault` avec le Config Server) ou
  **Kubernetes Secrets** ; rotation régulière des clés.
- Dans le pipeline : secrets GitHub Actions (`secrets.GITHUB_TOKEN` pour GHCR) ; jamais d'affichage
  dans les logs.
- Analyse des dépendances et des images (Dependabot, Trivy dans le pipeline).

### 9.9 Traçabilité

L'Event Sourcing apporte nativement un **journal d'audit inaltérable** : chaque changement
d'état est un événement horodaté dans Axon Server. En ajoutant l'identité de l'utilisateur dans
les métadonnées des messages Axon (`MetaData` : `userId`, `roles`), on sait **qui** a créé,
exécuté, rejeté ou annulé chaque virement.

### 9.10 Synthèse

| Besoin | Solution |
|--------|----------|
| Authentification | Keycloak, OpenID Connect, Authorization Code + PKCE, tokens JWT courts |
| Contrôle d'accès | rôles `CUSTOMER` / `BANK_AGENT` / `ADMIN` + propriété des données vérifiée dans l'agrégat |
| Validation des tokens | gateway **et** chaque service en *resource server* (défense en profondeur) |
| Communications | HTTPS en entrée, réseau interne isolé, mTLS entre services, TLS + token pour Axon Server |
| Chatbot | outils MCP en lecture seule, JWT propagé aux serveurs MCP, quotas |
| Secrets | variables d'environnement, Vault / Kubernetes Secrets, jamais dans Git |
| Audit | Event Store + identité de l'utilisateur dans les métadonnées des événements |

---

## Conclusion

Le POC couvre l'ensemble de la chaîne demandée :

- deux services métier en **CQRS et Event Sourcing** avec Axon Framework et Axon Server, dont les
  règles métier (validité du RIB, montant > 100 DH, solde suffisant, machine à états des virements)
  sont portées par les agrégats et couvertes par **23 tests unitaires** ;
- les services techniques **Eureka, Config Server et Gateway réactive** ;
- un **assistant conversationnel** Spring AI qui interroge la partie lecture des services via **MCP** ;
- un **frontend Angular** intégré via la gateway ;
- une stack **Docker Compose** complète et un pipeline **GitHub Actions** (tests, build, images,
  déploiement de test) ;
- une proposition de **sécurité** fondée sur Keycloak, OAuth2/OIDC et la propagation des JWT.

Les difficultés rencontrées (listes de requêtes Axon avec Jackson, publication sur GHCR, délai de
découverte Eureka dans le pipeline) sont documentées avec leur cause et leur solution.

**Pistes d'amélioration :** mettre en œuvre la sécurité proposée, vérifier l'existence du
bénéficiaire lors de la création d'un virement (requête vers le service des bénéficiaires ou saga
Axon), remplacer les méthodes privées simulées (RIB, solde) par de vrais appels REST protégés par
un circuit breaker (Resilience4j), et déployer sur Kubernetes.
