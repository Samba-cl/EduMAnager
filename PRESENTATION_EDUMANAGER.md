# Présentation complète d’EduManager

## Diapositive 1 — Titre

**EduManager — la gestion d’un centre de formation, réunie dans un seul outil**

Application de gestion des inscriptions, des activités pédagogiques et du suivi administratif des apprenants.

**À dire :** « Bonjour. Je vais vous présenter EduManager, une application conçue pour organiser les activités essentielles d’un centre de formation, depuis la candidature jusqu’au suivi pédagogique et financier. »

## Diapositive 2 — Le besoin

- Les informations des apprenants, des formateurs et des formations sont souvent dispersées.
- Le suivi des candidatures, des cours, des présences et des paiements demande des échanges fréquents.
- Les équipes ont besoin d’une vue cohérente et d’accès adaptés à leurs responsabilités.

**À dire :** « EduManager répond à ce besoin en centralisant les données et les opérations courantes dans des espaces organisés par rôle. »

## Diapositive 3 — La solution

- Gestion structurée des formations, cohortes, matières, séances, apprenants et formateurs.
- Parcours public de consultation des formations et de dépôt de candidature dans la version web.
- Espaces internes pour l’administration, les inscriptions, la pédagogie, la comptabilité, les formateurs et les apprenants.
- Deux interfaces prévues dans le projet : application de bureau JavaFX et plateforme web.

**À dire :** « Le projet propose une application de bureau et une déclinaison web. Le principe reste le même : chaque utilisateur accède aux informations utiles à sa mission. »

## Diapositive 4 — Les utilisateurs

| Profil | Utilisation principale |
|---|---|
| Administrateur | Administration générale et gestion des comptes et données |
| Gestionnaire des inscriptions | Suivi des candidatures et des dossiers |
| Comptable | Suivi des paiements et des obligations financières |
| Formateur | Consultation de ses cours et suivi pédagogique |
| Apprenant | Consultation de son parcours, de ses résultats et de ses informations |
| Direction pédagogique | Organisation pédagogique et suivi des formations |

**À dire :** « Les droits sont répartis selon le profil. Cela permet de présenter à chacun un espace adapté à ses responsabilités. »

## Diapositive 5 — Candidatures et inscriptions

- Présentation publique des formations disponibles.
- Saisie d’une candidature en ligne dans la version web.
- Centralisation des candidatures pour leur consultation et leur traitement.
- Décision d’acceptation ou de rejet ; lors de l’acceptation, le parcours prévoit un montant à régler et peut communiquer les informations par e-mail selon la configuration.
- Suivi des étapes du dossier d’inscription.

**À dire :** « Le parcours commence par le choix d’une formation et le dépôt du dossier. L’équipe peut ensuite consulter la candidature et enregistrer sa décision. Les services d’e-mail et de paiement doivent être configurés pour les échanges concernés. »

## Diapositive 6 — Organisation pédagogique

- Création et suivi des formations et des cohortes.
- Association des matières, formateurs et séances.
- Gestion des présences et des absences ; le projet prévoit également le dépôt de justificatifs.
- Saisie et consultation des notes.
- Suivi des apprenants par les espaces formateur et apprenant.

**À dire :** « Une fois l’apprenant inscrit, EduManager aide à suivre l’organisation des cours et les éléments de son parcours : séances, présence et résultats. »

## Diapositive 7 — Comptabilité et documents

- Suivi des paiements, obligations et transactions.
- Intégration documentée d’UnitechPay pour les paiements d’inscription, sous réserve de configuration.
- Vérification du statut auprès du fournisseur ; la redirection du navigateur ne suffit pas à confirmer un paiement.
- Génération de documents PDF, dont reçus, relevés et certificats selon les modules.
- Exports et fonctions d’impression présents dans l’application de bureau.

**À dire :** « Le suivi financier est relié au dossier de l’apprenant. L’intégration de paiement s’appuie sur la confirmation du fournisseur. Plusieurs documents peuvent être générés pour faciliter le suivi administratif. »

## Diapositive 8 — Parcours de démonstration

1. Ouvrir la page d’accueil et présenter les formations.
2. Montrer le formulaire de candidature et les informations demandées.
3. Se connecter avec un profil de gestion et afficher la liste des candidatures.
4. Montrer les fiches formations, cohortes et apprenants.
5. Ouvrir l’espace pédagogique : matières, séances, présences et notes.
6. Présenter l’espace comptable et le suivi des paiements.
7. Terminer avec l’espace apprenant et ses informations de suivi.

**À dire :** « Cette démonstration suit le cycle de vie d’un apprenant, du premier contact à son suivi dans la formation. »

## Diapositive 9 — Technologies et organisation

- **Application de bureau :** Java 21, JavaFX, Maven et MySQL.
- **Version web :** interface Next.js, API Java Spring Boot et base MySQL.
- **Accès aux données :** JDBC et composants DAO/services dans l’application Java.
- **Documents :** génération PDF et fonctions d’export.
- **Sécurité web documentée :** sessions par cookie HTTP-only, protection CSRF et secrets conservés côté serveur.

**À dire :** « L’application s’appuie sur une base MySQL commune à ses fonctions métier. La version web sépare l’interface de l’API qui accède aux données et aux services externes. »

## Diapositive 10 — Bénéfices attendus

- Une meilleure centralisation des informations.
- Un suivi plus lisible des dossiers et des activités pédagogiques.
- Une répartition claire des tâches par profil utilisateur.
- Un accès plus simple aux informations nécessaires aux équipes et aux apprenants.
- Une base logicielle extensible pour faire évoluer les processus du centre.

**À dire :** « En réunissant les principales opérations dans un même environnement, EduManager vise à rendre le suivi quotidien plus clair et plus cohérent. »

## Diapositive 11 — Périmètre et points à valider

- Les fonctions disponibles dépendent de l’interface utilisée, du rôle connecté et de la configuration installée.
- La version web est une première version ; la documentation indique que les fichiers, les justificatifs, certains PDF, les exports et les webhooks nécessitent encore une validation adaptée avant une ouverture en production.
- Les services MySQL, e-mail et paiement nécessitent une configuration propre à l’environnement.
- Les procédures doivent être vérifiées avec les comptes et données de démonstration avant une présentation en direct.

**À dire :** « Le projet couvre déjà un large périmètre fonctionnel. Avant une mise en production, il reste à valider les fonctions selon l’environnement d’hébergement et les services externes activés. »

## Diapositive 12 — Conclusion

**EduManager accompagne le parcours de formation : candidature, inscription, organisation des cours, suivi pédagogique et suivi administratif.**

**À dire :** « Pour conclure, EduManager constitue un outil central pour organiser le fonctionnement d’un centre de formation et suivre les apprenants tout au long de leur parcours. Merci pour votre attention. Je suis prêt à répondre à vos questions. »

## Résumé oral (30 secondes)

« EduManager est une application de gestion scolaire et de centre de formation, disponible dans le projet en version de bureau et en version web. Elle centralise les formations, les candidatures, les apprenants, les formateurs, les cohortes et le suivi pédagogique. Des espaces adaptés aux rôles permettent de gérer les inscriptions, les cours et les paiements. L’objectif est de rendre le suivi du parcours de formation plus organisé et plus accessible. »

## Conseils pour la présentation

- Prévoir environ 8 à 12 minutes, puis une démonstration courte.
- Remplacer les exemples génériques par le nom réel du centre et ses formations.
- Ne pas afficher de vrais mots de passe, clés API, données personnelles ou coordonnées de paiement.
- Tester les comptes de démonstration et les services externes avant la séance.
- Présenter comme « disponible » uniquement une fonction vérifiée dans l’environnement qui sera montré.
