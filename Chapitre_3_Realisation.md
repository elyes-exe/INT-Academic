# Chapitre 3 : Réalisation

## 3.1 Introduction

Ce chapitre présente la phase de réalisation du projet INT App, une application web de gestion d’un établissement académique. Après les étapes d’analyse et de conception, l’objectif a consisté à transformer les besoins fonctionnels en une solution concrète, stable et exploitable. La réalisation a donc porté sur l’intégration des modules principaux, la structuration de l’architecture applicative et la mise en cohérence de l’interface utilisateur avec la logique métier.

Le projet a été pensé dès le départ comme une solution modulaire et évolutive. Cette approche a permis de séparer clairement les responsabilités entre l’interface front-end, les traitements côté serveur et la gestion des données. Elle prépare également l’extension future du projet vers une application mobile Android développée avec Android Studio.


## 3.2 Environnement de développement

L’application a été développée dans un environnement web moderne reposant sur une architecture séparant le front-end et le back-end. Cette organisation a facilité la maintenance du code, l’évolution des fonctionnalités et la réutilisation des composants. Le front-end a été réalisé avec Next.js, React, TypeScript et Tailwind CSS, ce qui a permis de concevoir une interface dynamique, responsive et cohérente. Le back-end repose sur Symfony 6.4 et PHP 8.1, avec Doctrine ORM pour la gestion des entités et de la persistance des données.

Les traitements côté serveur sont structurés autour des contrôleurs, des formulaires, des entités et des templates Twig. Cette séparation des responsabilités offre une base claire pour organiser la logique métier, gérer l’authentification et assurer le contrôle des accès. Les interactions dynamiques sont enrichies par Stimulus et Turbo, ce qui améliore la fluidité de navigation et l’expérience utilisateur.


## 3.3 Outils et frameworks utilisés

Plusieurs outils et frameworks ont été mobilisés afin de garantir la qualité technique du projet et la cohérence de l’ensemble de la solution. Les principaux éléments utilisés sont présentés ci-dessous.

- Next.js : framework principal du front-end pour organiser les pages et les composants.
- React : bibliothèque utilisée pour construire une interface modulaire et réutilisable.
- TypeScript : langage employé pour renforcer la fiabilité du code grâce au typage statique.
- Tailwind CSS : outil de stylisation permettant de créer rapidement une interface responsive et homogène.
- Radix UI : ensemble de composants accessibles utilisés pour enrichir l’interface.
- Symfony 6.4 : framework principal du back-end assurant l’architecture serveur et la logique métier.
- PHP 8.1 : langage principal utilisé pour le développement côté serveur.
- Doctrine ORM : solution de mapping objet-relationnel utilisée pour la gestion des données.
- Twig : moteur de templates utilisé pour la génération des vues côté serveur.
- Stimulus et Turbo : outils qui améliorent l’interactivité et la réactivité des pages.
- Android Studio : environnement prévu pour le développement futur d’une application mobile Android.
Le choix de ces technologies s’explique par leur compatibilité, leur maturité et leur capacité à répondre aux exigences d’un projet de gestion. L’ensemble forme une base technique solide, adaptée à une solution web évolutive et prête à accueillir de futures extensions, notamment sur mobile.


## 3.4 Réalisation technique

La réalisation de l’application a commencé par la mise en place de l’accès à la plateforme. La page d’accueil redirige l’utilisateur vers l’interface d’authentification, ce qui crée un point d’entrée unique et clair. Une fois la connexion effectuée, l’accès au tableau de bord est protégé par un contrôle de rôle, afin de garantir que seules les personnes autorisées puissent administrer le système.

Le tableau de bord joue un rôle central dans l’application. Il regroupe les indicateurs essentiels liés à la gestion de l’établissement, tels que le nombre d’étudiants, de membres du personnel, de salles de classe, d’annonces, d’examens et de créneaux d’emploi du temps. Il affiche également les dernières annonces et les examens à venir, tout en proposant des raccourcis vers les principaux modules d’administration.

Les modules fonctionnels ont été développés autour des principales entités métier du projet : Student, StaffMember, Classroom, TimetableEntry, Exam, Announcement, InstitutionSetting et User. Chaque module dispose de ses contrôleurs, de ses formulaires et de ses vues, ce qui permet d’effectuer les opérations de consultation, d’ajout, de modification et de suppression dans un cadre bien structuré. Cette organisation facilite la compréhension du code et simplifie la maintenance de l’application.

Côté front-end, l’interface a été construite à partir de composants réutilisables, tels que la barre latérale, l’en-tête, les cartes d’information et les boutons d’action. Cette approche composantielle, associée à Tailwind CSS, a permis d’obtenir une interface cohérente et adaptée aux différents formats d’écran. Les pages ont été organisées de manière à offrir une navigation claire entre les espaces d’authentification, de tableau de bord et de gestion des données.

Côté back-end, Symfony assure la logique métier, la gestion des accès et l’interaction avec la base de données. Les entités définissent le modèle de données, tandis que Doctrine ORM gère les opérations de persistance et les requêtes vers la base relationnelle. Les formulaires Symfony contribuent à la validation des données, ce qui renforce la qualité et la cohérence des informations enregistrées dans le système.

L’ensemble de cette réalisation repose donc sur une complémentarité entre le front-end et le back-end. Le front-end fournit une expérience utilisateur fluide et lisible, tandis que le back-end garantit la robustesse des traitements et la fiabilité des données. Cette architecture constitue une base saine pour l’évolution future du projet et pour son adaptation à d’autres plateformes.


## 3.5 Conclusion

La phase de réalisation a permis de transformer les choix d’analyse et de conception en une application web fonctionnelle, structurée et maintenable. Grâce à l’association de Next.js, React, TypeScript, Tailwind CSS et Symfony, le projet dispose d’une architecture moderne capable de répondre aux besoins de gestion d’un établissement académique.

Cette base technique ouvre également la voie à des évolutions ultérieures. Dans une prochaine étape, une application mobile Android pourra être développée avec Android Studio afin d’élargir l’accès au service sur smartphone et d’accompagner l’évolution globale du projet.


