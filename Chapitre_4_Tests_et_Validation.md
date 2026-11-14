# Chapitre 4 : Tests et validation

## 4.1 Introduction

Une fois la phase de réalisation terminée, il est indispensable de vérifier que l’application répond correctement aux besoins identifiés. Le présent chapitre décrit la démarche de tests adoptée pour INT App ainsi que les principaux résultats obtenus lors de la validation des fonctionnalités. L’objectif ne se limite pas à l’affichage des pages, mais concerne également le bon déroulement des opérations métiers, la sécurité d’accès, la cohérence des données et la qualité globale de l’expérience utilisateur.

Cette étape de validation a permis de confirmer que l’architecture mise en place en Chapitre 3 pouvait supporter les cas d’usage principaux du projet. Elle constitue donc un passage nécessaire entre le développement et une éventuelle mise en production ou extension future.


## 4.2 Méthodologie et environnement de test

Les vérifications ont été menées localement pendant le développement, directement dans le navigateur, afin de tester rapidement et de manière répétable les différents parcours utilisateur. Cette approche a facilité l’identification des anomalies éventuelles et la correction progressive des comportements observés.

Les scénarios retenus ont couvert les principales fonctionnalités de l’application : authentification, navigation, création, modification, suppression, recherche, filtrage, affichage des statistiques et comportement des formulaires. Une attention particulière a également été accordée aux accès réservés à l’administrateur, à la gestion des messages de confirmation et à la protection des actions sensibles.

La validation a été réalisée sur l’environnement web du projet, avec le front-end développé en Next.js et le back-end basé sur Symfony. Cette configuration a permis de vérifier la cohérence entre l’interface, la logique métier et la persistance des données.


## 4.3 Tests fonctionnels principaux

Les tests fonctionnels ont été organisés par module afin de couvrir l’ensemble des parcours essentiels de l’application. Les vérifications effectuées sont résumées ci-dessous.

- Authentification : vérification de la redirection vers la page de connexion, affichage d’une erreur en cas d’identifiants invalides et accès au tableau de bord après authentification réussie.
- Tableau de bord : contrôle de l’affichage des indicateurs principaux, des annonces récentes, des examens à venir et des raccourcis vers les modules d’administration.
- Gestion des étudiants : test des opérations de consultation, recherche, ajout, modification et suppression, avec affichage des messages de confirmation.
- Gestion du personnel : validation du même cycle fonctionnel pour les membres du personnel, avec recherche par nom, adresse électronique ou fonction.
- Gestion des salles : vérification de la création, de la mise à jour et de la suppression des salles de classe.
- Gestion des emplois du temps : contrôle de l’affichage par classe, du tri des créneaux horaires et des opérations de modification des entrées.
- Gestion des examens : vérification du tri par date de début et des opérations CRUD sur les sessions d’examens.
- Gestion des annonces : test de la publication, de la modification et de la suppression des messages, avec mise à jour de la date de publication.
- Paramètres de l’établissement : validation de la mise à jour des informations globales dans un formulaire unique.
Ces tests ont montré que les principaux modules répondent correctement aux interactions attendues. La navigation entre les sections de l’application reste cohérente et les retours visuels fournis à l’utilisateur facilitent l’utilisation quotidienne du système.


## 4.4 Validation de la sécurité et de l’intégrité des données

La sécurité constitue un point essentiel dans une application de gestion. Pour cette raison, l’accès au tableau de bord et aux modules d’administration a été protégé par un contrôle de rôle basé sur ROLE_ADMIN. Cette restriction empêche les utilisateurs non autorisés d’accéder aux fonctions sensibles du système.

Les actions de suppression ont été protégées par des jetons CSRF afin de limiter les risques de requêtes malveillantes. De plus, les formulaires Symfony ont servi à valider les données saisies avant leur enregistrement, ce qui réduit les risques d’informations incomplètes ou incohérentes. L’utilisation de Doctrine ORM assure ensuite une persistance structurée et fiable des entités dans la base de données.

Les messages flash affichés après chaque opération importante jouent également un rôle dans la validation de l’expérience utilisateur. Ils confirment la réussite des actions effectuées et permettent de détecter immédiatement un éventuel comportement inattendu.


## 4.5 Résultats et observations

La phase de tests a confirmé que les fonctionnalités principales de l’application répondent aux besoins de gestion identifiés au départ. Les données saisies dans les différents modules sont correctement enregistrées, affichées et mises à jour, tandis que les listes et tableaux présentent les informations dans un ordre logique et lisible.

L’architecture retenue a également montré son efficacité lors de la validation. La séparation entre le front-end et le back-end facilite le diagnostic des erreurs, la correction des comportements et l’ajout futur de nouvelles fonctionnalités. Cette organisation constitue un atout pour la maintenance à long terme.

En complément, la structure modulaire de l’interface et la clarté des routes Symfony offrent une base propice à l’évolution du projet vers d’autres supports, notamment une application mobile Android qui pourra être développée ultérieurement avec Android Studio.


## 4.6 Conclusion

La phase de tests et de validation a permis de confirmer la stabilité générale de l’application et le bon fonctionnement de ses modules essentiels. Les vérifications menées ont montré que le projet INT App répond de manière cohérente aux principaux besoins de gestion d’un établissement académique.

Cette validation offre une base solide pour les étapes suivantes du projet. Elle prépare également les perspectives d’évolution, en particulier le développement d’une version mobile Android à l’aide d’Android Studio.


