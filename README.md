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
| Développer l'Agent AI basé sur **Spring AI** (`ebank-bot`) | ✅ Terminé | Port `8058`, Spring AI `2.1.0` (`spring-ai-starter-model-openai`, modèle `gpt-4o`, variable `${OPENAI_API_KEY}`), `EbankAIAgent` avec `MessageChatMemoryAdvisor` (`ChatMemory.CONVERSATION_ID`), enregistré sur Eureka. |
| Exposer les fonctionnalités de `customer-service` via **MCP** | ✅ Terminé | Dépendance `spring-ai-starter-mcp-server-webmvc`, protocole `streamable` (`spring.ai.mcp.server.protocol=streamable`) et annotations `@McpTool` sur `getAllCustomers`, `findCustomerById` et `saveCustomer`. |
| Exposer les fonctionnalités de `ebank-service` via **MCP** | ⏳ À faire | À implémenter dans `ebank-service`. |
| Tester le chatbot avec un **client REST** / Swagger-UI | ✅ Terminé | Endpoint `GET /chat?query=...&conversationId=...` (`EbankChatbotController`) testé dans le navigateur et via Swagger-UI (`Images/15.png`, `Images/16.png`). |
| Tester les micro-services via **MCP Client** | ⏳ À faire | À réaliser. |
| Connecter le chatbot (`ebank-bot`) aux micro-services via **MCP** | ⏳ À faire | Client MCP à brancher dans `ebank-bot`. |
| Tester le chatbot avec un **Client Telegram** | ⏳ À faire | Intégration `Telegram API` à implémenter. |
| Tester le chatbot avec un **client Discord** | ⏳ À faire | Optionnel / à réaliser. |

### 🟩 Partie 3 : Extensions de l'architecture cible (en prévision)

| Composant | État | Rôle prévu |
| :--- | :---: | :--- |
| **Spring Cloud Config Service** | ⏳ À faire | Configuration centralisée pour la Gateway et l'ensemble des microservices (`spring.cloud.config.enabled=false` pour l'instant). |
| **Keycloak** (`OpenID Connect` / `JWT`) | ⏳ À faire | Authentification des utilisateurs (Angular) et sécurisation de l'API Gateway par JWT. |
| **Application Angular** | ⏳ À faire | Frontend web de la plateforme E-Bank. |
| **Credit-Service** (Spring Boot + MCP) | ⏳ À faire | Gestion des crédits bancaires et exposition d'outils MCP vers l'Agent IA. |
| **Apache Kafka** & **Data Analytics Service** (Kafka Streams) | ⏳ À faire | Streaming d'événements émis par `Ebank Service` et analytique temps réel exposée en REST. |
| **Relevés Service** (Spring Batch + `BD Relevés` + Planification mensuelle) | ⏳ À faire | Génération mensuelle des relevés et lecture des opérations par l'Agent IA. |

---

## 🏗️ Architecture actuelle (implémentée dans ce dépôt)

```mermaid
flowchart LR
    Client["Client / Navigateur / Swagger-UI"] --> GW["gateway-service (:9999)"]
    GW -->|"/CUSTOMER-SERVICE/**"| CS["customer-service (:8056 · MCP streamable)"]
    GW -->|"/EBANK-SERVICE/**"| ES["ebank-service (:8057)"]
    GW -.->|"/EBANK-BOT/**"| BOT["ebank-bot (:8058 · Spring AI / gpt-4o)"]
    ES -->|"OpenFeign + Resilience4J"| CS
    BOT -.->|"Register"| EUREKA["discovery-service (:8761 / Eureka)"]
    GW -.->|"Discovery"| EUREKA
    CS -.->|"Register"| EUREKA
    ES -.->|"Register"| EUREKA
    CS --> DB1[("H2: customer-db")]
    ES --> DB2[("H2: accounts-db")]
    BOT --> OPENAI["OpenAI API (gpt-4o)"]
```

---

## 🛠️ Stack Technique

### Implémentée actuellement
- **Java :** `17`
- **Spring Boot :** `4.2.0`
- **Spring Cloud :** `2026.0.0` (Spring Cloud Gateway WebFlux, Netflix Eureka Server & Client, OpenFeign, Config Client)
- **Intelligence Artificielle & MCP :** Spring AI `2.1.0` (`spring-ai-starter-model-openai`, modèle `gpt-4o`, `MessageChatMemoryAdvisor`, `spring-ai-starter-mcp-server-webmvc` en mode `streamable`)
- **Tolérance aux pannes :** Resilience4J (`spring-cloud-starter-circuitbreaker-resilience4j`)
- **Persistance :** Spring Data JPA, H2 Database (en mémoire)
- **Documentation API :** `springdoc-openapi-starter-webmvc-ui` (`3.2.1`)
- **Outils :** Lombok, Spring Boot Actuator, Maven Wrapper (`mvnw`)

### Prévue dans l'architecture cible
- **Sécurité / IAM :** Keycloak (`OpenID Connect`, `JWT`)
- **Frontend :** Angular
- **Event Streaming & Analytics :** Apache Kafka, Kafka Streams
- **Traitement par lots :** Spring Batch + planification mensuelle + base dédiée (`BD Relevés`)
- **Messagerie :** Telegram API

---

## 🧩 Structure des modules actuels

| Service | Port | Base de données | Endpoints / Rôle |
| :--- | :---: | :--- | :--- |
| `discovery-service` | `8761` | — | Dashboard Eureka (`/`), registre des microservices |
| `customer-service` | `8056` | `jdbc:h2:mem:customer-db` | `GET /customers`, `GET /customers/{id}`, `POST /customers` + **MCP Server (`streamable`)** : `getAllCustomers`, `findCustomerById`, `saveCustomer` |
| `ebank-service` | `8057` | `jdbc:h2:mem:accounts-db` | `GET /accounts`, `GET /accounts/{id}`, `POST /accounts` (OpenFeign + Resilience4J) |
| `gateway-service` | `9999` | — | Routage dynamique via Eureka : `/CUSTOMER-SERVICE/**`, `/EBANK-SERVICE/**`, `/EBANK-BOT/**` |
| `ebank-bot` | `8058` | — | `GET /chat?query=...&conversationId=...` (`EbankChatbotController` / `EbankAIAgent` — Spring AI `2.1.0`, OpenAI `gpt-4o`, mémoire de conversation) |

---

## ▶️ Lancement des services (État actuel)

Dans des terminaux distincts, lancer d'abord le serveur de découverte puis les autres microservices depuis leurs répertoires respectifs :

1. **Discovery Service (`8761`) :**
   ```bash
   cd discovery-service
   ./mvnw spring-boot:run
   ```
2. **Customer Service (`8056`) :**
   ```bash
   cd customer-service
   ./mvnw spring-boot:run
   ```
3. **E-Bank Service (`8057`) :**
   ```bash
   cd ebank-service
   ./mvnw spring-boot:run
   ```
4. **Gateway Service (`9999`) :**
   ```bash
   cd gateway-service
   ./mvnw spring-boot:run
   ```
5. **E-Bank Bot (`8058`) :**
   > Nécessite la variable d'environnement `OPENAI_API_KEY`.
   ```bash
   cd ebank-bot
   ./mvnw spring-boot:run
   ```

> **Accès utiles :**
> - **Eureka Dashboard (`discovery-service`) :** `http://localhost:8761`
> - **Swagger UI `customer-service` :** `http://localhost:8056/swagger-ui.html`
> - **Swagger UI `ebank-service` :** `http://localhost:8057/swagger-ui.html`
> - **Swagger UI `ebank-bot` :** `http://localhost:8058/swagger-ui.html`
> - **Console H2 `ebank-service` :** `http://localhost:8057/h2-console`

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

## 👥 Auteurs (Travail de groupe)

- **Ilyas SEKHSOUKHI**
- **Mohamed Benaounia**
- **Youness Mhanna**
- **Mehdi Amekyoud**
