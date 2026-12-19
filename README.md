# E-Bank — Architecture Micro-services Agentiques

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.1-6DB33F?logo=springboot&logoColor=white)
![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-Microservices-6DB33F?logo=spring&logoColor=white)
![MCP](https://img.shields.io/badge/Protocol-MCP%20Streamable%20HTTP-7C3AED)
![Angular](https://img.shields.io/badge/Frontend-Angular-DD0031?logo=angular&logoColor=white)
![Telegram](https://img.shields.io/badge/Bot-Telegram%20API-26A5E4?logo=telegram&logoColor=white)

> Projet de groupe réalisé dans le cadre du module **Architecture JEE et Java avancé** (`ma.mundiapolis`).  
> L'objectif est de concevoir et implémenter une plateforme **E-Bank** basée sur une architecture **micro-services Spring Boot / Spring Cloud** enrichie d'une **couche agentique IA** s'appuyant sur un **LLM** et le protocole **MCP (Model Context Protocol)**.

---

## Équipe du projet

| Membre | Rôle / Contribution |
| :--- | :--- |
| **Ilyas SEKHSOUKHI** | À compléter |
| **Mouhamed Benaounia** | À compléter |
| **Youness Mhanna** | À compléter |
| **Mehdi Amekyoud** | À compléter |

---

## Description des composants

### Clients
- **Application Angular** : interface web cliente communiquant avec le backend via des requêtes HTTP transitant par l'API Gateway.
- **Utilisateur Telegram** : interagit avec l'assistant bancaire intelligent via un bot connecté à l'API Telegram.

### API Gateway
- **API Gateway (Spring Cloud Gateway / Zuul)** : point d'entrée unique des requêtes HTTP provenant de l'application Angular. Elle assure le routage dynamique vers les microservices (`Customer Service`, `Ebank Service`, `Ebank Chatbot Service`) grâce au `Discovery Service`.

### Microservices métier (Spring Boot)
- **Customer Service** : gestion des clients. Expose des endpoints REST ainsi que des outils métiers via **MCP Streamable HTTP** pour l'Agent IA.
- **Ebank Service** : gestion des opérations et comptes bancaires. Communique avec `Customer Service` via **REST / OpenFeign** protégé par un **Circuit Breaker (Resilience4j)**, et expose ses outils métiers via **MCP Streamable HTTP**.
- **Ebank Chatbot Service** : orchestre les échanges avec **Telegram API** (abonnement, réception des messages et envoi des réponses) ainsi que les requêtes HTTP entrantes depuis la Gateway, et délègue le raisonnement à l'**Agent IA**.

### Couche Agentique / IA
- **Agent IA** : interprète les demandes des utilisateurs, sollicite le **LLM** et appelle dynamiquement les outils exposés par `Customer Service` et `Ebank Service` via **MCP Streamable HTTP**.
- **LLM** : modèle de langage utilisé par l'Agent IA pour la compréhension et la génération des réponses.

### Infrastructure transverse
- **Discovery Service** : enregistrement et découverte des microservices et de la Gateway.
- **Spring Cloud Config Service** : gestion centralisée de la configuration de la Gateway et de l'ensemble des microservices.

---

## Flux et protocoles de communication

| Flux | Protocole / Technologie | Description |
| :--- | :--- | :--- |
| Frontend → Gateway → Microservices | HTTP / REST | Routage des requêtes clients vers les services métier |
| `Customer Service` ↔ `Ebank Service` | REST · OpenFeign · Resilience4j | Communication inter-services avec mécanisme de Circuit Breaker |
| `Agent IA` → `Customer Service` / `Ebank Service` | MCP Streamable HTTP | Exposition et invocation d'outils métiers par l'agent IA |
| `Telegram API` ↔ `Ebank Chatbot Service` | HTTP / Webhook / Polling | Abonnement, réception des messages et envoi des réponses |
| Gateway & Microservices → `Discovery Service` | Service Discovery | Enregistrement et résolution dynamique des instances |
| Gateway & Microservices ← `Spring Cloud Config Service` | Config Server | Distribution centralisée de la configuration |

---

## Stack technique

- **Langage** : Java 17
- **Backend** : Spring Boot (`4.2.1` dans le projet racine actuel), Spring Cloud (Gateway / Zuul, Discovery Service, Config Service, OpenFeign)
- **Résilience** : Resilience4j (Circuit Breaker)
- **IA & Agentique** : Agent IA, LLM, MCP (Streamable HTTP)
- **Frontend** : Angular
- **Messagerie** : Telegram API
- **Build** : Maven (`mvnw` / `mvnw.cmd`)

---

## Structure actuelle du dépôt

> Le dépôt est actuellement en phase d'initialisation (`pom.xml` racine Spring Boot). Cette section sera mise à jour au fur et à mesure de l'ajout des différents modules et services.

```text
e-bank-microservices-agentic-architecture/
├── docs/
│   └── architecture.jpg         # Schéma global de l'architecture
├── src/                         # Squelette Spring Boot initial (ma.mundiapolis)
├── pom.xml                      # Configuration Maven (Java 17, Spring Boot 4.2.1)
├── mvnw / mvnw.cmd              # Maven Wrapper
└── README.md
```

---

## Prérequis et démarrage

### Prérequis
- **JDK 17** ou supérieur
- **Maven 3.9+** (ou utiliser le wrapper `./mvnw` / `mvnw.cmd` inclus)
- **Node.js & Angular CLI** (pour l'application Angular)
- Un compte/token **Bot Telegram** (via `@BotFather`) pour `Ebank Chatbot Service`
- Un accès à un **LLM** (local ou API distante) pour l'Agent IA

### Cloner le dépôt

```bash
git clone https://github.com/Ilyas-SEKHSOUKHI/e-bank-microservices-agentic-architecture.git
cd e-bank-microservices-agentic-architecture
```

### Compiler le projet initial

```bash
# Linux / macOS
./mvnw clean test

# Windows (PowerShell / CMD)
.\mvnw.cmd clean test
```

### Ordre de démarrage recommandé (architecture cible)

Une fois l'ensemble des modules intégrés :
1. **Spring Cloud Config Service**
2. **Discovery Service**
3. **Customer Service** & **Ebank Service**
4. **API Gateway**
5. **Ebank Chatbot Service** (connecté à Telegram API et à l'Agent IA / LLM)
6. **Application Angular**

---

## Workflow Git

- `main` : branche principale stable
- Branches personnelles / fonctionnalités (ex. `ilyas`, `feat/...`) : développement de chaque composant avant intégration via Pull Request.

---