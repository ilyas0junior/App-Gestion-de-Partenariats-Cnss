# Partenariats CNSS — API (Spring Boot)

Backend REST de l'application **Agent Hub** : gestion des partenariats nationaux de la CNSS (Caisse Nationale de Sécurité Sociale).

- **Framework** : Spring Boot 3.5 + Java 21
- **Base de données** : MongoDB
- **Port** : `4000`
- **Préfixe API** : `/api`

Conçu pour alimenter le frontend React ([agent-hub-main](https://github.com/ilyas0junior/Initial-project-Update)) via le proxy Vite en développement.

---

## Fonctionnalités

- Authentification (login, session `/me`)
- Gestion des partenariats (CRUD, filtrage multi-entreprises)
- Gestion des utilisateurs et des entreprises
- Référentiels dynamiques (type, nature, domaine)
- Pièces jointes (métadonnées)
- Journal d'activité (audit)
- Contrôle d'accès par rôles (RBAC)

---

## Prérequis

- **Java 21+**
- **MongoDB 7+** (local ou Docker)
- (Optionnel) **Gradle** — le wrapper `./gradlew` est inclus

---

## Démarrage rapide

### 1. Lancer MongoDB

```bash
docker run -d --name mongo-local -p 27017:27017 mongo:7
```

### 2. Configurer la connexion (optionnel)

Par défaut, l'API utilise `mongodb://localhost:27017/agent_hub`.

Modifier `src/main/resources/application.yml` si besoin :

```yaml
server:
  port: 4000

spring:
  data:
    mongodb:
      uri: mongodb://localhost:27017/agent_hub
```

### 3. Démarrer l'API

```bash
./gradlew bootRun
```

L'API écoute sur **http://localhost:4000**.

### 4. Vérifier le statut

```bash
curl http://localhost:4000/api/health
```

---

## Lancer le frontend

Dans un second terminal, depuis le dépôt frontend :

```bash
cd frontend
npm install
npm run dev
```

Ouvrir **http://localhost:8080**. Vite proxifie `/api` vers `http://localhost:4000`.

---

## Authentification

Les requêtes authentifiées acceptent :

- `X-User-Id: <userId>`
- `Authorization: Bearer uid:<userId>` (token renvoyé au login)

Exemple de connexion :

```bash
curl -X POST http://localhost:4000/api/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@local","password":"admin1234"}'
```

Seuls les comptes au statut **approved** peuvent se connecter.

---

## Rôles et permissions

| Rôle | Création | Modification | Suppression | Périmètre |
|------|----------|--------------|-------------|-----------|
| `admin` | oui | oui | oui | toutes entreprises |
| `editor` | oui | oui | oui | son entreprise |
| `spectate` | non | non | non | lecture seule |
| `ajouter` | oui | non | non | son entreprise |
| `modifier` | non | oui | non | son entreprise |
| `suppression` | non | non | oui | son entreprise |

---

## Endpoints principaux

| Méthode | Endpoint | Description |
|---------|----------|-------------|
| `GET` | `/api/health` | Santé API + MongoDB |
| `POST` | `/api/login` | Connexion |
| `GET` | `/api/me` | Profil utilisateur courant |
| `GET/POST/PUT/DELETE` | `/api/partenariats` | CRUD partenariats |
| `GET/POST/PATCH/DELETE` | `/api/options` | Référentiels (admin pour écriture) |
| `GET/POST/DELETE` | `/api/partenariats/{id}/attachments` | Pièces jointes |
| `DELETE` | `/api/attachments/{id}` | Supprimer une pièce jointe |
| `GET/POST/PATCH` | `/api/users` | Gestion utilisateurs |
| `GET` | `/api/users/pending` | Comptes en attente |
| `PUT` | `/api/users/{id}/partenariats` | Affecter des partenariats |
| `GET/POST/PATCH` | `/api/companies` | Gestion entreprises |
| `PUT` | `/api/companies/{id}/users` | Affecter des utilisateurs |
| `GET` | `/api/logs` | Journal d'activité (admin) |

---

## Collections MongoDB

| Collection | Contenu |
|------------|---------|
| `users` | Comptes, rôles, statuts, entreprise |
| `companies` | Entreprises référencées |
| `partenariats` | Conventions et partenariats |
| `partenariat_options` | Types, natures, domaines |
| `attachments` | Métadonnées des pièces jointes |
| `user_logs` | Traces d'actions (audit) |

---

## Structure du projet

```
src/main/java/com/cnss/agent_hub_api/
├── AgentHubApiApplication.java   # Point d'entrée
├── AuthController.java           # Login / session
├── HealthController.java
├── config/                       # Spring Security, CORS
├── auth/                         # Résolution utilisateur par requête
├── user/                         # Utilisateurs
├── company/                      # Entreprises
├── partenariat/                  # Partenariats
├── option/                       # Référentiels
├── attachment/                   # Pièces jointes
└── log/                          # Journalisation
```

Architecture en couches : **Controller → Service → Repository**.

---

## Tests

```bash
./gradlew test
```

---

## Build JAR

```bash
./gradlew bootJar
java -jar build/libs/agent-hub-api-0.0.1-SNAPSHOT.jar
```

---

## Notes

- CORS autorise `http://localhost:8080` (serveur de dev Vite).
- Spring Security est en mode stateless ; l'autorisation fine est appliquée dans les services.
- Les endpoints `/api/ai/*` ne sont pas implémentés dans cette API (fonctionnalités IA côté frontend legacy).

---

## Licence

Projet réalisé dans le cadre d'un stage à la CNSS.
