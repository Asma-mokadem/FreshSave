# FreshSave

Application Android de gestion des aliments et de reduction du gaspillage alimentaire.
Projet universitaire - Architecture SOA et Services Web (realisation individuelle).

## Architecture

    Android (Retrofit)
         | REST/JSON
    API Gateway (Spring Cloud Gateway)
         | REST/JSON
    Food Service (REST + PostgreSQL)
         |-- gRPC --> Alert Service  (Protobuf + PostgreSQL)
         |-- SOAP --> Advice Service (WSDL/XSD + PostgreSQL)

| Service | Role | Protocole | Port hote | Base |
|---|---|---|---|---|
| api-gateway | Point d'entree unique | REST | 8088 (conteneur : 8080) | aucune |
| food-service | Gestion des aliments, orchestration | REST/JSON | 8081 | food_db |
| alert-service | Alertes de peremption | gRPC/Protobuf | 9090 (HTTP actuator : 8082) | alert_db |
| advice-service | Conseils de conservation | SOAP/WSDL | 8083 | advice_db |

En Docker, les bases ne sont pas exposees. En developpement local (docker-compose.dev.yml),
elles sont exposees sur 5443 (food), 5444 (alert) et 5445 (advice).

## Technologies

Java 17, Spring Boot 3.3.5, Spring Cloud 2023.0.3 (gateway), Maven 3.9, PostgreSQL 16,
gRPC 1.64 / Protobuf 3.25, Spring Web Services (SOAP contract-first), Resilience4j,
Docker et Docker Compose, Android (Java, XML, Retrofit 2, RecyclerView).

## Prerequis

JDK 17, Maven 3.9+, Docker Desktop, Git, Android Studio, grpcurl (optionnel), PowerShell.

## Configuration

    Copy-Item .env.example .env
    notepad .env

Remplacer POSTGRES_PASSWORD par un mot de passe simple (lettres et chiffres, sans guillemets).
Le fichier .env n'est jamais versionne.

## Lancement du backend (une commande)

    docker compose up --build -d
    docker compose ps

Attendre 1 a 2 minutes : les 7 conteneurs doivent etre "healthy".

Arret : docker compose down. Attention : docker compose down -v supprime aussi les donnees.

## Points d'acces

| Ressource | URL |
|---|---|
| API (via Gateway) | http://localhost:8088/api/v1/foods |
| Swagger UI | http://localhost:8081/swagger-ui.html |
| OpenAPI | http://localhost:8081/v3/api-docs |
| WSDL | http://localhost:8083/ws/advice.wsdl |
| gRPC (grpcurl) | grpcurl -plaintext localhost:9090 list |
| Sante Gateway | http://localhost:8088/actuator/health |

## Endpoints REST

| Methode | Chemin | Reponse |
|---|---|---|
| GET | /api/v1/foods | 200, liste triee par date d'expiration |
| GET | /api/v1/foods/{id} | 200 ou 404 |
| GET | /api/v1/foods/expiring?days=3 | 200 |
| POST | /api/v1/foods | 201 {food, alertStatus, advice} ou 400 |
| PUT | /api/v1/foods/{id} | 200, 400 ou 404 |
| DELETE | /api/v1/foods/{id} | 204 ou 404 |
| GET | /api/v1/foods/alerts | 200 (via gRPC), 503 si Alert indisponible |
| GET | /api/v1/foods/advice?category=DAIRY | 200 (via SOAP, repli sur un conseil general) |

Regle metier : une alerte est creee si la date d'expiration est a J+3 au plus
(parametre freshsave.alert.threshold-days).

## Tests

    .\tests\run-all-tests.ps1      # tests unitaires et d'integration des 4 services
    .\tests\regression.ps1         # non-regression sur le backend Docker (port 8088)

Pour lancer les tests d'un service : cd food-service puis mvn clean test.

## Developpement local sans Docker pour les services

    docker compose -f docker-compose.dev.yml up -d
    . .\load-env.ps1 -Service food
    cd food-service
    mvn spring-boot:run

Faire de meme dans un terminal par service (alert, advice, gateway).

## Application Android

Ouvrir le dossier android-app dans Android Studio, choisir un emulateur (API 26 ou plus),
puis Run. L'application appelle http://10.0.2.2:8088/ (Gateway). Sur telephone reel,
remplacer cette adresse dans RetrofitClient.java par l'IP du PC.

## Contrats et documentation

- docs/contracts/ : alert_service.proto, advice.xsd, openapi.json
- docs/DEVIATIONS.md : ecarts justifies par rapport au cahier des charges et limites de la V1
- tests/ : scripts de test et jeux de donnees JSON/XML

## Avertissement

Les alertes sont des rappels organisationnels bases sur les dates saisies. Elles ne remplacent
pas l'examen visuel et olfactif du produit ni le respect de la chaine du froid.
