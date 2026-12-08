# ADR-0006 — Une Cloud Function par thème

Status: Accepted — 2026-12-03

> ADR **de projet**. Vaut pour les Cloud Functions (`firebase/functions`) et pour le module `data`
> de l'app, qui les appelle.

## Contexte

Chaque action de l'app était une callable à elle seule : 37 au lot 12. En Cloud Functions v2, chaque
fonction est un service à part, avec ses propres instances : une action qui n'a pas servi depuis un
moment attend que la sienne démarre, de 1,3 à 2,3 s
([ADR-0003](./0003-firebase-en-kotlin-commun-avec-gitlive.md)), même quand la fonction voisine vient
de répondre. Pendant une partie, le maître du jeu et les joueurs appellent une quinzaine d'actions
différentes (lancer, mettre en pause, répondre, scanner, envoyer un indice, valider…) : chacune
pouvait démarrer à froid au moment où on l'attendait, et garder une instance chaude (`minInstances`)
aurait demandé une instance par action.

## Décision

- **Une callable par thème, qui lance les actions de son thème** : `account` (le profil et le
  compte), `game` (une partie de sa création à sa fin, ses missions et ses indices, l'heure du
  serveur) et `scenario` (la préparation des scénarios et leur import). Le jeu et ses missions vont
  ensemble : pendant une partie, tous leurs appels réchauffent la même fonction.
- **L'app appelle `{ action, data }`** : le nom de l'action, et les données que la callable de l'action
  recevait. Une action inconnue du thème est refusée comme toute requête invalide
  (`invalid-argument`, `INVALID_REQUEST`). Les réponses et les erreurs ne changent pas
  ([ADR-0005](./0005-le-contrat-des-callables.md)).
- **Une action par fichier**, rangée par domaine comme avant : un `Action` de `src/core/actions.ts`, qui
  lit sa requête comme une callable. `src/themes.ts` dit quelle callable lance chaque action ;
  `themed()` en fait une callable.
- **Les fonctions déclenchées restent à part** (`detectChatKeywords`, `cleanScenarioFiles`,
  `deleteStaleGames`, `sendTriggeredHints`) : une écriture ou une heure les lance, pas l'app.
- **Les tests appellent une action par son nom** (`client.call("startGame", …)`), que leur aide envoie
  à la callable de son thème : ils vérifient le découpage en même temps que chaque action.

## Conséquences

- Pendant une partie, une seule instance chaude sert tout le monde : seul le premier appel de la
  partie peut encore démarrer à froid. Une instance gardée chaude (`minInstances: 1`), si on la
  veut, ne coûte plus qu'une fonction : `game`.
- Le nombre d'instances au plus (`maxInstances: 10`) vaut pour un thème entier ; chaque instance sert
  plusieurs appels à la fois (80 par défaut en v2), assez pour l'usage visé.
- Une app qui appelle encore les anciennes callables ne trouve plus ses fonctions, une fois
  supprimées : acceptable tant que l'app n'est pas publiée. Après la publication, un tel changement
  garderait les anciennes fonctions le temps que les apps se mettent à jour.
- Les logs et les métriques se lisent par thème : le nom de l'action se trouve dans la requête.
