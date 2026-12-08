## Code propre à chaque plateforme

Toute l'UI est commune (voir [ADR-0002](../adr/0002-ui-commune-en-compose-multiplatform.md)), et
Firebase aussi, par GitLive ([ADR-0003](../adr/0003-firebase-en-kotlin-commun-avec-gitlive.md)). Ce
document dit où et comment écrire ce qui ne peut pas l'être.

### Ce qui diffère aujourd'hui

| Quoi | Android | iOS |
|---|---|---|
| Démarrage de Firebase | Automatique, par le plugin Google Services, appliqué seulement avec le fichier Firebase | `startFirebase()` (`shared/iosMain/.../firebase/FirebaseStarter.kt`), appelé par l'app SwiftUI avant Koin ; ne fait rien si `GoogleService-Info.plist` n'est pas dans l'app |
| Firebase a-t-il démarré ? | `platformDataModule` : `Firebase.apps(context).isNotEmpty()` | `platformDataModule` : `Firebase.apps().isNotEmpty()` |
| Démarrage de Koin | `EscapyApplication`, avec `androidContext(...)` | `initKoin()` (`shared/iosMain/.../di/KoinInitializer.kt`), appelé `doInitKoin()` depuis Swift |
| Affichage de `EscapyApp` | `MainActivity.setContent` | `MainViewController()` (`ComposeUIViewController`), dans `ContentView.swift` |
| Logs et crashs | `EscapyApplication` : logcat en debug ; en release, si Firebase a démarré, `enableCrashlytics()` puis `CrashlyticsLogWriter` de Kermit (sans `enableCrashlytics()`, CrashKiOS n'envoie rien, sans erreur) | `startFirebase()` : la console en debug ; en release, `CrashlyticsLogWriter` et `setCrashlyticsUnhandledExceptionHook()` de Kermit (un crash de Kotlin arrive avec sa pile Kotlin), si Firebase a démarré |
| Jetons de connexion Google | `rememberGoogleSignInLauncher()` : Credential Manager, qui ne donne que le jeton d'identité, avec le client web `default_web_client_id` écrit par le plugin Google Services (gardé de la réduction des ressources par `androidApp/src/main/res/raw/keep.xml`) | `rememberGoogleSignInLauncher()` : `GIDSignIn`, avec `CLIENT_ID` du fichier Firebase, qui donne aussi le jeton d'accès ; l'app transmet ses URL par `handleGoogleSignInUrl` |
| Rafraîchir le jeton (session refusée ?) | `refreshIdToken` (`data/androidMain`) : `getIdToken` de GitLive, le motif dans le message de l'exception | `refreshIdToken` (`data/iosMain`) : `getIDTokenResultForcingRefresh` du `FIRUser` natif, le motif dans les erreurs sous-jacentes de l'`NSError` |
| SDK Firebase natif | Dépendances Maven de GitLive | Paquet de liaison SwiftPM (voir [iosApp/CLAUDE.md](../../iosApp/CLAUDE.md)) |

`FirebaseProvider` est une `fun interface` commune, `internal` à `data` ; chaque plateforme la fournit
dans son `platformDataModule` (`DataModule.android.kt`, `DataModule.ios.kt`) : elle seule sait
lister et créer les apps Firebase (le `Context` sur Android). Le choix des émulateurs vient de l'hôte :
`BuildConfig.USE_FIREBASE_EMULATOR` sur Android, la variable `ESCAPY_FIREBASE_EMULATOR` d'un binaire
debug sur iOS, passés à `startEscapyKoin(useFirebaseEmulator = …)`.

La connexion Google passe par un `expect` composable, pas par une interface fournie par Koin :
Credential Manager a besoin de l'activité, et GoogleSignIn du contrôleur affiché au moment du clic.
La Route obtient les jetons (`requestTokensOrNull`, un `GoogleTokens`) et les donne au ViewModel, qui
fait la connexion Firebase et se teste sans le natif. Le SDK Firebase d'iOS refuse un identifiant
Google sans le jeton d'accès (GitLive lève une exception avant tout appel) : `GoogleTokens` le porte,
nul sur Android, où Credential Manager ne le donne pas et Firebase s'en passe. Sans la configuration
Google, `isAvailable` est faux et l'écran n'affiche pas le bouton.

### Avant d'écrire du code de plateforme

Chercher d'abord l'API commune :

- Firebase passe par GitLive, en commun, dans `data`. Une API Firebase que GitLive n'expose pas
  s'obtient par sa propriété `android` ou `ios` (l'objet natif), dans `androidMain` ou `iosMain` de
  `data`, derrière la même interface de Repository.
- L'heure locale passe par `kotlin.time.Clock`, jamais par `java.util` ou `NSDate` ; l'heure d'une
  partie vient du serveur.
- Ouvrir une URL passe par `LocalUriHandler`, faire vibrer par `LocalHapticFeedback`, copier par
  `LocalClipboard` : ce sont des API de Compose, communes.

### Trois façons d'écrire du natif

| Le besoin… | Se déclare… | Utilisé par |
|---|---|---|
| passe par une API de Compose (lien, vibration, presse-papiers) | rien à déclarer : `LocalUriHandler`, `LocalHapticFeedback`, `LocalClipboard` | la `Route`, en réaction à un clic ou à un event du ViewModel |
| est une action système sans lien avec la composition (partager le lien d'une partie, jouer un son) | une **interface** en `commonMain`, une implémentation par plateforme, fournies par le module Koin de plateforme | le ViewModel, qui la reçoit par constructeur (et un fake dans ses tests) |
| a besoin de la composition (aperçu caméra pour le QR code, demande de permission, sélecteur d'image) | une fonction `@Composable` `expect`, avec un `actual` par plateforme | l'écran, via ses composants, ou la `Route` |

- Un `expect` porte sur une fonction ou une propriété, jamais sur une classe : les classes
  `expect`/`actual` sont encore en bêta. Un état natif à exposer se décrit par une interface
  commune, rendue par une fonction `expect`.
- Le code de plateforme des écrans vivra dans `shared`, sous `platform/<capacité>/`
  (`platform/camera/`, `platform/share/`…), dans le source set de sa plateforme. Le fichier d'un
  `actual` est suffixé par sa plateforme : `DataModule.android.kt`, `DataModule.ios.kt`.
- Le module Koin de plateforme est un `internal expect val platform<Module>Module: Module`, inclus
  par le module commun : `platformDataModule` (Firebase) et `platformSharedModule` (l'alerte d'un
  indice).

### Règles par plateforme

Android :

- Une action système part du `Context` de l'application, avec `FLAG_ACTIVITY_NEW_TASK` : une
  implémentation ne garde jamais de référence à une `Activity`.
- Ce qui attend un résultat d'activité (permission, sélecteur d'image) passe par
  `rememberLauncherForActivityResult`, donc par un `expect` composable.

iOS :

- Le contrôleur depuis lequel présenter une feuille (partage) se cherche **au moment de l'action**,
  jamais pendant la composition.
- Les vues natives (aperçu caméra) s'intègrent par `UIKitView`.
- Les appels UIKit se font sur le thread principal.
- Un `@OptIn(ExperimentalForeignApi::class)` se place au plus près de l'appel qui l'exige, pas sur
  un fichier entier.
- Toute API qui demande une autorisation déclare sa clé d'usage dans l'`Info.plist` de `iosApp`,
  traduite en anglais et en français.
- Le code natif iOS s'écrit de préférence en Kotlin, dans `iosMain`. Du Swift n'est écrit que pour
  une API inaccessible depuis Kotlin, fourni à `shared` au démarrage derrière une interface commune.

### Matrice des capacités

Mécanisme visé pour chaque capacité native. Une ligne est confirmée (✅) quand son implémentation est
livrée et vérifiée ; le tableau est mis à jour dans le même commit.

| Capacité | Android | iOS | Forme | Lot |
|---|---|---|---|---|
| Démarrage de Firebase, seulement avec son fichier | ✅ plugin Google Services | ✅ `startFirebase()` | build + `platformDataModule` | 2 |
| Scanner le QR code d'une partie | CameraX + ML Kit Barcode Scanning (modèle embarqué), livré ; lecture d'un vrai QR code à vérifier sur un appareil | AVFoundation (`AVCaptureMetadataOutput`), livré ; à vérifier sur un appareil | `expect` composable `QrCodeCamera` | 6 |
| Permission caméra | ✅ `RequestPermission` | ✅ `AVCaptureDevice.requestAccess` | `expect` composable `rememberCameraPermissionState` | 6 |
| Ouvrir l'app par le lien d'une partie | App Links | Universal Links | hôtes + route | 6 |
| Partager le lien d'une partie | `ACTION_SEND` | `UIActivityViewController` | interface | 6 |
| Partager l'image du QR code d'une mission, pour l'imprimer | ✅ `ACTION_SEND` d'un PNG du cache (`shared_images/`), par le `FileProvider` de l'app | `UIActivityViewController` d'un PNG du dossier temporaire, livré ; à vérifier sur un appareil | interface `ShareSheet` | 12a |
| Partager le lien d'une partie | ✅ `ACTION_SEND` en texte | ✅ `UIActivityViewController` du texte | interface `ShareSheet` | 6c |
| Ouvrir l'app par le lien d'une partie | ✅ App Link vérifié (`https://escapy-6bbda.web.app/join/…`, `autoVerify`) et schéma `escapy://join/…`, `MainActivity` en `singleTask` (`onCreate`, `onNewIntent`) | ✅ schéma `escapy://` (`onOpenURL` de `iOSApp.swift`) ; liens universels avec le compte Apple payant | `openGameLink(url)`, commun | 6c |
| Son et vibration à la réception d'un indice, son d'un message du chat | Son de notification (`RingtoneManager`, muet si le téléphone l'est) ; un indice ajoute deux impulsions (`Vibrator`, permission `VIBRATE`), livré | `AudioServicesPlayAlertSound` pour un indice (son et vibration, vibration seule en silencieux), `AudioServicesPlaySystemSound` pour un message, livré ; à vérifier sur un appareil | interface `GameAlert` | 9a |
| Sons de la partie chez un joueur (effets, intro) | `MediaPlayer` sur le flux d'un jeu, fichier copié une fois dans le cache ; muet si la sonnerie l'est, livré | `AVAudioPlayer` dans la catégorie `ambient` (se mêle à la musique, muet en silencieux, arrêté en arrière-plan), chaque lecteur gardé tant qu'il joue, livré ; à vérifier sur un appareil | interface `SoundPlayer` | 12d |
| Choisir ou prendre l'image d'un indice | Photo Picker (`PickVisualMedia`) et appareil photo (`TakePicture`, dans le cache par le `FileProvider` de l'app), livré | `PHPickerViewController` et `UIImagePickerController`, livré | `expect` composable `rememberImagePicker` | 9b |
| Jetons de connexion Google | Credential Manager (`GetSignInWithGoogleOption`) | GoogleSignIn, importé dans `iosMain` par SwiftPM | `expect` composable | 5 |
| Enregistrer et jouer un indice audio | `MediaRecorder`, lecteur | `AVAudioRecorder`, `AVPlayer` | interface | 12 |
| Notifications push | Firebase Messaging | Firebase Messaging, APNs | écartées pour l'instant (voir la feuille de route) | — |
| Garder l'écran allumé pendant une partie | ✅ `View.keepScreenOn` | `idleTimerDisabled` de `UIApplication`, livré ; à vérifier sur un appareil | `KeepScreenOn()`, `@Composable` `expect` | 13 |
| Acheter le premium | RevenueCat (`purchases-kmp-core`) sur Google Play, livré ; un achat à vérifier sur un téléphone testeur | Rien de vendu jusqu'aux produits de l'App Store | `PurchaseRepository` de `data`, fourni par `platformDataModule` | 13c |

### Les achats du premium

- `PurchaseRepository` (`data`) donne les offres de l'offering courante, achète et restaure, pour
  l'`uid` Firebase de l'utilisateur, l'identifiant que le serveur lit chez RevenueCat
  ([ADR-0007](../adr/0007-un-premium-qui-finance-le-confort.md)). Chaque plateforme le fournit dans
  son `platformDataModule` : `RevenueCatPurchaseRepository` sur Android quand l'hôte donne la clé de
  RevenueCat (le build release seul), `UnavailablePurchaseRepository` sinon, et sur iOS jusqu'aux
  produits de l'App Store. Le SDK n'est déclaré que dans `data/androidMain` : le framework iOS et le
  paquet de liaison SwiftPM n'en savent rien. Son API est celle, multiplateforme, de `purchases-kmp` :
  le passer en `commonMain` le moment venu ne change pas le code.
- Le SDK démarre au premier appel, avec l'`uid`, jamais sans : un achat fait sous un identifiant
  anonyme de RevenueCat serait un achat que le serveur ne lit pas. Chaque appel se connecte d'abord
  avec l'`uid` de la session (`logIn`) si l'utilisateur a changé. Le SDK ne collecte aucun identifiant
  de l'appareil (`DeviceIdentifierCollectionMode.MANUAL_ONLY`). Un invité est refusé dans le domaine,
  avant tout appel au SDK.
- Le SDK trouve seul l'activité depuis laquelle acheter, par AndroidX App Startup : le fournisseur
  `androidx.startup.InitializationProvider` ne se retire jamais du manifest.
- `MainActivity` est en `singleTask`, pour les liens d'une partie. RevenueCat le déconseille : un
  utilisateur que Google Play envoie valider son paiement dans l'app de sa banque, et qui revient par
  l'icône d'Escapy plutôt que par les apps récentes, ferme la feuille de Google Play, et l'achat se lit
  comme annulé alors qu'il peut aboutir. Le statut ne vient jamais du résultat de l'achat : l'écran du
  premium le lit dans le profil, que le serveur écrit à la notification de RevenueCat, et un achat
  abouti s'y montre quand même.
- L'écran du premium lit le prix écrit par le store (`price.formatted`), jamais un prix de l'app.

### L'écran allumé

- `KeepScreenOn()` (`platform/screen/`) garde l'écran allumé tant qu'elle est composée : la salle
  d'attente, et l'écran de jeu jusqu'à la fin de la partie. Un téléphone verrouillé n'entend plus ni
  ses indices ni ses sons (iOS suspend l'app). Les écrans qui la demandent sont comptés : deux se
  chevauchent pendant une transition, et le premier qui part ne doit pas éteindre l'écran du second.

### Le lien d'une partie

- `openGameLink(url)` (`ui/main/link/`), appelée par chaque plateforme pour un lien reçu, garde son
  code dans `OpenedGameLinks` (Koin, unique) ; un autre lien est laissé au reste de l'app (Google).
  Connecté, la navigation revient à l'accueil (`RootNavDisplay`), qui met le code dans son champ et
  rejoint la partie par le même chemin qu'un code tapé : mêmes erreurs, sous le champ ou en message.
  Déconnecté, le code attend la connexion, qui mène à l'accueil. `joinGame` rend sa partie à un membre
  et à son maître du jeu : le lien de sa propre partie y ramène.
- Android ne lit le lien qu'à la création de l'activité (pas à sa recréation) et dans `onNewIntent` :
  `singleTask` ramène l'app ouverte au lieu d'en empiler une autre dans l'app qui a ouvert le lien.
- Le QR code d'une partie porte le lien (`JoinCodeQr.contentOf`) : l'appareil photo du téléphone
  l'ouvre aussi. Le partage envoie une invitation traduite, le titre et le lien, par la feuille de
  partage (`ShareSheet.shareText`), depuis la salle d'attente.

### L'image du QR code d'une mission

- `ShareSheet` (`platform/share/`) donne une image à la feuille de partage du système, en PNG nommé
  par la mission et ce que fait le code (`missionQrCodeFileName`) : le maître du jeu l'imprime,
  l'enregistre ou l'envoie avec ce que le téléphone propose. C'est une interface, appelée par le
  ViewModel de l'éditeur de mission ; la Route dessine l'image (`missionQrCodeImage`, le code noir sur
  blanc, puis le titre de la mission et son rôle), car la mesure du texte vient de la composition.
- Android : le PNG s'écrit dans le cache (`shared_images/`, vidé à chaque partage), servi par le même
  `FileProvider` que la photo d'un indice. L'URI passe aussi en `ClipData` : sans elle, la feuille de
  partage n'a pas le droit de lire le fichier pour son aperçu.
- iOS : le PNG s'écrit dans le dossier temporaire, sous son nom, et la feuille reçoit le fichier ; le
  contrôleur qui la présente se cherche au moment du partage.

### Les sons de la partie

- `SoundPlayer` (`platform/sound/`) joue un son de l'app une fois (`play`). Les sons sont fabriqués
  par `scripts/generate_sounds.py`, sans source extérieure, et rangés en AAC dans les ressources
  Compose (`files/sounds/`). Chaque plateforme lit les octets par `Res.readBytes`. Pas de musique
  d'ambiance : le maître du jeu en passe une sur son enceinte s'il le souhaite.
- `GameSoundscape` (écran de jeu) tire les sons de l'état lu : la première lecture ne dit rien, le
  maître du jeu n'entend rien, ni un joueur qui a coupé le son (`SoundSettings`, un choix pour toutes
  les parties, tant que l'app tourne). Au lancement, le son de l'intro joue dès la première lecture de
  la partie, une fois.
- Le formulaire du scénario fait entendre le son d'intro choisi.

### L'alerte d'un indice ou d'un message

- `GameAlert` (`platform/alert/`) fait sonner et vibrer le téléphone d'un joueur quand un indice
  arrive (`hintReceived`), et sonner celui d'un membre quand un autre écrit dans le chat
  (`messageReceived`), sauf quand le chat est ouvert. C'est une interface, appelée par le ViewModel
  de l'écran de jeu, et non `LocalHapticFeedback` depuis la Route : le ViewModel écoute encore quand
  le joueur lit le chat, la Route non, et le retour haptique de Compose est un retour au toucher,
  trop discret pour un téléphone posé sur une table. Le bandeau « Nouvel indice » reste à la Route.
- Les messages non lus se comptent en mémoire, depuis l'ouverture de l'écran de jeu : ceux déjà là
  à la première lecture sont lus. L'app ne garde pas, d'une ouverture à l'autre, ce qui a été lu.
- Un téléphone en silencieux ne sonne pas : Android joue le son comme une notification, que le mode
  de sonnerie coupe, iOS remplace le son par la vibration.
- Le son et la vibration ne se voient pas sur une capture : un log (`A hint arrived`) prouve l'appel
  sur un émulateur, l'effet se vérifie sur un appareil.

### L'image d'un indice

- `rememberImagePicker` (`platform/image/`) ouvre la galerie ou l'appareil photo, et rend un JPEG
  redressé, réduit à `HINT_IMAGE_MAX_SIDE` (1 600 px) sur son plus grand côté, encodé à nouveau
  (`HINT_IMAGE_QUALITY`, 80) : réencodé depuis ses pixels, il ne garde ni le lieu de la photo ni sa
  date. Android n'écrit aucune métadonnée ; iOS n'écrit que des champs techniques (dimensions,
  espace colorimétrique, orientation normale). Un abandon ne dit rien ; une image illisible ou la caméra refusée rendent
  un `ImagePickerFailure`, que le dialogue affiche.
- Android : le Photo Picker ne demande aucune permission. L'appareil photo, si : l'app déclare
  `CAMERA` pour le QR code, et l'application photo du système exige alors la permission accordée.
  La photo s'écrit dans le cache (`hint_photos/`), partagée par un `FileProvider` dont l'autorité
  suit l'identifiant de l'app (`${applicationId}.hintphotos`) : le build debug a le sien. L'image se
  décode d'abord à une taille proche de la cible (`inSampleSize`), puis se redresse selon son
  orientation EXIF.
- iOS : `PHPickerViewController` ne demande aucune autorisation ; l'image se charge par ses données
  (`public.image`, HEIC compris). `UIImagePickerController` prend la photo, après la permission de la
  caméra (`NSCameraUsageDescription`, qui mentionne aussi la photo d'un indice). Leurs délégués sont
  gardés par le sélecteur tant qu'ils s'affichent : UIKit ne les tient que faiblement. L'image se
  redessine à sa taille (`UIGraphicsImageRenderer`), ce qui la redresse.
- Les octets choisis restent dans le ViewModel, jamais dans l'état sauvegardé de la Route
  (`rememberSaveable`), dont la taille est limitée.

### La caméra du QR code

- `QrCodeCamera` (`platform/camera/`) affiche l'aperçu et rend le contenu de chaque QR code lu, tant
  que `isReading` est vrai ; il ne lit que les QR codes. Un appareil sans caméra le dit par
  `onCameraUnavailable`.
- Ce qui est fait d'un contenu lu revient au ViewModel de l'écran (`ScanCodeViewModel`) : la lecture
  se met en pause avant tout appel, un contenu qui n'est pas celui d'une partie n'est jamais envoyé au
  serveur, et un contenu refusé n'est plus envoyé tant que l'écran reste ouvert. Le serveur compte
  les codes inconnus d'un utilisateur, et la caméra lit le même code plusieurs fois par seconde.
- Deux scanners partagent l'écran `QrScanScreen` (`ui/core/scan/`), avec leurs textes : celui de
  l'accueil, qui rejoint une partie, et celui de l'écran de jeu (`ScanMissionViewModel`), qui envoie
  le QR code d'une mission (`MissionQrCode`, module `domain`) à `scanQrCode`. Chacun refuse le code de
  l'autre sans l'envoyer, avec un message qui dit où le scanner. En jeu, un code inconnu n'est mis de
  côté que quelques secondes : celui d'une mission encore verrouillée vaudra une fois débloquée.
- Le contenu du QR code est fabriqué et lu par `JoinCodeQr` (module `domain`) : le code de la partie
  aujourd'hui, un lien au lot 6c. La lecture accepte déjà les deux.
- **Caméra simulée** : le simulateur iOS n'a pas de caméra, et celle de l'émulateur Android ne montre
  qu'une scène de synthèse. Un build debug lancé avec un contenu affiche une caméra simulée, qui lit
  ce contenu chaque seconde : variable d'environnement `ESCAPY_SIMULATED_QR` sur iOS
  (`SIMCTL_CHILD_ESCAPY_SIMULATED_QR=ABC234 xcrun simctl launch booted fr.skyle.escapy`), extra
  `simulatedQr` sur Android (`adb shell am start -n fr.skyle.escapy.debug/fr.skyle.escapy.ui.MainActivity
  --es simulatedQr ABC234`). Un build release ne les lit jamais. La lecture d'un vrai QR code ne se
  vérifie que sur un appareil.
- **Archive d'un scénario** : le zip s'écrit et se lit en Kotlin commun (`ZipArchive`, module `data`),
  écrit sans compression, lu stocké ou compressé (DEFLATE) par le zlib de la plateforme
  (`inflateRaw` : `java.util.zip.Inflater` sur Android, `platform.zlib` sur iOS). Elle se choisit par
  `rememberArchivePicker` (le sélecteur de documents d'Android, `UIDocumentPickerViewController` en
  copie sur iOS) et se partage par `ShareSheet.shareFile`. Ses images passent par
  `HintImageNormalizer`, le réencodage du sélecteur d'images. **Archive simulée** : un build debug
  lancé avec un chemin lit ce fichier au lieu d'ouvrir le sélecteur, pour le simulateur iOS dont les
  fichiers sont hors de portée : `ESCAPY_SIMULATED_ARCHIVE` sur iOS (un fichier copié dans le conteneur
  de l'app), extra `simulatedArchive` sur Android.
