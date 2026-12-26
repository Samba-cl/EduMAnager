# Journal d'audit et sauvegardes automatiques

## Journal d'audit

Le journal enregistre les insertions, modifications et suppressions effectuées dans les tables métier. Les suppressions faites automatiquement par une contrainte de clé étrangère sont représentées par la suppression de leur ligne parent. Chaque ligne contient l'utilisateur connecté, la table, l'opération, l'identifiant de la ligne et l'heure. Il ne copie pas les données personnelles ni les anciennes valeurs.

Après migration, l'administrateur consulte les événements depuis **Tableau de bord → Journal d'audit** dans l'application de bureau ou dans l'espace administrateur web.

### Base déjà installée

Exécuter une fois `database/migration_journal_audit.sql` sur la base `edumanage`, puis redémarrer EduManager. La migration peut être réexécutée : elle recrée ses déclencheurs sans effacer les événements déjà enregistrés.

### Nouvelle base

Créer la base à partir de `database/schema.sql`. Elle inclut la table `journal_audit` et ses déclencheurs.

## Sauvegardes automatiques

Une sauvegarde SQL compressée est créée chaque jour à **02:00**, selon l'heure de la machine ou du serveur. Le dossier par défaut est `<dossier utilisateur>/EduManager/backups`. Les sauvegardes de plus de 30 jours sont supprimées.

Le processus Java doit être actif à l'heure prévue. S'il démarre plus tard dans la journée, il tente la sauvegarde du jour au prochain contrôle. Le client `mysqldump` doit être installé et accessible dans `PATH`; sous Windows, le service détecte aussi les emplacements courants de XAMPP. Pour un chemin personnalisé, définir `EDU_MYSQLDUMP_PATH`.

Variables configurables :

| Variable | Valeur par défaut | Rôle |
|---|---:|---|
| `EDU_BACKUP_ENABLED` | `true` | Active ou désactive le planificateur |
| `EDU_BACKUP_TIME` | `02:00` | Heure quotidienne, au format `HH:mm` |
| `EDU_BACKUP_RETENTION_DAYS` | `30` | Durée de conservation, minimum 1 jour |
| `EDU_BACKUP_DIR` | `<dossier utilisateur>/EduManager/backups` | Dossier des fichiers `.sql.gz` |
| `EDU_MYSQLDUMP_PATH` | Détection automatique | Chemin du client `mysqldump` |
| `EDU_BACKUP_DB_USER` / `EDU_BACKUP_DB_PASSWORD` | Identifiants MySQL de l'application | Compte dédié facultatif pour les sauvegardes |

Si le compte MySQL de l'application ne peut pas exporter les routines, événements et déclencheurs, configurer un compte de sauvegarde dédié avec les droits de lecture et d'export correspondants. Garder ces identifiants dans l'environnement d'exécution, jamais dans Git.

### Version web déployée

Le conteneur du serveur inclut le client MySQL. Définir `EDU_BACKUP_DIR=/backups` et monter `/backups` sur un **volume persistant** fourni par l'hébergeur. Le disque interne d'un conteneur peut être supprimé pendant un redéploiement.

### Restauration

Conserver les fichiers `.sql.gz` dans un emplacement protégé : ils contiennent les données de la base. Pour restaurer, décompresser le fichier puis importer le dump dans une base MySQL vide ou préparée pour cette version du schéma. Vérifier la restauration sur une base de test avant de remplacer une base utilisée.
