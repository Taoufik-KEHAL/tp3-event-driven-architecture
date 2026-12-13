# Activité Pratique N°3 — Event Driven Architecture : CQRS et Event Sourcing avec Axon

**Module :** Systèmes Distribués Agentiques — Pr. Mohamed YOUSSFI
**Formation :** Master SDIA — ENSET Mohammedia — 2026-2027
**Réalisé par :** Taoufik KEHAL

## Objectif

Mettre en œuvre les patterns d'architecture **Event Sourcing** et **CQRS** (Command Query Responsibility Segregation)
avec **Spring Boot**, le framework **Axon** et **Axon Server**.

L'exemple est une application de **gestion de comptes bancaires** permettant de créer un compte, de l'activer,
d'effectuer des opérations de crédit et de débit, de modifier son statut, de consulter le relevé des opérations
et de suivre les transactions **en temps réel**.

Au lieu de stocker l'état courant d'un compte, l'application stocke la **suite des événements** qui lui sont arrivés
(compte créé, activé, crédité, débité…). L'état est recalculé à partir de cet historique, qui n'est jamais modifié.

## Architecture

```
                 ┌──────────────────── CÔTÉ COMMANDE (écriture) ─────────────────────┐
POST / PUT ────> │ AccountCommandController ──> CommandGateway ──> AccountAggregate  │
                 │                                          1. décision (règles)     │
                 │                                          2. émission d'événements │
                 └───────────────────────────────────────────────────┬───────────────┘
                                                                     ▼
                                              ┌──────────────────────────────────────┐
                                              │ Event Store (Axon Server)            │
                                              │ AccountCreated, AccountCredited, ... │
                                              └──────────────────────┬───────────────┘
                 ┌──────────────────── CÔTÉ LECTURE (requêtes) ──────▼───────────────┐
                 │ AccountEventHandler (@EventHandler) : projection des événements   │
                 │        └──> tables ACCOUNT, ACCOUNT_OPERATION (PostgreSQL)        │
GET ───────────> │ AccountQueryController ──> QueryGateway ──> AccountQueryHandler   │
GET (SSE) ─────> │ /watch : abonnement, mises à jour poussées par QueryUpdateEmitter │
                 └───────────────────────────────────────────────────────────────────┘
```

- **Côté commande** : les requêtes REST sont transformées en commandes envoyées par le `CommandGateway`.
  L'agrégat `AccountAggregate` applique la **fonction de décision** (`@CommandHandler`) : il vérifie les règles métier
  (solde initial positif, compte activé, solde suffisant), puis émet des événements avec `AggregateLifecycle.apply()`.
  Son état est ensuite modifié par la **fonction d'évolution** (`@EventSourcingHandler`).
- **Event Store** : les événements sont ajoutés à l'Event Store et ne sont jamais modifiés.
  L'agrégat est reconstruit à chaque commande en rejouant ses événements.
- **Côté lecture** : les `@EventHandler` projettent les événements dans une base relationnelle dédiée à la lecture
  (entités JPA `Account` et `AccountOperation`). Les requêtes passent par le `QueryGateway` et sont traitées
  par des `@QueryHandler`.
- **Temps réel** : une requête d'abonnement (*subscription query*) renvoie un flux SSE (`Flux` de Project Reactor),
  alimenté par le `QueryUpdateEmitter` à chaque nouvelle opération.
- **Axon Server** : il remplace l'Event Store relationnel et achemine les commandes, les requêtes et les événements
  entre les applications, par gRPC.

## Travail demandé

1. Initialiser le projet Spring Boot (Web, Spring Data JPA, PostgreSQL, Lombok) avec Axon Framework et Swagger,
   en excluant d'abord `axon-server-connector` pour démarrer avec un Event Store local
2. Développer le côté commande : contrôleur, commandes, agrégat `AccountAggregate` (`@CommandHandler`, `@EventSourcingHandler`)
3. Implémenter les événements et leur sérialisation en JSON
4. Persister les données dans PostgreSQL, lancé avec Docker Compose (avec pgAdmin)
5. Développer le côté lecture : entités JPA, projection des événements (`@EventHandler`), requêtes (`@QueryHandler`)
6. Diffuser les opérations en temps réel avec Server-Sent Events (`Flux`, `QueryUpdateEmitter`)
7. Intégrer Axon Server

## Technologies

- Java 21, Spring Boot 4.1.3
- Axon Framework 4.13.2, Axon Server
- Spring Data JPA, PostgreSQL 17, pgAdmin
- Project Reactor (SSE)
- springdoc-openapi (Swagger UI)
- Docker Compose

## Organisation du code

```
src/main/java/ma/enset/accounts/
├── commands/
│   ├── aggregates/    AccountAggregate
│   ├── commands/      AddAccountCommand, CreditAccountCommand, DebitAccountCommand, UpdateAccountStatusCommand
│   └── controllers/   AccountCommandController
├── query/
│   ├── controllers/   AccountQueryController
│   ├── entities/      Account, AccountOperation
│   ├── handlers/      AccountEventHandler (projection), AccountQueryHandler
│   ├── queries/       GetAllAccountsQuery, GetAccountStatementQuery, WatchEventQuery
│   └── repositories/  AccountRepository, AccountOperationRepository
└── common/
    ├── dtos/          DTO des requêtes HTTP et du relevé
    ├── enums/         AccountStatus, OperationType
    └── events/        AccountCreatedEvent, AccountActivatedEvent, AccountCreditedEvent,
                       AccountDebitedEvent, AccountStatusUpdatedEvent
```

Le package `common` contient ce que partagent les deux côtés, en particulier les **événements**,
qui sont le contrat entre l'écriture et la lecture.

## Récupérer et lancer le projet

```bash
git clone https://github.com/Taoufik-KEHAL/tp3-event-driven-architecture.git
cd tp3-event-driven-architecture
docker compose up -d        # PostgreSQL, pgAdmin et Axon Server
./mvnw spring-boot:run      # l'application, sur le port 8066
```

| Service | Adresse |
|---|---|
| Application (Swagger UI) | http://localhost:8066/swagger-ui.html |
| Console Axon Server | http://localhost:8024 |
| Axon Server (gRPC, utilisé par l'application) | localhost:8124 |
| pgAdmin | http://localhost:5050 (admin@admin.com / admin) |
| PostgreSQL | localhost:5432, base `accounts_db` (admin / admin) |

Dans pgAdmin, le serveur PostgreSQL se déclare avec l'hôte `postgres` (nom du service sur le réseau Docker),
et non `localhost`.

## Endpoints

**Côté commande** (`/commands/accounts`)

| Méthode | Chemin | Corps | Effet |
|---|---|---|---|
| POST | `/add` | `{"initialBalance": 1000, "currency": "MAD"}` | Crée et active un compte ; renvoie son identifiant |
| POST | `/credit` | `{"accountId": "...", "amount": 500, "currency": "MAD"}` | Crédite le compte |
| POST | `/debit` | `{"accountId": "...", "amount": 200, "currency": "MAD"}` | Débite le compte (refusé si solde insuffisant) |
| PUT | `/status` | `{"accountId": "...", "status": "SUSPENDED"}` | Change le statut |
| GET | `/events/{accountId}` | — | Historique brut du compte dans l'Event Store |

Une règle métier violée renvoie une erreur **400** avec son message, et aucun événement n'est enregistré.

**Côté lecture** (`/query/accounts`)

| Méthode | Chemin | Résultat |
|---|---|---|
| GET | `/all` | Liste des comptes |
| GET | `/statement/{accountId}` | Compte et liste de ses opérations |
| GET | `/watch/{accountId}` | Flux SSE : opérations existantes, puis chaque nouvelle opération en temps réel |

Le flux temps réel s'observe dans un terminal :

```bash
curl -N http://localhost:8066/query/accounts/watch/<accountId>
```

## Remarques techniques

- **Versions** : la vidéo utilise Spring Boot 3 et Axon 4.10. Le projet utilise Spring Boot 4.1.3 et Axon **4.13.2**,
  la version d'Axon 4 qui prend en charge Spring Boot 4 et Jackson 3, avec la même API que la vidéo.
- **Sérialisation** : les événements, commandes et requêtes sont sérialisés en JSON avec `jackson3`
  (au lieu de `jackson` dans la vidéo), qui correspond au Jackson 3 de Spring Boot 4.
- **Tables** : avec PostgreSQL, `spring.jpa.hibernate.ddl-auto=update` est nécessaire pour que les tables
  d'Axon et de la projection soient créées.
- **Rejeu** : à son premier démarrage, une projection reprend l'Event Store depuis le début ; sa position est ensuite
  mémorisée dans la table `token_entry`. Une nouvelle vue peut ainsi être construite après coup à partir de tout l'historique.
- **Temps réel** : `spring.mvc.async.request-timeout=-1` évite que le serveur coupe le flux SSE au bout de 30 secondes.
- **Docker Compose** : le nom de projet est fixé (`name:`) pour que les conteneurs et les volumes restent les mêmes
  quel que soit le nom du dossier.
- **Licence d'Axon Server** : les versions récentes d'Axon Server affichent une évaluation de 14 jours sans licence ;
  l'usage en développement relève du plan Developer gratuit d'AxonIQ. Sans Axon Server, l'application fonctionne aussi
  avec l'Event Store relationnel : il suffit d'exclure de nouveau `axon-server-connector` dans le `pom.xml`.
- **IntelliJ** : le wrapper Maven télécharge Maven 3.10, que certaines versions d'IntelliJ ne savent pas importer
  (« Unable to create injector ») ; il faut alors choisir *Bundled (Maven 3)* dans les réglages Maven d'IntelliJ.
  En ligne de commande, `./mvnw` fonctionne normalement.

Les captures des tests de chaque étape se trouvent dans le dossier `captures/`.
