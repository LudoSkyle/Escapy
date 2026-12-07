## Module `data`

Le module `data` est le seul à parler à Firebase : Auth, Firestore, Cloud Functions et Storage, par
le SDK Kotlin de GitLive, en code commun
([ADR-0003](../adr/0003-firebase-en-kotlin-commun-avec-gitlive.md)). Il n'a pas de base locale : le
cache hors ligne de Firestore garde ce qui a été lu.

Il ne connaît pas `domain` (voir [ADR-0001](../adr/0001-le-domaine-depend-de-la-donnee.md)) : il
rend des modèles simples, au plus près de ce que Firebase donne, et c'est `domain` qui les
interprète.

```
data/src/
├── commonMain/kotlin/fr/skyle/escapy/data/
│   ├── di/
│   │   └── DataModule.kt          (dataModule, expect platformDataModule, FIREBASE_EMULATOR_PROPERTY)
│   ├── document/                  (documents Firestore, @Serializable, internal : ProfileDocument, GameDocument)
│   ├── exception/                 (exceptions de data, traduction des erreurs de Firebase)
│   ├── firebase/
│   │   └── FirebaseServices.kt    (FirebaseServices, FirebaseProvider, l'app des émulateurs)
│   ├── function/                  (requêtes et réponses des callables, internal)
│   ├── model/                     (modèles exposés : StoredSession, StoredProfile, StoredGame, StoredMember)
│   └── repository/
│       ├── account/               (AccountRepository : suppression du compte, puis déconnexion ; relecture du premium)
│       ├── auth/                  (AuthRepository : connexion par e-mail ou Google, inscription, invité, liaison, réauthentification, e-mail, mot de passe, déconnexion)
│       ├── game/                  (GameRepository : parties observées, une partie et ses joueurs, créer, rejoindre, quitter, exclure, annuler)
│       ├── profile/               (ProfileRepository : profil observé, ensureProfile, updateProfile)
│       ├── purchase/              (PurchaseRepository : offres, achat et restauration du premium ; RevenueCat sur Android, rien ailleurs)
│       └── session/               (SessionRepository : la session observée)
├── androidMain/kotlin/fr/skyle/escapy/data/
│   └── di/DataModule.android.kt   (FirebaseProvider : émulateurs, app par défaut, ou rien)
└── iosMain/kotlin/fr/skyle/escapy/data/
    └── di/DataModule.ios.kt       (idem)
```

### Accès à Firebase

- **Un Repository ne touche jamais `Firebase.auth` ou `Firebase.firestore` directement.** Il reçoit
  un `FirebaseProvider`, dont `services()` rend les services à appeler (`auth`, `firestore`,
  `functions`), ou `null` quand Firebase n'a pas démarré.
- Le `FirebaseProvider` de chaque plateforme choisit, une fois, à la première demande :
  - l'**app des émulateurs** quand la propriété Koin `escapy.firebaseEmulator` vaut `true` (un build
    debug qui l'a demandée, voir [Backend/README.md](../Backend/README.md)) ;
  - sinon l'**app par défaut**, démarrée depuis le fichier Firebase du sous-module privé ;
  - sinon **rien** : un build sans le sous-module (fork, CI) démarre déconnecté.
- Sans Firebase, une observation rend un état vide (`SessionRepositoryImpl` rend `SignedOut`), une
  action lève `FirebaseUnavailableException`.

### Erreurs

- Un appel à Firebase Auth passe par `authCall { }`, un appel à une callable par
  `functionCall { }` : ils traduisent les erreurs de Firebase en exceptions de `data`
  (`AuthFailureException` et son `AuthFailure`, `FunctionFailureException` et sa raison,
  `NetworkUnavailableException`). Les codes de Firebase Auth sont les mêmes sur Android et iOS
  (vérifié en provoquant chaque erreur sur les deux).
- Mauvais mot de passe, e-mail inconnu et identifiants invalides sont **une seule** erreur,
  `INVALID_CREDENTIALS` : avec la protection contre l'énumération des e-mails, le serveur ne les
  distingue pas, et l'app ne doit pas laisser deviner si une adresse a un compte. Pour la même raison,
  `sendPasswordReset` réussit pour une adresse inconnue.
- La traduction des codes (`authFailureOf`, `functionReasonOf`) est une fonction pure, testée seule.

### Repositories

- **Chaque Repository a son interface (`api/`) et son implémentation**, dans le même package de
  feature.
- L'interface est publique (`domain` l'utilise), l'implémentation est `internal`.
- **Un modèle exposé et le document Firestore sont deux types distincts**, reliés par un mapper : les
  annotations de sérialisation et les noms de champs Firestore restent dans le module.
- Une observation renvoie un `Flow` (`watchSession`, `watchGame`), une action une fonction `suspend`.
  Pas de `runBlocking`, jamais.
- Une action qui change l'état d'une partie **appelle une callable** ; elle n'écrit jamais elle-même
  dans Firestore. Seul l'envoi d'un message de chat écrit directement, ce que les règles permettent
  (voir [ADR-0004](../adr/0004-firestore-et-le-serveur-source-de-verite.md)).
- **La session suit `idTokenChanged`**, pas `authStateChanged` : le jeton change aussi quand un
  invité lie un e-mail, alors que l'utilisateur reste le même.
- **`isSessionRevoked()` rafraîchit le jeton** pour savoir si le serveur refuse la session gardée :
  compte supprimé ou désactivé, jeton refusé. Firebase ne la termine pas toujours de lui-même (un
  émulateur relancé) : l'app montrerait son cache, et chaque action échouerait. Hors ligne, la
  session reste. Aucun des deux SDK ne connaît le motif `INVALID_REFRESH_TOKEN` : Android le dit dans
  le message d'une erreur interne ; iOS le range dans les erreurs sous-jacentes d'une erreur interne
  (17999), que l'exception de GitLive ne garde pas. Le rafraîchissement passe donc par
  `refreshIdToken`, un `expect` : sur iOS, il appelle le `FIRUser` natif et lit la réponse du serveur
  dans l'`NSError`. Une erreur interne sans ce motif ne termine pas la session.

`repository/session/api/SessionRepository.kt`

```kotlin
interface SessionRepository {

    /** The current session, then each change: sign-in, sign-out, account deleted elsewhere. */
    fun watchSession(): Flow<StoredSession>
}
```

`repository/session/SessionRepositoryImpl.kt` (extrait)

```kotlin
internal class SessionRepositoryImpl(
    private val firebaseProvider: FirebaseProvider,
) : SessionRepository {

    override fun watchSession(): Flow<StoredSession> {
        val auth = firebaseProvider.services()?.auth ?: return flowOf(StoredSession.SignedOut)
        // auth.idTokenChanged, mapped to StoredSession, then distinctUntilChanged()
    }
}
```

`di/DataModule.kt` (extrait)

```kotlin
val dataModule = module {
    includes(platformDataModule)

    singleOf(::SessionRepositoryImpl) bind SessionRepository::class
    singleOf(::AuthRepositoryImpl) bind AuthRepository::class
    singleOf(::ProfileRepositoryImpl) bind ProfileRepository::class
}

// What each platform answers differently, such as whether Firebase started
internal expect val platformDataModule: Module
```

### Firestore

- **Écouter avant d'écrire.** `add()` et `set()` suspendent jusqu'à l'accusé du serveur : un code
  qui écrit puis ouvre son écoute ne voit jamais l'état local, « en attente ». Pour montrer un
  message dès son envoi, l'écoute est ouverte avant l'écriture ; c'est le cas naturel d'un écran de
  chat, qui écoute ses messages tant qu'il est affiché.
- Une écoute qui doit distinguer l'affichage local de l'accusé du serveur demande
  `includeMetadataChanges` et lit `hasPendingWrites`.
- **Horodatage serveur.** Un champ d'heure s'écrit avec `Timestamp.ServerTimestamp`, jamais avec
  l'heure de l'appareil (voir [Common/02_CONVENTIONS.md](../Common/02_CONVENTIONS.md)). Tant que
  l'écriture attend l'accusé, le champ se lit selon le `ServerTimestampBehavior` demandé : `NONE` et
  `PREVIOUS` rendent `null`, `ESTIMATE` une heure estimée localement. Les messages du chat se lisent
  avec `ESTIMATE`, pour s'afficher et se trier sans sauter ; après l'accusé, ils portent l'heure du
  serveur.
- **Lire une heure** : un champ d'horodatage se déclare `Timestamp?` (celui de GitLive, sérialisable)
  dans le document, et sort du module en millisecondes (`toMilliseconds()`), comme `endsAt` d'une
  partie : le domaine en fait un `Instant`.
- Le tri d'une liste se fait par la requête (`orderBy` sur l'horodatage serveur), pas sur l'appareil.
- Les documents se décodent avec kotlinx-serialization, dont R8 n'a pas besoin de règle (voir
  [Common/04_BUILD.md](../Common/04_BUILD.md)). Un nom de champ ou de type écrit dans Firestore
  vient d'un `@SerialName` ou d'une constante, jamais d'un nom de classe, obfusqué en release.
- Le cache hors ligne de Firestore tient lieu de base locale : un écran rouvert s'affiche depuis le
  cache, puis se met à jour.
- **Une écoute s'arrête sur un refus** dès que les règles ne laissent plus lire, comme pour un joueur
  exclu d'une partie : `withFirestoreErrors()` en fait une `AccessDeniedException`, que le domaine
  traduit en état (`GameState.Excluded`). Une partie supprimée, elle, se lit absente : la règle laisse
  lire un document qui n'existe pas.
- Une requête de liste ne passe les règles que si elle garantit ce qu'elles demandent ; les parties
  de l'accueil se lisent dans la liste de l'utilisateur (`users/{uid}/games`), toujours lisible.
- **Le SDK Android et une écoute refusée** : quand une écoute est refusée (un joueur exclu), le SDK
  Android ne publie pas, dans le même temps, les changements des autres écoutes ouvertes ; ils
  n'arrivent qu'à leur changement suivant (constaté sur l'émulateur, le 2026-11-26 ; le SDK
  JavaScript, lui, les publie). D'où trois règles : l'accueil n'observe que lorsqu'il est affiché
  (`SharingStarted.WhileSubscribed()`), et relit en revenant ; un écran qui fait partir
  l'utilisateur (quitter, annuler) arrête d'abord ses écoutes de la partie ; une liste se lit dans
  des documents que l'utilisateur garde le droit de lire. Ce que seul le maître du jeu lit (les
  missions complètes, le journal) n'est écouté que par son app, une fois son rôle connu.

### Cloud Functions

- Une action du backend s'appelle par `functions.action(ACTION)` (`function/BackendAction.kt`), qui
  l'envoie à la callable de son thème (`account`, `game`, `scenario`) avec `{ action, data }`
  ([ADR-0006](../adr/0006-une-fonction-par-theme.md)) ; une requête et une réponse `@Serializable`
  (`function/`), dans la région des fonctions (`europe-west1`). Une action se déclare dans son
  Repository, `BackendAction(<thème>, "<nom>")`, du thème que lui donne `src/themes.ts`.
- **Un délai s'impose avec `withTimeoutOrNull`**, jamais `withTimeout` dans un `try`/`catch` : le
  délai dépassé disparaîtrait sans message (voir
  [Common/02_CONVENTIONS.md](../Common/02_CONVENTIONS.md)).
- Une erreur rendue par une fonction devient une exception typée : la fonction refuse avec une raison
  stable dans `details.reason` de la `FirebaseFunctionsException`, que `data` traduit en
  `<Problème>Exception` ; une raison inconnue devient une erreur générique
  ([ADR-0005](../adr/0005-le-contrat-des-callables.md), raisons dans
  [Backend/README.md](../Backend/README.md)). Elle se fait en deux temps : `data` traduit les erreurs
  de Firebase en ses exceptions (`exception/`, par `authCall` et `functionCall`), puis `domain` les
  traduit en exceptions métier (`withDomainExceptions`).
- Un premier appel après un temps de calme peut prendre 1 à 2 s (démarrage à froid) : l'écran montre
  l'attente. Aucune fonction n'a encore d'instance chaude (`minInstances`) : la décision vient avec
  les fonctions de la partie en cours (lot 7).

### Storage

- `FirebaseServices` porte `storage` : le bucket par défaut du vrai projet, ou, sur les émulateurs,
  `gs://demo-escapy.appspot.com` (port 9199), celui que les fonctions utilisent : les deux côtés
  voient les mêmes fichiers.
- L'image d'un indice s'envoie dans Storage sous `games/{gameId}/hints/{hintId}.jpg`, un chemin que
  l'app tire des identifiants, après que le serveur a réservé l'identifiant (`reserveHintImage`) ;
  `sendHint` ne reçoit que `hasImage`, et retrouve le chemin lui-même. L'envoi rend sa progression
  (`putDataResumable`), de 0 à 1, ou null tant que le transfert ne la dit pas : une petite image n'en
  donne parfois qu'un ou deux événements.
- Les joueurs reçoivent l'indice par Firestore, puis lisent les octets de l'image (`getData`, 3 Mo
  au plus), jamais une URL de téléchargement : une URL resterait valable pour un joueur exclu, quand
  `getData` repasse par les règles. Le Repository garde en mémoire les 20 dernières images lues.
- L'image d'un indice préparé s'envoie de même sous `scenarios/{scenarioId}/hints/{hintId}.jpg`, après
  `reserveScenarioHintImage` (`uploadJpeg`, commun aux deux chemins). Dans une partie créée depuis le
  scénario, l'indice préparé garde son identifiant et son chemin d'image une fois envoyé : une lecture
  sert aux deux.
- Les erreurs de Storage passent par `storageExceptionOf` : un refus des règles devient
  `AccessDeniedException`, un transfert abandonné faute de réseau `NetworkUnavailableException`, le
  reste `StorageFailureException`.

### Émulateur Firebase

`scripts/emulators.sh` lance les émulateurs sur le projet `demo-escapy` (voir
[Backend/README.md](../Backend/README.md)) ; un build debug s'y branche à la demande. En le visant depuis Android, l'hôte est `localhost`,
avec `adb reverse` ; `10.0.2.2` est refusé.
