## Navigation

La navigation utilise Navigation 3, dans ses artefacts multiplateformes : elle est commune à Android
et iOS, dans `shared/src/commonMain`.

- Les routes sont centralisées dans `ui/main/navigation/Route.kt`.
- L'hôte de navigation est `ui/main/navigation/RootNavDisplay.kt`, affiché par `EscapyApp`.
- Ce que l'app décide une fois pour tous les écrans vit dans `ui/main/MainViewModel`, créé par
  `EscapyApp` : aujourd'hui, si une session est ouverte.

### La session décide de la racine

L'app a deux côtés : sans session (`Route.Welcome` : se connecter, s'inscrire, jouer en invité ;
puis `Route.SignIn`, `Route.SignUp`, `Route.ForgotPassword(email)`) et avec (`Route.Home` :
rejoindre ou créer une partie, puis `Route.CreateGame(scenarioId?)`, `Route.WaitingRoom(gameId)` et,
une fois la partie lancée, `Route.Play(gameId, isLaunch)`, qui remplace la salle d'attente ; la salle
d'attente d'une partie déjà lancée laisse aussitôt place au jeu. `isLaunch` dit que la salle
d'attente a vu la partie en attente puis lancée : l'intro s'affiche alors en plein écran, jamais à
une réouverture depuis l'accueil. Les scénarios : `Route.Scenarios`, `Route.Scenario(scenarioId?)`.
`Route.ScanMission(gameId)` scanne les QR codes des missions, depuis l'écran de jeu.
`Route.Premium`, ouvert depuis le profil, montre le premium, ses offres et la restauration des achats ;
un invité y est renvoyé vers `Route.LinkAccount` avant d'acheter. `Route.History`, ouvert depuis
l'accueil, liste les parties terminées, gardées un an ([ADR-0008](../adr/0008-un-historique-des-parties-garde-un-an.md)),
la dernière finie en premier ; une partie s'y ouvre comme depuis l'accueil, sur son récapitulatif.
`Route.EditMission(target, missionId?)` écrit une mission d'une partie ou d'un scénario
(`MissionTarget`, sérialisable comme toute route), par un `MissionStore` propre à chaque cible). La session, lue par `MainViewModel` depuis
Firebase Auth, décide de la racine du back stack :

- tant que la première session n'est pas lue, puis, connecté, tant que son profil n'est pas là (les
  deux viennent des caches locaux de Firebase ; le profil est créé par le serveur la première fois),
  `EscapyApp` montre `StartupScreen`, le trou de serrure de l'écran de démarrage à sa place. Après
  une connexion, l'écran de connexion reste, son bouton en cours, jusqu'à l'accueil ;
- la session gardée sur l'appareil est vérifiée une fois, au lancement : refusée par le serveur
  (compte supprimé ou désactivé ailleurs, jeton refusé), elle se termine, et l'accueil des
  déconnectés le dit dans un message ;
- un profil qui ne se lit ni ne se crée (hors ligne à la première connexion) ouvre
  `ProfileUnavailableScreen`, hors navigation : réessayer, ou se déconnecter ;
- ensuite, `RootNavDisplay(isSignedIn = …)` part de `Route.Home` ou de `Route.Welcome`
  (`rootRoute(isSignedIn)`) ;
- une connexion ou une déconnexion **remplace tout le back stack** par la nouvelle racine, dans un
  fondu : les deux côtés sont un seul `RootNavDisplay`. Le retour ne ramène jamais à un écran de
  l'autre côté. Un écran de connexion ne navigue donc pas vers
  l'accueil : il connecte l'utilisateur, et la navigation suit la session ;
- une session qui ne se lit pas compte comme aucune session : l'utilisateur se reconnecte.

### Règles

- Une route implémente `NavKey` et est annotée `@Serializable` : le back stack est sauvegardé et
  restauré (recréation de l'activité, mort du process sur Android).
- Le back stack se crée avec `rememberSerializable` et un `NavBackStackSerializer` construit sur le
  sérialiseur de `Route` : c'est ce qui le rend sauvegardable sur iOS aussi, où aucune réflexion
  n'est disponible. Jamais `remember { mutableStateListOf(...) }`, qui perd la navigation.
- Une route ne transporte que des identifiants ou des valeurs simples (l'id d'une partie), jamais un
  objet chargé : l'écran ouvert recharge ce dont il a besoin, depuis Firestore.
- Chaque entrée de navigation a son propre `ViewModelStore` (`rememberViewModelStoreNavEntryDecorator`)
  et son propre état sauvegardé (`rememberSaveableStateHolderNavEntryDecorator`) : un ViewModel vit
  aussi longtemps que son entrée dans le back stack.
- Une `...Route` ne reçoit jamais le back stack : elle reçoit des callbacks de navigation
  (`navigateToGame`, `navigateBack`), branchés dans son `entry`. Une `entry` qui navigue reçoit le
  back stack en paramètre ; celles d'aujourd'hui (`welcomeRouteEntry()`, `homeRouteEntry()`) n'en ont
  pas besoin.
- **Une entrée navigue par les fonctions de `navigation/BackStackNavigation.kt`**, jamais par
  `add` ou `removeLastOrNull` : `navigateTo(route)` n'ouvre pas deux fois l'écran courant,
  `navigateBackFrom(from = route)` ne ferme que l'écran qui le demande et jamais la racine,
  `replace(from, to)` remplace l'écran courant (une création qui ouvre ce qu'elle a créé). Un second
  toucher pendant une transition atteint l'écran qui s'en va : un retour fait deux fois vidait le
  back stack, et `NavDisplay` plante sur un back stack vide.
- Un joueur exclu d'une partie, ou une partie terminée, se traite comme la session : l'écran le lit
  dans Firestore et la navigation suit l'état, plutôt qu'un écran qui en pousse un autre.
- **Un écran ouvert par-dessus l'écran de jeu** (le chat, le journal, le scan, une mission de la
  partie en cours d'écriture) se ferme quand la partie se termine sous ses yeux : son `entry` appelle
  `LeaveWhenGameEnds(gameId, leave)` (`ui/core/game/`), et l'écran de jeu, resté dessous, révèle la
  fin. Pas à l'ouverture d'une partie déjà terminée : son chat et son journal se relisent.
- **Ce qu'un écran fermé a fait** et que l'écran dessous dit passe par un singleton de Koin, gardé
  jusqu'à ce qu'il soit lu, comme `OpenedGameLinks` : `ScannedMissions` porte la mission qu'un QR
  code vient de résoudre ou de débloquer, que l'écran de jeu dit une fois le scan refermé.
- **Les transitions** sont celles de la première version de l'app, déclarées une fois sur
  `NavDisplay` (`ui/main/navigation/NavTransitions.kt`) : un écran ouvert glisse depuis la droite
  pendant que l'écran couvert part à gauche, et l'inverse au retour, geste de retour prédictif
  compris (`tween()`, 300 ms). Passer d'un côté de la session à l'autre (connexion, inscription,
  invité, déconnexion, suppression du compte) se fait en fondu : tout le back stack change. Les
  écrans sans session portent la métadonnée `SIGNED_OUT_SCREEN` (`entry<Route.SignIn>(metadata =
  SIGNED_OUT_SCREEN)`) ; un nouvel écran sans session la reçoit aussi.

`ui/main/navigation/Route.kt`

```kotlin
@Serializable
sealed interface Route : NavKey {

    /** The first screen without a session: sign in, sign up or play as a guest. */
    @Serializable
    data object Welcome : Route

    /** The first screen with a session: join or create a game. */
    @Serializable
    data object Home : Route
}
```

`ui/main/navigation/RootNavDisplay.kt` (extrait)

```kotlin
val root = rootRoute(isSignedIn = isSignedIn)
val backStack = rememberSerializable(serializer = NavBackStackSerializer(Route.serializer())) {
    NavBackStack(root)
}

LaunchedEffect(root) {
    if (backStack.firstOrNull() != root) {
        backStack.clear()
        backStack.add(root)
    }
}

NavDisplay(
    modifier = modifier,
    backStack = backStack,
    onBack = {
        // Never the root: the system back on it leaves the app instead
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    },
    entryDecorators = listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator(),
    ),
    entryProvider = entryProvider {
        welcomeRouteEntry()

        homeRouteEntry()
    },
)
```

Chaque écran déclare son `entry` dans `ui/screen/<feature>/entry/<Feature>RouteEntry.kt` (voir
[02_ARCHITECTURE_ECRAN.md](./02_ARCHITECTURE_ECRAN.md)) :

```kotlin
fun EntryProviderScope<Route>.homeRouteEntry() {
    entry<Route.Home> {
        HomeRoute()
    }
}
```
