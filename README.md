@'
# FreshSave

Application mobile de gestion des aliments et de reduction du gaspillage alimentaire.
Projet universitaire - Architecture SOA et Services Web (realisation individuelle).

## Architecture

Android (Retrofit) -> API Gateway -> Food Service -> Alert Service (gRPC) / Advice Service (SOAP)

| Service | Role | Protocole | Port hote | Base de donnees |
|---|---|---|---|---|
| api-gateway | Point d'entree unique | REST | 8088 (8080 dans le cahier) | aucune |
| food-service | Gestion des aliments | REST/JSON | 8081 | food_db (host 5433) |
| alert-service | Alertes de peremption | gRPC/Protobuf | 9090 (HTTP actuator 8082) | alert_db (host 5434) |
| advice-service | Conseils de conservation | SOAP/WSDL | 8083 | advice_db (host 5435) |

## Technologies

Java 17, Spring Boot 3.3.5, Spring Cloud 2023.0.3 (gateway), Maven 3.9, PostgreSQL 16,
Docker / Docker Compose, Android (Java, XML, Retrofit 2).

## Configuration

Copier `.env.example` en `.env` et adapter les valeurs. Le fichier `.env` n'est jamais versionne.

## Lancement

A completer au fil des phases (`docker compose up --build`).

## Avertissement

Les alertes sont des rappels organisationnels bases sur les dates saisies. Elles ne remplacent
pas l'examen du produit ni le respect de la chaine du froid.
'@ | Set-Content -Path README.md -Encoding utf8