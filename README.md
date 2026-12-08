# Contrôle d’accès par rôles dans des microservices Spring

Application de détection de proximité qui compare deux emplacements pour le contrôle d’accès par rôles (RBAC).

| Version | Vérification du JWT et des rôles |
|---|---|
| [v1](v1-implicit-trust/) | La passerelle valide le JWT, vérifie le rôle et transmet l’identité aux services. |
| [v2](v2-zero-trust/) | La passerelle achemine la requête. Les services Utilisateur et Position valident le JWT et appliquent leur politique. |

```mermaid
flowchart LR
    Client --> Passerelle
    Passerelle --> Utilisateur
    Passerelle --> Position
    Utilisateur --> PostgreSQL
    Position --> Kafka --> Proximité
    Proximité --> Redis
    Proximité --> Kafka --> Notification
```

## Lancer une version

Docker Compose v2 et PowerShell suffisent pour le démarrage. Maven et Java 21 sont requis pour Gatling. Depuis la racine, initialiser les secrets de développement puis choisir une version.

```powershell
.\setup.ps1
$version = 'v1-implicit-trust'  # ou v2-zero-trust
Push-Location $version
docker compose up -d --build --wait
docker compose ps
docker compose exec -T kafka kafka-topics --create --if-not-exists --topic user.location.updated --bootstrap-server kafka:9092 --partitions 1 --replication-factor 1
docker compose exec -T kafka kafka-topics --create --if-not-exists --topic proximity.violation.detected --bootstrap-server kafka:9092 --partitions 1 --replication-factor 1
Pop-Location
.\verify-rbac.ps1
```

Les deux versions utilisent la même adresse locale. Arrêter la première avec `docker compose -f "$version/docker-compose.yml" down` avant de lancer la seconde. Le script de vérification contrôle les accès par rôle, l’accès d’un utilisateur à sa propre fiche et l’absence du champ mot de passe dans la réponse.

## Vérifier les droits

Les deux versions chargent les mêmes comptes fictifs de démonstration et stockent leurs mots de passe sous forme de hachages BCrypt. La passerelle écoute sur `127.0.0.1:8080`.

```powershell
$base = 'http://127.0.0.1:8080'
$admin = @{ email = 'admin@tp5.local'; password = 'admin123' } | ConvertTo-Json
$user = @{ email = 'user@tp5.local'; password = 'user123' } | ConvertTo-Json
$adminToken = (Invoke-RestMethod "$base/auth/login" -Method Post -ContentType 'application/json' -Body $admin).accessToken
$userToken = (Invoke-RestMethod "$base/auth/login" -Method Post -ContentType 'application/json' -Body $user).accessToken
curl.exe -s -o NUL -w '%{http_code}' -H "Authorization: Bearer $adminToken" "$base/user/all"
curl.exe -s -o NUL -w '%{http_code}' -H "Authorization: Bearer $userToken" "$base/user/all"
```

Résultats attendus pour `GET /user/all` : `200` pour `ADMIN` et `403` pour `USER`. Un utilisateur peut envoyer sa propre position à `POST /location/add`.

## Comparer les temps de réponse

```powershell
mvn -f gatling/pom.xml "-DbaseUrl=$base" "-DaccessToken=$userToken" "-DuserId=2" gatling:test
```

Exécuter le même scénario de 100 utilisateurs simultanés sur les deux versions, avec un JWT de la version en cours. Les rapports HTML sont générés sous `gatling/target/gatling/`. Relever la médiane, le p95 et le taux d’échec dans des conditions de mesure identiques.
