# Ecarts justifies par rapport au cahier des charges

| # | Cahier | Realisation | Justification |
|---|---|---|---|
| 1 | Gateway sur le port 8080 | Port hote 8088 (8080 interne au conteneur) | Le port 8080 est occupe par un listener Oracle sur la machine de developpement. Le port est parametre (GATEWAY_HOST_PORT). |
| 2 | Bases de dev sur 5433 a 5435 | Ports hote 5443 a 5445 en developpement local | Un PostgreSQL Windows occupait 5433 et interceptait les connexions. Aucun impact sur Docker Compose final (bases non exposees). |
| 3 | net.devh:grpc-spring-boot-starter | grpc-server-spring-boot-starter (Alert) et grpc-client-spring-boot-starter (Food), version 3.1.0.RELEASE | L'artefact du cahier n'existe pas sous ce nom : le starter est separe en serveur et client. |
| 4 | jaxb2-maven-plugin (codehaus) | org.jvnet.jaxb:jaxb-maven-plugin 4.0.8 | Le plugin codehaus genere du javax.xml.bind, incompatible avec Spring Boot 3 (Jakarta). |
| 5 | Dependance javax.annotation-api absente | javax.annotation-api 1.3.2 ajoutee dans food-service | Le code gRPC genere utilise l'annotation javax.annotation.Generated, absente de Java 17. |
| 6 | mvn dependency:go-offline dans le Dockerfile | Cache BuildKit (--mount=type=cache) | go-offline echoue parfois avec les plugins protoc et JAXB. Meme objectif : ne pas retelecharger les dependances. |
| 7 | Resilience4j cite sans detail | Retry (2 tentatives) + Circuit Breaker + fallback, en plus des deadlines gRPC et timeouts SOAP de 2 s | Exigence du sujet : retry ou Circuit Breaker avec fallback. |
| 8 | Statut gRPC ALREADY_EXISTS pour les doublons | Doublon = reponse normale avec duplicate_prevented = true | Un doublon n'est pas une erreur metier ; evite une exception cote client. |
| 9 | Tests avec @SpringBootTest et InProcessServer | @WebMvcTest (Food), serveur gRPC sur port aleatoire (Alert), @SpringBootTest sans base (Advice), faux Food Service (Gateway) | Tests rapides, sans infrastructure, reproductibles. |
| 10 | Target SDK 34 | Valeur par defaut du modele Android Studio | Sans impact fonctionnel. |
| 11 | Textes avec accents | Textes de l'API et de l'application sans accents | PowerShell 5.1 ecrit en ASCII ; evite les erreurs d'encodage a la compilation. |
| 12 | Retrofit : singleton Retrofit | Singleton du service Retrofit | Evite de recreer le service a chaque appel. |

## Limites connues de la V1
- Modifier la date d'un aliment ou le supprimer ne supprime pas l'ancienne alerte dans Alert Service.
- La modification (PUT) ne renvoie pas de statut d'alerte : pas de notification locale dans ce cas.
- Pas d'authentification (perspective V2 : Spring Security + JWT au niveau du Gateway).
