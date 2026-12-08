# Contrôle d’accès par rôles dans des microservices Spring

Projet individuel réalisé par [Me-K](https://github.com/Me-K). Une application de détection de proximité sert de support pour comparer deux façons d’appliquer le contrôle d’accès par rôles (RBAC) dans des microservices Spring Boot. Les deux versions utilisent les mêmes comptes de démonstration et le même scénario de charge.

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

La procédure sous Windows utilise Docker Compose v2, des conteneurs Linux et PowerShell. Maven et Java 21 servent à lancer Gatling depuis la machine hôte.

```powershell
git clone https://github.com/Me-K/spring-microservices-rbac.git
cd spring-microservices-rbac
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

Les deux versions utilisent `127.0.0.1:8080`. Arrêter la version en cours avec `docker compose -f "$version/docker-compose.yml" down` avant de changer `$version`. Le script de vérification contrôle les accès par rôle, l’accès d’un utilisateur à sa propre fiche et l’absence du champ mot de passe dans la réponse.

## Vérifier les droits

Les mots de passe ci-dessous sont ceux des comptes fictifs du laboratoire. Ils sont stockés sous forme de hachages BCrypt. Le script `setup.ps1` génère séparément les secrets JWT et PostgreSQL dans des fichiers locaux.

```powershell
$base = 'http://127.0.0.1:8080'
$admin = @{ email = 'admin@tp5.local'; password = 'admin123' } | ConvertTo-Json
$user = @{ email = 'user@tp5.local'; password = 'user123' } | ConvertTo-Json
$adminToken = (Invoke-RestMethod "$base/auth/login" -Method Post -ContentType 'application/json' -Body $admin).accessToken
$userToken = (Invoke-RestMethod "$base/auth/login" -Method Post -ContentType 'application/json' -Body $user).accessToken
curl.exe -s -o NUL -w '%{http_code}' -H "Authorization: Bearer $adminToken" "$base/user/all"
curl.exe -s -o NUL -w '%{http_code}' -H "Authorization: Bearer $userToken" "$base/user/all"
```

Pour `GET /user/all`, le compte `ADMIN` reçoit un statut `200` et le compte `USER` un statut `403`. Un utilisateur peut envoyer sa propre position à `POST /location/add`.

## Comparer les temps de réponse

```powershell
mvn -f gatling/pom.xml "-DbaseUrl=$base" "-DaccessToken=$userToken" "-DuserId=2" gatling:test
```

Exécuter le même scénario de 100 utilisateurs simultanés sur les deux versions, avec un JWT de la version en cours. Une exécution locale de validation a obtenu 100 réponses réussies sur 100 pour chaque version. Les rapports HTML sont générés sous `gatling/target/gatling/`. Pour comparer la médiane, le p95 et le taux d’échec, répéter les mesures dans les mêmes conditions.
