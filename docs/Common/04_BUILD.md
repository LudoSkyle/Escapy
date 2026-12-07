## Build et dépendances

### Catalogue de versions

Toutes les versions et dépendances sont déclarées dans `gradle/libs.versions.toml`. Aucune version
en dur dans un `build.gradle.kts`.

- Une entrée inutilisée est supprimée du catalogue : elle fait croire que la techno est en place.
- Un commentaire accompagne toute version contrainte, avec la raison : Material 3 en alpha, alignée
  sur Compose Multiplatform ; GitLive épinglé en bêta
  ([ADR-0003](../adr/0003-firebase-en-kotlin-commun-avec-gitlive.md)).
- La cible Java/Kotlin est alignée sur **tous** les modules (JVM 17, par le `build.gradle.kts`
  racine et les `compileOptions` de `androidApp`).
- Le bloc `dependencies` d'un module est trié et commenté par famille (Modules, Compose, Koin,
  Firebase, Logs, Tests…).

### Plugins par module

AGP 9 interdit d'appliquer `com.android.application` à un module Kotlin Multiplatform : l'app
Android est un module à part, qui ne fait qu'héberger `shared`.

Les plugins Gradle de tous les modules sont sur le classpath de `buildSrc`
(`buildSrc/build.gradle.kts`), avec leur version venue du catalogue. Un module les applique par leur
id, sans version, et le `build.gradle.kts` racine n'a pas de bloc `plugins` : un plugin déclaré à la
fois à la racine et dans `buildSrc` ne se charge pas.

La configuration commune des modules KMP passe par deux plugins de convention de `buildSrc` :

- `escapy-kmp-library` : `org.jetbrains.kotlin.multiplatform`,
  `com.android.kotlin.multiplatform.library`, cibles `iosArm64` et `iosSimulatorArm64`,
  `compileSdk` et `minSdk` du catalogue ;
- `escapy-compose-library` : la même chose, plus `org.jetbrains.compose`,
  `org.jetbrains.kotlin.plugin.compose`, les ressources Android (Compose Resources en a besoin), le
  fichier de stabilité et `ui-tooling` pour les previews d'Android Studio.

| Module | Plugins |
|---|---|
| `androidApp` | `com.android.application`, `org.jetbrains.kotlin.plugin.compose`, `com.google.gms.google-services` et `com.google.firebase.crashlytics` (seulement avec le fichier Firebase) |
| `shared` | `escapy-compose-library`, `org.jetbrains.kotlin.plugin.serialization` |
| `designSystem` | `escapy-compose-library` |
| `domain` | `escapy-kmp-library` |
| `data` | `escapy-kmp-library` |

Une configuration qui se répète dans plusieurs modules va dans un plugin de convention plutôt que
d'être copiée. Les fonctions `catalogVersion` et `catalogLibrary` (`EscapyCatalog.kt`) y lisent le
catalogue, dont les accesseurs typés n'existent pas dans `buildSrc`.

### Configuration d'un module KMP

- Cibles : `android`, `iosArm64()` (iPhone) et `iosSimulatorArm64()` (simulateur sur Mac Apple
  Silicon). Pas d'`iosX64()` : les Mac Intel ne sont pas une cible de développement.
- `minSdk` (26) et `compileSdk` (37) viennent du catalogue.
- Une dépendance disponible sur toutes les plateformes se déclare dans `commonMain`, les autres dans
  le source set de leur plateforme (`androidMain`, `iosMain`).
- Les tests hôtes se déclarent dans le module (`withHostTest { }`) : AGP n'accepte qu'un seul appel,
  un plugin de convention ne peut pas le faire à sa place.
- Les modules Compose déclarent le package de leur classe `Res`
  (`compose.resources { packageOfResClass = "..." }` : `fr.skyle.escapy.resources`,
  `fr.skyle.escapy.designsystem.resources`), qui reste `internal` au module.
- Le fichier de stabilité partagé, `compose-stability.conf` à la racine, est branché par
  `escapy-compose-library` (`composeCompiler { stabilityConfigurationFiles.add(...) }`).

### Android (`androidApp`)

- `applicationId` : `fr.skyle.escapy` ; la variante debug ajoute `.debug` et le suffixe de version
  `-debug`. `targetSdk` 37.
- La version (`APP_VERSION_NAME`, `versionName`) est déclarée dans `androidApp/build.gradle.kts`,
  et se change par une pull request. `versionCode` en découle, le même à chaque build : majeure ×
  10 000 + mineure × 100 + correctif, `2.0` donnant 20000, `2.1.3` 20103. iOS suit cette version.
- L'app est en portrait, sombre seulement : `MainActivity` pose des barres système transparentes à
  icônes claires (`enableEdgeToEdge`), et l'écran de démarrage (`core-splashscreen`,
  `Theme.Escapy.Starting`, `installSplashScreen()`) montre l'icône sur le fond de l'app.
- La release est minifiée (`isMinifyEnabled`, `isShrinkResources`). `proguard-rules.pro` n'a
  aucune règle : une release minifiée a été vérifiée contre Firebase (Auth, Firestore, Functions,
  Storage) avec kotlinx-serialization ([ADR-0003](../adr/0003-firebase-en-kotlin-commun-avec-gitlive.md)).
  Toute classe instanciée par réflexion s'y ajoute, avec la raison. Aucun code ne s'appuie sur un
  nom de classe, obfusqué en release (voir [02_CONVENTIONS.md](./02_CONVENTIONS.md)).

### Le sous-module privé et le build sans lui

`private/` est un sous-module privé : il porte les clés de signature et les fichiers Firebase. Son
contenu n'est jamais affiché ni décrit (le dépôt est public), et il n'est modifié qu'à la demande de
l'utilisateur.

Avec le sous-module :

- la debug **et** la release sont signées avec ses clés. **La clé API Android du projet Firebase
  n'accepte que les apps signées avec les clés du sous-module** : une debug signée avec la clé debug
  par défaut de la machine est refusée par Firebase. Les builds debug locaux doivent donc être signés
  avec le keystore debug du sous-module, ce que le build fait seul quand `private/` est là ;
- `google-services.json` est copié depuis le sous-module dans `androidApp/` (tâche
  `clonePrivateFiles`, après `preBuild`), où il est ignoré par git, et le plugin Google Services
  s'applique : Firebase démarre avec l'app. Le plugin écrit aussi la ressource
  `default_web_client_id`, le client web de la connexion Google, une fois le fournisseur Google
  activé : `shared` la cherche par son nom, et `androidApp/src/main/res/raw/keep.xml` la garde de la
  réduction des ressources de la release ;
- le plugin Crashlytics s'applique aussi : **un `assembleRelease` local envoie le mapping de R8 au
  vrai projet** (`uploadCrashlyticsMappingFileRelease`), pour que Crashlytics lise ses crashs. Pour
  vérifier qu'une release se construit sans rien envoyer : `-x uploadCrashlyticsMappingFileRelease`.
  Seule la release collecte (`crashlyticsCollectionEnabled`, une valeur du manifest par type de
  build) : la debug tourne sur le vrai projet, émulateurs ou non ;
- sur iOS, une phase de build copie `GoogleService-Info.plist` dans l'app, et une autre ajoute son
  `REVERSED_CLIENT_ID` comme schéma d'URL, pour la connexion Google (voir
  [iosApp/CLAUDE.md](../../iosApp/CLAUDE.md)).

Sans le sous-module (un fork, la CI) :

- le debug est signé avec la clé Android par défaut, la release n'est pas signée ;
- Google Services et Crashlytics ne s'appliquent pas, aucun fichier Firebase n'est copié :
  **Firebase est absent**, le bouton Google n'est pas affiché, et l'app démarre déconnectée.
  `FirebaseProvider` (`data`) le constate, et `SessionRepository` rend `SignedOut` sans appeler
  Firebase ;
- le build se configure, se teste et produit les deux apps quand même.

### iOS (`iosApp`)

- `shared` produit un framework **statique** nommé `Shared` pour `iosArm64` et `iosSimulatorArm64` :
  Firebase est lié une fois, par l'app.
- Le projet Xcode le construit et l'intègre par une phase de build qui lance
  `./gradlew :shared:embedAndSignAppleFrameworkForXcode`.
- Le projet Xcode est généré par XcodeGen depuis `iosApp/project.yml`, seul fichier à éditer. Le
  projet généré est commité.
- Firebase iOS arrive par le paquet de liaison SwiftPM généré par le plugin Kotlin
  (`iosApp/KotlinMultiplatformLinkedPackage`), commité et régénéré après tout changement de module
  GitLive. Le détail, la commande et ses pièges sont dans [iosApp/CLAUDE.md](../../iosApp/CLAUDE.md).
- Bundle ID `fr.skyle.escapy`, cible minimale iOS 18.5, iPhone en portrait. Aucune équipe Apple
  n'est commitée : elle se déclare dans `iosApp/Configuration/Local.xcconfig`, ignoré par git.

### Intégration continue

GitHub Actions, `.github/workflows/ci.yml` : à chaque pull request, à chaque push sur `develop` et
`main`, et à la main. Un nouveau push sur une pull request arrête le passage précédent. Deux jobs.

Le job `backend`, sur Ubuntu (Node 24, Java 17 pour l'émulateur Firestore) : `npm ci`,
`npm run typecheck`, puis `npm test` dans `firebase/functions`, qui teste les fonctions et les règles
sur les émulateurs Firebase, projet `demo-escapy` (voir [firebase/CLAUDE.md](../../firebase/CLAUDE.md)).

Le job des apps, sur un runner `macos-26` (le Xcode du projet, le SDK Android), Java 17 :

1. `:data:allTests`, `:domain:allTests`, `:designSystem:allTests`, `:shared:allTests` (JVM et
   simulateur iOS) et
   `:androidApp:assembleDebug` ;
2. le paquet de liaison SwiftPM régénéré (`:shared:integrateLinkagePackage`), puis
   `git diff --exit-code` : un module GitLive ajouté ou retiré sans régénérer le paquet fait échouer
   la CI ;
3. l'app iOS : `xcodebuild build` sur le simulateur iPhone 17, sans signature
   (`CODE_SIGNING_ALLOWED=NO`) ;
4. en cas d'échec, les rapports de tests sont gardés.

- Les paquets Swift (le SDK Firebase iOS et ses dépendances) sont mis en cache, d'après les deux
  `Package.resolved`.
- La CI ne clone pas le sous-module privé, qu'un fork n'atteint pas : elle construit sans lui (voir
  ci-dessus). Aucun secret n'y est lu.
- Une pull request n'est fusionnée qu'une fois la CI verte.
- Le site public vit sur la branche `gh-pages`, que GitHub Pages publie telle quelle, sans workflow.

### Publication (fastlane)

- [fastlane](https://fastlane.tools) construit et publie l'app Android, par des lanes
  (`fastlane/Fastfile`) lancées par des workflows manuels de l'onglet Actions, depuis `main`. iOS
  viendra avec le compte Apple Developer (voir la [feuille de route](../ROADMAP.md)).

| Workflow | Lane | Ce qu'elle fait |
|---|---|---|
| Distribute Android | `android distribute` | L'app signée, release ou debug, aux testeurs de Firebase App Distribution (groupes par leur alias, `testers` par défaut ; notes de version) |
| Release and Publish Android | `android release_and_publish` | Le bundle signé et la fiche au Play Store (piste et état au choix, `internal` par défaut), puis le bundle et l'APK dans la release GitHub `vX.Y` |
| Update Store Listing Android | `android store_listing` | La fiche du Play Store seule, sans nouveau build |
| Promote Android | `android promote` | La release de la version, d'une piste à une autre (interne vers production par défaut), à tous ou à une part des utilisateurs, sans nouveau build |

- **La fiche du Play Store est dans le dépôt** : `fastlane/metadata/android/<langue>` (titre,
  descriptions, notes « Nouveautés » par `versionCode`, `changelogs/20001.txt`), en douze langues ;
  l'icône 512 px, l'image de présentation et les captures sont dans `en-US/images` (et des captures
  françaises dans `fr-FR/images`), que le Play Store montre aux autres langues. Chaque publication
  l'envoie avec l'app ; elle se change par une pull request. Les notes d'une release GitHub sont
  `fastlane/release_notes/X.Y.md` ; celles des testeurs, `fastlane/release_notes/X.Y-testers.txt`, en
  français, prises quand le workflow n'en donne pas.
- **Une version suit toujours le même chemin** : Distribute Android l'envoie d'abord, en release, aux
  testeurs de Firebase App Distribution ; une fois essayée là, Release and Publish la publie en test
  interne, jamais avant ; puis Promote la passe en production, sans rien reconstruire : ce qui sort
  est ce qui a été testé.
- **La toute première version d'une app** ne passe pas par l'API du Play Store : son premier bundle
  s'envoie à la main dans la Play Console (Test interne > Créer une release), après la création de la
  fiche. Les workflows prennent le relais ensuite ; la version suivante monte `APP_VERSION_NAME`, car
  le Play Store refuse un `versionCode` déjà envoyé. Les produits du premium ne se créent dans la Play
  Console (Monétiser avec Play) qu'une fois envoyé un bundle qui déclare la permission
  `com.android.vending.BILLING` ; la console demande aussi une bibliothèque Play Billing récente (8 ou
  plus), sans quoi elle lit une facturation AIDL ancienne. RevenueCat, dans `data/androidMain`, apporte
  les deux.
- **La clé publique de RevenueCat** (`REVENUECAT_KEY`, faite pour être dans l'app) n'est donnée qu'au
  build release, par `buildConfigField`, puis à `startEscapyKoin(purchasesKey = …)`. Un build debug
  (`fr.skyle.escapy.debug`, sans produit dans le store) n'en a pas : il ne vend rien et n'atteint
  jamais RevenueCat, émulateurs compris, où il ferait des clients RevenueCat de comptes de test.
  L'achat ne s'essaie donc qu'avec un build release de `fr.skyle.escapy`, sur un téléphone dont le
  compte Google est testeur de licence dans la Play Console.
- **Les produits du premium** (ADR-0007) se créent par `scripts/play_products.py`, avec la clé du
  compte de service des workflows : `premium` (offres de base `monthly` et `yearly`) et `event_pass`
  (offre prépayée `week`), leurs textes et leurs prix y sont écrits. `convert` montre les prix sans
  rien écrire, `create` crée les abonnements en brouillon, `activate` les met en vente, `list` dit
  leur état. Google convertit depuis un prix hors taxes et ajoute la taxe de chaque pays : le script
  part du prix français hors TVA, et chaque pays qui paie en euros reçoit le prix TTC de l'ADR.
- Les appels de monétisation (prix, abonnements) ont été refusés au compte de service (403), quels
  que soient ses droits sur l'app et sur le compte, alors qu'il publiait sans peine. Ils sont passés
  avec le rôle admin, donné le temps de l'opération par le propriétaire du compte, puis retiré.
- **Le catalogue RevenueCat** se remplit par `scripts/revenuecat_catalog.py`, une fois les produits
  créés sur Google Play : les trois produits rattachés à l'app Play Store, l'entitlement `premium` qui
  les porte tous, et l'offering courante `default` que l'app affiche, avec ses packages `$rc_monthly`,
  `$rc_annual` et `event_pass`. `show` dit ce que le catalogue contient sans rien écrire, `apply` crée
  ce qui manque ; relancé, il ne crée rien deux fois. Il lui faut une clé secrète v2 du projet
  (Project configuration : apps en lecture ; products, entitlements, offerings et packages en
  écriture), lue depuis un fichier, jamais commitée, supprimée une fois le catalogue fait.
- La release GitHub porte les fichiers mêmes envoyés au store : créée sur le commit publié, ou
  complétée si elle existe (`gh`).
- Les secrets des workflows (Settings > Secrets and variables > Actions) :
  - `PRIVATE_SUBMODULE_SSH_KEY` : la clé de déploiement, en lecture seule, du dépôt privé (les clés
    de signature et les fichiers Firebase) ;
  - `PLAY_SERVICE_ACCOUNT_JSON` : un compte de service de Google Cloud, invité dans la Play Console
    (Utilisateurs et autorisations) avec le droit de publier, l'API « Google Play Android Developer »
    activée dans son projet ;
  - `FIREBASE_SERVICE_ACCOUNT_JSON` : un compte de service du projet Firebase avec le rôle
    « Administrateur Firebase App Distribution ». Le groupe de testeurs (`testers`) se crée dans la
    console Firebase, App Distribution.
- Les fichiers de compte de service sont écrits dans le dossier temporaire du runner, jamais dans le
  dépôt. Une release construite par un workflow envoie son mapping R8 à Crashlytics, comme un
  `assembleRelease` local.
- En local : Ruby récente (`brew install ruby`), puis `bundle install` (les gems vont dans
  `vendor/bundle`, ignoré par git) et `bundle exec fastlane android <lane>`.
- Un workflow lancé à la main n'apparaît dans l'onglet Actions qu'une fois sur la branche par défaut,
  `main`.

### Commandes utiles

```bash
./gradlew :domain:allTests                       # tests d'un module (JVM et simulateur iOS)
./gradlew :androidApp:assembleDebug              # app Android
./gradlew :androidApp:assembleRelease            # release minifiée (signée seulement avec private/)
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64   # vérifie que le framework iOS compile
```
