# 🏦 Plateforme E-Banking Microservices & Architecture Agentique (Spring Boot / Spring Cloud / Spring AI / Kafka / Keycloak)

> **Projet de groupe — Module : Architecture JEE et Java avancé — Mundiapolis (`org.mundiapolis`)**  
> **Équipe :** **Ilyas SEKHSOUKHI** · **Mohamed Benaounia** · **Youness Mhanna** · **Mehdi Amekyoud**

Ce dépôt contient l'implémentation progressive d'une plateforme **E-Banking** basée sur une architecture **micro-services Spring Boot / Spring Cloud**, évoluant vers une **architecture agentique complète** intégrant **Spring AI**, le protocole **MCP (Model Context Protocol)**, la sécurité **Keycloak (OpenID Connect / JWT)**, le streaming d'événements **Apache Kafka / Kafka Streams**, les traitements par lots **Spring Batch** (relevés mensuels), un microservice de **crédit**, un client **Angular** et un chatbot **Telegram**.

---

## 👥 Équipe du projet

| Membre | Rôle / Contribution |
| :--- | :--- |
| **Ilyas SEKHSOUKHI** | Membre du groupe |
| **Mohamed Benaounia** | Membre du groupe |
| **Youness Mhanna** | Membre du groupe |
| **Mehdi Amekyoud** | Membre du groupe |

---

## 📚 Références du Projet

- **Présentation du Projet :** [YouTube - Présentation du Projet](https://www.youtube.com/watch?v=ua5XHtSPI3Y)
- **Concepts de base des architectures micro-services :** [YouTube - Concepts de base](https://www.youtube.com/watch?v=o2hUBJXkRgo)
- **Part 1 :** [https://www.youtube.com/watch?v=cdFz3VemT1Q](https://www.youtube.com/watch?v=cdFz3VemT1Q)
- **Part 2 :** [https://www.youtube.com/watch?v=JHvxSZTWSsY](https://www.youtube.com/watch?v=JHvxSZTWSsY)
- **Part 3 :** [https://youtu.be/wDheR7_2jkQ?si=JwAFFN0ftPQr13JW](https://youtu.be/wDheR7_2jkQ?si=JwAFFN0ftPQr13JW)

---

## 🎯 Architecture cible du projet E-Bank

L'architecture globale cible combine des microservices Spring Boot, une passerelle sécurisée par Keycloak, une couche événementielle Kafka, un traitement batch mensuel des relevés et une couche agentique IA connectée via MCP :

```mermaid
flowchart LR
    KC["Keycloak (IAM)"]

    subgraph Clients["Clients"]
        ANG["Application Angular"]
        TEL_USER["Utilisateur Telegram"]
    end

    TEL_API["Telegram API"]
    GW["API Gateway (Spring Cloud Gateway / Zuul)"]

    subgraph Services["Microservices métier (Spring Boot)"]
        CS["Customer Service"]
        EB["Ebank Service"]
        CB["Ebank Chatbot Service"]
        CR["Credit-Service"]
    end

    subgraph Batch["Traitement Batch"]
        SCHED["Planification mensuelle"]
        REL["Relevés Service (Spring Batch)"]
        DB_REL[("BD Relevés")]
    end

    subgraph Streaming["Event-Driven & Analytics"]
        KAFKA["Apache Kafka (broker)"]
        ANALYTICS["Data Analytics Service (Kafka Streams)"]
    end

    subgraph AI["Couche Agentique"]
        AGENT["Agent IA"]
        LLM["LLM"]
    end

    subgraph Infra["Infrastructure transverse"]
        DISC["Discovery Service"]
        CFG["Spring Cloud Config Service"]
    end

    KC -.->|"OpenID Connect"| ANG
    KC -.->|"JWT"| GW

    ANG -->|"Requête HTTP"| GW
    TEL_USER <--> TEL_API
    GW -->|"HTTP / REST"| TEL_API

    GW -->|"REST"| CS
    GW -->|"REST"| EB
    GW -->|"REST"| CB
    GW -->|"REST"| CR
    GW -->|"REST"| SCHED
    ANALYTICS -->|"REST"| GW

    CS <-->|"REST · OpenFeign (Circuit Breaker · Resilience4j)"| EB

    EB -->|"Événements (Kafka)"| KAFKA
    KAFKA -->|"Flux d'événements"| ANALYTICS

    SCHED --> REL
    REL --> DB_REL
    REL -->|"Lecture des opérations"| AGENT

    CB <--> AGENT
    AGENT <--> LLM

    AGENT -->|"MCP Streamable HTTP"| CS
    AGENT -->|"MCP Streamable HTTP"| EB
    AGENT -->|"Outils MCP"| CR

    GW -.->|"Découverte"| DISC
    CS -.->|"Découverte"| DISC
    EB -.->|"Découverte"| DISC
    CB -.->|"Découverte"| DISC

    CFG -.->|"Configuration"| GW
    CFG -.->|"Configuration"| CS
    CFG -.->|"Configuration"| EB
    CFG -.->|"Configuration"| CB
```

### Légende des flux

| Type de flux | Protocole / Technologie | Rôle |
| :--- | :--- | :--- |
| Requêtes HTTP (REST) | HTTP / REST | Communication client ↔ Gateway ↔ microservices, lecture des opérations et déclenchement du batch |
| Authentification & Autorisation | Keycloak (`OpenID Connect` / `JWT`) | Connexion de l'application Angular et validation des jetons JWT au niveau de l'API Gateway |
| Communication inter-services | `REST · OpenFeign` + `Circuit Breaker · Resilience4j` | Appels synchrones résilients entre `Customer Service` et `Ebank Service` |
| Outils MCP | `MCP Streamable HTTP` | Exposition d'outils métier vers l'`Agent IA` (`Customer Service`, `Ebank Service`, `Credit-Service`) |
| Événements Kafka | `Apache Kafka` / `Kafka Streams` | Publication d'événements métier depuis `Ebank Service` et traitement temps réel par `Data Analytics Service` |
| Découverte | `Discovery Service` (Eureka) | Enregistrement et découverte dynamique de la Gateway et des microservices |
| Configuration | `Spring Cloud Config Service` | Configuration centralisée de la Gateway et des microservices |

### Description des composants de l'architecture cible

- **Sécurité & Clients**
  - **Keycloak** : serveur d'identité gérant l'authentification **OpenID Connect** pour l'application Angular et l'émission/vérification des jetons **JWT** pour l'API Gateway.
  - **Application Angular** : interface web cliente consommant les API via l'API Gateway.
  - **Utilisateur Telegram & Telegram API** : interaction conversationnelle avec l'assistant bancaire (abonnement, messages / réponses).
- **API Gateway**
  - **Spring Cloud Gateway / Zuul** : point d'entrée unique sécurisé (JWT) routant les requêtes REST vers les microservices métier, la planification des relevés, l'API Telegram et les données analytiques.
- **Microservices métier**
  - **Customer Service (Spring Boot)** : gestion des clients, communication OpenFeign avec `Ebank Service`, exposition d'outils **MCP Streamable HTTP**.
  - **Ebank Service (Spring Boot)** : gestion des comptes et opérations bancaires, client OpenFeign + **Resilience4j**, exposition d'outils **MCP Streamable HTTP**, publication d'événements vers **Apache Kafka**.
  - **Ebank Chatbot Service (Spring Boot)** : interface REST/conversationnelle reliée à l'**Agent IA** et au **LLM**.
  - **Credit-Service (Spring Boot)** : gestion des crédits bancaires, accessible via la Gateway et exposé comme outil **MCP** pour l'Agent IA.
- **Traitement Batch & Données analytiques**
  - **Relevés Service (Spring Batch)** : génération planifiée mensuellement (`Planification mensuelle`) des relevés stockés dans **BD Relevés**, avec `Lecture des opérations` accessible à l'Agent IA.
  - **Apache Kafka (broker) & Data Analytics Service (Kafka Streams)** : ingestion et analyse en continu des événements bancaires, résultats exposés en REST.
- **Couche Agentique IA**
  - **Agent IA & LLM** : orchestration intelligente exploitant la mémoire conversationnelle, les outils MCP (`Customer Service`, `Ebank Service`, `Credit-Service`) et la lecture des opérations du service de relevés.
- **Infrastructure transverse**
  - **Discovery Service** : enregistrement et découverte des services (Eureka).
  - **Spring Cloud Config Service** : gestion centralisée des configurations.

---

## 📊 État d'avancement du projet

### 🟦 Partie 1 : Architecture Microservices Backend (existant)

| Tâche | État | Détails |
| :--- | :---: | :--- |
| Développer le microservice `customer-service` | ✅ Terminé | Port `8056`, base H2 `customer-db`, CRUD REST (`/customers`, `/customers/{id}`), données initiales via `CommandLineRunner`. |
| Développer le microservice `ebank-service` | ✅ Terminé | Port `8057`, base H2 `accounts-db` (console H2 activée), REST (`/accounts`, `/accounts/{id}`), génération UUID et date système. |
| Développer le **Discovery Service** (`discovery-service` / Eureka Server) | ✅ Terminé | Port `8761`, `@EnableEurekaServer`, enregistrement actif des services (`spring.cloud.discovery.enabled=true`). |
| Développer la `gateway-service` (routage statique & dynamique) | ✅ Terminé | Port `9999`, Spring Cloud Gateway WebFlux avec routage dynamique via `DiscoveryClientRouteDefinitionLocator` (`/{SERVICE-NAME}/**`). |
| Communication inter-services avec **OpenFeign** | ✅ Terminé | `@EnableFeignClients` et `CustomerRestClient` (`@FeignClient(name = "customer-service")`) dans `ebank-service` pour enrichir `GET /accounts/{id}` et valider le client lors de `save()`. |
| Fault Tolerance avec Circuit Breaker (**Resilience4J**) | ✅ Terminé | `@CircuitBreaker(name = "customerService", fallbackMethod = "getDefaultCustomer")` retournant un client par défaut (`NoName` / `noEmail`) en cas d'indisponibilité de `customer-service`. |
| Tester les services Backend avec Swagger-UI / Client REST | ✅ Terminé | Documentation OpenAPI & tests Swagger UI, tests du Discovery Eureka, du routage dynamique via la Gateway (`9999`), d'OpenFeign et du fallback Resilience4J. |
| Tests complémentaires avec **Postman** | ⏳ À faire | Tests effectués via navigateur et Swagger-UI ; collection Postman à compléter. |

### 🟪 Partie 2 : Agent AI, Spring AI & MCP

| Tâche | État | Détails |
| :--- | :---: | :--- |
| Développer l'Agent AI basé sur **Spring AI** (`ebank-bot`) | ✅ Terminé | Port `8058`, Spring AI `2.1.1` (`spring-ai-starter-model-google-genai`, modèle Gemini, variable `${GEMINI_API_KEY}`), `EbankAIAgent` avec `MessageChatMemoryAdvisor` (`ChatMemory.CONVERSATION_ID`), enregistré sur Eureka. |
| Exposer les fonctionnalités de `customer-service` via **MCP** | ✅ Terminé | Dépendance `spring-ai-starter-mcp-server-webmvc`, protocole `streamable` (`spring.ai.mcp.server.protocol=streamable`) et annotations `@McpTool` sur `getAllCustomers`, `findCustomerById` et `saveCustomer`. |
| Exposer les fonctionnalités de `ebank-service` via **MCP** | ✅ Terminé | Annotations `@McpTool` sur les comptes et les opérations (`getAccountsByCustomerId`, `getAccountOperations`, etc.). |
| Tester le chatbot avec un **client REST** / Swagger-UI | ✅ Terminé | Endpoint `GET /chat?query=...&conversationId=...` (`EbankChatbotController`) testé dans le navigateur et via Swagger-UI (`Images/15.png`, `Images/16.png`). |
| Tester les micro-services via **MCP Client** | ✅ Terminé | Testés au travers du client MCP de `ebank-bot`. |
| Connecter le chatbot (`ebank-bot`) aux micro-services via **MCP** | ✅ Terminé | Client MCP Streamable HTTP vers 3 services, avec le jeton du compte de service `ebank-bot`. |
| Connecter le chatbot à **Telegram** | ✅ Terminé | Attente longue (aucune URL publique). L'intégration avec Keycloak a été testée avec un simulateur de l'API Telegram et de Gemini ; à revalider avec de vraies clés. |
| Tester le chatbot avec un **client Discord** | ⏳ À faire | Optionnel / à réaliser. |

### 🟩 Partie 3 : Suite du projet

| Composant | État | Détails |
| :--- | :---: | :--- |
| **Spring Cloud Config Service** (`config-service`) | ✅ Terminé | Port `8888`, fichiers dans `config-service/src/main/resources/config-repo`. |
| **Keycloak** (`OpenID Connect` / `JWT`) | ✅ Terminé | Royaume `ebank` importé au démarrage ; JWT vérifié par la Gateway et par chaque microservice. |
| **Application Angular** (`ebank-frontend`) | ✅ Terminé | Port `4200`, espaces client et conseiller, connexion Keycloak (OIDC + PKCE). |
| **Credit-Service** (Spring Boot + MCP) | ✅ Terminé | Port `8059`, demandes des deux canaux, décisions, tableau de bord, association Telegram. |
| **Apache Kafka** & **Data Analytics Service** (`analytics-service`) | ✅ Terminé | Port `8061`, Kafka Streams : nombre, débits et crédits par compte, par jour et par mois. |
| **Relevés Service** (`releves-service`) | ✅ Terminé | Port `8060`, Spring Batch, planification mensuelle, PDF. |

---

## 🏗️ Architecture implémentée : les deux parcours de dépôt

```mermaid
flowchart LR
    subgraph Canal1["Parcours 1 : Angular"]
        ANG["Application Angular"]
    end
    subgraph Canal2["Parcours 2 : Telegram"]
        TU["Client Telegram"] <--> TAPI["API Telegram"]
        TAPI <-->|"messages, confirmation"| BOT["ebank-bot :8058"]
        BOT <-->|"langage naturel"| LLM["LLM (Gemini)"]
    end
    KC["Keycloak :8080"]
    GW["gateway-service :9999"]
    CR["credit-service :8059"]
    EB["ebank-service :8057"]
    CS["customer-service :8056"]
    RE["releves-service :8060"]
    AN["analytics-service :8061"]
    K[("Kafka")]

    ANG -.->|"1. connexion OIDC + PKCE"| KC
    ANG -->|"2. REST + JWT du client"| GW
    GW -->|"JWT vérifié"| CR
    BOT -.->|"client_credentials (rôle BOT)"| KC
    BOT ==>|"MCP submitTelegramCreditRequest, après confirmation"| CR
    GW --> EB & CS & RE & AN
    BOT -->|"MCP"| EB & CS
    EB -->|"OpenFeign + Resilience4J"| CS
    EB -->|"operations-bancaires"| K --> AN
    RE -->|"Spring Batch lit les opérations"| EB
    CR --> D1[("credits-db")]
    RE --> D2[("releves-db")]
```

`discovery-service` (Eureka) et `config-service` sont utilisés par tous les services et omis du schéma pour la lisibilité.

### Dépôt depuis Telegram

```mermaid
sequenceDiagram
    actor C as Client
    participant A as Angular
    participant CR as credit-service
    participant B as ebank-bot
    participant L as Gemini
    C->>A: se connecte (Keycloak) et demande un code
    A->>CR: POST /telegram-links/generate (JWT du client)
    CR-->>A: code à usage unique (15 min)
    C->>B: /link CODE
    B->>CR: MCP linkTelegramAccount
    Note over CR: conversation Telegram ↔ customer_id vérifié
    C->>B: « je veux 20 000 MAD sur 24 mois »
    B->>L: message du client
    L-->>B: demande l'outil submitTelegramCreditRequest
    Note over B: appel retenu : rien n'est enregistré
    B-->>C: récapitulatif
    C->>B: CONFIRMER
    B->>CR: MCP submitTelegramCreditRequest (valeurs du récapitulatif)
    CR-->>B: référence CRD-…
    B-->>C: référence, statut « en attente »
```

### Choix de sécurité

- **Identité du client** : elle vient du claim `customer_id` du JWT, ou de l'association Telegram enregistrée par `credit-service`. Les en-têtes `X-User-Role` et `X-Customer-Id` lus par les contrôleurs sont toujours réécrits à partir du JWT vérifié (`JwtIdentityFilter`) : les envoyer soi-même est sans effet. Dans Keycloak, seul un administrateur peut modifier le numéro de client.
- **Le LLM ne décide de rien** : son appel à l'outil de dépôt est retenu. Seule la réponse CONFIRMER du client le déclenche, sans repasser par le LLM et avec les valeurs affichées. Une confirmation rejouée ne crée pas de doublon.
- **Outils du chatbot** : le client n'atteint que ses propres demandes, comptes et opérations. Il en va de même sur `/chat` pour un client (numéro lu dans son JWT) ; seul un conseiller dispose de tous les outils. Un dépôt par chatbot n'est possible que depuis Telegram.
- **Droits côté serveur** : chaque service vérifie le JWT et les rôles, même si on le joint sans passer par la Gateway. Les outils MCP exigent le rôle `BOT` et la Gateway ne les expose pas.

| Rôle | Droits |
| :--- | :--- |
| `CLIENT` | Déposer une demande ; consulter ses propres demandes, comptes et relevés ; enregistrer une opération sur ses comptes ; `/chat` limité à ses données |
| `CONSEILLER` | Consulter et traiter les demandes, tableaux de bord, clients, comptes et opérations, lancement des relevés, `/chat` |
| `BOT`, `SERVICE` | Comptes techniques : outils MCP du chatbot, appels internes |

---

## 🛠️ Stack Technique

- **Java :** `17`
- **Spring Boot :** `4.2.x`
- **Spring Cloud :** `2026.0.x` (Spring Cloud Gateway WebFlux, Netflix Eureka Server & Client, OpenFeign, Config Client)
- **Intelligence Artificielle & MCP :** Spring AI `2.1.1` (`spring-ai-starter-model-google-genai`, modèle Gemini, `MessageChatMemoryAdvisor`, `spring-ai-starter-mcp-server-webmvc` en mode `streamable`)
- **Tolérance aux pannes :** Resilience4J (`spring-cloud-starter-circuitbreaker-resilience4j`)
- **Persistance :** Spring Data JPA, une base H2 par service (en mémoire par défaut)
- **Documentation API :** `springdoc-openapi-starter-webmvc-ui` (`3.2.1`)
- **Outils :** Lombok, Spring Boot Actuator, Maven Wrapper (`mvnw`)
- **Sécurité / IAM :** Keycloak `26.4`, Spring Security (OAuth 2.0 Resource Server)
- **Frontend :** Angular `19`, `keycloak-js`
- **Event Streaming & Analytics :** Apache Kafka `4.1`, Kafka Streams
- **Traitement par lots :** Spring Batch `6`, OpenPDF
- **Messagerie :** API Bot Telegram

---

## 🧩 Structure des modules

| Service | Port | Base | Rôle et endpoints principaux |
| :--- | :---: | :--- | :--- |
| `discovery-service` | `8761` | — | Registre Eureka |
| `config-service` | `8888` | — | Configuration centralisée |
| `gateway-service` | `9999` | — | Point d'entrée : `/NOM-DU-SERVICE/**` |
| `customer-service` | `8056` | `customer-db` | `/customers`, MCP |
| `ebank-service` | `8057` | `accounts-db` | `/accounts`, `/accounts/customer/{id}`, `/accounts/{id}/operations`, `/accounts/monthly-activity`, MCP, producteur Kafka |
| `ebank-bot` | `8058` | — | Chatbot Telegram, `/chat` |
| `credit-service` | `8059` | `credits-db` | `/credits`, `/credits/customer/{id}`, `PATCH /credits/{id}/decision`, `/credits/stats`, `/telegram-links/**`, MCP |
| `releves-service` | `8060` | `releves-db` | `/statements/customer/{id}`, `/statements/{id}/download`, `POST /statements/generate?month=AAAA-MM` |
| `analytics-service` | `8061` | Store Kafka Streams | `/stats?period=JOUR&from=...&to=...` |
| `ebank-frontend` | `4200` | — | Application web |

---

## ▶️ Lancement

**Prérequis :** Java 17 ou plus, Docker, Node.js 20 ou 22.

1. Démarrer Keycloak et Kafka depuis la racine du projet :
   ```bash
   docker compose up -d
   ```
2. Renseigner les clés (voir le tableau ci-dessous) :
   ```bash
   cp ebank-bot/.env.example ebank-bot/.env
   ```
   Le script est lancé depuis la racine, où `ebank-bot/.env` est bien lu. Des variables d'environnement conviennent aussi.
3. Compiler et lancer les 9 microservices (Linux, macOS ou Git Bash). Les journaux sont dans `logs/` :
   ```bash
   ./scripts/start-all.sh
   ```
4. Lancer l'application web :
   ```bash
   cd ebank-frontend && npm install && npm start
   ```
5. Ouvrir <http://localhost:4200>. La Gateway découvre les services en 30 s environ après leur démarrage.

La documentation Swagger de chaque service est sur `http://localhost:PORT/swagger-ui.html` : coller un JWT dans **Authorize**. Eureka est sur <http://localhost:8761>.

Pour arrêter : `./scripts/stop-all.sh` puis `docker compose down`.

**Sans le script (Windows, IDE) :** lancer `mvnw.cmd spring-boot:run` dans chaque dossier, en commençant par `discovery-service`, `config-service` et `customer-service`, et en terminant par `ebank-bot` : il charge les outils MCP des autres services à son démarrage.

| Variable | Rôle | Sans elle |
| :--- | :--- | :--- |
| `TELEGRAM_BOT_TOKEN` | Jeton créé avec [@BotFather](https://t.me/BotFather) | Chatbot Telegram désactivé |
| `GEMINI_API_KEY` | Clé [Google AI Studio](https://aistudio.google.com/) | Le chatbot démarre mais ne comprend aucun message |

Les bases sont en mémoire : arrêter un service efface ses données. Pour les conserver, définir par exemple `CREDIT_DB_URL=jdbc:h2:file:./data/credits` (idem `EBANK_DB_URL` et `RELEVES_DB_URL`).

### Comptes de démonstration

| Utilisateur | Mot de passe | Rôle |
| :--- | :--- | :--- |
| `ilyas`, `mohamed`, `amira` | identique au nom | Client (numéros 1, 2 et 3). Chacun a déjà une demande de crédit de démonstration |
| `conseiller` | `conseiller` | Conseiller |
| `admin` | `admin` | Administration de Keycloak, <http://localhost:8080> |

> Ces mots de passe et les secrets du royaume Keycloak sont publics et réservés à une machine de développement.

---

## ✅ Scénarios à tester

**1. Deux dépôts, un seul client**
1. Connecté en `ilyas`, ouvrir **Demandes de crédit**, saisir un montant, une durée et un type, puis confirmer : une référence s'affiche.
2. Ouvrir **Liaison Telegram**, générer un code et l'envoyer au bot : `/link CODE`.
3. Écrire au bot « je veux un crédit de 20 000 MAD sur 24 mois ». Répondre **ANNULER** au récapitulatif : aucune demande n'apparaît.
4. Recommencer et répondre **CONFIRMER** : le bot renvoie une référence et la demande apparaît dans **Demandes de crédit** (bouton **Actualiser**).

**2. Décision du conseiller**
1. Dans une fenêtre privée, se connecter en `conseiller`. Les deux nouvelles demandes sont dans **Traitement crédits**.
2. Accepter ou refuser celle de Telegram avec un motif. Le nouveau statut et le motif s'affichent dans l'espace client après **Actualiser**.
3. **Tableau de bord** : compteurs, délai moyen et filtre sur la période de dépôt.

**3. Extension choisie : suivi des demandes via Telegram**
Envoyer `/mescredits` au bot, ou demander « où en est mon crédit ? ». Les outils MCP `getMyCreditRequests` et `getMyCreditRequestByReference` ne renvoient que les demandes du client associé.

**4. Droits appliqués par l'API**
```bash
token() { curl -s localhost:8080/realms/ebank/protocol/openid-connect/token -d grant_type=password -d client_id=ebank-demo-cli -d username=$1 -d password=$1 | sed 's/.*"access_token":"\([^"]*\)".*/\1/'; }
api() { curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $(token $1)" -H 'Content-Type: application/json' "${@:3}" "localhost:9999/CREDIT-SERVICE$2"; }

api mohamed /credits/1                                    # 403 : demande d'un autre client
api mohamed /credits/1 -H 'X-User-Role: CONSEILLER'       # 403 : en-tête falsifié, ignoré
api ilyas /credits/stats                                  # 403 : tableau de bord
api ilyas /credits/1/decision -X PATCH -d '{"status":"REFUSEE","reason":"x"}'  # 403 : décision
```

**5. Statistiques temps réel (Kafka)**
En `conseiller`, ouvrir **Analytics Temps Réel**. En `ilyas`, enregistrer une opération dans **Comptes & Opérations** : les totaux du conseiller changent seuls en 5 secondes environ.

**6. Relevés mensuels (Spring Batch)**
1. En `conseiller`, ouvrir **Relevés (Spring Batch)** et lancer le job sur le mois précédent : 6 relevés créés (2 comptes actifs par client).
2. Relancer le même mois : 0 créé, 6 déjà existants. Un mois non terminé est refusé.
3. En `ilyas`, ouvrir **Relevés mensuels**, vérifier les montants et télécharger le PDF.

**7. Panne de `credit-service`**
Arrêter le service avant de confirmer sur Telegram : le bot annonce l'indisponibilité et conserve la saisie. Avec une base persistante (`CREDIT_DB_URL`), relancer le service puis répondre de nouveau CONFIRMER dépose la demande une seule fois.

### Tests automatisés

```bash
for s in config-service customer-service ebank-service credit-service analytics-service releves-service ebank-bot; do (cd $s && ./mvnw -q test); done
(cd ebank-frontend && npm test -- --watch=false --browsers=ChromeHeadless)
```

Ils couvrent les règles de l'énoncé : droits, décision définitive, dépôt Telegram sans confirmation, calculs et unicité des relevés, doublons Kafka.

---

## 📸 Captures d'écran & Tests réalisés

### 1. Microservice `customer-service` (Port `8056`)

- **Liste des clients (`GET http://localhost:8056/customers`) :**

![Liste des clients - customer-service](Images/1.png)

- **Consultation d'un client par ID (`GET http://localhost:8056/customers/2`) :**

![Client par ID - customer-service](Images/2.png)

- **Tests OpenAPI / Swagger UI (`customer-rest-controller`) :**

![Swagger UI - customer-service](Images/3.png)

---

### 2. Microservice `ebank-service` (Port `8057`)

- **Liste des comptes bancaires (`GET http://localhost:8057/accounts`) :**

![Liste des comptes - ebank-service](Images/4.png)

- **Consultation d'un compte par ID (`GET http://localhost:8057/accounts/{id}`) :**

![Compte par ID - ebank-service](Images/5.png)

- **Tests OpenAPI / Swagger UI (`ebank-rest-controller` - `GET /accounts` & `POST /accounts`) :**

![Swagger UI GET et POST - ebank-service](Images/6.png)

- **Tests OpenAPI / Swagger UI (`ebank-rest-controller` - `POST /accounts` & `GET /accounts/{id}`) :**

![Swagger UI POST et GET by ID - ebank-service](Images/7.png)

---

### 3. API Gateway `gateway-service` (Port `9999`) — Routage statique

- **Routage vers `customer-service` via la Gateway (`GET http://localhost:9999/customers`) :**

![Gateway vers customers](Images/8.png)

- **Routage vers `ebank-service` via la Gateway (`GET http://localhost:9999/accounts`) :**

![Gateway vers accounts](Images/9.png)

---

### 4. Service Discovery `discovery-service` (Eureka Server — Port `8761`) & Routage dynamique

- **Enregistrement des instances sur le dashboard Eureka (`CUSTOMER-SERVICE`, `EBANK-SERVICE`, `GATEWAY-SERVICE`) :**

![Dashboard Eureka - instances enregistrées](Images/10.png)

- **Routage dynamique vers `CUSTOMER-SERVICE` via la Gateway (`GET http://localhost:9999/CUSTOMER-SERVICE/customers`) :**

![Routage dynamique Gateway vers CUSTOMER-SERVICE](Images/11.png)

- **Routage dynamique vers `EBANK-SERVICE` via la Gateway (`GET http://localhost:9999/EBANK-SERVICE/accounts`) :**

![Routage dynamique Gateway vers EBANK-SERVICE](Images/12.png)

---

### 5. Communication inter-services (**OpenFeign**) & Circuit Breaker (**Resilience4J**)

- **Consultation d'un compte par ID avec récupération du client via OpenFeign (`GET http://localhost:9999/EBANK-SERVICE/accounts/{id}`) :**

![OpenFeign - détail compte avec client](Images/13.png)

- **Réponse de secours (`fallbackMethod = "getDefaultCustomer"`) via Resilience4J lorsque `customer-service` est indisponible (`name: "NoName"`, `email: "noEmail"`) :**

![Circuit Breaker Resilience4J - fallback client](Images/14.png)

---

### 6. Microservice Agent IA `ebank-bot` (Port `8058` — Spring AI / OpenAI `gpt-4o`)

- **Test via navigateur (`GET http://localhost:8058/chat?query=C%27est%20quoi%20Java%20?`) :**

![Test navigateur - ebank-bot](Images/15.png)

- **Test OpenAPI / Swagger UI (`ebank-chatbot-controller` - `GET /chat?query=Bonjour&conversationId=default`) :**

![Swagger UI - ebank-bot](Images/16.png)

---

### 7. Application Angular

- **Espace client : demandes des deux canaux**

![Demandes du client](Images/17.png)

- **Espace client : relevé mensuel**

![Relevé mensuel](Images/18.png)

- **Espace conseiller : tableau de bord des crédits**

![Tableau de bord des crédits](Images/19.png)

- **Espace conseiller : opérations en temps réel (Kafka Streams)**

![Opérations en direct](Images/20.png)

---

## 👥 Auteurs (Travail de groupe)

- **Ilyas SEKHSOUKHI**
- **Mohamed Benaounia**
- **Youness Mhanna**
- **Mehdi Amekyoud**
