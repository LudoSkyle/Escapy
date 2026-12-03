# ADR-0007 — Un premium qui finance le confort de tous

Status: Accepted — 2026-12-03 (les limites s'appliquent au lot du premium ; les points ouverts sont
listés en fin)

> ADR **de projet**. Vaut pour l'app, les Cloud Functions et les règles Firestore et Storage.

## Contexte

L'app ne rapporte rien, et son confort coûte : une instance gardée chaude pour `game`
([ADR-0006](./0006-une-fonction-par-theme.md)) supprime le démarrage à froid de la première action
d'une partie, mais elle se paie tant qu'elle tourne ; les scénarios, leurs images et bientôt leurs
sons occupent Firebase Storage. Un premium doit pouvoir payer ce confort, sans que l'app cesse
d'être utilisable gratuitement.

Aujourd'hui, un compte garde 10 scénarios à la fois, chacun 48 h après sa dernière modification, et
anime 5 parties non terminées à la fois (en attente, en cours ou en pause) ; un joueur rejoint autant
de parties qu'il veut. L'export et l'import d'un scénario en zip existent : on garde ses scénarios
sur son téléphone, sans limite de durée.

## Décision

- **L'app reste entièrement utilisable gratuitement.** Le premium ajoute du confort ; il ne retire
  rien de ce qui fait une partie.
- **Seul le maître du jeu paie, jamais un joueur.** Un joueur est invité : rejoindre une partie, y
  jouer, recevoir des indices, discuter, scanner un QR code ne demandent jamais le premium. Une partie
  profite du premium de son maître du jeu.
- **Le premium finance le confort de tous**, pas un confort réservé : l'instance chaude de `game`,
  quand les revenus la couvrent, sert toutes les parties. Pas de fonction à part pour les parties
  premium.

### Le compte gratuit

- **2 scénarios gardés à la fois**, chacun 48 h après sa dernière modification, comme aujourd'hui.
  Les supprimer reste possible à tout moment, et libère la place aussitôt : la limite ne compte que
  les scénarios qui existent et ne sont pas expirés.
- **La limite se dit avant le formulaire**, pas au premier enregistrement : aujourd'hui, le refus
  (`TOO_MANY_SCENARIOS`) n'arrive qu'en enregistrant un nouveau scénario, après l'avoir rempli. Avec
  2 places, la liste des scénarios montre les places prises, et « créer » ou « importer » sans place
  libre propose de supprimer ou d'exporter un scénario. Le serveur refuse toujours, quoi que l'app
  affiche.
- **1 partie non terminée à la fois comme maître du jeu.** Terminer ou annuler une partie reste
  toujours possible, pour ne jamais rester bloqué par une partie oubliée.
- Les plafonds d'une partie ne changent pas (20 joueurs, 30 missions, 180 minutes, 20 indices
  préparés).

### Le premium

À son lancement :

- **Plus de scénarios, gardés tant que le premium dure** : aucune expiration.
- **Ses propres sons** à la place de ceux de l'app : les trois intros, le compte à rebours, la
  mission résolue, la dernière minute, la victoire et la défaite. Une taille et une durée au plus,
  un seul format lu sur Android et iOS ; les sons d'un scénario ne servent qu'à ses parties.
- **Plusieurs parties non terminées à la fois** comme maître du jeu (5, la limite d'aujourd'hui) :
  plusieurs équipes en parallèle lors d'un événement.

Ensuite, chacun dans son lot :

- **L'historique des parties** : leurs récapitulatifs, au-delà des 24 h après lesquelles une partie
  terminée est supprimée ; leur export.
- **La personnalisation** : sa propre image du personnage, des images dans les missions, un logo et
  des couleurs sur les écrans des joueurs.
- **Un second maître du jeu** sur une partie.
- **Des plafonds plus hauts** pour les événements (joueurs, durée, indices préparés).

### La fin du premium

- **Rien ne disparaît sans prévenir.** À la fin du premium, chaque scénario expire 48 h plus tard,
  comme un scénario gratuit modifié ce jour-là ; l'app le dit, et met en avant l'export en zip.
  Au-delà de 2 scénarios, ils restent modifiables jusqu'à leur expiration, mais on n'en crée plus
  tant qu'il n'y a pas de place.
- **Les sons personnels** restent dans le scénario et le suivent dans son export ; ses nouvelles
  parties jouent les sons de l'app.
- **Une partie en cours** garde ce qu'elle avait jusqu'à sa fin.

### L'offre et l'achat

- **Un abonnement mensuel ou annuel, et un pass événement** : quelques jours de premium, payés une
  fois, pour qui organise une ou deux soirées par an.
- **Par les achats intégrés du Play Store et de l'App Store** : obligatoires pour un service
  numérique. Un bouton restaure les achats.
- **Le statut premium appartient au serveur**
  ([ADR-0004](./0004-firestore-et-le-serveur-source-de-verite.md)) : une fonction l'écrit, quand le
  store ou l'intermédiaire confirme un achat, un renouvellement, un remboursement ou une fin ; les
  règles Firestore interdisent au client de l'écrire. Les actions qui appliquent une limite le lisent
  dans leur transaction ; l'app le lit pour l'afficher.
- **Il appartient au compte**, pas au téléphone : il suit l'utilisateur sur ses appareils.

## Alternatives

- **Vérifier les achats nous-mêmes**, par l'API Google Play Developer et l'App Store Server API, avec
  leurs notifications (Pub/Sub côté Google, App Store Server Notifications côté Apple) : gratuit,
  mais deux intégrations serveur à tenir, avec leurs cas de renouvellement, de période de grâce, de
  remboursement et de restauration.
- **RevenueCat** fait ce travail pour les deux stores : un SDK Kotlin Multiplatform officiel
  (`commonMain`, Android et iOS), et un webhook vers une fonction qui écrit le statut. Gratuit tant
  que le revenu suivi reste sous 2 500 $ par mois, puis 1 % de ce revenu (tarifs lus le 2026-12-03).
  Le choix entre les deux reste ouvert.
- **Des fonctions chaudes réservées aux parties premium** : faisable avec une callable de plus, mais
  pour un gain faible, et contraire à l'idée d'un premium qui profite à tous.

## Conséquences

- Les limites du compte gratuit baissent au lot du premium : 10 scénarios deviennent 2, et 5 parties
  à la fois deviennent 1. Les scénarios déjà gardés au-delà restent jusqu'à leur expiration.
- La décision « aucune instance chaude pour l'instant » (lot 8) tient jusqu'à ce que le premium la
  paie.
- Les stores prennent leur commission sur chaque achat (15 % dans le cas courant d'un petit
  développeur ou d'un abonnement, à vérifier au moment de fixer les prix), avant celle d'un éventuel
  intermédiaire.
- Le Play Store et l'App Store demandent de décrire l'offre (prix, durée, renouvellement) avant
  l'achat, et une façon de résilier ou de restaurer.
- La politique de confidentialité du site public dira, au lancement, ce que l'achat transmet et à
  qui (le store, l'éventuel intermédiaire).

## Points ouverts

- **Combien de scénarios en premium** : 5 ou 10.
- **Les prix**, et la durée du pass événement.
- **RevenueCat ou une vérification maison** des achats.
- **Les invités** (comptes anonymes) : un achat lié à un compte anonyme se perd avec l'appareil.
  Demander de lier un e-mail ou un compte Google avant d'acheter semble le plus sûr.
