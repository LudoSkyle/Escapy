# ADR-0007 — Un premium qui finance le confort de tous

Status: Accepted — 2026-12-03 (les limites s'appliquent au lot du premium)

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

- **10 scénarios, gardés tant que le premium dure** : aucune expiration.
- **Ses propres sons** à la place de ceux de l'app : les trois intros, le compte à rebours, la
  mission résolue, la dernière minute, la victoire et la défaite. Une taille et une durée au plus,
  un seul format lu sur Android et iOS ; les sons d'un scénario ne servent qu'à ses parties.
- **Plusieurs parties non terminées à la fois** comme maître du jeu (5, la limite d'aujourd'hui) :
  plusieurs équipes en parallèle lors d'un événement.

Ensuite, chacun dans son lot :

- **L'export de l'historique des parties**. L'historique lui-même est gardé un an pour tous
  ([ADR-0008](./0008-un-historique-des-parties-garde-un-an.md)).
- **La personnalisation** : sa propre image du personnage, des images dans les missions, un logo et
  des couleurs sur les écrans des joueurs.
- **Un second maître du jeu** sur une partie.
- **Des plafonds plus hauts** pour les événements (joueurs, durée, indices préparés).

### La fin du premium

- **Rien ne disparaît sans prévenir.** À la fin du premium, chaque scénario expire 48 h plus tard,
  comme un scénario gratuit modifié ce jour-là ; l'app le dit, et met en avant l'export en zip.
  Au-delà de 2 scénarios, ils restent modifiables jusqu'à leur expiration, mais on n'en crée plus
  tant qu'il n'y a pas de place, et les modifier ne repousse plus leur expiration : sinon, les
  modifier sans cesse garderait 10 scénarios sans premium. Revenu à 2, chacun se garde de nouveau 48 h
  après sa dernière modification.
- **Un premium finit même sans nouvelles du store** : le profil garde l'heure jusqu'à laquelle il
  dure (`premium.until`), et une fonction planifiée finit, toutes les heures, ceux dont l'heure est
  passée. Un scénario gardé l'est jusqu'au 1ᵉʳ janvier 9999 : un renouvellement perdu ne supprime
  jamais les scénarios d'un abonné, il ne fait que lancer les 48 h.
- **Les sons personnels** restent dans le scénario et le suivent dans son export ; ses nouvelles
  parties jouent les sons de l'app.
- **Une partie en cours** garde ce qu'elle avait jusqu'à sa fin.

### L'offre et l'achat

- **Un pass événement, un abonnement mensuel et un abonnement annuel**, prix TTC :

  | Offre | Prix | Pour qui |
  |---|---|---|
  | Pass événement : 7 jours, payé une fois, sans renouvellement | 0,99 € | une ou deux soirées par an |
  | Mois | 1,99 € | plusieurs parties préparées dans le mois |
  | An | 14,99 € | le maître du jeu régulier |

  Le mois coûte nettement plus que le pass, et l'an nettement moins que douze mois : chaque offre
  garde sa raison d'être. Les prix se changent dans les consoles des stores, sans mise à jour de
  l'app.
- **Par les achats intégrés du Play Store et de l'App Store** : obligatoires pour un service
  numérique. Un bouton restaure les achats.
- **Par RevenueCat** : son SDK Kotlin Multiplatform officiel fait l'achat, et son webhook appelle une
  fonction qui écrit le statut. *Précisé le 2026-12-07 (lot 13c)* : Android d'abord, le compte Apple
  payant restant à confirmer ; le SDK est déclaré dans `data/androidMain` seulement, derrière
  `PurchaseRepository`, et iOS ne vend rien jusqu'à ses produits. Seul le build release reçoit la clé
  de RevenueCat : un build debug ou sur les émulateurs ne l'atteint jamais. Gratuit tant que le revenu suivi
  reste sous 2 500 $ par mois, puis 1 % de ce revenu (tarifs lus le 2026-12-03). Son identifiant
  d'utilisateur est l'`uid` Firebase.
- **Un compte invité n'achète pas** : un achat lié à un compte anonyme se perdrait avec le téléphone.
  L'écran du premium demande d'abord de lier un e-mail ou un compte Google.
- **Le statut premium appartient au serveur**
  ([ADR-0004](./0004-firestore-et-le-serveur-source-de-verite.md)) : une fonction l'écrit, quand le
  store ou RevenueCat confirme un achat, un renouvellement, un remboursement ou une fin ; les
  règles Firestore interdisent au client de l'écrire. Les actions qui appliquent une limite le lisent
  dans leur transaction ; l'app le lit pour l'afficher.
- **Le serveur calcule lui-même la fin du premium**, depuis les achats que RevenueCat lui donne
  (`GET /v1/subscribers/{uid}`, avec la clé secrète du projet), produit par produit. Il ne lit pas
  l'« entitlement » de RevenueCat, qui lit un pass de l'App Store sans renouvellement comme un achat à
  vie. Un abonnement dure jusqu'à son expiration, période de grâce comprise. Le pass de Google Play,
  un abonnement prépayé d'une semaine, dure jusqu'à son expiration. Celui de l'App Store dure 7 jours
  depuis son achat ; un pass acheté avant la fin d'un autre ajoute sa semaine après lui. Un achat
  remboursé ne donne rien.
- **Une notification de RevenueCat ne dit que « quelque chose a changé »** : la fonction qui la reçoit
  vérifie son en-tête `Authorization`, relit chaque utilisateur nommé (alias et transferts compris),
  et répond une erreur si la relecture échoue, pour que RevenueCat la renvoie. L'app demande aussi la
  relecture après un achat ou une restauration, sans attendre la notification.
- **Les achats d'un bac à sable** (testeur du Play Store, TestFlight) donnent le premium jusqu'à la
  publication, pour essayer l'achat de bout en bout ; une constante du serveur l'arrête ensuite.
- **La suppression du compte supprime le client RevenueCat** ; l'abonnement du store continue, lui,
  jusqu'à ce que l'utilisateur le résilie dans le store, ce que l'écran de suppression lui dit.
- **Il appartient au compte**, pas au téléphone : il suit l'utilisateur sur ses appareils.

## Alternatives

- **Vérifier les achats nous-mêmes**, par l'API Google Play Developer et l'App Store Server API, avec
  leurs notifications (Pub/Sub côté Google, App Store Server Notifications côté Apple) : gratuit,
  mais deux intégrations serveur à tenir, avec leurs cas de renouvellement, de période de grâce, de
  remboursement et de restauration. Écarté : RevenueCat fait ce travail, gratuitement à ce
  volume.
- **Des prix plus hauts** (1,99 €, 2,99 €, 19,99 €) : écartés pour garder l'app accessible ; ils
  restent possibles plus tard, dans les consoles des stores.
- **Des fonctions chaudes réservées aux parties premium** : faisable avec une callable de plus, mais
  pour un gain faible, et contraire à l'idée d'un premium qui profite à tous.

## Conséquences

- Les limites du compte gratuit baissent au lot du premium : 10 scénarios deviennent 2, et 5 parties
  à la fois deviennent 1. Les scénarios déjà gardés au-delà restent jusqu'à leur expiration. Fait le
  2026-12-07, une fois un achat vérifié ; l'accueil le dit avant le formulaire d'une partie, comme la
  liste des scénarios, et propose le premium à un compte gratuit.
- La décision « aucune instance chaude pour l'instant » (lot 8) tient jusqu'à ce que le premium la
  paie.
- Ce qui reste d'un achat est faible : la TVA (20 % en France) est comprise dans le prix affiché,
  et les stores prennent leur commission (15 % dans le cas courant d'un petit développeur ou d'un
  abonnement, à vérifier dans leurs consoles) ; environ 0,70 € d'un pass et 1,40 € d'un mois.
  L'instance chaude attend que les revenus la couvrent.
- Le Play Store et l'App Store demandent de décrire l'offre (prix, durée, renouvellement) avant
  l'achat, et une façon de résilier ou de restaurer.
- La politique de confidentialité du site public dira, au lancement, ce que l'achat transmet et à
  qui (le store, RevenueCat).
