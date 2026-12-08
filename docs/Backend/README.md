## Backend

Le backend d'Escapy est Firebase : Auth, Firestore (natif, `europe-west1`), Cloud Functions (v2,
TypeScript, `europe-west1`) et Storage. Il vit dans `firebase/`, dans ce dépôt : app, règles et
fonctions évoluent dans la même pull request, sous la même CI. Les règles de travail sont dans
[firebase/CLAUDE.md](../../firebase/CLAUDE.md).

### Principes

Décidés par l'[ADR-0004](../adr/0004-firestore-et-le-serveur-source-de-verite.md) :

- **Le serveur est la source de vérité.** Un client modifié ne doit rien pouvoir tricher : ni lire
  une réponse, ni voir une mission verrouillée, ni se donner du temps, ni rejoindre une partie sans
  son code.
- **Toute mutation passe par une callable** (`onCall`), qui exige une authentification
  (`request.auth`) et vérifie le rôle (maître du jeu, joueur de la partie, propriétaire du
  scénario).
- **Le client ne valide rien.** La comparaison d'une réponse, le déblocage d'une mission, la
  détection d'un mot-clé du chat, la victoire, l'expiration d'un scénario : tout se décide dans une
  fonction (voir [Produit/02_MISSIONS.md](../Produit/02_MISSIONS.md)).
- **Les règles refusent les écritures client**, sauf l'envoi d'un message de chat (auteur = soi,
  avec le pseudo et l'avatar de son profil, partie en cours ou en pause avant son heure de fin,
  longueur bornée ; voir le chat plus bas).
- **Toute heure est un horodatage serveur** : minuteur, messages, journal.
- **Une callable par thème** ([ADR-0006](../adr/0006-une-fonction-par-theme.md)) : `account`,
  `game` et `scenario` lancent chacune les actions de leur thème, que l'app appelle par
  `{ action, data }`. Pendant une partie, tous les appels vont à `game`, qui reste chaude : un
  démarrage à froid coûte de 1,3 à 2,3 s ([ADR-0003](../adr/0003-firebase-en-kotlin-commun-avec-gitlive.md)).
  Une instance chaude (`minInstances`) se décide avec son coût ; aucune n'en a encore (voir la fin de
  la section des fonctions).

### Données

| Chemin | Contenu | Lu par | Écrit par |
|---|---|---|---|
| `users/{uid}` | `username`, `avatarId` (1 à 50), `createdAt`, `updatedAt` (horodatages serveur), `premium` (`until`, `updatedAt` : le premium et l'heure jusqu'à laquelle il dure, absent pour un compte gratuit ; voir [ADR-0007](../adr/0007-un-premium-qui-finance-le-confort.md)). Ni e-mail ni nom réel | son propriétaire | les fonctions |
| `users/{uid}/games/{gameId}` | `title`, `isMaster`, `master` (`username`, `avatarId`), `status`, `createdAt` : la liste des parties de l'utilisateur, pour son accueil. Une fiche écrite avant le minuteur n'a pas de `status` : elle est d'une partie en attente | son propriétaire | les fonctions |
| `games/{gameId}` | `title`, `durationMinutes`, `maxPlayers` (ou `null`), `status` (`WAITING`, `RUNNING`, `PAUSED`, `FINISHED`), `masterId`, `master` (`username`, `avatarId`), `memberIds` (le maître du jeu et les joueurs), `playerCount`, `joinCode`, `createdAt`, `updatedAt` ; une fois lancée : `startedAt`, `runningSince` (l'heure de son lancement ou de sa dernière reprise), `endsAt` (tant qu'elle tourne), `remainingMs` (en pause, et à la fin), `addedMinutes`, `hintCount` (les indices envoyés, retirés compris, et les images réservées), `hintLimit` (les indices que le maître du jeu permet, ou `null`), `sentHintCount` (les indices envoyés et gardés, un indice retiré rendu : le compteur « Indices : 2 sur 5 » des joueurs ; tout indice compte, à la main, préparé ou parti seul), `pendingHintImages` (les indices image réservés, dont l'image attend son envoi : les règles de Storage le lisent ici), `intro` (celle du scénario de la partie, écrite au lancement), `introSound` (le son d'intro de son scénario, ou absent), `character` (le personnage de son scénario, qui parle aux joueurs à la place du maître du jeu : `name`, `avatarId` ; `null` pour un scénario sans, absent pour une partie sans scénario), `hintTriggersPending` (un indice préparé peut encore partir seul : la fonction planifiée lit les parties en cours qui l'ont ; un booléen seulement, que les joueurs lisent sans rien apprendre de l'indice ni de son heure) ; à la fin : `result` (`WON` : les missions finales résolues ou la victoire dite par le maître du jeu ; `TIME_UP` ; `LOST` : la défaite dite par le maître du jeu ; `ENDED_BY_MASTER` dans une partie terminée avant ce choix, lue sans résultat par l'app), `playedMs` (le temps joué, pauses à part), `finishedAt` | ses membres ; une partie qui n'existe pas se lit absente | les fonctions |
| `games/{gameId}/messages/{messageId}` | `authorId`, `author` (`username`, `avatarId`, recopiés du profil), `text` (de 1 à 500 unités UTF-16, pas que des espaces), `sentAt` (horodatage serveur) : un message du chat | les membres de la partie | un membre, en son nom, partie en cours ou en pause avant son heure de fin ; jamais modifié ni supprimé |
| `games/{gameId}/masterMissions/{missionId}` | Une mission telle que le maître du jeu l'a écrite : `title`, `statement`, `type` (`CODE`, `TEXT`), `answers`, `codeLength` (ou `null`), `trigger` (`MANUAL`, `ON_START`, `AFTER_MISSION` et son `missionId`, ou `CHAT_KEYWORD` et ses `keywords`), `isFinal` ; et son état : `state` (`LOCKED`, `ACTIVE`, `SOLVED`), `createdAt`, `unlockedAt`, `solvedAt`, `solvedBy` (`userId`, `username`), `recentAnswerTimes` (l'heure des dernières réponses, 10 au plus, pour la limite sur la minute écoulée) ; pour le récapitulatif : `unlockedPlayedMs` et `solvedPlayedMs` (le temps joué au déblocage et à la résolution, pauses exclues : 0 au lancement, celui de la résolution pour une mission validée verrouillée), `wrongAnswerCount` (les mauvaises réponses) | le maître du jeu | les fonctions |
| `games/{gameId}/missions/{missionId}` | Ce qu'en voient les joueurs, créé au déblocage : `title`, `statement`, `type`, `codeLength`, `isFinal`, `state`, `createdAt`, `unlockedAt`, `solvedAt`, `solvedBy`, `unlockedPlayedMs`, `solvedPlayedMs`, `wrongAnswerCount` (le récapitulatif de la fin ; les deux temps sont `null` pour une mission débloquée avant eux) ; **jamais une réponse** | les membres de la partie | les fonctions |
| `games/{gameId}/events/{eventId}` | Le journal : `type` (`ANSWER`, `MISSION_UNLOCKED`, `MISSION_VALIDATED`), `missionId`, `missionTitle`, `at` (heure du serveur) ; une réponse : `user` (`userId`, `username`), `answer`, `correct` ; un déblocage : `cause` (`ON_START`, `AFTER_MISSION` et `afterMissionTitle`, `MANUAL`, `CHAT_KEYWORD` et `user`, `keyword`) ; une validation : `user` | le maître du jeu | les fonctions |
| `games/{gameId}/hints/{hintId}` | `type` (`TEXT` ou `IMAGE` ; l'app ignore un type qu'elle ne connaît pas), `text` (1 à 1 000 caractères ; la légende d'une image, qui peut être vide), `imagePath` (le chemin de l'image dans Storage, ou `null`), `sentAt` (horodatage serveur) : un indice envoyé par le maître du jeu | les membres de la partie | les fonctions |
| `games/{gameId}/preparedHints/{hintId}` | `text`, `hasImage`, `missionId` (la mission qu'il aide à résoudre, ou `null` : les indices d'une mission sont ses paliers, dans leur ordre), `trigger` (ce qui l'envoie seul, ou `null` : `AFTER_PLAY` ou `BEFORE_END` et ses `minutes`, avec peut-être `unlessMissionId`, la mission qui le retient une fois résolue ; `AFTER_MISSION` et son `missionId`), `triggerCancelled` (`true` quand le maître du jeu a annulé son envoi automatique), `createdAt` (l'ordre du scénario), `sentAt` (`null` jusqu'à l'envoi, à la main ou par son déclencheur) : un indice préparé dans le scénario de la partie, que le maître du jeu envoie en un geste ou qui part seul ; son image attend dans Storage, au chemin de l'indice | le maître du jeu | les fonctions |
| `games/{gameId}/players/{uid}` | `username`, `avatarId`, `joinedAt` : un joueur, le maître du jeu à part | les membres de la partie | les fonctions |
| `games/{gameId}/private/setup` | `intro` : l'intro du scénario d'une partie, gardée jusqu'au lancement | personne | les fonctions |
| `games/{gameId}/story/epilogue` | `won`, `lost` : les épilogues du scénario d'une partie, d'une victoire et d'une défaite (chacun peut être vide) ; absent pour une partie sans | son maître du jeu ; ses joueurs une fois la partie terminée (`status` à `FINISHED`) | les fonctions |
| `scenarios/{scenarioId}` | `ownerId`, `title`, `durationMinutes`, `intro` (3 000 caractères au plus, peut être vide), `hintLimit` (la limite d'indices de ses parties, ou `null`), `introSound` (`GONG`, `SUSPENSE`, `BELLS`, ou `null`), le son d'intro de ses parties, `epilogueWon` et `epilogueLost` (les épilogues d'une victoire et d'une défaite, 3 000 caractères au plus chacun, peuvent être vides), `character` (`name` de 1 à 30 caractères et `avatarId` de 1 à 50, ou `null`), `missions` (dans leur ordre : `id`, `title`, `statement`, `type`, `answers`, `codeLength`, `trigger`, `isFinal`), `hints` (les indices préparés, dans leur ordre : `id`, `text`, `hasImage`, `missionId`, `trigger` ; 20 au plus, images réservées comprises), `pendingHintImages` (les images réservées, pas encore jointes à un indice), `createdAt`, `updatedAt`, `expiresAt` (la dernière modification plus 48 h, ou le 1ᵉʳ janvier 9999 tant que son propriétaire est premium ; le champ du TTL) | son propriétaire, et une liste filtrée sur `ownerId` | les fonctions |
| `games/{gameId}/private/access` | `excludedIds` : les joueurs exclus, que le code ne laisse plus entrer | personne | les fonctions |
| `joinCodes/{code}` | `gameId`, `createdAt` : l'index d'unicité des codes de partie | personne | les fonctions |
| `joinAttempts/{uid}` | `failures`, `windowStartedAt` : les codes inconnus essayés par un utilisateur | personne | les fonctions |

Tout autre chemin est refusé aux clients. Le modèle des scénarios s'ajoute ici avec le lot qui le
crée (voir [ROADMAP.md](../ROADMAP.md)).

- **Le nom et l'avatar** d'un membre sont copiés dans chaque partie (`master`, `players/{uid}`) et
  dans les fiches de ses membres : un membre ne lit pas le profil d'un autre. `updateProfile` les
  recopie.
- **L'accueil** lit la liste de l'utilisateur, `users/{uid}/games`, que les fonctions tiennent à
  chaque création, entrée, sortie, exclusion et suppression : des documents qu'il lit toujours. Une
  requête sur les parties (`memberIds` contient l'utilisateur) garderait une partie dont il vient
  d'être exclu : le SDK Android la laisse dans son cache tant que la requête ne change pas.
- La recherche des parties abandonnées (`status` et `createdAt`, `status` et `updatedAt`) et le
  compte des parties menées non terminées (`masterId` et `status`) ont leurs index composés
  (`firestore.indexes.json`) : **l'émulateur n'en exige aucun**, un index oublié ne se voit donc
  qu'en production.
- **Un joueur exclu** perd la lecture de la partie : son écoute s'arrête sur un refus. Une partie
  supprimée, elle, se lit absente.
- **Le minuteur** : une partie qui tourne garde l'heure de sa fin (`endsAt`, heure du serveur), une
  partie en pause le temps qui lui reste (`remainingMs`). Une partie qui tourne dont l'heure de fin
  est passée est **terminée pour toutes les fonctions**, même avant qu'un appel ne l'écrive : chacune
  la termine d'abord (`TIME_UP`), dans sa transaction (`onGame`, `game/timer.ts`). Un toucher juste
  après zéro ne prolonge donc jamais une partie que les joueurs voient perdue.
- **Le temps écoulé** s'écrit par `expireGame`, que l'app de chaque membre appelle quand son
  minuteur atteint zéro ; le serveur décide par sa propre horloge. Sans aucune app ouverte, la
  partie reste écrite en cours, mais toute fonction la voit terminée.
- **Le chat** est la seule écriture des clients ([ADR-0004](../adr/0004-firestore-et-le-serveur-source-de-verite.md)).
  Un message porte le pseudo et l'avatar de son auteur tels qu'il les avait en l'écrivant : les
  règles les comparent au profil, `updateProfile` ne réécrit pas les anciens messages, et un profil
  en cache périmé fait refuser l'envoi. La longueur se compte en unités UTF-16, comme
  `String.length` en Kotlin (un emoji compte deux), vérifié par un test des règles. La partie doit
  être en cours ou en pause, et une partie dont l'heure de fin est passée est fermée, comme pour les
  fonctions. Les messages partent avec leur partie (`deleteGame`).
- **Les mots-clés du chat** : `detectChatKeywords`, une fonction déclenchée par la création d'un
  message (`onDocumentCreated`, et non une callable), débloque les missions verrouillées dont un
  mot-clé est dans le message. Seuls comptent les messages des joueurs, partie en cours : elle tourne
  un peu après le message, et ignore celui écrit avant `runningSince` (en pause, traité après la
  reprise) comme celui traité une fois la partie remise en pause. Un mot-clé se trouve en mots
  entiers, normalisé comme une réponse, tout ce qui n'est ni lettre ni chiffre compté comme un espace
  (ce qu'un clavier de téléphone met autour d'un mot : `’`, `…`, `“ ”`, `—`, `/`). La
  plupart des messages n'en contiennent aucun : une requête sur les missions verrouillées à mot-clé
  précède la transaction, qui n'est ouverte que pour un message qui en contient un. Rappelée pour le
  même message, elle trouve les missions déjà débloquées et n'écrit rien.
- **Le journal** (`events`) est lu par le maître du jeu seul, écrit par les fonctions dans la
  transaction de ce qu'il raconte : `submitAnswer` (la réponse), `scanQrCode` (le scan), `validateMission`, les déblocages de
  `startGame`, `unlockMission`, `saveMission`, des missions suivantes et des mots-clés, la fermeture d'une
  mission dont les essais sont épuisés (`submitAnswer`, `saveMission`). Les entrées
  d'une transaction partagent son heure, chacune une microseconde après la précédente : Firestore ne
  garde pas plus fin, et l'ordre reste celui des faits (une réponse, puis ce qu'elle débloque). Une
  réponse refusée (pause, trop de réponses) n'y entre pas. Il part avec la partie.
- **Les missions** vivent en deux exemplaires : la définition et l'état dans `masterMissions`, que
  seul le maître du jeu lit, et ce qu'en voient les joueurs dans `missions`, créé au déblocage. Une
  mission verrouillée n'existe pas pour les joueurs : ni sa présence, ni son titre, ni ses réponses
  ne leur parviennent. Chaque fonction de mission lit toutes les missions de la partie dans sa
  transaction (30 au plus), pour suivre les déclencheurs en cascade et décider de la victoire.
- **Les QR codes d'une mission** : `saveMission` et `saveScenarioMission` donnent à une mission de
  type `QR` un `solveQrToken`, et à une mission déclenchée par `QR_SCAN` un `unlockQrToken` : 16
  caractères base32 tirés au hasard par le serveur (80 bits), gardés tant que la mission existe, même
  si elle change, et copiés du scénario dans la partie. Le maître du jeu imprime une fois les codes
  d'un scénario et les réutilise d'une partie à l'autre. Le QR code porte `ESCAPY-MISSION:<jeton>`,
  sans identifiant de partie. Les jetons restent dans `masterMissions` : ils n'entrent jamais dans
  `missions`. 80 bits ne se devinent pas : un scan ne compte pas les essais.
- **La victoire** (`WON`) vient d'une mission résolue, par un joueur ou validée par le maître du jeu,
  quand toutes les missions finales le sont ; une partie sans mission finale ne se gagne pas. Ni une
  modification ni une suppression ne font gagner. Une mission ajoutée ou modifiée pendant la partie
  se débloque aussitôt si son déclencheur est déjà passé (au lancement, ou après une mission déjà
  résolue). Supprimer une mission fait passer celles qui la suivaient en déblocage manuel.
- **Une réponse** se compare sur le serveur : un code exactement, comme une chaîne (les zéros de tête
  comptent), un texte sans casse, sans accents, sans ponctuation autour des mots ni espaces en trop,
  apostrophes typographiques et ligatures ramenées (« L’Œuvre » vaut « l'oeuvre »). Toutes les
  réponses à une mission, de tous les joueurs, comptent ensemble : 10 au plus sur la minute écoulée,
  une minute qui glisse, contre les essais au hasard. Une partie en pause refuse les réponses.
- **Un scénario** est un seul document, missions et réponses comprises : le TTL de Firestore ne
  supprime que le document, jamais ses sous-collections. Chaque écriture le garde 48 h de plus
  (`expiresAt`). Le TTL le supprime ensuite, en général dans les 24 h : d'ici là, toute fonction le
  tient pour absent (`SCENARIO_NOT_FOUND`, comme le scénario d'un autre), il ne compte plus dans les
  scénarios gardés par l'utilisateur, et l'app ne le montre plus.
- **Le premium** ([ADR-0007](../adr/0007-un-premium-qui-finance-le-confort.md)) vit dans le profil
  (`premium.until`), que seules les fonctions écrivent. Tant qu'il dure, les scénarios de
  l'utilisateur sont gardés (`expiresAt` au 1ᵉʳ janvier 9999), et il garde plus de scénarios et mène
  plus de parties à la fois. Quand il finit, chaque scénario gardé expire 48 h plus tard ; un
  utilisateur qui garde alors plus de scénarios que la limite gratuite ne repousse plus leur
  expiration en les modifiant, jusqu'à revenir sous la limite. Les parties ne changent pas. Un premium
  dont l'heure est passée sans que le serveur l'apprenne (un renouvellement ou une fin perdus) finit
  au passage de `endPremiums`, toutes les heures. Les limites : 2 scénarios et 1 partie non terminée
  pour un compte gratuit, 10 et 5 pour un premium (2026-12-07). L'émulateur n'applique pas le TTL : les tests écrivent
  une heure passée. La politique TTL est déclarée dans `firestore.indexes.json` (`fieldOverrides`,
  sans index simple sur `expiresAt`), avec les index composés de la liste (`ownerId` et `expiresAt`).
- **Une partie créée depuis un scénario** en prend une copie, dans la transaction de sa création :
  ses missions, verrouillées, avec leurs identifiants (un déclencheur nomme une mission) et dans leur
  ordre (une microseconde entre deux `createdAt`), et son intro, gardée dans `private/setup` jusqu'au
  lancement : un client modifié ne la lit pas en salle d'attente. Son personnage est copié dans la
  partie, que tous lisent ; ses épilogues dans `story/epilogue`, que les règles n'ouvrent aux joueurs
  qu'une fois la partie terminée : aucune fonction n'a à les recopier à la fin, quelle que soit la
  façon dont elle arrive. Le scénario peut ensuite changer ou
  disparaître : la partie reste telle quelle.
- **Le code** a 6 caractères tirés de `ABCDEFGHJKMNPQRSTUVWXYZ23456789` (ni 0, O, 1, I ni L). Il est
  libéré quand la partie est supprimée.

Storage ouvre deux chemins, tout autre est refusé :

- `games/{gameId}/hints/{hintId}.jpg`, l'image d'un indice : écrite une fois par le maître du jeu, un
  JPEG de 3 Mo au plus, quand l'indice est réservé (son identifiant dans `pendingHintImages` de la
  partie, retiré à l'envoi) ; ou copiée là par `createGame` depuis un scénario. **Un membre la lit une
  fois l'indice envoyé** (son document existe), le maître du jeu toujours ; **personne ne liste le
  dossier**, où attendent des images pas encore envoyées.
- `scenarios/{scenarioId}/hints/{hintId}.jpg`, l'image d'un indice préparé : écrite une fois par le
  propriétaire du scénario, avant son expiration, quand l'indice est réservé (`pendingHintImages` du
  scénario) ; lue par lui seul.

Les fonctions seules les suppriment. Un envoi par-dessus une image déjà là se lit comme une
création : les règles exigent `resource == null`.

- **Deux documents Firestore au plus par règle** : Storage n'en laisse pas lire davantage à une
  évaluation, et l'émulateur ne le vérifie pas. Ce qu'une règle vérifie vit donc dans la partie ou
  dans le scénario (la réservation, le maître du jeu, les membres, l'expiration), plus, au besoin,
  l'existence de l'indice envoyé.

- **Pourquoi une réservation** : les règles de Storage ne savent pas compter. Sans elle, un maître du
  jeu (un invité qui crée une partie) pourrait envoyer autant de fichiers qu'il veut hors de tout
  indice. Réservé par le serveur et compté dans les 100 indices, un identifiant permet une image, une
  seule fois.
- **Les images partent avec leur indice et leur partie** : `deleteHint` supprime le document, puis
  l'image (un fichier déjà absent n'est pas une erreur) ; la suppression d'une partie retire tout
  ce qui commence par `games/{gameId}/`, barre finale comprise, après `recursiveDelete`. Relancée,
  elle reprend où elle s'était arrêtée.
- **Les images d'un scénario** partent avec lui, quelle que soit la façon (son propriétaire, la
  suppression du compte, le TTL de Firestore) : `cleanScenarioFiles`, déclenchée par la suppression
  du document, retire `scenarios/{scenarioId}/`. Retirer un indice préparé retire son image. Les
  parties créées depuis le scénario gardent leurs copies, faites après la transaction de la création
  (Storage n'y entre pas) : une copie manquée laisse son indice sans image, que l'envoi refuse.
- **Sur les émulateurs**, le bucket par défaut est `demo-escapy.appspot.com`, pour les fonctions comme
  pour l'app.

### Fonctions

L'app appelle une action par la callable de son thème, avec `{ action, data }` : `data` est ce que
dit la colonne Données. Une action inconnue du thème est refusée (`invalid-argument`,
`INVALID_REQUEST`).

| Callable | Actions |
|---|---|
| `account` | `ensureProfile`, `updateProfile`, `deleteAccount`, `refreshPremium` |
| `game` | `createGame`, `joinGame`, `leaveGame`, `kickPlayer`, `cancelGame`, `startGame`, `pauseGame`, `resumeGame`, `addTime`, `endGame`, `expireGame`, `getServerTime`, `saveMission`, `deleteMission`, `unlockMission`, `validateMission`, `submitAnswer`, `scanQrCode`, `sendHint`, `deleteHint`, `reserveHintImage`, `sendPreparedHint`, `sendDueHints`, `cancelHintTrigger` |
| `scenario` | `saveScenario`, `deleteScenario`, `saveScenarioMission`, `deleteScenarioMission`, `saveScenarioHint`, `deleteScenarioHint`, `saveScenarioHintSettings`, `reserveScenarioHintImage`, `importScenario`, `completeScenarioImport` |

Toutes exigent un utilisateur connecté (sinon `unauthenticated`, raison `UNAUTHENTICATED`).

| Action | Données | Réponse | Rôle |
|---|---|---|---|
| `ensureProfile` | aucune | `{ username, avatarId }` | Crée le profil s'il n'existe pas, et le rend. Appelée par l'app après chaque connexion ; sans risque si elle est rappelée, ou appelée deux fois à la fois. Le pseudo par défaut est `Player_` suivi de six caractères, l'avatar est tiré au hasard. Refuse un compte supprimé, dont le jeton reste valable jusqu'à une heure : l'app voit le profil disparaître pendant la suppression |
| `updateProfile` | `{ username?, avatarId? }` | `{ username, avatarId }` | Change le pseudo, l'avatar, ou les deux |
| `deleteAccount` | aucune | `{ deleted: true }` | Supprime les données de l'utilisateur, puis son compte : les parties non terminées qu'il mène sont supprimées, il quitte les autres, et il est anonymisé dans toutes les parties où il est passé (ADR-0008) : son identifiant devient `anonymousIdOf(partie, uid)` et son nom est vidé (`DELETED_MEMBER`, que l'app nomme « Joueur supprimé ») dans le chat, le journal, les missions résolues, les joueurs, `masterId` et `master`, `participantIds` (tenu dès qu'on rejoint une partie, jamais réduit). Une partie terminée que plus personne ne garde est supprimée. Un membre doit s'être connecté il y a moins de 5 minutes ; un invité, qui n'a pas de mot de passe, n'en a pas besoin. Supprime aussi son client chez RevenueCat ; un abonnement du store continue jusqu'à ce qu'il le résilie dans le store |
| `refreshPremium` | aucune | `{ premiumUntilMs }` | Relit les achats de l'utilisateur chez RevenueCat et lui donne le premium qu'ils paient, ou le finit (voir [ADR-0007](../adr/0007-un-premium-qui-finance-le-confort.md)). `premiumUntilMs` : l'heure de fin, ou `null` sans premium. Appelée par l'app après un achat ou une restauration, et à l'ouverture de l'écran du premium ; RevenueCat crée le client qu'il ne connaît pas encore |
| `createGame` | `{ title, durationMinutes, maxPlayers?, hintLimit?, scenarioId? }` | `{ gameId, joinCode }` | Crée une partie en attente, menée par l'utilisateur, avec un code libre ; depuis un scénario de l'utilisateur, avec une copie de ses missions, de son intro et du son qui l'accompagne, de ses épilogues et de son personnage. Titre de 3 à 40 caractères, durée de 15 à 180 minutes par pas de 5, maximum de 2 à 20 joueurs ou aucun (20 au plus). Les parties non terminées menées à la fois au plus : 1, 5 pour un premium. Refusée à un joueur d'une partie non terminée. `hintLimit` : les indices que la partie peut envoyer au plus, de 1 à 20, ou `null` (par défaut) sans limite ; l'app propose celle du scénario |
| `joinGame` | `{ code }` | `{ gameId }` | Fait entrer l'utilisateur dans la partie en attente d'un code, tapé sans souci de casse ni d'espaces. Rappelée par un membre, ou par le maître du jeu, elle rend la partie sans rien changer. 10 codes inconnus en 10 minutes bloquent l'utilisateur jusqu'à la fin de la fenêtre. Un joueur ne joue qu'une partie non terminée à la fois, et ne joue pas quand il en mène une ; ses entrées (`users/{uid}/games`) le disent |
| `leaveGame` | `{ gameId }` | `{ left: true }` | Fait quitter une partie à un joueur ; une partie terminée, il la retire de son seul historique, où les autres le voient encore. Une partie supprimée ou déjà quittée n'est pas une erreur |
| `kickPlayer` | `{ gameId, playerId }` | `{ kicked: true }` | Exclut un joueur, pour le maître du jeu : il quitte la partie et son code ne le laisse plus entrer |
| `cancelGame` | `{ gameId }` | `{ cancelled: true }` | Supprime la partie pour tous, pour le maître du jeu, et libère son code ; une partie terminée, il la retire de son seul historique, et elle n'est supprimée que quand plus personne ne la garde. Une partie déjà supprimée n'est pas une erreur |
| `startGame` | `{ gameId }` | `{ status, remainingMs }` | Lance une partie en attente, pour le maître du jeu, même sans joueur : le minuteur part de la durée, la partie ne prend plus personne, et l'intro de son scénario devient lisible par ses membres. Rappelée, elle laisse une partie lancée telle quelle |
| `pauseGame` | `{ gameId }` | `{ status, remainingMs }` | Met en pause une partie qui tourne, pour le maître du jeu, en gardant le temps qui reste. Sans effet sur une partie en pause ou terminée |
| `resumeGame` | `{ gameId }` | `{ status, remainingMs }` | Relance une partie en pause, pour le maître du jeu, du temps qui lui restait. Sans effet sur une partie qui tourne ou terminée |
| `addTime` | `{ gameId, minutes, addedMinutes }` | `{ addedMinutes, remainingMs }` | Ajoute de 1 à 60 minutes à une partie lancée, 180 en tout, pour le maître du jeu. `addedMinutes` est ce que l'app voyait déjà ajouté : un appel renvoyé après une réponse perdue le trouve changé, et n'ajoute rien une seconde fois |
| `endGame` | `{ gameId, result }` | `{ status, remainingMs }` | Termine une partie lancée, pour le maître du jeu, en victoire (`result` à `WON`) ou en défaite (`LOST`, aussi sans `result`, l'appel d'une app plus ancienne) ; un autre résultat est refusé (`INVALID_REQUEST`) ; une partie dont le temps était écoulé reste terminée sur le temps. Sans effet sur une partie terminée |
| `expireGame` | `{ gameId }` | `{ status, remainingMs }` | Pour tout membre : termine une partie dont le temps est écoulé, à l'heure du serveur. Une partie qui n'en est pas là reste telle quelle, et la réponse dit le temps qui lui reste |
| `getServerTime` | aucune | `{ nowMs }` | L'heure du serveur, d'où l'app estime l'écart avec l'horloge de l'appareil |
| `saveScenario` | `{ scenarioId, title, durationMinutes, intro, hintLimit?, introSound?, epilogueWon?, epilogueLost?, character? }` | `{ scenarioId }` | Crée ou modifie un scénario de l'utilisateur, l'identifiant choisi par l'app ; le titre et la durée sont ceux d'une partie, l'intro a 3 000 caractères au plus. 2 scénarios par utilisateur, 10 pour un premium, les expirés à part. Le garde 48 h de plus, ou tant que l'utilisateur est premium. `hintLimit` : la limite d'indices des parties créées depuis lui (1 à 20, ou `null`) ; absente, celle du scénario reste. `introSound` : un son de l'app, ou `null` ; absent, celui du scénario reste, de même qu'un nom inconnu déjà enregistré (écrit par une version plus récente). `epilogueWon`, `epilogueLost` : 3 000 caractères au plus, peuvent être vides ; `character` : `{ name, avatarId }` (le nom nettoyé de ses espaces en trop, de 1 à 30 caractères ; un avatar de l'app) ou `null` ; chacun absent, celui du scénario reste |
| `deleteScenario` | `{ scenarioId }` | `{ deleted: true }` | Supprime un scénario de l'utilisateur ; les parties créées depuis lui gardent leur copie. Un scénario déjà absent, ou d'un autre, n'est pas une erreur et reste tel quel |
| `saveScenarioMission` | `{ scenarioId, missionId, title, statement, type, answers, trigger, isFinal, maxAttempts? }` | `{ missionId }` | Crée ou modifie une mission d'un scénario, vérifiée comme celle d'une partie ; une nouvelle va à la fin ; 30 au plus. Le garde 48 h de plus |
| `reserveScenarioHintImage` | `{ scenarioId, hintId }` | `{ hintId }` | Réserve l'identifiant d'un indice image d'un scénario de l'utilisateur, avant l'envoi de son image ; compté dans les 20. Le garde 48 h de plus |
| `saveScenarioHint` | `{ scenarioId, hintId, text, hasImage }` | `{ hintId }` | Ajoute un indice préparé à la fin d'un scénario de l'utilisateur (un texte, ou l'image réservée et envoyée avec une légende qui peut être vide), ou change son texte. 20 au plus. Le garde 48 h de plus |
| `importScenario` | `{ scenarioId, title, durationMinutes, hintLimit, intro, introSound, epilogueWon, epilogueLost, character, missions, hints }` | `{ scenarioId }` | Crée un scénario de l'utilisateur d'un seul coup, depuis son archive (voir [Produit/03_ARCHIVE_DE_SCENARIO.md](../Produit/03_ARCHIVE_DE_SCENARIO.md)), dans une transaction : ses réglages, ses missions (`id`, `title`, `statement`, `type`, `answers`, `trigger`, `isFinal`, `solveQrToken`, `unlockQrToken`) et ses indices (`id`, `text`, `hasImage`, `missionId`, `trigger`), dans leur ordre, chacun vérifié comme s'il était écrit seul ; une mission peut suivre une mission écrite après elle. Les identifiants sont gardés, et les codes des QR codes bien formés, chacun une fois ; les autres sont fabriqués. Les images des indices sont réservées (`pendingHintImages`), chaque indice déjà à sa place. 2 scénarios par utilisateur, 10 pour un premium. Rappelée avec le même identifiant, elle ne crée rien deux fois ; l'identifiant d'un scénario d'un autre est refusé (`SCENARIO_NOT_FOUND`) |
| `completeScenarioImport` | `{ scenarioId }` | `{ scenarioId, missingHintIds }` | Termine l'import une fois les images envoyées : chaque image trouvée dans Storage est confirmée, un indice image dont l'image n'est jamais arrivée est retiré (`missingHintIds`). Une réservation de l'éditeur, sans indice encore, reste. Rappelée, elle ne fait rien de plus. Le garde 48 h de plus |
| `saveScenarioHintSettings` | `{ scenarioId, hintId, missionId, trigger }` | `{ hintId }` | Règle un indice préparé d'un scénario, pour les parties créées depuis lui : la mission qu'il aide à résoudre (`missionId`, une mission du scénario, ou `null`), dont les indices sont les paliers dans leur ordre ; et ce qui l'envoie seul : `AFTER_PLAY` (après tant de minutes de jeu, pauses et temps ajouté à part), `BEFORE_END` (tant de minutes avant la fin, le temps ajouté la repoussant), de 1 à 180 minutes, avec une condition facultative `unlessMissionId` (sauf si cette mission du scénario est résolue d'ici là), `AFTER_MISSION` (une mission du scénario résolue), ou `null` (à la main seulement). Un champ `null` se lit absent. Les minutes ne se comparent pas à une durée : la partie choisit la sienne. Le garde 48 h de plus |
| `deleteScenarioHint` | `{ scenarioId, hintId }` | `{ deleted: true }` | Retire un indice préparé et son image ; les parties déjà créées gardent leur copie. Le garde 48 h de plus |
| `sendPreparedHint` | `{ gameId, hintId }` | `{ hintId }` | Envoie en un geste un indice préparé d'une partie lancée, en cours ou en pause, pour le maître du jeu : l'indice garde son identifiant (renvoyé, il n'est envoyé qu'une fois), son image devient lisible par les membres. Compté dans les 100 indices ; refusé une fois la limite d'indices atteinte |
| `cancelHintTrigger` | `{ gameId, hintId }` | `{ hintId }` | Annule pour de bon l'envoi automatique d'un indice préparé, pour le maître du jeu, avant ou pendant la partie : l'indice reste, envoyé à la main seulement. Rappelée, ou sur un indice déjà envoyé, sans effet |
| `sendDueHints` | `{ gameId }` | `{ sentHintIds }` | Pour le maître du jeu : envoie les indices préparés dont le déclencheur est arrivé, à l'heure du serveur. Son app l'appelle quand un déclencheur de temps arrive selon son estimation de l'horloge du serveur, plus tôt que la fonction planifiée ; un déclencheur pas encore arrivé n'envoie rien (voir plus bas) |
| `cleanScenarioFiles` | (déclenchée par la suppression d'un scénario) | — | Supprime les images du scénario |
| `deleteScenarioMission` | `{ scenarioId, missionId }` | `{ deleted: true }` | Supprime une mission d'un scénario ; celles qui la suivaient passent en déblocage manuel, et les indices qu'elle envoyait, en envoi à la main ; une condition sur elle disparaît, son déclencheur reste ; ses indices ne sont plus rattachés à aucune mission. Le garde 48 h de plus |
| `saveMission` | `{ gameId, missionId, title, statement, type, answers, trigger, isFinal, maxAttempts? }` | `{ missionId }` | Crée ou modifie une mission, pour le maître du jeu, en attente comme en jeu. L'app choisit l'identifiant : une création renvoyée ne crée rien deux fois. Titre de 1 à 60 caractères, énoncé de 1000 au plus, de 1 à 10 réponses (un code de 3 à 6 chiffres, tous de même longueur ; un texte de 100 caractères au plus) ; une mission en suit une autre de la partie, jamais elle-même, même par d'autres ; un déclencheur du chat a de 1 à 10 mots-clés de 50 caractères au plus ; une limite d'essais facultative, de 1 à 10, jamais sur une mission finale ni sur une mission `QR` (absente ou `null` : aucune). En jeu, une limite que les réponses fausses atteignent déjà ferme la mission, une limite relevée ou retirée la rouvre. 30 missions par partie |
| `deleteMission` | `{ gameId, missionId }` | `{ deleted: true }` | Supprime une mission, pour le maître du jeu ; celles qui la suivaient passent en déblocage manuel. Une mission déjà supprimée n'est pas une erreur |
| `unlockMission` | `{ gameId, missionId }` | `{ unlocked: true }` | Débloque une mission d'une partie lancée, pour le maître du jeu. Sans effet sur une mission déjà débloquée |
| `validateMission` | `{ gameId, missionId }` | `{ validated: true }` | Résout une mission d'une partie lancée à la place des joueurs, pour le maître du jeu, avec ce qui en découle (déblocages, victoire) |
| `detectChatKeywords` | (déclenchée par un message du chat) | — | Débloque les missions dont un joueur vient d'écrire un mot-clé, partie en cours (voir plus haut) |
| `reserveHintImage` | `{ gameId, hintId }` | `{ hintId }` | Réserve l'identifiant d'un indice image, pour le maître du jeu d'une partie lancée, avant l'envoi de son image dans Storage ; compté dans les 100 indices. Rappelée, la réservation reste. Refusée une fois la limite d'indices de la partie atteinte (`HINT_LIMIT_REACHED`) |
| `sendHint` | `{ gameId, hintId, text, hasImage }` | `{ hintId }` | Envoie un indice aux joueurs d'une partie lancée, en cours ou en pause, pour le maître du jeu : un texte de 1 à 1 000 caractères, ses lignes gardées, ou (`hasImage`) l'image déjà envoyée sous son identifiant réservé, avec une légende qui peut être vide. Le chemin de l'image vient des identifiants, jamais du client ; l'image doit être dans Storage, un JPEG de 3 Mo au plus. L'app choisit l'identifiant : un envoi renvoyé n'envoie rien deux fois. 100 indices par partie. Refusé une fois la limite d'indices de la partie atteinte (`HINT_LIMIT_REACHED`) |
| `deleteHint` | `{ gameId, hintId }` | `{ deleted: true }` | Retire un indice envoyé par erreur, et son image, pour le maître du jeu, quel que soit l'état de la partie. Un indice déjà retiré n'est pas une erreur. Un indice retiré est rendu à la limite d'indices de la partie |
| `scanQrCode` | `{ gameId, code }` | `{ result, missionId, missionTitle }` | Le QR code d'une mission scanné par un membre d'une partie qui tourne : il résout la mission `QR` active qui porte ce code (`SOLVED`), ou débloque la mission verrouillée qu'il déclenche (`UNLOCKED`). Scanné de nouveau : `ALREADY_SOLVED` ou `ALREADY_UNLOCKED`, sans rien écrire. Le code d'une mission encore verrouillée, d'une autre partie, ou un texte qui n'est pas un code de mission répondent tous `QR_CODE_UNKNOWN` |
| `submitAnswer` | `{ gameId, missionId, answer }` | `{ correct }` | La réponse d'un membre à une mission débloquée d'une partie qui tourne : juste, elle résout la mission ; fausse, elle compte dans les 10 de la minute. Une mission déjà résolue répond juste. 200 caractères au plus. Une mission `QR` refuse toute réponse (`INVALID_REQUEST`) : elle se résout par son scan. La réponse fausse qui atteint la limite d'essais d'une mission la ferme (`CLOSED`, au journal), et débloque les missions qui la suivent ; une mission fermée refuse toute réponse (`MISSION_CLOSED`) |

Les indices préparés qui partent seuls passent tous par une seule fonction, qui relit la partie dans
sa transaction : une partie en cours ou en pause seulement (une partie au temps écoulé est d'abord
terminée), un indice pas encore envoyé, dont le déclencheur est arrivé (le temps joué ou le temps
restant comme le minuteur les compte, figés en pause ; sa mission résolue). Un indice ne part jamais
seul une fois son envoi annulé, une fois résolue la mission de sa condition, ou une fois supprimée la
mission qu'il suit ; la mission d'une condition supprimée en jeu ne sera jamais résolue, et l'indice
part. Un seul verdict par indice dit à la fois s'il part et si la partie attend encore un indice. Elle l'envoie comme le
maître du jeu le ferait à la main, compté dans les 100 indices et dans la limite d'indices de la partie, à laquelle il s'arrête ; un indice dont l'image manque, ou
dont la mission a été supprimée, est laissé de côté sans bloquer les autres. Elle est appelée après
une mission résolue (`submitAnswer`, `validateMission`, même en pause, `scanQrCode`), au lancement
(un indice « avant la fin » plus long que la partie part aussitôt), par l'app du maître du jeu
(`sendDueHints`), et chaque minute par la fonction planifiée `sendTriggeredHints`, pour les parties en
cours qui ont `hintTriggersPending`. Après une mission résolue, l'envoi suit la transaction de la
réponse : la réponse est la même, quoi qu'il arrive aux indices. Une victoire n'envoie rien.

Une fonction planifiée, `deleteStaleGames`, supprime toutes les heures les parties encore en attente
24 h après leur création, avec leurs codes, et règle les parties lancées sans changement depuis
24 h : une partie laissée en cours se finit sur le temps et reste dans l'historique, une partie
laissée en pause est supprimée. Une partie terminée reste un an dans l'historique de ses membres
([ADR-0008](../adr/0008-un-historique-des-parties-garde-un-an.md)) : `finish()` écrit le résultat et
l'heure de fin dans l'entrée de chaque membre, qui l'a jouée (`participantIds`, qui ne diminue
jamais) et l'heure jusqu'à laquelle elle garde ce qui pèse (`heavyDataExpiresAt`, 24 h après la fin).
Passée cette heure, `deleteStaleGames` lui retire ses indices et leurs images, ses indices préparés,
`private/` et son code, puis le champ ; elle garde le chat, le journal, les missions, les joueurs et
l'épilogue. Elle supprime la partie 365 jours après sa fin. Une partie supprimée ne supprime son code
que s'il pointe encore vers elle : une autre partie a pu le prendre. Une partie terminée ne compte
plus dans les parties menées à
la fois. Une autre, `endPremiums`, relit toutes les heures chez RevenueCat les premiums dont l'heure
est passée depuis plus de 6 h, qui les renouvelle ou les finit : le store renouvelle un abonnement
sans que RevenueCat le notifie toujours. Un premium que RevenueCat ne sait pas relire attend le
passage suivant, puis se finit 3 jours après son heure. Une
dernière, `deleteIdleGuests`, supprime chaque jour les invités qui n'ont pas ouvert l'app depuis
30 jours (le dernier rafraîchissement de leur jeton, sinon leur dernière connexion), compte et
données, comme s'ils s'étaient déconnectés ; un membre n'est jamais supprimé ainsi. La politique de
confidentialité le dit.

Une fonction HTTP, `revenueCatWebhook`, reçoit les notifications de RevenueCat (achat,
renouvellement, remboursement, fin, transfert). Elle refuse une requête dont l'en-tête
`Authorization` n'est pas la valeur choisie dans le tableau de bord de RevenueCat (401), relit
chaque utilisateur nommé, les identifiants anonymes de RevenueCat à part, puis répond 200, ou 500 si
une relecture a échoué, et RevenueCat la renvoie plus tard. Le calcul de la fin du premium est dans
[ADR-0007](../adr/0007-un-premium-qui-finance-le-confort.md).

Deux secrets, posés par l'utilisateur (`firebase functions:secrets:set <nom> --project prod`),
jamais dans le dépôt : `REVENUECAT_SECRET_KEY`, la clé secrète (v1) du projet RevenueCat, lue par la
callable `account` et par le webhook ; `REVENUECAT_WEBHOOK_AUTH`, la valeur de l'en-tête des
notifications, lue par le webhook. Ils doivent exister avant le déploiement de ces fonctions. Sur les
émulateurs, `functions/.secret.local` leur donne des valeurs de test, et `functions/.env.demo-escapy`
envoie les appels à RevenueCat vers un faux serveur (`test/support/revenueCatStub.mjs`, port 9996),
que vitest lance avant les tests et `scripts/emulators.sh` à côté des émulateurs de l'app. Il ne
connaît d'abord aucun achat ; pour essayer l'app en premium, on lui en donne un :
`curl -X POST localhost:9996/test/subscribers/<uid> -d '{"subscriptions":{"premium:monthly":{"expires_date":"2030-01-01T00:00:00Z"}}}'`,
puis l'app relit le premium (`refreshPremium`).

Aucune fonction n'a encore d'instance gardée chaude (`minInstances`) ; depuis le regroupement par
thème, une seule suffirait pour toute une partie : celle de `game`. Créer ou rejoindre une partie
se fait avant de jouer ; les fonctions du minuteur, au lot 7a, sont appelées par le maître du jeu
(lancer, pause, temps ajouté, fin) ou en tâche de fond par l'app (`expireGame`, `getServerTime`,
dont l'estimation écarte une réponse lente). Décidé avec l'utilisateur au lot 8 : aucune instance
chaude pour l'instant, la latence de la validation des réponses se mesurera sur un vrai téléphone
après le déploiement.

Un pseudo est nettoyé avant d'être gardé (espaces au bord retirés, espaces intérieurs réduits à un,
forme Unicode composée), puis doit faire de 3 à 20 caractères : lettres de toutes les langues,
chiffres, espaces, `_`, `-` et `.` entre eux.

### Erreurs

Une callable refuse avec un code HTTPS et une raison stable dans `details.reason`. L'app traduit la
raison en exception typée (voir [ADR-0005](../adr/0005-le-contrat-des-callables.md)).

| Raison | Code | Quand |
|---|---|---|
| `UNAUTHENTICATED` | `unauthenticated` | Aucun utilisateur connecté, ou son compte supprimé (`ensureProfile`) |
| `INVALID_REQUEST` | `invalid-argument` | Les données de l'appel ne sont pas un objet |
| `USERNAME_INVALID` | `invalid-argument` | Pseudo trop court, trop long, ou avec un caractère refusé |
| `AVATAR_INVALID` | `invalid-argument` | Avatar hors de 1 à 50, ou pas un entier |
| `NOTHING_TO_UPDATE` | `invalid-argument` | `updateProfile` sans pseudo ni avatar |
| `PROFILE_NOT_FOUND` | `not-found` | `updateProfile`, `createGame` ou `joinGame` avant `ensureProfile` |
| `RECENT_SIGN_IN_REQUIRED` | `failed-precondition` | `deleteAccount` d'un membre connecté depuis plus de 5 minutes : il se reconnecte, puis rappelle |
| `GAME_TITLE_INVALID` | `invalid-argument` | Titre trop court, trop long, ou avec un caractère de contrôle |
| `GAME_DURATION_INVALID` | `invalid-argument` | Durée hors de 15 à 180 minutes, ou pas un multiple de 5 |
| `MAX_PLAYERS_INVALID` | `invalid-argument` | Maximum de joueurs hors de 2 à 20 |
| `TOO_MANY_GAMES` | `resource-exhausted` | Une partie menée à la fois au-delà de la limite (gratuite ou premium) |
| `JOIN_CODE_INVALID` | `invalid-argument` | Un code qui ne peut pas en être un (longueur, caractère hors de l'alphabet) |
| `TOO_MANY_ATTEMPTS` | `resource-exhausted` | Trop de codes inconnus essayés : l'utilisateur réessaie plus tard |
| `GAME_NOT_FOUND` | `not-found` | Aucune partie n'a ce code, ou la partie a été supprimée |
| `GAME_NOT_JOINABLE` | `failed-precondition` | La partie n'attend plus de joueurs |
| `GAME_FULL` | `failed-precondition` | La partie a atteint son maximum de joueurs |
| `ALREADY_PLAYING` | `failed-precondition` | `joinGame` ou `createGame` par un joueur d'une partie non terminée |
| `ALREADY_MASTERING` | `failed-precondition` | `joinGame` par le maître du jeu d'une partie non terminée |
| `PLAYER_EXCLUDED` | `permission-denied` | Le maître du jeu a exclu cet utilisateur de la partie |
| `NOT_GAME_MASTER` | `permission-denied` | Exclure un joueur, annuler la partie, toucher à son minuteur, à ses missions ou à ses indices, sans en être le maître du jeu |
| `GAME_MASTER_CANNOT_LEAVE` | `failed-precondition` | Le maître du jeu quitte sa partie : il l'annule à la place |
| `NOT_GAME_MEMBER` | `permission-denied` | `expireGame`, `submitAnswer` ou `scanQrCode` par un utilisateur qui n'est pas membre de la partie (un joueur exclu) |
| `GAME_NOT_STARTED` | `failed-precondition` | Pause, reprise, temps ajouté, fin, déblocage, validation, réponse, scan ou indice d'une partie pas encore lancée |
| `GAME_FINISHED` | `failed-precondition` | Temps ajouté, mission, réponse ou indice dans une partie terminée, ou dont le temps vient de s'écouler |
| `ADDED_TIME_INVALID` | `invalid-argument` | Moins de 1 ou plus de 60 minutes à la fois, ou plus de 180 en tout |
| `GAME_PAUSED` | `failed-precondition` | Une réponse à une mission, ou un scan, dans une partie en pause |
| `MISSION_INVALID` | `invalid-argument` | Une mission mal écrite : titre, énoncé, type, réponses, déclencheur (un cercle ou des mots-clés compris) ou `isFinal` |
| `MISSION_NOT_FOUND` | `not-found` | Aucune mission n'a cet identifiant ; pour une réponse, aucune mission que voient les joueurs |
| `MISSION_CLOSED` | `failed-precondition` | `submitAnswer` sur une mission fermée : ses essais sont épuisés |
| `QR_CODE_UNKNOWN` | `not-found` | Aucune mission que voient les joueurs de cette partie n'a ce QR code, ou le texte scanné n'est pas un code de mission |
| `TOO_MANY_MISSIONS` | `resource-exhausted` | Une trente et unième mission dans la partie |
| `TOO_MANY_ANSWERS` | `resource-exhausted` | Déjà 10 réponses à une mission sur la minute écoulée, une minute qui glisse : les joueurs réessaient quelques secondes plus tard |
| `HINT_INVALID` | `invalid-argument` | Un indice vide, ou de plus de 1 000 caractères ; un déclencheur d'indice inconnu, hors de 1 à 180 minutes, ou d'une mission absente du scénario |
| `TOO_MANY_HINTS` | `resource-exhausted` | Un cent unième indice dans la partie, réservé ou envoyé |
| `HINT_NOT_FOUND` | `not-found` | Aucun indice préparé de la partie, ou du scénario, n'a cet identifiant |
| `SCENARIO_INVALID` | `invalid-argument` | Une intro ou un épilogue de plus de 3 000 caractères ; un personnage sans nom, au nom de plus de 30 caractères ou à l'avatar inconnu |
| `SCENARIO_NOT_FOUND` | `not-found` | Aucun scénario de l'utilisateur n'a cet identifiant : absent, expiré, ou d'un autre |
| `TOO_MANY_SCENARIOS` | `resource-exhausted` | Un scénario gardé à la fois au-delà de la limite (gratuite ou premium) |
| `HINT_LIMIT_REACHED` | `failed-precondition` | La partie a envoyé tous les indices que son maître du jeu permet |
| `HINT_IMAGE_MISSING` | `failed-precondition` | Un indice image envoyé sans réservation, ou dont l'image n'est pas dans Storage (absente, trop lourde, pas un JPEG) |
| `PURCHASES_UNAVAILABLE` | `unavailable` | `refreshPremium` n'a pas pu lire les achats chez RevenueCat : l'app propose de réessayer, le premium reste tel qu'il était |

### Émulateur Firebase

`scripts/emulators.sh`, depuis la racine du dépôt, construit les fonctions et lance les émulateurs
(Auth 9099, Firestore 8080, Functions 5001, Storage 9199, interface 4000), avec le faux RevenueCat
(9996), sur le projet de démonstration `demo-escapy`, qui n'a besoin d'aucun identifiant et ne
peut pas atteindre le vrai projet.

- **Depuis Android**, l'hôte de l'émulateur est `localhost` : le script fait
  `adb reverse tcp:<port> tcp:<port>` pour chaque port et chaque appareil connecté. L'adresse
  `10.0.2.2` est refusée avec `targetSdk` 37 (`FirebaseNetworkException`, alors que le port répond
  depuis `adb shell`).
- **En passant de l'émulateur au vrai projet**, se déconnecter d'abord : un utilisateur persisté par
  l'émulateur est renvoyé tel quel par `signInAnonymously`, puis son jeton est refusé par le vrai
  projet.
- **L'app sur les émulateurs**, en debug seulement et à la demande :
  `./gradlew :androidApp:installDebug -Pescapy.firebaseEmulator=true` sur Android, la variable
  d'environnement `ESCAPY_FIREBASE_EMULATOR=1` sur iOS
  (`SIMCTL_CHILD_ESCAPY_FIREBASE_EMULATOR=1 xcrun simctl launch booted fr.skyle.escapy`, ou le schéma
  Xcode). L'app crée alors une app Firebase à part, nommée `emulator`, sur `demo-escapy` : avec ou
  sans `private/`, sa session et son cache ne se mêlent jamais à ceux du vrai projet (voir
  `FirebaseServices.kt`). Un build release ne le peut pas.
- La clé API de cette app est fausse mais a le format d'une vraie : le SDK Functions d'Android
  refuse une clé qui ne commence pas par `AIza`.
- Un build debug Android autorise le texte en clair vers `localhost` seulement
  (`androidApp/src/debug/res/xml/network_security_config.xml`), iOS le réseau local
  (`NSAllowsLocalNetworking`).
- Les e-mails envoyés par l'émulateur Auth (réinitialisation, vérification) ne partent pas : leurs
  codes se lisent sur `http://localhost:9099/emulator/v1/projects/demo-escapy/oobCodes`.
- Les mesures prises sur l'émulateur prouvent qu'une chaîne fonctionne ; elles ne disent rien de la
  latence réelle.

### Tests et CI

`npm test`, dans `firebase/functions`, construit les fonctions, lance les émulateurs, exécute les
tests (vitest, `functions/test/`) et arrête les émulateurs. `npm run test:aside` fait de même sur des
émulateurs à part (ports 1xxxx, `firebase.aside.json`), sans vider ceux où tourne l'app. La CI le lance dans un job à part
(`backend`, sur Ubuntu, Node 24 et Java 17), à chaque pull request.

### Déploiement

Jamais depuis la CI, et seulement avec `--project prod`. Tant que l'app n'est pas publiée, le
backend se déploie librement depuis `develop` à jour ; après la publication, seulement à la demande
de l'utilisateur (voir [firebase/CLAUDE.md](../../firebase/CLAUDE.md)). Dernier déploiement : le
2026-11-30, tout le backend des lots 1 à 10.

Le site Hosting (les liens d'une partie, voir [firebase/CLAUDE.md](../../firebase/CLAUDE.md)) se
déploie à part, `--only hosting`, après `scripts/hosting_assetlinks.sh`, qui écrit depuis `private/`
le fichier de vérification des App Links. Quand Google Play signera l'app (App Signing), l'empreinte
de sa clé s'y ajoutera, sans quoi les liens n'ouvriront pas l'app installée depuis le store.
