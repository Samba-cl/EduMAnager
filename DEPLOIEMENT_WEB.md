# Version web EduManager

La version de bureau JavaFX reste dans le projet. La version web ajoute une API Java
Spring Boot (`web-backend`) et une interface Next.js (`web`). L'interface web appelle
l'API par son endpoint `/api`, via un proxy Next.js ; elle ne reçoit pas les secrets
de la base de données ni ceux des services de paiement et de messagerie.

## Environnements

- Java 21 ou supérieur pour l'API.
- Node.js 20.9 ou supérieur pour développer l'interface localement.
- Une base MySQL joignable depuis le serveur Java. `localhost` convient uniquement au développement local.
- Le schéma de production doit être initialisé à partir de `database/schema.sql`. Sur une ancienne base,
  appliquer les migrations correspondantes, notamment `database/migration_unitechpay.sql`.

## Lancer l'API Java localement

Définir les paramètres de connexion dans PowerShell, puis démarrer Spring Boot :

```powershell
$env:EDU_DB_URL = "jdbc:mysql://localhost:3306/edumanage?serverTimezone=UTC&sslMode=REQUIRED"
$env:EDU_DB_USER = "votre-utilisateur-mysql"
$env:EDU_DB_PASSWORD = "votre-mot-de-passe-mysql"
mvn -f web-backend/pom.xml spring-boot:run
```

L'API écoute sur `http://localhost:8080`. Son endpoint de disponibilité est
`GET /api/health`.

La configuration de courrier utilise `EDU_MAIL_USERNAME`, `EDU_MAIL_PASSWORD`,
`EDU_MAIL_ADMIN`, et au besoin `EDU_MAIL_HOST` / `EDU_MAIL_PORT`. UnitechPay utilise
`UNITECHPAY_API_KEY` et ses variables `UNITECHPAY_*` documentées dans
`INTEGRATION_COMPTABLE_UNITECHPAY.md`. Les vraies valeurs ne doivent pas être commitées.

## Déploiement du serveur Java

Le serveur est conteneurisé dans `web-backend/Dockerfile`. Le contexte de construction
doit être la racine du dépôt. Fournir au service Java les variables `EDU_DB_URL`,
`EDU_DB_USER` et `EDU_DB_PASSWORD`; l'application refuse de se connecter si elles
manquent. Ajouter les variables de messagerie et de paiement uniquement si ces
fonctions sont utilisées.

Pour les notifications de paiement, définir `UNITECHPAY_API_KEY` côté serveur Java et
configurer dans l'application UnitechPay l'URL HTTPS `https://<domaine-api>/api/webhooks/unitechpay`.
Le webhook est vérifié avec la clé de l'application UnitechPay utilisée pour créer les
checkouts ; une clé différente invalidera sa signature.

La base MySQL doit être hébergée séparément et autoriser les connexions du serveur Java.
Ne pas ouvrir MySQL à toutes les adresses : limiter l'accès réseau à l'hébergeur de l'API.

## Sauvegardes automatiques du serveur web

Le serveur Java lance une sauvegarde quotidienne à 02:00. Définir `EDU_BACKUP_DIR=/backups` et monter ce chemin sur un volume persistant fourni par l'hébergeur. Le client `mysqldump` est installé dans le conteneur ; les fichiers du conteneur lui-même peuvent disparaître lors d'un redéploiement. L'heure et la conservation de 30 jours sont réglables avec `EDU_BACKUP_TIME` et `EDU_BACKUP_RETENTION_DAYS`.

## Déploiement de l'interface sur Vercel

1. Importer le dépôt GitHub `Samba-cl/Projet-Mm-Kasse` comme projet Vercel.
2. Choisir `web` comme **Root Directory** ; Vercel détecte Next.js.
3. Ajouter la variable d'environnement serveur `EDU_JAVA_API_URL` avec l'URL publique
   HTTPS du serveur Java, sans `/api` à la fin.
4. Déployer.

Le navigateur communique avec le proxy de l'interface sur `/api`. Les appels à l'API
Java se font depuis le serveur Next.js. Les sessions utilisent un cookie HTTP-only et
les requêtes mutatives sont protégées par un jeton CSRF.

## Limites de cette première version web

Le public peut consulter les formations, envoyer une candidature et se connecter.
L'API fournit les tableaux de bord par rôle et les opérations de gestion courantes.
Les fonctions liées aux fichiers (supports et justificatifs), documents PDF, exports,
webhooks de paiement et contrôles de bout en bout nécessitent encore une validation et
une configuration adaptées à l'hébergeur et à la base de production avant l'ouverture
au public.
