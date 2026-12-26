# Déploiement EduManager sur Railway et Vercel

Cette procédure déploie l'API Java et MySQL dans le même projet Railway, puis l'interface
Next.js sur Vercel. Railway fournit une URL HTTPS au service API. Les valeurs privées
(mots de passe et clés) doivent être saisies dans les variables de Railway, jamais dans Git.

## 1. Ajouter MySQL dans Railway

1. Créer un projet Railway et ajouter le service **MySQL** depuis le catalogue Railway.
2. Garder la base privée au projet : l'API utilisera les variables MySQL internes; ne pas
   activer d'accès TCP public permanent.
3. Pour une base neuve, définir `MYSQL_DATABASE=edumanage` avant le premier démarrage du
   service MySQL et vérifier que `MYSQLDATABASE` vaut aussi `edumanage`. Le script fourni
   crée et sélectionne cette base. Pour une base existante,
   appliquer uniquement les migrations qui ne sont pas déjà présentes :
   `database/migration_unitechpay.sql` et `database/migration_journal_audit.sql`.

## 2. Déployer l'API Java

1. Ajouter un service depuis le dépôt GitHub `sokhoouna/EduManager`, branche `main`.
2. Conserver la racine du dépôt comme contexte de construction (`/`).
3. Dans les variables du service API, définir le chemin du Dockerfile :

   ```text
   RAILWAY_DOCKERFILE_PATH=/web-backend/Dockerfile
   ```

4. Ajouter les variables de connexion MySQL. Dans les expressions ci-dessous, le service
   Railway doit s'appeler exactement `MySQL` (ou remplacer ce nom par son nom réel) :

   ```text
   EDU_DB_URL=jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/edumanage?serverTimezone=UTC&allowPublicKeyRetrieval=true
   EDU_DB_USER=${{MySQL.MYSQLUSER}}
   EDU_DB_PASSWORD=${{MySQL.MYSQLPASSWORD}}
   EDU_SESSION_COOKIE_SECURE=true
   EDU_SESSION_SAME_SITE=lax
   ```

5. Ajouter `UNITECHPAY_API_KEY` si les paiements UnitechPay sont utilisés. Utiliser la clé
   de la même application UnitechPay que celle qui crée les checkouts. Ajouter aussi les
   variables d'e-mail nécessaires si l'envoi de courriels est activé.
6. Dans Railway, générer un domaine public pour le service Java. Le contrôle de santé est
   disponible sur `https://<domaine-api>/api/health`.

## 3. Persister les sauvegardes

Créer un volume Railway et le monter sur le service Java au chemin `/backups`. Ajouter :

```text
EDU_BACKUP_DIR=/backups
EDU_BACKUP_TIME=02:00
EDU_BACKUP_RETENTION_DAYS=30
```

L'application écrit alors ses sauvegardes compressées sur le volume persistant. Activer
également les sauvegardes MySQL Railway proposées pour le service de base : le volume de
l'API protège les exports `.sql.gz`, tandis que les sauvegardes Railway couvrent la base.

## 4. Déployer Next.js sur Vercel

1. Importer `sokhoouna/EduManager` comme projet Vercel.
2. Régler **Root Directory** sur `web` et déployer.
3. Ajouter la variable de production `EDU_JAVA_API_URL` avec le domaine Railway de l'API,
   sans `/api` à la fin, par exemple `https://edumanager-api.up.railway.app`.
4. Redéployer le frontend après avoir ajouté la variable.
5. Copier le domaine Vercel final et définir dans le service API Railway :

   ```text
   EDU_ALLOWED_ORIGINS=https://<domaine-frontend-vercel>
   ```

   Railway redéploiera l'API avec cette origine autorisée.

## 5. Activer le webhook UnitechPay

Dans l'application UnitechPay ayant créé la clé configurée sur l'API, renseigner :

```text
https://<domaine-api-railway>/api/webhooks/unitechpay
```

Utiliser l'outil « Tester le webhook » dans UnitechPay, puis créer un checkout Sandbox
EduManager et effectuer le paiement simulé. Le paiement doit passer à l'état réglé dans
l'espace comptable web.

## Contrôles après déploiement

- `GET https://<domaine-api>/api/health` renvoie un statut `ok`.
- Le site Vercel affiche la page de connexion et peut charger les formations publiques.
- Une connexion à l'API atteint MySQL; vérifier les journaux Railway si l'API répond `500`.
- Une sauvegarde quotidienne apparaît sur le volume `/backups` après l'heure configurée.
- Le webhook UnitechPay de test est accepté; un paiement Sandbox apparaît comme réglé.

## Important avant l'import GitHub

Railway et Vercel construisent depuis GitHub. Les modifications présentes uniquement dans
le dossier local ne seront pas déployées tant qu'elles ne sont pas enregistrées dans un
commit puis poussées sur la branche choisie. Ne jamais ajouter `unitechpay.properties`,
`mail.properties`, ni de mot de passe ou de clé aux commits.
