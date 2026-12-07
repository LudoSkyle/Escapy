# CLAUDE.md — backend Firebase

Périmètre : le backend (`firebase/`) — règles Firestore et Storage, index, Cloud Functions
(`functions/`, TypeScript), site Hosting (`hosting/`), configuration de l'émulateur. Ne couvre pas
l'app, qui appelle ce backend depuis le module `data` (voir
[../docs/KMP/01_MODULE_DATA.md](../docs/KMP/01_MODULE_DATA.md)).
Les principes et le contrat des fonctions sont dans [../docs/Backend/README.md](../docs/Backend/README.md).

## Règles

- **Le serveur est la source de vérité** ([ADR-0004](../docs/adr/0004-firestore-et-le-serveur-source-de-verite.md)).
  Toute écriture passe par une callable (`onCall`), avec le SDK Admin, que les règles n'arrêtent pas,
  ou par une fonction déclenchée par une écriture permise (`detectChatKeywords`, sur un message du
  chat) : elle relit l'état dans sa transaction, car elle tourne un peu après l'écriture, et peut
  être rappelée pour la même. Une fonction planifiée (`onSchedule`) écrit aussi, avec les mêmes
  précautions : `deleteStaleGames` supprime les parties oubliées, `sendTriggeredHints` envoie les
  indices préparés dont le déclencheur est arrivé, `endPremiums` finit les premiums dont l'heure est
  passée. Une fonction HTTP (`onRequest`) n'écrit que pour un service qui l'appelle et prouve qui il
  est : `revenueCatWebhook`, dont l'en-tête `Authorization` est comparé à un secret.
  Une callable commence par `requireUid(request)`, lit ses données par `requestData(request)` et
  vérifie tout ce qu'elle reçoit : un client peut envoyer n'importe quoi.
- **Secrets** (`defineSecret`) : posés par l'utilisateur (`firebase functions:secrets:set`), jamais
  dans le dépôt ni dans une conversation ; le déploiement d'une fonction qui en déclare un s'arrête,
  ou demande sa valeur, tant qu'il manque. Sur les émulateurs, `functions/.secret.local` leur donne
  des valeurs de test, et un service externe est remplacé par un faux serveur des tests
  (`test/support/revenueCatStub.mjs`, que `scripts/emulators.sh` lance aussi), dont
  `functions/.env.demo-escapy` donne l'adresse.
- **Erreurs** : une callable refuse avec `failure(code, reason, message)` (`src/core/errors.ts`), un
  code HTTPS et une raison stable dans `details.reason`, que l'app traduit en exception typée. Toute
  nouvelle raison s'ajoute au type `FailureReason` et au tableau de `docs/Backend/README.md`. Le
  message est en anglais, pour les logs ; il n'est jamais montré à l'utilisateur. Voir
  [ADR-0005](../docs/adr/0005-le-contrat-des-callables.md).
- **Idempotence** : une callable peut être rappelée (réseau coupé, nouvel essai). Une création passe
  par `create()` (qui échoue si le document existe) ou une transaction, jamais par une lecture suivie
  d'une écriture. Une suppression se relance sans erreur.
- **Compte supprimé** : le jeton d'un compte supprimé reste valable jusqu'à une heure. Une callable
  qui crée des données pour l'utilisateur appelle d'abord `requireExistingAccount(uid)`
  (`src/core/auth.ts`), sinon elle les créerait pour personne.
- **Horodatage serveur** (`FieldValue.serverTimestamp()`) pour toute heure stockée.
- **Aucune donnée personnelle superflue** : `users/{uid}` ne garde ni e-mail ni nom réel.
- **Règles** : tout est refusé par défaut (`match /{document=**}`), et chaque chemin ouvert l'est par
  un lot, avec ses tests qui couvrent l'accès permis et l'accès refusé (un autre utilisateur
  connecté, un client déconnecté). Aucune écriture client, sauf l'envoi d'un message de chat
  (`games/{gameId}/messages`), dont les règles vérifient chaque champ.
- **Région** `europe-west1` pour toutes les fonctions, la région de la base : `setGlobalOptions` dans
  `src/core/options.ts`, que `src/index.ts` importe en premier. Une fonction créée avant (par un
  module importé plus haut) partirait en us-central1, et un déploiement prendrait celle d'europe-west1
  pour supprimée ; `test/functions.test.ts` vérifie la région de chacune.
- **Une callable par thème** ([ADR-0006](../docs/adr/0006-une-fonction-par-theme.md)) : `account`,
  `game`, `scenario`, faites par `themed()` (`src/core/actions.ts`) depuis les actions que
  `src/themes.ts` leur donne. Une nouvelle action s'ajoute au thème de ce que l'app fait au même
  moment : une action de partie va à `game`, qui reste chaude pendant la partie. Les fonctions
  déclenchées et planifiées restent chacune la sienne.
- **Une action ou une fonction par fichier**, rangée par domaine (`src/profile/`, `src/account/`,
  `src/game/`) ; une action est un `Action`, qui lit sa requête comme une callable. Les fonctions
  sont exportées par `src/index.ts`. Ce qui sert à plusieurs domaines vit dans `src/core/` ; ce qui touche
  aux données d'un domaine reste dans ce domaine, et les autres l'importent (`game/gameData.ts`, appelé
  par la suppression du compte et par `updateProfile`).
- **Une fonction déclenchée se teste par son effet**, attendu un instant après l'écriture (`eventually`
  de `test/mission.test.ts`) ; une absence d'effet se vérifie après l'effet d'une écriture suivante,
  sinon le test passerait avant que la fonction ne tourne.
- **Lancer les tests** : `npm test` vide les émulateurs des ports habituels, ceux de l'app : un téléphone branché
  dessus perd ses comptes et ses parties. `npm run test:aside` lance les mêmes tests sur des
  émulateurs à part (`firebase.aside.json`), à côté de ceux de l'app. Les tests lisent les adresses
  que donne `emulators:exec` (`support/emulators.ts`).
- **Tests** : chaque fonction et chaque règle se testent sur l'émulateur, dans `functions/test/`
  (vitest, un fichier par domaine). Une action s'appelle comme l'app l'appelle, par le SDK client
  (`newClient()` de `test/support/emulators.ts`, dont `call(nom, données)` passe par la callable de
  son thème), et son effet se vérifie par le SDK Admin. Une
  logique pure (une validation, un calcul d'heure) se teste aussi seule, sans émulateur.
- **L'émulateur tourne sur le projet `demo-escapy`** : un projet de démonstration, qui n'a besoin
  d'aucun identifiant et ne peut pas atteindre le vrai projet. Ni la CI ni les tests ne voient jamais
  le vrai projet.
- **Déploiement** : jamais depuis la CI. Tant que l'app n'est pas publiée et que personne ne
  l'utilise, le backend se déploie librement, depuis `develop` à jour, une fois fusionné un lot qui
  touche `firebase/` ; dès la publication (lot 11c), seulement à la demande de l'utilisateur.
  `.firebaserc` n'a pas d'alias `default` : un `firebase deploy` sans `--project prod` échoue. Une
  fonction se supprime par `firebase functions:delete <nom> --project prod`, explicitement, jamais
  par `--force`.
- **Storage** : une règle lit **deux documents Firestore au plus** (limite de Storage, que
  l'émulateur ne vérifie pas) : ce qu'elle vérifie vit dans la partie ou le scénario. Les seules
  écritures client sont l'image d'un indice réservé par le serveur (`reserveHintImage`,
  `reserveScenarioHintImage`), jamais par-dessus une autre : les règles de Storage ne comptent pas, la
  réservation borne ce qui s'y envoie. Le chemin d'un fichier vient des identifiants, jamais d'une
  donnée du client. Tout fichier part avec ce qui le porte (l'indice, la partie, le scénario) : une
  suppression Firestore ne touche pas Storage. Une lecture se donne par `get`, jamais par `list`. Sur les émulateurs, le bucket est `demo-escapy.appspot.com`
  (`adminBucket()` dans les tests). Les règles lisent Firestore (`firestore.get`) : sur le vrai projet, l'agent de service de Storage
  (`service-<numéro du projet>@gcp-sa-firebasestorage.iam.gserviceaccount.com`) doit avoir le rôle
  `roles/firebaserules.firestoreServiceAgent`. Le CLI ne le propose qu'en déploiement interactif, et
  seulement quand les règles de Storage changent : `--non-interactive` saute cette étape. Sans ce
  rôle, tout envoi et toute lecture d'une image sont refusés (403), alors que l'émulateur les
  accepte.
- **Hosting** (`hosting/`) : le site du projet, à son adresse par défaut (`escapy-6bbda.web.app`),
  sert les liens d'une partie (`/join/<code>`, réécrits vers `join.html`) et le fichier qui permet à
  Android de les ouvrir dans l'app (`/.well-known/assetlinks.json`). Ce fichier porte les empreintes
  des clés de signature : il est fait par `scripts/hosting_assetlinks.sh` depuis `private/`, ignoré
  par git, et le déploiement de Hosting échoue sans lui (`predeploy`). La page n'a aucun script tiers,
  vérifie le code comme l'app, ne l'écrit qu'en texte, et n'ouvre l'app (`escapy://join/<code>`) que
  sur un geste. La racine renvoie vers le site public (GitHub Pages). Une politique de sécurité
  stricte (`Content-Security-Policy`) n'admet que les fichiers du site : pas de script ni de style
  dans la page. L'émulateur sert le site sur le port 5005.
- **TTL** : la politique TTL d'un champ se déclare dans `firestore.indexes.json` (`fieldOverrides`,
  `"ttl": true`) et se déploie avec les index. Le TTL supprime en retard (jusqu'à 24 h) et l'émulateur
  ne l'applique pas : le code tient lui-même un document expiré pour absent, et les tests écrivent une
  heure passée par le SDK Admin.
- **Index** : une requête composée (égalité et plage, `array-contains` et tri) demande un index dans
  `firestore.indexes.json`, que l'émulateur n'exige pas ; il se déploie avec les règles
  (`--only firestore`). Une fonction planifiée (`onSchedule`) demande Cloud Scheduler, que le premier
  déploiement active sur le projet ; une fonction déclenchée par Firestore (`onDocumentCreated`)
  demande Eventarc, sans doute activé de même au premier déploiement, qui pourrait échouer le temps
  que ses droits se propagent et se relancer quelques minutes plus tard : à vérifier au premier
  déploiement, et à corriger ici.
- `firebase-tools` est épinglé (14.26.0) dans les dépendances de développement : l'émulateur
  Firestore de la version suivante peut exiger un Java plus récent que le Java 17 du projet.

## Commandes

```bash
./scripts/emulators.sh                        # depuis la racine : émulateurs + ports Android (adb reverse)
cd firebase/functions && npm ci               # installer
cd firebase/functions && npm run typecheck    # types, tests compris
cd firebase/functions && npm test             # build, émulateurs, tests, arrêt
cd firebase/functions && npm run test:aside   # pareil, sur des émulateurs à part (ports 1xxxx) : ceux de l'app gardent leurs comptes
cd firebase/functions && npx firebase --config ../firebase.json deploy --only firestore,storage,functions --project prod   # sur demande seulement : règles et index Firestore compris
./scripts/hosting_assetlinks.sh               # depuis la racine, avant de déployer Hosting
cd firebase/functions && npx firebase --config ../firebase.json deploy --only hosting --project prod   # le site des liens
```

L'interface de l'émulateur s'ouvre sur http://localhost:4000.
