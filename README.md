# 🏦 Plateforme E-Banking Microservices & Agent AI (Spring Boot / Spring Cloud / Spring AI)

> **Auteur :** **Ilyas SEKHSOUKHI**  
> **Module :** Architecture JEE et Java avancé — Mundiapolis (`org.mundiapolis`)

Ce dépôt contient l'implémentation progressive d'une architecture **Microservices E-Banking** basée sur **Spring Boot** et **Spring Cloud**, évoluant vers l'intégration d'un **Agent AI** avec **Spring AI** et le protocole **MCP (Model Context Protocol)**.

---

## 📚 Références du Projet

- **Présentation du Projet :** [YouTube - Présentation du Projet](https://www.youtube.com/watch?v=ua5XHtSPI3Y)
- **Concepts de base des architectures micro-services :** [YouTube - Concepts de base](https://www.youtube.com/watch?v=o2hUBJXkRgo)
- **Partie 1 du projet :** [YouTube - Partie 1](https://www.youtube.com/watch?v=cdFz3VemT1Q)
- **Partie 2 du projet :** [YouTube - Partie 2](https://www.youtube.com/watch?v=JHvxSZTWSsY)

---

## 📊 État d'avancement du projet

### 🟦 Partie 1 : Architecture Microservices Backend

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
| Développer l'Agent AI basé sur **Spring AI** | 🚧 En cours | Module `ebank-bot` initialisé avec Spring AI `2.1.0` (`spring-ai-starter-model-openai`, modèle `gpt-4o`, variable `${OPENAI_API_KEY}`) et client Eureka activé ; logique de l'agent/contrôleur à implémenter. |
| Exposer les fonctionnalités des micro-services via **MCP** | ⏳ À faire | Non démarré |
| Tester les micro-services via **MCP Client** | ⏳ À faire | Non démarré |
| Connecter le chatbot avec les micro-services via **MCP** | ⏳ À faire | Non démarré |
| Tester le chatbot avec un **client REST** | ⏳ À faire | Non démarré |
| Tester le chatbot avec un **Client Telegram** | ⏳ À faire | Non démarré |
| Tester le chatbot avec un **client Discord** | ⏳ À faire | Non démarré |

---

## 🏗️ Architecture actuelle (implémentée)

```mermaid
flowchart LR
    Client["Client / Navigateur / Swagger-UI"] --> GW["gateway-service (:9999)"]
    GW -->|"/CUSTOMER-SERVICE/**"| CS["customer-service (:8056)"]
    GW -->|"/EBANK-SERVICE/**"| ES["ebank-service (:8057)"]
    ES -->|"OpenFeign + Resilience4J"| CS
    BOT["ebank-bot (:8080 / Spring AI - En cours)"] -.->|"Register"| EUREKA["discovery-service (:8761 / Eureka)"]
    GW -.->|"Discovery"| EUREKA
    CS -.->|"Register"| EUREKA
    ES -.->|"Register"| EUREKA
    CS --> DB1[("H2: customer-db")]
    ES --> DB2[("H2: accounts-db")]
```

---

## 🛠️ Stack Technique

- **Java :** `17`
- **Spring Boot :** `4.2.0`
- **Spring Cloud :** `2026.0.0` (Spring Cloud Gateway WebFlux, Netflix Eureka Server & Client, OpenFeign, Config Client)
- **Intelligence Artificielle :** Spring AI `2.1.0` (`spring-ai-starter-model-openai`, modèle `gpt-4o`)
- **Tolérance aux pannes :** Resilience4J (`spring-cloud-starter-circuitbreaker-resilience4j`)
- **Persistance :** Spring Data JPA, H2 Database (en mémoire)
- **Documentation API :** `springdoc-openapi-starter-webmvc-ui` (`3.2.1`)
- **Outils :** Lombok, Spring Boot Actuator, Maven Wrapper (`mvnw`)

---

## 🧩 Structure des modules actuels

| Service | Port | Base de données | Endpoints / Rôle |
| :--- | :---: | :--- | :--- |
| `discovery-service` | `8761` | — | Dashboard Eureka (`/`), registre des microservices |
| `customer-service` | `8056` | `jdbc:h2:mem:customer-db` | `GET /customers`, `GET /customers/{id}`, `POST /customers` |
| `ebank-service` | `8057` | `jdbc:h2:mem:accounts-db` | `GET /accounts`, `GET /accounts/{id}`, `POST /accounts` |
| `gateway-service` | `9999` | — | Routage dynamique via Eureka : `/CUSTOMER-SERVICE/**`, `/EBANK-SERVICE/**` |
| `ebank-bot` | `8080` *(défaut)* | — | Microservice Agent AI (Spring AI `2.1.0` / OpenAI `gpt-4o`, enregistré sur Eureka — *en cours*) |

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
5. **E-Bank Bot (`8080` par défaut — *en cours de développement*) :**
   > Nécessite la variable d'environnement `OPENAI_API_KEY`.
   ```bash
   cd ebank-bot
   ./mvnw spring-boot:run
   ```

> **Accès utiles :**
> - **Eureka Dashboard (`discovery-service`) :** `http://localhost:8761`
> - **Swagger UI `customer-service` :** `http://localhost:8056/swagger-ui.html`
> - **Swagger UI `ebank-service` :** `http://localhost:8057/swagger-ui.html`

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

## 👤 Auteur

**Ilyas SEKHSOUKHI**
