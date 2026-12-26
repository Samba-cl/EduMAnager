# Base de données EduManager

## Installer une base neuve

1. Démarrer MySQL / XAMPP.
2. Ouvrir phpMyAdmin (onglet **Importer**) ou MySQL Workbench.
3. Exécuter **`schema.sql`** (identique à `schema_complet.sql`) : il crée la base `edumanage`
   avec ses **13 tables**, ses 40 triggers et les données de départ (formations, cohorte de démonstration).
4. Créer les comptes de démonstration en lançant la classe `com.edumanage.util.CreateRoleAccounts`
   (identifiants dans `README_ROLES.md`).
5. Vérifier la connexion dans `src/main/resources/application.properties`
   (par défaut : utilisateur `root`, mot de passe vide, base `edumanage`).

## Les 13 tables

| Table | Contenu |
|---|---|
| `utilisateurs` | Comptes de connexion (administrateur, gestionnaire, comptable, formateur, apprenant) |
| `journal_audit` | Horodatage des ajouts, modifications et suppressions, avec l'identifiant de l'utilisateur |
| `formations` | Formations proposées et leur prix |
| `formateurs` | Fiches des formateurs |
| `cohortes` | Groupes d'apprenants d'une formation |
| `matieres` | Matières : chaque matière appartient à une cohorte (coefficient, formateur, formation) |
| `apprenants` | Candidats et apprenants (+ colonnes `releve_*` : signature du relevé de notes) |
| `seances` | Séances de cours, liées à leur matière (+ colonnes `support_*` : support de cours déposé par le formateur) |
| `presences` | Présences (+ colonnes `justif_*` : justification d'absence de l'apprenant) |
| `notes` | Notes des apprenants |
| `paiements` | Paiements d'inscription et de scolarité, obligations et transactions en ligne (fournisseur conservé dans `provider`) |
| `certificats` | Certificats délivrés |
| `inscription` | Suivi du dossier d'inscription, **rempli automatiquement par des triggers** sur `apprenants` |

Les coordonnées du centre (fenêtre « Contact ») ne sont pas en base : elles sont dans le fichier
`coordonnees.properties`, à côté du dossier des documents (`documents.dir`).

## Les fichiers `migration_*.sql`

Pour une base existante, exécuter aussi `migration_journal_audit.sql` afin d'ajouter le journal et ses déclencheurs d'audit.

Ils retracent l'évolution d'une **ancienne** base, étape par étape. **Ne pas les exécuter sur une base
créée avec `schema.sql`** : elle contient déjà toutes ces évolutions.
La dernière étape, `migration_fusion_tables_v2.sql`, regroupe les tables ajoutées dans les 13 tables
d'origine (les coordonnées doivent être exportées dans `coordonnees.properties` avant de l'exécuter).

Exception pour le remplacement de PayTech : si la base existante contient déjà les tables de paiement
utilisées par l'application, exécuter une seule fois `migration_unitechpay.sql` avant de lancer la
version UnitechPay. Ne pas exécuter cette migration sur une base neuve créée avec `schema.sql`, car
la colonne `provider` et son index y sont déjà présents.
