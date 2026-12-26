# Intégration UnitechPay

EduManager crée des checkouts UnitechPay hébergés pour les paiements d'inscription.
Le candidat choisit son moyen de paiement sur la page UnitechPay. L'application conserve
le checkout et vérifie son statut auprès de l'API ; elle ne traite pas de données de carte.

## Configuration

1. Copier `unitechpay.properties.example` en `unitechpay.properties` à la racine du projet.
2. Ajouter la clé API UnitechPay. Pour les essais, utiliser la clé Sandbox `sk_test_…`.
3. Les URLs `UNITECHPAY_SUCCESS_URL` et `UNITECHPAY_CANCEL_URL` peuvent être adaptées.
   Une redirection n'est pas considérée comme preuve de paiement.

La clé peut aussi être fournie par la variable d'environnement `UNITECHPAY_API_KEY`.
Les variables d'environnement ont priorité sur le fichier. Ne jamais committer ni partager
la clé. Comme EduManager est une application de bureau, une clé utilisée directement par
l'application peut être récupérée par une personne ayant accès à la machine et à sa
configuration. Pour distribuer l'application à des postes non maîtrisés, utiliser un
backend sécurisé comme intermédiaire.

## Parcours de paiement

1. EduManager valide le statut de candidature, le montant (100 à 5 000 000 FCFA) et le solde.
2. Il crée une obligation et demande un checkout à `POST /api?action=create_checkout`.
3. Le candidat paie sur `checkout_url`. EduManager enregistre le `checkout_id`.
4. En web, le backend reçoit aussi les notifications sur `/api/webhooks/unitechpay`.
   En bureau, l'écran des paiements interroge `GET /api?action=checkout&checkout_id=...`.
5. Seul un statut confirmé `completed` enregistre le versement et met à jour la candidature.

Le backend web expose `POST /api/webhooks/unitechpay`. Dans le tableau de bord UnitechPay,
configurer l'URL HTTPS publique complète de ce endpoint pour l'application dont la clé a
créé les checkouts. Le backend vérifie la signature HMAC-SHA256 avec cette même clé, puis
relit l'état du checkout via l'API avant d'enregistrer le paiement. Les notifications
répétées sont sans effet après le premier traitement. L'écran web de paiements recharge
ensuite les lignes visibles toutes les 15 secondes tant qu'il reste ouvert. Pour le mode web, définir
`UNITECHPAY_API_KEY` dans l'environnement du serveur Java (ne pas la mettre dans Next.js).

Une application de bureau n'a pas d'URL HTTPS publique pour recevoir un webhook. Elle
conserve sa vérification par API au démarrage de l'espace comptable, puis toutes les
30 secondes tant que cet espace est ouvert. Si l'application est fermée, les paiements
en attente sont revérifiés à la prochaine connexion comptable.

La redirection du navigateur n'est jamais utilisée comme confirmation. Le webhook nécessite
un backend joignable publiquement en HTTPS ; en local, utiliser l'API de vérification ou un
tunnel de développement temporaire pour les essais, puis configurer l'URL HTTPS de production.

Après confirmation, EduManager enregistre le versement, recalcule les indicateurs financiers
et affiche une confirmation dans l'application. Le candidat voit le montant reçu et le solde
restant dans son espace apprenant après connexion. Aucun e-mail de confirmation de paiement
n'est envoyé par ce parcours.

## Base de données et historique

Pour une base existante, exécuter une seule fois `database/migration_unitechpay.sql` avant
de lancer cette version. Pour une base neuve, utiliser `database/schema.sql`.

La colonne `paiements.provider` distingue les nouvelles écritures `UNITECHPAY` des anciennes
écritures `PAYTECH`. La migration attribue `PAYTECH` aux anciennes obligations et
transactions. Leur fournisseur historique n'est pas renommé. Les nouvelles vérifications
ne traitent que les transactions UnitechPay.
