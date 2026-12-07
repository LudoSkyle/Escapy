# ADR-0008 — Un historique des parties gardé un an

Status: Accepted — 2026-12-07

> ADR **de projet**. Vaut pour l'app, les Cloud Functions et les règles Firestore et Storage.

## Contexte

Une partie terminée est supprimée 24 h après sa fin, avec son chat, son journal et ses indices : on
ne revoit jamais une partie jouée. Une partie laissée en cours, sans app ouverte pour la finir sur le
temps, est supprimée de même. [ADR-0007](./0007-un-premium-qui-finance-le-confort.md) rangeait
l'historique parmi les ajouts du premium.

Ce qui pèse dans une partie, ce sont ses indices (des images sur Storage), ses indices préparés et ce
qui l'a préparée ; son chat, son journal, ses missions et ses joueurs sont du texte.

## Décision

- **Une partie terminée reste dans l'historique de ses membres un an**, pour tous, gratuit ou
  premium : on y revoit le résultat, le chat, avec qui on l'a jouée et, pour le maître du jeu, le
  journal. Elle est supprimée 365 jours après sa fin. L'export de l'historique reste une idée du
  premium.
- **Ce qui pèse part 24 h après la fin**, pas à la fin : l'écran de fin montre encore les indices le
  soir de la partie. Partent alors les indices et leurs images, les indices préparés, ce qui a
  préparé la partie (`private/`) et son code, libre pour une autre partie. Restent le chat, le
  journal, les missions (le récapitulatif les compte), les joueurs, l'épilogue.
- **Une partie laissée en cours se finit sur le temps** (`TIME_UP`) 24 h après son dernier
  changement, et reste dans l'historique ; une partie laissée en pause est supprimée, comme une
  partie en attente que personne n'a lancée.
- **Chacun retire une partie terminée de son seul historique** : son entrée et sa place parmi les
  membres partent, ce qu'il a écrit et sa fiche de joueur restent pour les autres. La partie est
  supprimée quand plus personne ne la garde. Supprimer une partie terminée pour tous n'existe plus :
  une app plus ancienne qui le demande (« supprimer », « quitter ») la retire de l'historique de
  celui qui le demande.
- **Une partie garde qui y est passé** (`participantIds`, tenu dès qu'on la rejoint, maître du jeu
  compris), qui ne diminue jamais : la suppression d'un compte retrouve ainsi une partie quittée en
  cours ou retirée de son historique.
- **Un compte supprimé est anonymisé dans les parties gardées**, pas effacé : son nom est vidé
  (l'app affiche « Joueur supprimé ») dans le chat, le journal, les missions résolues et la liste des
  joueurs, et son identifiant y est remplacé par un identifiant anonyme propre à la partie, le même
  partout dans celle-ci (le chat distingue toujours le maître du jeu). Un invité qui se déconnecte, ou supprimé
  après 30 jours sans venir, l'est de même. Une partie non terminée se supprime ou se quitte comme
  avant.

## Conséquences

- Le serveur : `finish()` écrit le résultat et l'heure de fin dans l'entrée de chaque membre,
  `participantIds` et l'heure jusqu'à laquelle la partie garde ce qui pèse (`heavyDataExpiresAt`) ;
  `deleteStaleGames` finit les parties laissées en cours, allège celles dont l'heure est passée et
  supprime celles finies depuis un an ; `cancelGame` et `leaveGame` retirent une partie terminée de
  l'historique de celui qui appelle. Une partie supprimée ne supprime le code que s'il est encore le
  sien. Fait le 2026-12-07.
- L'anonymisation à la suppression d'un compte, par lots (`BulkWriter`) et relançable : faite le
  2026-12-07.
- L'app : l'accueil ne montre que les parties non
  terminées, un écran d'historique montre les autres par date de fin, l'écran de fin propose de
  retirer la partie de son historique, le récapitulatif compte les indices depuis la partie, et les
  textes de la suppression du compte et de la déconnexion d'un invité disent ce qui reste. Fait le
  2026-12-07.
- La politique de confidentialité dit ce qui est gardé, combien de temps, et l'anonymisation.
  Fait le 2026-12-07.
- Les requêtes des balayages portent sur un seul champ (`heavyDataExpiresAt`, `finishedAt`) ou sur
  l'index existant (`status`, `updatedAt`) : aucun index nouveau.
