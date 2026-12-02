# Microservice Candidature — Atelier 3

Ce service persiste les candidatures et vérifie les candidats et les offres avec OpenFeign. Les instances sont découvertes dans Eureka; les clients Feign ne contiennent donc pas d'URL ni de port de fournisseur.

## Versions et ports

| Service | Java | Spring Boot / Cloud | Port |
|---|---:|---|---:|
| Eureka | 17 | 3.2.5 / 2023.0.1 | 8761 |
| Candidat | 17 | 3.2.5 / 2023.0.4 | 8081 |
| Job | 17 | 3.2.5 / 2023.0.4 | 8082 |
| Candidature | 17 | 4.0.2 / 2025.1.0 | 8085 |
| API Gateway | 17 | 3.4.12 / 2024.0.3 | 8080 |

Candidature utilise H2 en mémoire; aucune base séparée n'est nécessaire. Les données de candidature sont recréées au redémarrage du service. Job requiert MySQL selon sa configuration actuelle.

## Préparer et lancer

Pour une **base Job neuve**, importer `backend/microservices/job/database/job_db.sql` dans MySQL. Ce script supprime puis recrée les tables `job` et `category`; ne le relancez pas sur une base qui contient des données à garder sans sauvegarde préalable. La configuration du service Job utilise `localhost:3306`, l'utilisateur `root` et le mot de passe `12345`; adaptez `job/src/main/resources/application.properties` si votre installation diffère.

Lancer chaque commande dans un terminal séparé, depuis la racine du dépôt :

```powershell
Set-Location backend/eureka
mvn spring-boot:run
```

```powershell
Set-Location backend/microservices/candidat
mvn spring-boot:run
```

```powershell
Set-Location backend/microservices/job
mvn spring-boot:run
```

```powershell
Set-Location backend/microservices/canditature
mvn spring-boot:run
```

Démarrer Eureka d'abord, puis Candidat et Job, et enfin Candidature. Contrôler les instances sur http://localhost:8761. Dans le registre, les noms sont `CANDIDAT`, `JOB` et `CANDIDATURE` (l'affichage peut varier en casse).

## API Candidature

Base URL directe : `http://localhost:8085/mic3/candidature/applications`

Swagger UI : http://localhost:8085/swagger-ui.html  
OpenAPI JSON : http://localhost:8085/v3/api-docs

Pour l'ouvrir, démarre Eureka, Candidat et Job, puis Candidature avec `mvn spring-boot:run` depuis `backend/microservices/canditature`. Libère le port `8085` si une ancienne instance y tourne, puis recharge Swagger. Dans l'interface, ouvre `applications` et utilise **Try it out**.

| Méthode | Chemin | Résultat |
|---|---|---|
| GET | `/` | Liste filtrable par `candidateId` et/ou `jobId` |
| GET | `/{id}` | Candidature enrichie avec les données distantes du candidat et de l'offre |
| POST | `/` | Crée une candidature et renvoie `201 Created` |
| PUT | `/{id}` | Modifie `motivation`, `applicationDate`, ou les deux |
| DELETE | `/{id}` | Supprime et renvoie `204 No Content` |

Le champ `applicationDate` est facultatif à la création et prend alors la date du jour. Les identifiants distants ne sont pas des relations JPA locales.

## Parcours Postman

### 1. Créer un candidat de test

`POST http://localhost:8081/mic1/candidates`

```json
{
  "firstname": "Amina",
  "lastname": "Ben Ali",
  "email": "amina.benali@example.com",
  "address": {
    "street": "Avenue Habib Bourguiba",
    "houseNumber": "12",
    "zipCode": "1001"
  }
}
```

Copier l'`id` retourné. Les offres d'exemple du script Job incluent l'offre disponible `jobId=1` et l'offre indisponible `jobId=4`.

### 2. Créer une candidature — attendu `201`

`POST http://localhost:8085/mic3/candidature/applications`

```json
{
  "candidateId": 1,
  "jobId": 1,
  "motivation": "Je souhaite contribuer à vos projets Java et Spring."
}
```

Remplacer `candidateId` par l'identifiant retourné par Candidat; `applicationDate` peut être omise. Garder les IDs pour les exemples suivants.

### 3. Même candidat et même offre — attendu `409`

Renvoyer le POST précédent. La contrainte unique en base protège également contre les doublons simultanés.

### 4. Offre indisponible — attendu `409`

Renvoyer le POST avec `jobId: 4`.

### 5. Candidat absent — attendu `404`

Utiliser un `candidateId` qui n'existe pas, par exemple `999999`.

### 6. Offre absente — attendu `404`

Utiliser un `jobId` qui n'existe pas, par exemple `999999`.

### 7. Date future — attendu `400`

```json
{
  "candidateId": 1,
  "jobId": 2,
  "motivation": "Candidature datée dans le futur",
  "applicationDate": "2027-01-01"
}
```

### 8. Lister et filtrer

- `GET http://localhost:8085/mic3/candidature/applications`
- `GET http://localhost:8085/mic3/candidature/applications?candidateId=1`
- `GET http://localhost:8085/mic3/candidature/applications?candidateId=1&jobId=1`

### 9. Lire les détails enrichis

`GET http://localhost:8085/mic3/candidature/applications/1`

La réponse contient les IDs et champs persistés, ainsi que `candidate` (avec `address`) et `job`.

### 10. Modifier

`PUT http://localhost:8085/mic3/candidature/applications/1`

```json
{
  "motivation": "Ma motivation a été mise à jour.",
  "applicationDate": "2026-12-02"
}
```

Un seul des deux champs peut être envoyé. La date future est refusée.

### 11. Supprimer

`DELETE http://localhost:8085/mic3/candidature/applications/1` — attendu `204 No Content`.

Si un service distant est arrêté, Candidature renvoie `503`. Une réponse JSON distante illisible renvoie `502`. Ces scénarios doivent être vérifiés en arrêtant ou en simulant le service concerné.

## Vérifications Maven

Depuis le dossier du service Candidature :

```powershell
mvn test
```

Pour compiler tous les modules sans lancer leurs tests :

```powershell
mvn -f backend/eureka/pom.xml -DskipTests compile
mvn -f backend/microservices/candidat/pom.xml -DskipTests compile
mvn -f backend/microservices/job/pom.xml -DskipTests compile
mvn -f backend/microservices/canditature/pom.xml -DskipTests compile
mvn -f backend/apiGatewy/pom.xml -DskipTests compile
```

L'API Gateway existante conserve ses routes `/candidatures/**`, `/jobs/**` et `/candidats/**`. Le nouveau chemin de l'atelier est disponible directement sur Candidature à `:8085/mic3/candidature/applications`.
