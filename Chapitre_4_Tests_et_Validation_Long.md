# Chapitre 4 : Tests et validation

## 4.1 Introduction

La phase de tests représente une étape indispensable dans tout projet applicatif, car elle permet de vérifier que les fonctionnalités développées correspondent réellement aux besoins exprimés dans le cahier des charges. Dans le cas de INT App, cette phase ne consiste pas seulement à contrôler l’affichage des pages, mais également à valider la logique métier, la fiabilité des opérations CRUD, la protection des accès sensibles et la cohérence des données enregistrées dans le système.

Le présent chapitre présente la démarche de validation adoptée pour le projet, les principaux scénarios testés et les résultats observés. Il permet ainsi de démontrer que l’architecture mise en place dans le chapitre précédent offre une base solide pour une utilisation réelle et pour des évolutions ultérieures, notamment l’ouverture vers une future application mobile Android.


## 4.2 Objectifs des tests

L’objectif principal des tests était de s’assurer que l’application répond correctement aux besoins fonctionnels définis au début du projet. Cette vérification concernait en priorité les parcours utilisateurs essentiels, à savoir l’authentification, l’accès au tableau de bord, la consultation des différentes données et la gestion complète des entités administratives.

Un autre objectif important consistait à confirmer que les mécanismes de sécurité et de validation intégrés au projet fonctionnaient correctement. Il fallait notamment vérifier que les pages sensibles restaient accessibles uniquement aux utilisateurs autorisés, que les formulaires refusaient les saisies incorrectes et que les opérations de suppression étaient protégées contre les requêtes non désirées.

- Vérifier l’accès sécurisé au back-office et la redirection des utilisateurs vers les bonnes pages.
- Valider le bon fonctionnement des formulaires d’ajout, de modification et de suppression.
- Contrôler la recherche, le filtrage et le tri des données dans les listes principales.
- S’assurer de la cohérence entre l’interface front-end, la logique serveur et la base de données.

## 4.3 Environnement et méthode de test

Les tests ont été réalisés localement, pendant le développement, directement dans le navigateur. Cette approche a permis de contrôler rapidement chaque fonctionnalité après son implémentation et d’identifier immédiatement les anomalies éventuelles. Le front-end Next.js et le back-end Symfony ont été testés ensemble afin de vérifier la cohérence entre les deux couches de l’application.

La méthode retenue repose principalement sur des tests fonctionnels manuels. Pour chaque module, des scénarios normaux et des scénarios d’erreur ont été définis : saisie correcte, saisie incomplète, accès interdit, suppression protégée, tri attendu ou encore affichage d’un état vide. Cette stratégie est adaptée à un projet de fin d’études, car elle permet de valider concrètement le comportement du système sans alourdir la phase de réalisation.

Afin de rendre les vérifications plus fiables, plusieurs données de test ont été créées dans les entités principales : étudiants, membres du personnel, salles de classe, examens, annonces et créneaux d’emploi du temps. Ces données ont permis d’observer le comportement de l’application dans différentes situations, notamment lorsque les listes contiennent plusieurs enregistrements et que les opérations de recherche ou de tri doivent produire un résultat cohérent.


## 4.4 Validation fonctionnelle détaillée

La validation fonctionnelle constitue la partie la plus importante de ce chapitre. Elle consiste à examiner les principaux modules de l’application un par un et à confirmer que chacun d’eux remplit correctement son rôle au sein du système global.


## 4.4.1 Authentification et contrôle d’accès

L’accès à l’application a été vérifié en priorité, car il conditionne la sécurité de tout le reste du système. La page de connexion redirige l’utilisateur vers le tableau de bord lorsqu’il est déjà authentifié, ce qui évite les accès inutiles à l’écran de login. À l’inverse, un utilisateur non connecté ne peut pas accéder directement aux pages d’administration, car celles-ci sont protégées par un contrôle de rôle basé sur ROLE_ADMIN.

- Ouverture de la page de connexion : la page s’affiche correctement et présente le formulaire d’authentification.
- Saisie d’identifiants valides : l’utilisateur est authentifié et redirigé vers le tableau de bord.
- Saisie d’identifiants invalides : un message d’erreur est affiché et l’accès est refusé.
- Accès direct à une route protégée : la demande est bloquée pour un utilisateur non autorisé.
Les résultats observés confirment que la gestion d’accès est correctement intégrée. Le mécanisme d’authentification remplit son rôle de filtre et garantit que les modules administratifs restent réservés aux profils autorisés.


## 4.4.2 Validation du tableau de bord

Le tableau de bord constitue le point d’entrée principal de l’application après la connexion. Il centralise les informations essentielles liées à l’établissement, comme le nombre d’étudiants, de membres du personnel, de salles, d’annonces, d’examens et de créneaux d’emploi du temps. Cette page a donc été testée pour vérifier la justesse des indicateurs affichés et la présence des liens de navigation rapide.

- Les compteurs affichent correctement les valeurs issues de la base de données.
- Les dernières annonces apparaissent dans l’ordre décroissant de publication.
- Les examens à venir sont listés de manière chronologique.
- Les raccourcis vers les modules administratifs redirigent vers les bonnes pages.
Les tests effectués ont montré que le tableau de bord remplit bien son rôle de synthèse. Il offre à l’administrateur une vue rapide de l’état global du système et facilite l’accès aux sections les plus utilisées.


## 4.4.3 Gestion des étudiants

Le module de gestion des étudiants fait partie des composants les plus importants du projet. Il permet de consulter les enregistrements existants, d’en ajouter de nouveaux, de mettre à jour les informations et de supprimer un étudiant lorsque cela est nécessaire. La liste est ordonnée par nom complet afin de faciliter la lecture.

Une fonctionnalité de recherche a également été intégrée afin de retrouver rapidement un étudiant à partir de son nom, de son adresse électronique ou de sa classe. Ce comportement améliore l’efficacité du module lorsque le volume de données augmente.

- Ajout d’un étudiant avec données complètes : l’enregistrement est créé et un message de confirmation s’affiche.
- Ajout d’un étudiant avec champ manquant : le formulaire refuse la validation et conserve les erreurs saisies.
- Modification d’un étudiant existant : les nouvelles informations sont correctement prises en compte.
- Suppression d’un étudiant : l’opération n’est effectuée que si le jeton CSRF est valide.
- Recherche par mot-clé : la liste se met à jour et n’affiche que les résultats correspondants.
Les essais réalisés montrent que le module répond correctement aux attentes. Les formulaires, la recherche et les messages flash assurent une interaction claire et fiable pour l’administrateur.


## 4.4.4 Gestion du personnel

Le module dédié au personnel fonctionne selon le même principe que celui des étudiants, avec des champs adaptés à la gestion des enseignants et du personnel administratif. Il permet de centraliser les informations utiles, de les modifier au besoin et de les supprimer lorsque les données ne sont plus valides.

La recherche interne du module a été testée avec différents critères, notamment le nom, l’adresse électronique et la fonction occupée. Ce mécanisme simplifie la consultation des fiches lorsque la base de données contient plusieurs collaborateurs.

- Création d’un membre du personnel : l’élément est ajouté sans erreur après validation du formulaire.
- Mise à jour d’un enregistrement : les informations modifiées sont visibles après enregistrement.
- Recherche par poste : les résultats sont filtrés de façon cohérente.
- Suppression protégée : l’opération requiert une confirmation valide et un jeton CSRF correct.
Les résultats obtenus confirment que le module du personnel est stable et cohérent avec le reste de l’application. L’utilisateur retrouve les mêmes principes d’ergonomie et de validation que dans les autres sections.


## 4.4.5 Gestion des salles de classe

La gestion des salles de classe a été validée afin de vérifier l’organisation de l’espace physique de l’établissement. Cette partie du projet, bien que plus simple que d’autres modules, reste importante car elle fournit une base de référence pour les emplois du temps, les examens et les informations d’affectation.

- Ajout d’une salle : le formulaire permet d’enregistrer une nouvelle classe.
- Liste des salles : l’affichage est ordonné par nom pour faciliter la lecture.
- Modification d’une salle : les corrections sont appliquées sans perte de données.
- Suppression d’une salle : l’enregistrement disparaît après validation de l’action.
Les tests montrent que cette partie du système s’intègre correctement aux autres modules. Les salles créées dans cette section peuvent être réutilisées comme référence dans d’autres contextes de gestion.


## 4.4.6 Gestion de l’emploi du temps

Le module de gestion des emplois du temps a demandé une validation plus attentive, car il repose sur plusieurs règles d’organisation : regroupement par classe, ordre des jours de la semaine et classement des créneaux horaires. Le contrôleur trie les données et les affiche sous forme de grille afin de faciliter la lecture des horaires.

Lors des tests, l’affichage a été vérifié pour plusieurs classes différentes afin de confirmer que le filtrage fonctionnait correctement. Après une création ou une modification, la redirection conserve la classe sélectionnée, ce qui évite à l’utilisateur de devoir refaire son choix manuellement.

- Sélection d’une classe : la grille affiche uniquement les créneaux associés à cette classe.
- Tri des jours : l’ordre Monday à Friday est respecté dans l’affichage.
- Tri des horaires : les créneaux sont présentés du plus tôt au plus tard.
- Ajout et modification d’un créneau : les données sont enregistrées puis redistribuées dans la grille.
- Suppression d’une entrée : la redirection conserve le contexte de la classe concernée.
Cette validation confirme que la logique de planification fonctionne comme prévu. L’utilisateur dispose ainsi d’une représentation claire de l’organisation des cours, ce qui constitue un apport essentiel du projet.


## 4.4.7 Gestion des examens

Le module des examens a été testé afin de vérifier que les sessions sont correctement listées, créées et modifiées. Les examens sont affichés selon leur date de début, ce qui facilite la consultation des événements à venir. Cette hiérarchisation chronologique a été confirmée lors de la validation.

- Création d’un examen : le formulaire enregistre la nouvelle session et affiche un message de réussite.
- Modification d’un examen : les dates, le statut et les informations associées sont mis à jour.
- Suppression d’un examen : l’enregistrement est retiré après validation du jeton CSRF.
- Ordre d’affichage : les sessions les plus proches apparaissent en premier.
Les tests ont montré que la gestion des examens est fiable et cohérente. Ce module permet à l’administration de préparer les évaluations de manière structurée et d’en suivre l’organisation dans le temps.


## 4.4.8 Gestion des annonces

Le module des annonces assure la communication interne au sein de l’établissement. Il a été vérifié pour s’assurer que les messages créés ou modifiés sont correctement enregistrés et ordonnés selon leur date de publication. Lors de la création ou de la mise à jour, la date de publication est automatiquement renseignée, ce qui garantit la cohérence de l’historique.

- Publication d’une annonce : l’enregistrement est ajouté avec sa date de publication automatique.
- Mise à jour d’une annonce : les modifications sont visibles dans la liste principale.
- Suppression d’une annonce : l’action est protégée et le message disparaît après validation.
- Affichage du tableau de bord : les annonces récentes remontent automatiquement dans la synthèse.
L’ensemble des vérifications confirme que le module joue correctement son rôle de canal de communication. Les annonces restent faciles à consulter, à mettre à jour et à intégrer dans la vue d’ensemble du tableau de bord.


## 4.4.9 Paramètres de l’établissement

Le module des paramètres a été conçu pour centraliser les informations globales de l’établissement dans un seul enregistrement. Cette approche simplifie la gestion des données institutionnelles, car l’utilisateur n’a pas à manipuler plusieurs lignes pour mettre à jour les informations principales.

Lors des tests, il a été vérifié que le formulaire charge bien la configuration existante lorsqu’elle est disponible, ou crée un nouvel enregistrement dans le cas contraire. La date de mise à jour est également renseignée automatiquement, ce qui facilite le suivi des modifications.

- Ouverture du module : les paramètres courants sont affichés dans le formulaire.
- Première sauvegarde : un nouvel enregistrement est créé si aucun paramètre n’existe encore.
- Mise à jour : les nouvelles valeurs remplacent correctement les anciennes.
Cette validation a confirmé que le module de configuration est stable et cohérent avec le reste du système. Il constitue une base utile pour les informations générales de l’application.


## 4.5 Validation non fonctionnelle

Au-delà des fonctionnalités visibles, une application de gestion doit aussi satisfaire plusieurs critères non fonctionnels, notamment en matière d’ergonomie, de sécurité, de performance et de maintenabilité. Ces aspects ont été examinés afin de s’assurer que la solution est non seulement correcte sur le plan fonctionnel, mais aussi agréable et fiable à utiliser au quotidien.

L’interface a été testée pour vérifier sa lisibilité et sa cohérence visuelle. L’usage de Next.js, React et Tailwind CSS facilite une présentation claire des informations et une navigation fluide entre les différents modules. Les retours d’action, les messages flash et les états vides contribuent également à une meilleure compréhension du comportement de l’application.

- Ergonomie : les pages sont structurées de manière claire et les actions principales restent accessibles.
- Sécurité : les routes d’administration sont protégées et les suppressions utilisent un jeton CSRF.
- Intégrité des données : les formulaires Symfony limitent les saisies incohérentes.
- Maintenabilité : la séparation entre entités, formulaires, contrôleurs et vues facilite les évolutions.
- Adaptation aux écrans : l’interface reste exploitable dans un navigateur de bureau et dans un contexte mobile léger.
Du point de vue des performances, le projet répond correctement dans un environnement local standard. Comme il s’agit d’un projet de fin d’études, l’objectif principal était d’obtenir un comportement stable et cohérent plutôt qu’une optimisation avancée à grande échelle. Néanmoins, la structure retenue permet facilement d’envisager des améliorations futures.


## 4.6 Synthèse des résultats

Les tests menés sur INT App montrent que les principales fonctionnalités du système fonctionnent conformément aux attentes. Les parcours critiques, comme l’authentification, la consultation du tableau de bord et la gestion des entités administratives, ont été validés avec succès. Les utilisateurs autorisés peuvent accéder aux modules, effectuer les opérations nécessaires et retrouver les informations enregistrées dans la base de données.

Cette validation met également en évidence la solidité de l’architecture choisie. La séparation entre le front-end et le back-end facilite les vérifications, la correction des erreurs et l’ajout ultérieur de nouvelles fonctionnalités. Le projet dispose ainsi d’une base saine, suffisamment claire pour être maintenue et enrichie dans le futur.

- Les modules principaux ont été validés sans anomalie bloquante.
- Les actions sensibles sont protégées par les mécanismes de sécurité prévus.
- Les listes, les formulaires et les redirections respectent la logique attendue.
- Les retours visuels aident l’utilisateur à comprendre immédiatement le résultat de ses actions.

## 4.7 Limites observées et perspectives

Même si les résultats obtenus sont satisfaisants, certaines améliorations restent possibles. La première limite concerne l’absence de tests automatisés plus poussés, comme des tests unitaires ou des tests d’intégration à grande échelle. Dans le cadre du projet actuel, la validation manuelle a suffi à confirmer le bon fonctionnement des fonctionnalités principales, mais une couverture automatisée pourrait renforcer la fiabilité sur le long terme.

D’autres évolutions pourraient également enrichir la solution, par exemple l’ajout d’une pagination pour les listes volumineuses, d’exports PDF ou Excel, de notifications plus avancées ou encore d’un tableau de bord analytique plus complet. De la même manière, le projet peut évoluer vers un support mobile, avec une application Android développée ultérieurement sous Android Studio.


## 4.8 Conclusion

La phase de tests et de validation a permis de confirmer que l’application INT App répond de manière cohérente aux objectifs fixés au départ du projet. Les fonctionnalités principales ont été contrôlées, les accès sécurisés ont été vérifiés et les modules de gestion ont montré un comportement stable et conforme aux attentes.

Avec ces résultats, le projet dispose d’une base technique suffisamment solide pour être utilisé comme application web de gestion et pour servir de point de départ à de futures extensions, notamment sur mobile. Cette validation constitue donc une étape importante avant les perspectives d’évolution et la finalisation du rapport.


