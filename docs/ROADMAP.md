# Feuille de route — Escapy v2 (KMP/CMP)

Point de départ (2026-11-24) : l'ancienne app, Android seulement, sert de référence fonctionnelle. Son code, travail en cours compris, est gardé
sur la branche `legacy/android`. Chaque lot qui reprend une de ses fonctionnalités la **reconçoit**
selon les règles de ce dépôt (serveur source de vérité, exceptions typées, UI commune) : on ne porte
pas son code.

Chaque lot est livré par une pull request vers `develop` (voir la section Git de `CLAUDE.md`). Un
élément se coche dans le commit qui le termine.

## Parité avec l'ancienne app (minimum)

### Compte et profil (lot 5)

- [x] Connexion par e-mail et mot de passe, inscription
- [x] Jouer en invité, sans compte, puis lier un compte à cet invité
- [x] Profil : pseudo, avatar (les 50 avatars, en Compose Resources)
- [x] Changer d'e-mail, changer de mot de passe
- [x] Supprimer son compte
- [x] À propos

### Parties (lot 6)

- [x] Créer une partie : titre et durée
- [x] Rejoindre une partie par QR code
- [ ] La partie en cours, vue par ses joueurs (l'écran n'était pas terminé)

## Nouveautés

- [ ] L'app sur iOS, avec les mêmes écrans
- [ ] Rejoindre par un code de partie à 6 caractères ou par un lien, en plus du QR code
- [x] Salle d'attente : les joueurs arrivent, le maître du jeu en exclut, lance la partie ; un
      joueur quitte
- [x] Minuteur tenu par le serveur, le même chez tous : pause, reprise, ajout de temps
- [x] Chat écrit entre le maître du jeu et les joueurs
- [x] Écran d'histoire d'intro, au lancement, tiré du scénario (lot 10a)
- [x] Missions « code » et « mot ou phrase », avec leurs déclencheurs : manuel, dès le début, après
      une autre mission, mot ou phrase écrit dans le chat (voir
      [Produit/02_MISSIONS.md](./Produit/02_MISSIONS.md))
- [x] Missions par QR code, imprimé et caché par le maître du jeu : un code résout une mission, un
      autre en débloque une (lot 12a)
- [ ] Indices envoyés à tout moment : texte et image (v1), audio (v1.1) ; le texte est fait (lot 9a)
- [x] Fin de partie : victoire, défaite ou fin manuelle, et son récapitulatif
- [x] Scénarios : une partie préparée et réutilisable, gardée un temps limité (48 h après sa dernière
      modification) ; les indices préparés suivent (lot 10b)
- Plus tard (v1.1 et v2) : notifications push, journal complet côté maître du jeu, indices liés aux
  missions, nouveaux types de mission, mode écran partagé, historique, premium. Le détail est dans
  [Produit/01_VISION_ET_VOCABULAIRE.md](./Produit/01_VISION_ET_VOCABULAIRE.md).
- [ ] Premium, payé par le maître du jeu, l'app restant entièrement gratuite : plus de scénarios
      gardés sans expiration, ses propres sons, plusieurs parties à la fois ; le compte gratuit garde
      2 scénarios et 1 partie à la fois ([ADR-0007](./adr/0007-un-premium-qui-finance-le-confort.md))

## Lots techniques

Dans l'ordre. Chaque lot laisse l'app compilable sur les deux plateformes.

0. **Point de départ**
   - [x] Le travail en cours de l'ancienne app sauvé sur `legacy/android`
   - [x] `develop` créée depuis `main`
1. **Spike Firebase KMP**, dans un projet jetable hors du dépôt
   - [x] Connexion anonyme, appel d'une callable (requête et réponse `@Serializable`), écriture et
         écoute Firestore, chaîne « callable → écriture → listener », sur un émulateur Android et le
         simulateur iOS, contre l'émulateur Firebase puis le vrai projet
   - [x] Horodatage serveur, Storage (envoi, URL, lecture, suppression), build Android release
         minifié par R8 sans règle, build iOS pour appareil (`iosArm64`) qui compile
   - [x] Mesures de latence (voir [ADR-0003](./adr/0003-firebase-en-kotlin-commun-avec-gitlive.md))
   - [x] Base `(default)` en Firestore natif à `europe-west1`, projet au forfait Blaze ; Firestore et
         Storage refusent tout accès client en attendant les règles du lot 3
   - [x] Décisions : GitLive ([ADR-0003](./adr/0003-firebase-en-kotlin-commun-avec-gitlive.md)),
         Firestore et serveur source de vérité
         ([ADR-0004](./adr/0004-firestore-et-le-serveur-source-de-verite.md))
   - Non vérifié : un vrai iPhone, un vrai téléphone Android en 4G, Crashlytics.
2. **Fondation**
   - [x] Modules `androidApp`, `shared`, `designSystem`, `domain`, `data` ; plugins de convention
         `escapy-kmp-library` et `escapy-compose-library` dans `buildSrc` ; catalogue de versions
   - [x] Koin (un module par couche, `sharedModule` démarré par les hôtes), Kermit pour les logs
   - [x] Firebase par GitLive dans `data` ; `SessionRepository`, `WatchSessionUseCase` et
         `MainViewModel`, avec leurs tests, sur la JVM et le simulateur iOS
   - [x] Navigation 3 multiplateforme, racine du back stack pilotée par la session : `Route.Welcome`
         sans session, `Route.Home` avec ; les deux écrans ne sont que des emplacements
   - [x] Design system provisoire : `ESTheme` (palette sombre et ambre, Exo 2 à ses bons poids),
         `ESText`, `ESScreenStructure` ; `compose-stability.conf`
   - [x] Hôte Android : écran de démarrage, barres système claires sur fond sombre, portrait
   - [x] Hôte iOS : projet XcodeGen, phase de build du framework `Shared`, paquet de liaison SwiftPM
         qui apporte Firebase, démarrage de Firebase seulement avec son fichier
   - [x] Build sans `private/` (fork, CI) : l'app démarre déconnectée
   - [x] CI GitHub Actions : tests JVM et simulateur iOS, app Android, paquet de liaison à jour, app
         iOS, à chaque pull request
   - [x] `CLAUDE.md`, `iosApp/CLAUDE.md` et `docs/`, exclus du site public
3. **Backend socle**
   - [x] Dossier `firebase/` dans le dépôt : `firebase.json`, `firestore.rules`, `storage.rules`,
         `firestore.indexes.json`, `functions/` (TypeScript, Cloud Functions v2 à `europe-west1`)
   - [x] Règles versionnées et testées sur l'émulateur (`@firebase/rules-unit-testing`) : profil lu
         par son propriétaire seulement, tout le reste refusé, Storage fermé
   - [x] Émulateur Firebase sur le projet de démonstration `demo-escapy`, et `scripts/emulators.sh`
         (ports, `adb reverse` pour Android)
   - [x] `ensureProfile` (idempotente, sans risque en double appel), `updateProfile` (pseudo et
         avatar validés côté serveur), `deleteAccount` (données puis compte, connexion récente pour
         un membre) ; contrat d'erreur `details.reason`
         ([ADR-0005](./adr/0005-le-contrat-des-callables.md)). Pas d'e-mail dans le profil, donc rien
         à synchroniser
   - [x] Tests des fonctions et des règles sur l'émulateur, dans un job `backend` de la CI
   - [x] `firebase/CLAUDE.md`, `docs/Backend/README.md`, comportement du TTL vérifié dans la
         documentation Firebase
   - [x] Déployé sur le vrai projet le 2026-11-24 : règles Firestore et Storage, index, les trois
         fonctions ; l'ancienne fonction `finalizeEmailUpdate` supprimée
   - [ ] Emplacement du bucket Storage par défaut, consigné dans
         [ADR-0004](./adr/0004-firestore-et-le-serveur-source-de-verite.md)
4. **Design system v2**
   - [x] Tokens propres, sans `MaterialTheme` : `ESColors` (surfaces sur quatre niveaux, contours,
         textes sur trois niveaux, ambre, erreur, succès, états désactivés), `ESTypography` (Exo 2,
         sept styles), `ESShapes` (12, 20 et 28 dp), `ESSpacing` (échelle de 4 dp) ; contrastes WCAG
         AA vérifiés par un test
   - [x] Les composants dont les écrans du compte (lot 5) ont besoin : `ESButton` (chargement qui
         ignore le toucher et garde la largeur), `ESIconButton` (`contentDescription` obligatoire),
         `ESTextField` (erreur lue par le lecteur d'écran, remplissage automatique, mot de passe à
         afficher, focus visible), `ESTopAppBar`, `ESScreenStructure`, `ESSnackbarState`, `ESDialog`,
         `ESCard`, `ESDivider`, `ESProgressIndicator`, `ESText` ; variantes dans des
         `<Composant>Defaults`
   - [x] Icônes Material Symbols Rounded des composants (retour, afficher et masquer le mot de passe)
   - [x] Icône de l'app iOS et écran de démarrage iOS (le trou de serrure de l'icône Android) ; fond
         de démarrage Android aligné sur le nouveau fond
   - [x] Catalogue des composants, ouvert par un build debug seulement ; tests des composants en
         Compose (`runComposeUiTest`), sur la JVM et le simulateur iOS
   - Vérifié sur un émulateur Android (API 31, police à 2×) et le simulateur iOS 26.2. Non vérifié :
     le remplissage automatique par un gestionnaire de mots de passe, sur les deux plateformes.
5. **Compte et profil**, reconçus, en trois pull requests :
   - 5a, **entrer dans l'app** :
     - [x] Bienvenue, connexion, inscription (règles du mot de passe affichées une à une, lues par le
           lecteur d'écran), invité, mot de passe oublié (sans dire si l'adresse a un compte)
     - [x] Profil lu dans le cache de Firestore ; `ensureProfile` appelée seulement s'il manque, une
           fois ; écran « Profil indisponible » (réessayer, se déconnecter)
     - [x] Erreurs de Firebase traduites en exceptions typées, les mêmes sur Android et iOS (vérifié
           en provoquant chaque erreur sur les deux) ; mauvais mot de passe et e-mail inconnu
           confondus volontairement
     - [x] Déconnexion depuis l'accueil, provisoire jusqu'à l'écran du profil ; un invité confirme
     - [x] Build debug branché sur les émulateurs Firebase à la demande, dans une app Firebase à part
           (projet `demo-escapy`), avec ou sans `private/`
     - Vérifié de bout en bout contre les émulateurs sur le simulateur iOS et un émulateur Android
       (API 31) ; Firebase démarre sur Android avec le vrai projet. Non vérifié : un vrai appareil, le
       remplissage automatique par un gestionnaire de mots de passe.
   - 5b, **le profil** :
     - [x] Écran du profil, ouvert depuis l'accueil : pseudo, e-mail d'un membre, carte qui invite un
           invité à lier un e-mail ; les 50 avatars en Compose Resources, avec un test qui les dessine
           tous
     - [x] Pseudo et avatar modifiés par `updateProfile`, le profil suivi en direct
     - [x] Lier un compte invité à un e-mail (avec l'e-mail de vérification) : le profil passe en
           membre sans rien perdre
     - [x] Changer d'e-mail (lien envoyé à la nouvelle adresse, l'e-mail change une fois le lien
           ouvert) et de mot de passe, après le mot de passe actuel, dont l'erreur dit « mot de passe
           incorrect »
     - [x] Supprimer son compte, après le mot de passe pour un membre et une confirmation ; à propos
           (version, code source, politique de confidentialité)
     - [x] **La déconnexion d'un invité supprime son compte** (`deleteAccount`) : sinon il resterait
           sur le serveur, sans personne pour s'y reconnecter
     - [x] Un profil supprimé n'est jamais recréé : `MainViewModel` n'appelle plus `ensureProfile`
           pour un profil disparu après sa lecture, et `ensureProfile` refuse un compte supprimé, dont
           le jeton reste valable jusqu'à une heure (le bug : le profil revenait juste après la
           suppression)
     - Vérifié de bout en bout contre les émulateurs sur le simulateur iOS 26.2 et un émulateur
       Android (API 37), chaque écran sur au moins une plateforme, la suppression sur les deux. Après
       un changement d'e-mail, Firebase révoque les sessions : l'app garde l'ancien e-mail affiché
       jusqu'au prochain rafraîchissement du jeton, puis se déconnecte. Le refus d'un compte supprimé
       par `ensureProfile` est déployé sur le vrai projet le 2026-11-25 ; `updateProfile`, qui laisse
       un champ `null` tel quel, ne l'est pas (l'app n'envoie jamais `null`).
   - 5c, **la connexion Google** :
     - [x] « Continuer avec Google » sur l'accueil, qui connecte ou crée le compte ; un e-mail déjà
           inscrit avec un mot de passe le dit
     - [x] Lier un invité à Google, en plus de l'e-mail ; un compte Google qui a déjà un compte le dit
     - [x] Un membre Google seulement : ni changement d'e-mail ni de mot de passe, la suppression
           confirmée par Google (un autre compte Google est refusé)
     - [x] Les jetons obtenus nativement dans la Route (`rememberGoogleSignInLauncher`) : Credential
           Manager sur Android, GoogleSignIn importé dans `iosMain` par SwiftPM sur iOS, qui donne
           aussi le jeton d'accès qu'y exige Firebase ; le bouton
           masqué sans la configuration Google (fork, CI), et aucun identifiant dans le dépôt
     - [x] Fournisseur Google activé dans la console, empreintes des clés Android déclarées, fichiers
           Firebase de `private/` mis à jour
     - [x] Vérifié de bout en bout contre les émulateurs, sur le simulateur iOS 27.2 et un émulateur
           Android (API 36) : connexion, profil, liaison d'un invité et suppression sur les deux ; un
           compte Google déjà pris, sur iOS. Le refus d'un autre compte Google à la suppression n'est
           couvert que par les tests
6. **Parties**, en trois pull requests :
   - 6a, **créer, rejoindre par code, salle d'attente** :
     - [x] `createGame`, `joinGame`, `leaveGame`, `kickPlayer`, `cancelGame` : code de 6 caractères
           sans caractère ambigu, dans un index d'unicité illisible ; maximum de 2 à 20 joueurs ou
           aucun (20 au plus) ; 5 parties menées à la fois ; 10 codes inconnus en 10 minutes
           bloquent un utilisateur ; un joueur exclu ne revient plus
     - [x] `deleteStaleGames` supprime les parties encore en attente 24 h après leur création ; la
           suppression du compte (et la déconnexion d'un invité) supprime les parties qu'on mène et
           fait quitter les autres ; `updateProfile` recopie le nom et l'avatar dans ses parties
     - [x] Règles et index : une partie et ses joueurs lus par ses membres seulement, une partie
           supprimée lue absente, la liste des parties de chacun (`users/{uid}/games`) tenue par
           les fonctions ; testés sur l'émulateur (qui n'exige pas les index)
     - [x] Accueil : rejoindre par le code, créer une partie, mes parties en direct ; créer (titre,
           durée de 15 min à 3 h par pas de 5, maximum de joueurs) ; salle d'attente (code, maître
           du jeu, joueurs en direct, exclure, quitter, annuler, la fin dite au joueur)
     - [x] `ESStepper` et le type `CODE` d'`ESTextField` dans le design system
     - [x] Vérifié de bout en bout contre les émulateurs, le maître du jeu sur le simulateur iOS 27.2
           et le joueur sur un émulateur Android (API 36) : créer, rejoindre par le code (tapé en
           minuscules), un code inconnu, les joueurs en direct, exclure (le joueur le voit, son code
           est refusé), quitter, annuler (le joueur le voit), la liste de l'accueil à jour ; puis le
           joueur sur iOS, face à un maître du jeu joué par un script : exclu, partie annulée,
           quitter, le champ du code et un code inconnu. Non
           vérifiés à la main, couverts par les tests : une partie pleine, la limite des codes
           essayés, la suppression du compte et le nettoyage des parties abandonnées
     - Lancer la partie arrive au lot 7, avec le minuteur. Aucune fonction n'a d'instance chaude
       (`minInstances`) : créer ou rejoindre se fait avant de jouer ; la décision et son coût
       viennent avec les fonctions de la partie en cours.
   - 6b, **le QR code** : affiché par le maître du jeu, scanné dans l'app (caméra sur Android et
     iOS).
     - [x] Le QR code de la partie dans la salle d'attente (qrose) ; il porte le code de la partie,
           et sa lecture accepte déjà un lien dont le dernier segment est un code (`JoinCodeQr`)
     - [x] Écran de scan, ouvert depuis l'accueil : permission caméra (demandée, refusée, refusée
           pour de bon avec les réglages), aperçu, rejoindre la partie lue et ouvrir sa salle
           d'attente ; CameraX et ML Kit (modèle embarqué) sur Android, AVFoundation sur iOS
     - [x] Un QR code étranger n'est jamais envoyé au serveur ; un code refusé ne l'est plus tant que
           l'écran reste ouvert (les codes inconnus comptent dans la limite de 10 en 10 minutes) ;
           une erreur réseau se retente après 5 s
     - [x] Caméra simulée pour les builds debug (simulateur iOS, émulateur Android)
     - [x] Vérifié contre les émulateurs, sur le simulateur iOS 27.2 et un émulateur Android
           (API 36), par la caméra simulée : rejoindre par le QR code, un QR code étranger, un code
           inconnu (un seul appel au serveur) ; le QR code affiché décodé sur les deux ; la
           permission refusée deux fois puis donnée par les réglages, et l'aperçu de la caméra
           émulée, sur Android ; sur iOS, le message d'un appareil sans caméra (le simulateur) ; la
           variante release construite (R8)
     - [ ] À vérifier sur un appareil : la lecture d'un vrai QR code sur Android, et sur iOS tout le
           chemin de la caméra (session, aperçu, lecture), que le simulateur ne peut pas exécuter
   - 6c, **les liens qui ouvrent l'app** (App Links, liens universels) : demande un domaine, et sur
     iOS un compte Apple payant (Associated Domains). Reporté en v1.1 (décidé le 2026-11-30).
     Décidé le 2026-12-01 : le domaine est celui de Firebase Hosting du projet (gratuit, changeable
     plus tard pour un vrai domaine) ; un lien `https://…/join/<code>` ouvre l'app et rejoint la
     partie ; sur iPhone, en attendant le compte Apple, il ouvre une page qui propose « Ouvrir
     Escapy » (schéma `escapy://`) ; le maître du jeu partage le lien depuis la salle d'attente, le QR
     code de la partie le porte, et sans l'app la page montre le code et mène au store.
     - [x] 6c-1, **le site des liens** (2026-12-01) : Firebase Hosting sert la page d'un lien de
           partie (`/join/<code>`, en douze langues : le code, « Ouvrir dans Escapy », l'installation)
           et le fichier de vérification des App Links, fait depuis `private/` et jamais commité. Le
           lien vers Google Play ne mène à rien tant que l'app n'y est pas. Vérifié sur l'émulateur
           Hosting (fichiers, réécriture, redirection de la racine, en-têtes) et dans un navigateur
           (lien valide, code en minuscules, lien invalide)
     - [x] 6c-2, **l'app ouvre les liens, les partage, et le QR code les porte** (2026-12-02) : un lien
           reçu, connecté ou après la connexion, ramène à l'accueil qui rejoint sa partie (le maître du
           jeu retrouve la sienne) ; App Links vérifiés sur Android, schéma `escapy://` sur les deux ;
           « Partager le lien » dans la salle d'attente ; le QR code porte le lien. Vérifié sur
           l'émulateur Android (le domaine vérifié pour la version debug, un lien `https` ouvert sans
           navigateur dans l'app déjà ouverte, le schéma à froid et déconnecté, le partage, le QR code
           affiché décodé, le scanner de l'app, le lien de sa propre partie) et le simulateur iOS (le
           schéma à froid et déconnecté, à chaud depuis une autre partie, la feuille de partage), contre
           les émulateurs Firebase et le site déployé. Les liens universels iOS attendent le compte
           Apple payant
7. **Partie en cours**, en deux pull requests :
   - 7a, **lancer, minuteur, fin** : le maître du jeu lance la partie ; minuteur tenu par le serveur
     (pause, reprise, ajout de temps), affiché d'après l'écart estimé entre l'horloge de l'appareil
     et celle du serveur (voir [Common/02_CONVENTIONS.md](./Common/02_CONVENTIONS.md)) ; écran de
     jeu du maître du jeu et des joueurs ; fin manuelle ou temps écoulé, avec son récapitulatif. La
     victoire arrive avec les missions (lot 8).
     - [x] `startGame`, `pauseGame`, `resumeGame`, `addTime`, `endGame`, `expireGame`,
           `getServerTime` : le minuteur tenu par le serveur (`endsAt` en cours, `remainingMs` en
           pause) ; une partie dont l'heure de fin est passée est terminée pour toute fonction ; un
           temps ajouté renvoyé n'est pas compté deux fois ; le temps joué, pauses à part, gardé à la
           fin. Une partie se lance même sans joueur
     - [x] Les parties terminées ne comptent plus dans les 5 menées à la fois ; les parties lancées
           sans changement depuis 24 h sont supprimées ; index composés déclarés
     - [x] L'écart avec l'horloge du serveur estimé en trois allers-retours (le plus court gardé),
           à l'ouverture de l'écran et à chaque retour au premier plan ; le temps recalculé depuis
           l'horloge à chaque tic, tant que l'écran l'affiche ; à zéro, le serveur décide, un seul
           appel à la fois
     - [x] Salle d'attente : « Lancer la partie », puis l'écran de jeu pour tous ; écran de jeu
           (minuteur, pause, reprise, temps ajouté, fin, exclure, quitter) ; récapitulatif (temps
           joué, temps ajouté, supprimer ou quitter) ; l'état des parties sur l'accueil
     - [x] Le style `display` (chiffres de même largeur) et le contenu d'un `ESDialog` dans le
           design system
     - [x] Vérifié contre les émulateurs sur le simulateur iOS 27.2, le maître du jeu dans l'app face à
           un joueur joué par un script, puis le joueur dans l'app face à un maître du jeu joué par un
           script : lancer (la salle d'attente laisse place au jeu), pause, reprise, temps ajouté, le
           minuteur égal au serveur à la seconde près, temps écoulé (un seul appel au serveur), fin par
           le maître du jeu, récapitulatif, suppression, l'état sur l'accueil, un code d'une partie
           lancée refusé
     - [x] Puis sur un émulateur Android (API 36) seul, le joueur face à un maître du jeu joué par
           un script : lancer, temps écoulé, récapitulatif ; **l'écart d'horloge corrigé**, l'émulateur
           réglé 2 minutes en retard sur le Mac affichant le temps du serveur à la seconde près
   - 7b, **le chat** entre le maître du jeu et les joueurs.
     - [x] Règles : un membre écrit en son nom, avec le pseudo et l'avatar de son profil, à l'heure
           du serveur, partie en cours ou en pause avant son heure de fin ; 500 unités UTF-16 au plus,
           pas que des espaces ; ni modification ni suppression ; lecture par les membres ; testées
           (autre utilisateur, déconnecté, exclu, auteur ou pseudo faux, champ en trop, heure de
           l'appareil, partie en attente, terminée, temps écoulé, emojis à la limite)
     - [x] App : les 200 derniers messages, un message affiché dès l'envoi à l'heure estimée du
           serveur ; le champ se vide sans attendre, un message refusé revient avec sa raison et fait
           demander au serveur si le temps est écoulé ; la discussion d'une partie terminée se lit
     - [x] Écran Discussion, ouvert par une carte de l'écran de jeu qui montre le dernier message ;
           type `MESSAGE` d'`ESTextField` (plusieurs lignes)
     - [x] Vérifié contre les émulateurs sur un émulateur Android (API 36), face à un maître du jeu
           joué par un script : le message du maître du jeu en direct sur la carte et dans la
           discussion, un message envoyé (accepté par les règles), un message après le temps écoulé
           refusé puis la discussion fermée, la discussion d'une partie terminée en lecture seule
     - [ ] Non vérifié sur iOS (le clavier et la liste qui suit le dernier message) : le simulateur a
           été éteint pour ne pas faire tourner les deux en même temps
     - L'heure des messages n'est pas affichée : elle demande kotlinx-datetime (fuseau de
       l'appareil), qui viendra avec un écran qui en a besoin.
8. **Missions**, en deux pull requests :
   - 8a, **les missions** : types code et texte, déclencheurs manuel, au lancement et après une autre
     mission ; les joueurs répondent, avec une limite de tentatives par minute et par mission ; le
     maître du jeu crée et modifie les missions en salle d'attente comme en jeu (une mission
     improvisée), les débloque et les valide ; les missions finales réussies font la victoire.
     - [x] `saveMission`, `deleteMission`, `unlockMission`, `validateMission`, `submitAnswer` : la
           définition et l'état d'une mission dans `masterMissions` (lu par le maître du jeu seul),
           ce qu'en voient les joueurs dans `missions`, créé au déblocage, sans réponse ; un
           déclencheur après une mission vérifié contre les cercles ; 30 missions par partie ; 10
           réponses par minute et par mission, tous joueurs confondus ; une réponse refusée en pause ;
           un code comparé comme une chaîne (les zéros de tête comptent), un texte sans casse,
           accents, ponctuation ni espaces en trop ; la victoire quand toutes les finales sont
           résolues, jamais par une modification ni une suppression
     - [x] Règles : `missions` lu par les membres, `masterMissions` par le maître du jeu seul,
           aucune écriture ; testées
     - [x] App : les missions sur l'écran de jeu (cadenas à molettes pour un code, champ pour un
           texte, « Vérifier »), et chez le maître du jeu en salle d'attente et en jeu (état, qui a
           résolu, débloquer, valider à la place des joueurs, ajouter) ; écran Mission (titre,
           énoncé, type, réponses, déclencheur, finale, suppression) ; `ESChoiceRow` et le type
           `DIGITS` d'`ESTextField` dans le design system
     - [x] Vérifié contre les émulateurs sur un émulateur Android (API 36) : le joueur face à un
           maître du jeu joué par un script (une mission au lancement seule visible, un mauvais code
           refusé, le bon code, la mission suivante débloquée, « LUMIERE » accepté pour « Lumière »,
           la victoire) ; puis le maître du jeu dans l'app face à un joueur joué par un script
           (deux missions créées dans l'éditeur, une rouverte et remplie, le cercle évité, lancer,
           débloquer, valider, la mission suivante débloquée, la victoire)
     - [ ] Non vérifié sur iOS (le cadenas à molettes, l'éditeur) : un seul simulateur ou émulateur
           tourne à la fois
   - 8b, **le chat et le journal** : le déclencheur par mot-clé du chat, et le journal des tentatives
     côté maître du jeu.
     - [x] `detectChatKeywords`, déclenchée par chaque message du chat : un mot-clé d'une mission
           verrouillée, écrit par un joueur pendant que la partie tourne, la débloque ; en mots
           entiers, sans casse ni accents, tout ce qui n'est ni lettre ni chiffre à part (« l'escalier »
           et « escalier… » contiennent « escalier », « importe » ne contient pas « porte ») ; ni le maître du jeu, ni un
           message écrit en pause (`runningSince`, l'heure de la dernière reprise) ; 1 à 10 mots-clés
           de 50 caractères par mission
     - [x] Le journal (`games/{g}/events`, lu par le maître du jeu seul) : chaque réponse (qui, le
           texte, juste ou fausse), chaque mission débloquée et pourquoi (au lancement, après une
           autre, à la main, par un mot-clé et qui l'a écrit), chaque validation ; à l'heure du
           serveur, une microseconde entre deux entrées d'une même transaction pour garder leur ordre
     - [x] App : « Quand un joueur l'écrit dans le chat » et ses mots-clés dans l'écran Mission ;
           écran Journal, ouvert par une carte de l'écran de jeu du maître du jeu (en jeu et au
           récapitulatif) qui montre la dernière entrée ; l'heure de chaque entrée, à l'heure de
           l'appareil (kotlinx-datetime)
     - [x] Vérifié contre les émulateurs sur un émulateur Android (API 36), en français : le maître
           du jeu dans l'app face à un joueur joué par un script (une mission à deux mots-clés créée,
           rouverte et changée, une autre supprimée ; « escalier » écrit en pause ne débloque rien
           (traité après la reprise, il reste sans effet : vérifié par les tests du backend), une
           réponse en pause refusée ; « peu importe » ne débloque
           rien, « Regardez sous l'Escalier ! » débloque ; la carte du journal en direct, une réponse
           fausse puis juste, la victoire, l'écran Journal avec ses heures) ; une mission ajoutée en
           jeu, aussitôt en cours ; puis le joueur dans l'app face à un maître du jeu joué par un
           script : le refus en pause et le refus de la onzième réponse de la minute, affichés
     - [ ] Non vérifié sur iOS (l'éditeur, le journal) : un seul simulateur ou émulateur tourne à la
           fois
9. **Indices**, en deux pull requests :
   - 9a, **les indices texte** : le maître du jeu en envoie pendant la partie (en cours ou en pause)
     et retire celui envoyé par erreur ; les joueurs les lisent sur l'écran de jeu et au
     récapitulatif, avertis par un bandeau, le son de notification et une vibration.
     - [x] `sendHint` (identifiant choisi par l'app : renvoyé, un indice n'est envoyé qu'une fois ;
           1 à 1 000 caractères ; 100 par partie, comptés par `hintCount`), `deleteHint` (même une
           fois la partie terminée, sans erreur une seconde fois) ; `games/{g}/hints` lu par les
           membres, aucune écriture ; testés
     - [x] App : la section Indices de l'écran de jeu et du récapitulatif, le dialogue d'envoi (son
           action désactivée tant que le texte est vide : `isConfirmEnabled` d'`ESDialog`), le retrait
           avec confirmation ; un joueur averti une fois des indices qu'il n'avait pas vus, jamais de
           ceux déjà là à l'ouverture ni d'un retrait, et le maître du jeu jamais ; `HintAlert` (son
           et vibration) par plateforme, dans `platformSharedModule`
     - [x] Vérifié contre les émulateurs sur un émulateur Android (API 36), en français : le maître du
           jeu dans l'app (le dialogue d'envoi au-dessus du clavier, son action désactivée à vide,
           l'indice listé avec son heure, le retrait confirmé, aucune alerte chez lui) ; le joueur dans
           l'app face à un maître du jeu joué par un script (l'indice en direct avec le bandeau et
           l'appel de l'alerte, prouvé par son log ; l'alerte aussi pendant la lecture du chat, le
           bandeau au retour ; rien au retrait ; rien à la réouverture de l'app pour un indice envoyé
           pendant qu'elle était fermée, qui est pourtant listé ; les indices au récapitulatif)
     - [ ] Non vérifié : le son et la vibration entendus et sentis sur un vrai téléphone ; iOS (la
           section, le dialogue, l'alerte)
   - 9b, **les indices image** : galerie et appareil photo, compression, envoi sur Storage avec sa
     progression, affichage, et les fichiers supprimés avec la partie (`recursiveDelete` ne touche
     pas Storage).
     - [x] `reserveHintImage` réserve l'identifiant d'un indice image, compté avec les indices de la
           partie (`pendingHintImages`, dans la partie depuis le lot 10b) ; les règles de Storage ne prennent que l'image d'un indice réservé
           et pas encore envoyé, une seule fois (jamais par-dessus une autre), un JPEG de 3 Mo au plus,
           du maître du jeu, et la font lire par les membres, en lisant la partie dans Firestore ;
           `sendHint` (`hasImage`) vérifie l'image dans Storage et consomme la réservation ;
           `deleteHint` retire l'image ; la suppression d'une partie retire `games/{id}/`, barre
           finale comprise (une partie dont l'identifiant commence pareil garde ses fichiers) ; testés
     - [x] App : Galerie (Photo Picker, `PHPickerViewController`) et Photo (appareil photo, avec sa
           permission ; masqué sans caméra) ; l'image redressée, réduite à 1 600 px de côté, encodée
           à nouveau en JPEG, sans le lieu ni la date de la photo ; l'aperçu et la progression
           dans le dialogue d'envoi, une légende facultative ; l'image dans l'indice, en plein écran au
           toucher, un nouvel essai si elle n'a pas pu être lue ; lue par `getData`, gardée en mémoire
     - [x] Vérifié contre les émulateurs sur un émulateur Android (API 36), en français : une photo de
           la galerie dont seule l'orientation EXIF la redresse, avec un lieu GPS, envoyée droite en
           960 × 1 600, sans aucune métadonnée ; une photo prise par l'appareil photo (permission
           demandée puis accordée) ; la progression, la légende ; chez un joueur, l'image en direct
           avec l'alerte, en plein écran au toucher ; une partie supprimée emporte ses images, l'autre
           garde les siennes. Puis sur le simulateur iOS 27.2 : la galerie (`PHPickerViewController`),
           l'aperçu, l'envoi, l'image droite en 960 × 1 600, sans lieu ni date
     - [ ] Non vérifié : l'appareil photo sur iOS ; un vrai téléphone ; les règles de Storage qui
           lisent Firestore sur le vrai projet (au premier déploiement)
     - Décision : l'identifiant réservé avant l'envoi de l'image borne ce qu'un maître du jeu peut
       mettre dans Storage (une image par indice, 100 indices par partie) ; sans lui, rien ne
       limiterait les fichiers envoyés hors de tout indice.
10. **Scénarios**, en deux pull requests :
    - 10a, **les scénarios** : mes scénarios (titre, durée, intro, missions), gardés 48 h après leur
      dernière modification ; créer une partie depuis un scénario ; l'intro en plein écran au
      lancement, pour tous, relisible ensuite.
      - [x] `saveScenario`, `deleteScenario`, `saveScenarioMission`, `deleteScenarioMission` : un
            scénario est un seul document (`scenarios/{id}`, missions et réponses comprises, lu par
            son propriétaire seul), que chaque écriture garde 48 h de plus (`expiresAt`) ; le TTL de
            Firestore le supprime plus tard, le code le tient déjà pour absent (comme celui d'un
            autre) ; 10 scénarios par utilisateur, les expirés à part ; une mission vérifiée comme
            celle d'une partie (cercles, mots-clés) ; la suppression du compte emporte ses
            scénarios ; règle et index (avec la politique TTL) déclarés ; testés
      - [x] `createGame` depuis un scénario : une copie de ses missions, leurs identifiants et leur
            ordre gardés, dans la transaction de la création ; l'intro attend le lancement
            (`private/setup`), que `startGame` révèle dans la partie : un client ne la lit pas en
            salle d'attente ; une modification du scénario ensuite laisse la partie telle quelle
      - [x] App : « Mes scénarios » sur l'accueil (la liste, le temps restant), l'écran Scénario
            (titre, durée, intro, missions par l'écran Mission, créer une partie, supprimer) ; la
            création de partie prise du scénario (titre et durée proposés) ; l'intro en plein écran
            à l'arrivée sur l'écran de jeu depuis la salle d'attente au lancement, jamais à une
            réouverture, et une carte « Relire l'intro »
      - [x] Vérifié contre les émulateurs sur un émulateur Android (API 36), en français : un scénario
            créé (titre, durée, intro), rouvert avec « Expire dans 48 h », renommé et enregistré
            (l'échéance repoussée) ; deux missions écrites par l'écran Mission, la seconde après la
            première ; une partie créée depuis lui (titre et durée proposés), ses missions dans
            l'ordre ; l'intro absente de la partie avant le lancement, en plein écran chez le maître
            du jeu au lancement, relue par la carte, pas à la réouverture depuis l'accueil ; chez un
            joueur, l'intro d'un scénario d'un maître du jeu joué par un script, au lancement ; le
            scénario supprimé, la partie gardant sa copie
      - [ ] Non vérifié : changer ou supprimer une mission d'un scénario depuis l'app (testé par le
            backend) ; iOS (aucun code natif dans ce lot) ; la politique TTL sur le vrai projet
    - 10b, **les indices préparés** : texte et image, rangés dans le scénario, envoyés en un geste
      pendant la partie.
      - [x] Correctif du 9b : la règle Storage d'envoi d'une image lisait trois documents Firestore,
            Storage n'en permet que deux (l'émulateur ne le vérifie pas) : la réservation vit
            désormais dans la partie (`pendingHintImages`). Et un joueur ne lit plus l'image d'un
            indice pas encore envoyé, ni ne liste le dossier
      - [x] `reserveScenarioHintImage`, `saveScenarioHint`, `deleteScenarioHint` : 20 indices par
            scénario, images réservées comprises, dans `scenarios/{id}/hints/` (son propriétaire seul) ;
            `cleanScenarioFiles` retire les images d'un scénario supprimé, TTL compris ; `createGame`
            copie les indices (`preparedHints`, lus par le maître du jeu seul) et leurs images, à leur
            chemin dans la partie ; `sendPreparedHint` les envoie en un geste, une seule fois ; testés
      - [x] App : la section Indices préparés de l'écran Scénario (ajouter, texte ou image de la
            galerie ou de l'appareil photo, avec la progression ; retirer) et de l'écran de jeu du
            maître du jeu (« Envoyer », puis « Envoyé ») ; `PreparedHintsSection`, commune aux deux
      - [x] Vérifié contre les émulateurs sur un émulateur Android (API 36), en français : dans un
            scénario, un indice texte et un indice image de la galerie (droite, avec sa légende)
            ajoutés, un troisième retiré ; une partie créée depuis lui, l'image copiée dans la
            partie, illisible pour un joueur joué par un script tant que l'indice n'est pas envoyé ;
            les deux indices envoyés d'un geste par le maître du jeu (« Envoyé », dans la liste des
            indices, comptés) ; l'image lue ensuite par le joueur ; le scénario supprimé, ses images
            avec lui, celle de la partie gardée
      - [ ] Non vérifié : l'appareil photo et iOS pour ce lot (le code natif est celui du 9b) ; la
            réception chez un joueur dans l'app (celle du 9a et du 9b) ; les règles de Storage sur le
            vrai projet, où la limite de deux documents s'applique
11. **Finitions v1**, en trois pull requests :
    - 11a, **la remontée des crashs** : Crashlytics sur Android et iOS, branché sur Kermit, en
      release seulement, sans réglage.
      - [x] Le module `firebase-crashlytics` de GitLive apporte le SDK (Maven sur Android,
            FirebaseCrashlytics dans le paquet de liaison sur iOS, sans Analytics) ;
            `kermit-crashlytics` y envoie les logs (un `Logger.w` joint au rapport suivant, un
            `Logger.e` signalé à lui seul) et, sur iOS, les crashs de Kotlin avec leur pile Kotlin ;
            un build debug ne collecte rien (manifest, `Info.plist`) ; le mapping de R8 et le dSYM
            (lignes Kotlin comprises) envoyés par les builds release ; les logs relus : aucun ne porte
            de donnée de l'utilisateur ou de la partie ; la politique de confidentialité le dit
      - [x] Vérifié : les tests des modules, le paquet de liaison régénéré (FirebaseCrashlytics seul
            en plus), l'app iOS construite comme en CI puis lancée en Debug sur le simulateur, la clé
            de collecte à `NO` dans l'app construite ; l'app Android debug lancée sur un émulateur
            (Crashlytics démarre, sans collecter), la release construite avec R8 sans envoyer son
            mapping, la valeur du manifest à `true` en release et `false` en debug ; le framework
            iOS de Release lié ; les messages des exceptions relus (aucune donnée de l'utilisateur)
      - [ ] Non vérifié : **le code propre à la release n'a jamais tourné**, ni
            `startCrashReporting()` sur iOS, ni l'écrivain de Crashlytics sous R8 sur Android ; donc
            aucun rapport vu dans la console (une release sur un vrai appareil, après un crash
            provoqué) ; l'envoi du mapping et du dSYM au vrai projet
    - 11b, **l'accessibilité, les animations et le soin visuel** : lecteurs d'écran, grandes polices,
      cibles tactiles ; une revue de l'UX de chaque écran, dont la direction se valide avant de
      toucher au code.
    - [x] 11b, les états et les textes (2026-11-30) : l'accueil dit qu'une lecture de ses parties a
          échoué, avec « Réessayer », au lieu d'« Aucune partie » ; le trou de serrure de l'écran de
          démarrage reste à sa place pendant le chargement de la session, une attente sous lui après
          une seconde ; un texte par rôle (l'aperçu du chat vide pour le maître du jeu, l'aide du code
          en salle d'attente pour un joueur) ; « Nouvel indice » mène aux indices par son action
          « Voir » ; l'heure d'un indice à la minute. Vérifié sur l'émulateur Android (API 36) contre
          les émulateurs Firebase, et sur le simulateur iOS pour le démarrage et l'aperçu du chat du
          maître du jeu ; l'erreur de lecture de l'accueil, que les émulateurs ne provoquent pas, par
          les tests seulement
    - [x] 11b, l'écran du maître du jeu et la salle d'attente (2026-11-30) : la pause et le temps
          ajouté rejoignent le minuteur ; la discussion, le journal et les indices viennent ensuite,
          l'envoi d'un indice étant l'action principale ; « Terminer la partie » passe en bas, en
          texte rouge ; le minuteur se réduit à une ligne quand le contenu défile, et le contenu
          s'efface sous lui. En salle d'attente, « Lancer la partie » reste fixé en bas, et
          « Annuler la partie » passe en texte rouge à la fin. Vérifié sur l'émulateur Android
          (API 36), à 100 % et 200 % de taille de texte, et sur le simulateur iOS, contre les
          émulateurs Firebase
    - [x] 11b, les retours et la lisibilité (2026-11-30) : un indice s'écrit dans une feuille du bas,
          clavier ouvert, en jeu comme dans un scénario ; une mauvaise réponse secoue le cadenas, fait
          vibrer le téléphone et se dit sous sa mission, une bonne réponse vibre aussi ; le maître du
          jeu se distingue dans le chat, dont le bouton d'envoi s'allume quand un message est écrit ;
          les membres d'une partie en simples rangées, sans carte ; l'intro s'ouvre sur le trou de
          serrure, en plein écran ; le lecteur d'écran dit le minuteur comme une durée ; le libellé
          d'un sélecteur pas à pas reste lisible à 200 %. Vérifié sur l'émulateur Android (API 36),
          à 100 % et 200 %, et sur le simulateur iOS pour l'intro, la mauvaise réponse, la feuille
          d'un indice et l'image en plein écran, contre les émulateurs Firebase ; les vibrations, sur un vrai téléphone
          seulement, ne sont pas vérifiées, ni TalkBack et VoiceOver à l'écoute (les descriptions
          lues par le lecteur d'écran sont vérifiées dans l'arbre d'accessibilité)
    - [x] 11b, la fin (2026-11-30) : le trou de serrure s'ouvre quand une mission est résolue sous
          les yeux du joueur ; la secousse d'une mauvaise réponse se tait quand iOS réduit les
          animations ; « Supprimer » une mission, un scénario ou une partie terminée en texte rouge ;
          le pseudo du profil, seule cible tactile sous 48 dp relevée, agrandi. Vérifié sur
          l'émulateur Android contre les émulateurs Firebase
    - [ ] 11b, ce qui reste : TalkBack et VoiceOver à l'écoute, sur un appareil
    - [x] Retouches après un essai sur deux téléphones en prod (2026-11-30) : la connexion garde son
          écran, bouton en cours, pendant la création du profil, comme la première version ; un fondu
          d'un côté à l'autre de la session ; « Retour à l'accueil » ramène à l'accueil même depuis un
          scénario ; le QR code au maître du jeu seulement ; un code de mission de 3 à 6 chiffres,
          dans l'app et sur le serveur ; chaque type de réponse garde ses réponses ; la dernière
          réponse ou le dernier mot-clé ferme le clavier ; un message du chat sonne, et sa carte
          compte les messages non lus ; la carte d'une partie sur l'accueil (avatar du maître du jeu,
          statut en pastille, durée, joueurs, gardés à jour par les fonctions) ; les avatars de la
          grille ont leur clé. Vérifié sur l'émulateur Android (API 36) contre les émulateurs Firebase
    - [x] Une session refusée par le serveur se termine (2026-11-30) : vérifiée au lancement, elle
          se termine si le compte n'existe plus ou si son jeton est refusé, et l'accueil des
          déconnectés le dit. Avant, l'app restait connectée sur son cache, et chaque action
          échouait sans rien dire. Vérifié sur l'émulateur Android, émulateurs Firebase relancés
    - [x] La même chose sur iOS (2026-12-01), où le SDK dit un jeton refusé par une erreur interne :
          la session refusée se termine au lancement, avec le message. Un invité dont le compte ne
          peut plus être supprimé (session refusée) est déconnecté de l'appareil quand même, au
          lieu d'une erreur. Vérifié sur le simulateur iOS, émulateurs Firebase relancés
    - 11c, **les langues et la publication** : l'app et ses fiches en douze langues (anglais,
      français, allemand, espagnol, italien, japonais, coréen, néerlandais, portugais du Brésil,
      russe, turc, chinois simplifié) ; build de release, fiches des stores, politique de
      confidentialité complète ; après la publication, le backend ne se déploie plus que sur
      demande.
      - [x] 11c-1, les langues (2026-11-30) : l'app en douze langues, sur Android et iOS, la
            phrase de la caméra comprise ; la langue de l'app se choisit seule dans les réglages
            d'Android 13 et plus. Traduite par l'agent, sans relecture humaine encore. Vérifiée par
            script (clés, variables, pluriels) et à l'écran en allemand, japonais et russe sur
            l'émulateur Android
      - [x] 11c-2, la chaîne de publication Android (2026-11-30) : fastlane et quatre workflows
            manuels (Distribute, Release and Publish, Update Store Listing, Promote) ; la fiche du
            Play Store en douze langues, icône, image de présentation et sept captures en anglais et
            en français ; la politique de confidentialité complète. Pas encore lancée : les secrets
            sont à ajouter, et le premier bundle s'envoie à la main dans la Play Console
      - [ ] 11c-3, la première sortie : `develop` vers `main`, les secrets, le premier bundle en test
            interne, une vraie partie, puis la production ; ajouter alors l'empreinte de la clé de
            Google Play (App Signing) à `scripts/hosting_assetlinks.sh`, pour que les liens d'une
            partie ouvrent l'app installée depuis le store
    - [x] Retouches après un premier essai sur un téléphone (2026-11-27) : les transitions de la
          première version (glissements, fondu entre les deux côtés de la session) ; l'accueil qui
          souhaite la bienvenue par le pseudo, avec les anneaux de la première version en fond ; la
          politique de confidentialité dans « À propos » seulement. Vérifié sur un Galaxy S21 FE
          (Android) contre les émulateurs
12. **v1.1, l'enrichissement** (décidé le 2026-11-30, après un tour des logiciels d'escape game) :
    rester sur le téléphone, sans écran ni accessoire dans la pièce, et donner au maître du jeu ce
    que ces logiciels ont. Une pull request par enrichissement.
    - [x] 12a, **les missions par QR code** (2026-12-01) : le type « QR code », que le scan de son
          code résout, et le déclencheur « QR code scanné », que le scan de son code débloque. Le
          serveur tire les codes (80 bits), les garde quand la mission change et les copie du
          scénario dans la partie : imprimés une fois, ils servent à chaque partie. Le maître du jeu
          les voit dans l'éditeur et les partage en image à imprimer (le code, le titre de la mission
          et son rôle) ; les joueurs scannent depuis l'écran de jeu. Le code d'une mission
          verrouillée se lit comme un code inconnu ; le journal dit qui a scanné. Une mission d'un
          type ou d'un déclencheur à venir s'affiche sans se modifier. Vérifié sur l'émulateur
          Android (API 36) et le simulateur iOS contre les émulateurs Firebase (caméra simulée)
    - [x] 12b, **les règles automatiques** (2026-12-01) : un indice préparé d'un scénario part seul
          après un temps de jeu (pauses et temps ajouté à part), un temps avant la fin (que le temps
          ajouté repousse), ou quand une mission est résolue. Le maître du jeu le choisit sur chaque
          indice du scénario ; en jeu, il voit quand un indice partira. Une seule fonction du serveur
          envoie les indices dus : après une mission résolue, au lancement, chaque minute pour les
          parties en cours, et à l'heure dite quand l'app du maître du jeu le demande. Seuls les
          indices préparés partent seuls, jamais un message. Ensuite (2026-12-01, à la demande de
          l'utilisateur) : une condition facultative sur un déclencheur de temps, « sauf si cette
          mission est résolue d'ici là », et l'annulation d'un envoi automatique par le maître du jeu en
          cours de partie, après confirmation ; vérifiées sur l'émulateur Android et le simulateur iOS
          (condition réglée et relue, indice retenu par sa mission résolue, annulation confirmée, rien
          d'envoyé ensuite, l'indice « avant la fin » parti seul). Le 12b lui-même a été vérifié sur l'émulateur Android (API 36)
          et le simulateur iOS contre les émulateurs Firebase : les trois déclencheurs réglés,
          relus et remis à « jamais », l'indice parti après une minute de jeu, à la bonne réponse et
          cinq minutes avant la fin ; la fonction planifiée, que l'émulateur ne lance pas, est testée
          sur l'émulateur par son code
    - [x] 12c, **les indices** : des paliers par énigme, un compteur visible des joueurs (« Indices :
          2 sur 5 ») avec une limite facultative qui bloque l'envoi, des messages tout prêts pour le
          maître du jeu. Décidé le 2026-12-01 : l'ordre des paliers est suggéré, pas imposé ; la limite
          se règle dans le scénario et à la création de la partie, sans limite par défaut ; les indices
          qui partent seuls comptent et s'arrêtent à la limite ; les messages sont une liste traduite
          fournie par l'app. Une pull request par partie
      - [x] 12c-1, **les paliers** (2026-12-01) : un indice préparé se rattache à une mission du
            scénario, dans ses réglages, à côté de son envoi automatique ; les indices d'une mission sont
            ses paliers, dans leur ordre. Les indices préparés se montrent par mission, chacun avec son
            palier ; en jeu, le prochain palier à envoyer ressort. Vérifié sur l'émulateur Android
            (réglage, groupes, palier suivant en jeu, palier envoyé hors ordre) et le simulateur iOS
            (groupes et paliers du scénario) contre les émulateurs Firebase
      - [x] 12c-2, **le compteur et la limite** (2026-12-01) : une limite d'indices facultative, de 1 à
            20, se règle dans le scénario et à la création de la partie, qui reprend celle du
            scénario ; chaque membre lit « Indices : 2 sur 5 ». Une fois la limite atteinte, plus
            rien ne part, à la main, préparé ou seul ; un indice retiré est rendu. Vérifié sur
            l'émulateur Android (limite du scénario reprise à la création, « 2 sur 2 » et envoi
            grisé, un indice retiré rendu) et le simulateur iOS (limite reprise, compteur) contre les
            émulateurs Firebase
      - [x] 12c-3, **les messages tout prêts** (2026-12-01) : dans le chat, le maître du jeu trouve dix
            messages traduits au-dessus de son champ (« Vous chauffez ! », « Plus que cinq
            minutes ! »…) ; un geste en envoie un, comme s'il l'avait écrit. Vérifié sur l'émulateur
            Android (message envoyé d'un geste) et le simulateur iOS (messages en français)
    - [x] 12d, **la mise en scène** (2026-12-01) : son ou vidéo d'intro, effets sonores
          (mission résolue, dernière minute, victoire, défaite), indices tapés lettre à lettre. Décidé
          le 2026-12-01 : les sons sont fabriqués pour l'app (synthétisés, libres de droits), les mêmes
          pour toutes les parties ; l'intro gagne un son choisi dans le scénario parmi ceux de l'app ;
          les sons ne jouent que chez les joueurs, que chacun peut couper. L'ambiance en boucle, un temps
          faite, a été retirée le même jour : le maître du jeu passe sa propre musique sur une enceinte
      - [x] 12d-1, **les indices tapés** (2026-12-01) : chez un joueur, un indice qui arrive s'écrit
            lettre à lettre (2,5 s au plus), à sa place dès la première lettre, lu d'un coup par un
            lecteur d'écran ; un indice déjà là s'affiche entier. Vérifié sur l'émulateur Android,
            l'app en joueur d'une partie menée par un script, contre les émulateurs Firebase
      - [x] 12d-2, **les effets sonores** (2026-12-01) : chez un joueur, un carillon quand une mission
            est résolue (sauf la dernière finale, que la fanfare de victoire remplace), un signal à la
            dernière minute (de nouveau après du temps ajouté), une fanfare de victoire, un son de
            défaite sur le temps ; rien pour une partie terminée par le maître du jeu. Chaque joueur
            coupe les sons depuis l'écran de jeu ; un téléphone silencieux se tait. Les sons sont
            fabriqués par un script du dépôt (`scripts/generate_sounds.py`). Vérifié sur l'émulateur
            Android (journal du lecteur : carillon, dernière minute, fanfare sans carillon pour la
            finale, défaite ; rien en mode silencieux) et le simulateur iOS (carillon, dernière minute,
            défaite), l'app en joueur d'une partie menée par un script ; personne n'a encore écouté les
            sons sur un vrai téléphone
      - [x] 12d-3, **le son d'intro** (2026-12-01) : le scénario choisit un son d'intro (gong,
            suspense, cloches), qu'un choix fait entendre ; une partie créée depuis lui le copie. Chez
            un joueur, il joue une fois au lancement, dès la première lecture de la partie. Un son d'une
            version plus récente reste tel quel. Vérifié sur l'émulateur Android (le formulaire fait
            entendre le son, le scénario enregistré le garde ; chez le joueur, le son au lancement, rien
            en sourdine) et le simulateur iOS (le son au lancement), l'app en joueur d'une partie menée
            par un script

13. **Au-delà**, dans cet ordre (décidé le 2026-12-01, la première sortie attendant la v1.1 ou
    plus) : les liens qui ouvrent l'app (6c, livrés le 2026-12-02), les notifications push, d'autres touches de mise en
    scène ; plus tard, les indices audio.
    - [x] **L'écran allumé** pendant une partie (2026-12-02), à la place des notifications push : les
          sons et alertes de l'app ne jouent que l'app ouverte et l'écran allumé, et le téléphone se
          verrouillait en pleine partie ; il reste allumé dans la salle d'attente et en jeu, jusqu'à la
          fin. Les push sont écartées pour l'instant (décidé le 2026-12-02) : elles ne serviraient plus
          qu'à l'app fermée, et demandent le compte Apple pour iOS. Vérifié sur l'émulateur Android
          (le drapeau de la fenêtre en salle d'attente et en jeu, retiré à la fin et à l'accueil) ; sur
          iOS, compilé seulement, le simulateur ne se verrouillant pas
    - [x] **D'autres touches de mise en scène** (2026-12-02), choisies par l'utilisateur : un compte à
          rebours de trois secondes sur chaque téléphone au lancement, avec un tic et une vibration
          chez les joueurs, avant l'intro et son son ; le minuteur rouge les cinq dernières minutes, qui
          bat chaque seconde la dernière, et une vibration chaque seconde des dix dernières ; une mission
          tout juste débloquée qui se retourne comme une carte, avec une vibration ; une fin atteinte
          sous les yeux du joueur révélée par une grande serrure aux couleurs du résultat, puis le titre.
          Moins d'animations demandé, tout se montre au repos. Les trois secondes du compte à rebours
          sont prises sur la partie, déjà lancée sur le serveur. Vérifié sur l'émulateur Android (le
          compte à rebours, ses sons et vibrations, la mission révélée et sa vibration, le minuteur
          rouge, les dix vibrations de la fin, la serrure au ralenti) et le simulateur iOS (le compte
          à rebours et ses sons, la fin sur le temps), l'app en joueur d'une partie menée par un script
    - [x] **Les retours de la première vraie partie** (2026-12-02), jouée sur deux téléphones :
          chaque membre revient à l'écran de jeu quand la partie se termine (le chat, le journal, le
          scan, une mission en cours d'écriture se ferment), et le temps écoulé s'enregistre même
          quand l'écran de jeu est couvert (personne ne le voyait finir, tous dans le chat) ; une
          mission débloquée se dit en haut du chat, avec une vibration et « Voir » (un joueur qui
          écrivait le mot-clé ne voyait pas qu'il avait débloqué une mission) ; le QR code de la
          partie se montre aussi aux joueurs, en salle d'attente ; un QR code de mission qui fait
          quelque chose referme le scanner, et l'écran de jeu dit quoi (la page « Scanner un autre
          code » disparaît) ; le MJ termine la partie en victoire ou en défaite (`endGame` écrit `WON`
          ou `LOST`, `ENDED_BY_MASTER` disparaît, un appel sans résultat d'une app plus ancienne fait
          une défaite). Vérifié sur l'émulateur Android (le QR code chez le joueur, le bandeau du chat
          et sa vibration, « Voir », le retour du joueur à la fin, la défaite, le retour du MJ au temps
          écoulé, le choix de la fin et la victoire enregistrée) et le simulateur iOS (le QR code chez
          le joueur, le scan qui ramène à la partie, le code déjà utilisé qui laisse la caméra), contre
          des scripts en MJ et en joueur
    - [x] **Le personnage et les épilogues** (2026-12-02), choisis par l'utilisateur parmi d'autres
          idées de mise en scène (les effets déclenchés par le MJ, un temps proposés, sont écartés) : un
          scénario a un épilogue de victoire et un de défaite (le temps écoulé compris), lus à la fin,
          tapés lettre à lettre quand la fin arrive sous les yeux ; et un personnage, un nom et un des
          avatars de l'app, au nom duquel arrivent tous les messages du MJ et ses indices, le MJ voyant
          « En tant que … » sous les siens. Les épilogues attendent dans `story/epilogue`, que les
          règles n'ouvrent aux joueurs qu'une fois la partie terminée. Vérifié sur l'émulateur Android
          (le formulaire, le choix de l'avatar et le scénario enregistré ; chez le joueur, le message et
          l'indice au nom du personnage, l'épilogue de victoire tapé ; chez le MJ, « En tant que … »)
          et le simulateur iOS (chez le joueur, le message et l'indice au nom du personnage,
          l'épilogue de défaite), contre un script en MJ
    - [x] **Exporter et importer un scénario** (2026-12-02) : un fichier `.zip` avec un
          `scenario.json` lisible et modifiable à la main (réglages, personnage, épilogues, missions,
          indices préparés, codes des QR codes) et les images des indices
          ([Produit/03_ARCHIVE_DE_SCENARIO.md](./Produit/03_ARCHIVE_DE_SCENARIO.md)). L'export se
          partage depuis l'écran du scénario ; l'import se choisit dans les fichiers depuis la liste
          des scénarios, crée tout le scénario d'un coup sur le serveur (`importScenario`), envoie les
          images, normalisées comme une photo choisie, puis les confirme
          (`completeScenarioImport`). Le zip se lit en Kotlin commun, compressé ou non, tel qu'un
          ordinateur le fait. Vérifié sur l'émulateur Android (le sélecteur de documents, une archive
          faite à la main de 12 missions et 13 indices, une archive avec une image, l'export partagé,
          le même `scenario.json` après export, import et export) et le simulateur iOS (l'import
          d'une archive avec image par l'archive simulée, l'export partagé). L'image est réencodée à
          chaque import
    - [x] **Un récapitulatif chiffré à la fin** (2026-12-03), demandé le 2026-12-02 : sous le temps
          joué, les missions résolues, les indices donnés, les messages échangés et les mauvaises
          réponses ; puis mission par mission, dans l'ordre de leur déblocage, le temps passé et les
          mauvaises réponses. Le même pour le MJ et les joueurs : il se calcule dans l'app à partir
          des missions que les joueurs ont vues, des indices et d'un comptage des messages par le
          serveur (le chat n'en lit que les 200 derniers). Chaque mission garde le temps joué à son
          déblocage et à sa résolution, pauses exclues, et ses mauvaises réponses, que les joueurs
          lisent aussi ; aucune fonction de plus. Une mission débloquée avant n'a pas ses chiffres
    - [x] **Les fonctions regroupées par thème** (2026-12-03), demandé par l'utilisateur contre le
          démarrage à froid : les 37 callables deviennent les actions de trois, `account`, `game` et
          `scenario`, que l'app appelle par `{ action, data }`
          ([ADR-0006](./adr/0006-une-fonction-par-theme.md)) ; les quatre fonctions déclenchées ou
          planifiées restent à part. Pendant une partie, tous les appels vont à `game`. Vérifié par
          les tests du backend, qui passent tous par les thèmes, et sur l'émulateur Android (une
          partie jouée de bout en bout, un scénario, le profil)
    - [ ] **Le premium** ([ADR-0007](./adr/0007-un-premium-qui-finance-le-confort.md)), demandé le
          2026-12-03, en quatre pull requests :
          - [x] **13a, le statut premium sur le serveur** (2026-12-04) : le profil garde le premium et
                l'heure jusqu'à laquelle il dure, que seules les fonctions écrivent ; tant qu'il dure,
                les scénarios sont gardés sans expiration, et les limites de scénarios et de parties
                sont celles du premium. Quand il finit, chaque scénario gardé expire 48 h plus tard,
                et un compte au-delà de la limite gratuite ne repousse plus l'expiration en modifiant ;
                `endPremiums` finit chaque heure un premium dont l'heure est passée. Les limites
                restent de 10 scénarios et 5 parties, gratuit ou premium, jusqu'à 13c. Vérifié par les
                tests du backend
          - [x] **13b, les limites dans l'app** (2026-12-04) : la liste des scénarios montre les
                places prises (« 3 scénarios gardés sur 10 ») ; sans place libre, elle le dit et grise
                « Nouveau scénario » et « Importer », avant le formulaire plutôt qu'au premier
                enregistrement ; une suppression libère la place aussitôt. Un scénario gardé par le
                premium le dit, dans la liste et dans l'éditeur ; au-delà de la limite, après un
                premium, la liste prévient que modifier ne repousse plus l'expiration. Les textes des
                limites de scénarios et de parties ne portent plus de nombre. L'app lit le premium dans
                le profil et reprend les limites du serveur (`ScenarioLimits`, dans `domain`). Vérifié
                par les tests et sur l'émulateur Android (0 puis 10 sur 10, boutons grisés, une
                suppression qui rend la place, le premium qui garde les scénarios)
          - [x] **13c, l'achat** : RevenueCat, l'écran du premium, la restauration, le webhook et
                l'action qui relit le statut ; un invité lie d'abord son compte. Les limites gratuites
                passent à 2 scénarios et 1 partie. Fait : le serveur (le webhook, `refreshPremium`,
                déployés le 2026-12-06), les produits de Google Play et le catalogue RevenueCat
                (2026-12-07) ; l'app Android (2026-12-07) : l'écran du premium, ouvert depuis le
                profil, avec le statut lu dans le profil, les trois offres au prix du store, l'achat,
                la restauration, la gestion des abonnements, et un invité renvoyé vers la liaison de
                son compte ; la suppression du compte rappelle de résilier l'abonnement. Un achat
                vérifié sur un téléphone testeur et la politique de confidentialité (2026-12-07) ;
                une pastille « Premium » sur l'accueil, et un premium passé dont le serveur relit
                les achats, une fois, pour un renouvellement pas encore notifié. Les limites
                gratuites à 2 scénarios et 1 partie (2026-12-07), dites avant le formulaire sur
                l'accueil et dans les scénarios, avec un lien vers le premium
          - [ ] **13d, les sons personnels**
          - [x] **L'historique des parties** ([ADR-0008](./adr/0008-un-historique-des-parties-garde-un-an.md)),
                pour tous : une partie terminée gardée un an, allégée 24 h après sa fin. Fait : le
                serveur (2026-12-07) : la fin écrite dans l'historique de chaque membre, une partie
                laissée en cours finie sur le temps, l'allègement, la suppression après un an, le
                retrait de son seul historique, l'anonymisation d'un compte supprimé ; l'app
                (2026-12-07) : l'écran d'historique, l'accueil sans les parties terminées, le
                retrait depuis l'écran de fin, le nombre d'indices du récapitulatif, « Joueur
                supprimé » pour un compte anonymisé, les textes ; la politique de confidentialité
                (2026-12-07)
    - [x] **Les essais limités** (2026-12-07), proposés par l'utilisateur : une mission qui n'est
          pas finale peut n'accepter que de 1 à 10 essais, réglés dans l'éditeur, d'un scénario comme
          d'une partie, et repris du scénario dans la partie. Chaque mauvaise réponse en consomme un ;
          les joueurs voient leurs essais restants (des points, « Dernier essai »), le MJ aussi. Le
          dernier épuisé, le serveur ferme la mission : elle ne se résout plus, l'histoire continue
          sans elle (les missions qui la suivent se débloquent), le journal du MJ le dit, et le
          récapitulatif la dit « Fermée ». Le MJ peut toujours la valider, ou la rouvrir en relevant
          la limite ([Produit/02_MISSIONS.md](./Produit/02_MISSIONS.md)). Vérifié par les tests et sur
          l'émulateur Android, contre un script en MJ puis en joueur : chez le joueur, les points,
          « Dernier essai », la mission fermée et celle qui la suivait débloquée ; chez le MJ, le réglage
          dans l'éditeur (caché pour une mission finale, gardé quand elle ne l'est plus), les essais
          restants, la mission fermée au journal, le refus d'une réponse de plus et « Fermée » au
          récapitulatif. Sur iOS, compilé seulement
    - [x] **Une partie à la fois, et l'accueil qui le suit** (2026-12-08), demandé par
          l'utilisateur avec la maquette de l'accueil : un joueur ne joue qu'une partie non terminée
          à la fois, et n'en rejoint ni n'en crée une quand il en mène une ; un maître du jeu en crée
          d'autres dans la limite de son offre (`ALREADY_PLAYING`, `ALREADY_MASTERING`). L'accueil
          change avec ce que l'utilisateur peut faire : sans partie, la carte « Rejoindre une
          partie » (le trou de serrure à cheval sur son bord, Bungee et Fredoka) et la création ; en
          joueur, sa partie mise en avant, à rouvrir ; en maître du jeu, les cartes de ses parties et
          la création. L'avatar ouvre le profil en haut à gauche, l'historique et les scénarios
          sont en haut à droite ; l'icône d'un bouton suit son texte. Derrière, un labyrinthe
          aux murs droits, posé en diagonale et très estompé, a son cœur sur le trou de serrure ;
          des lanternes, dessinées par-dessus sans toucher aux murs, errent dans ses couloirs et
          éclairent les murs qu'elles longent ; elles restent immobiles quand l'utilisateur
          demande moins d'animations. Le bouton de création, plein, cache le labyrinthe derrière
          lui.
          Aucun bouton ne se désactive faute d'une condition : un code incomplet le dit sous le
          champ, la création à la limite ouvre le premium ou le dit. Vérifié par les tests et sur
          l'émulateur Android (les trois états, le code incomplet, la création à la limite)

## Décisions prises

- **Kotlin Multiplatform et Compose Multiplatform** pour toute l'app, UI comprise
  ([ADR-0002](./adr/0002-ui-commune-en-compose-multiplatform.md)) ; `shared` → `domain` → `data`
  ([ADR-0001](./adr/0001-le-domaine-depend-de-la-donnee.md)).
- **Firebase en Kotlin commun par GitLive**, 3.0.0-beta1 épinglée, isolée dans `data`
  ([ADR-0003](./adr/0003-firebase-en-kotlin-commun-avec-gitlive.md)).
- **Firestore natif à `europe-west1`**, plutôt que la Realtime Database ; toute mutation par une
  callable ; le client ne valide rien
  ([ADR-0004](./adr/0004-firestore-et-le-serveur-source-de-verite.md)).
- **Pas de Room** : le cache hors ligne de Firestore suffit.
- **Connexion Google en v1** (décidé le 2026-11-24), au lot 5c.
- **Aucune instance chaude (`minInstances`) pour l'instant** (décidé le 2026-11-27, au lot 8) : un
  démarrage à froid (1,3 à 2,3 s) se tolère pour les gestes du maître du jeu, et la validation des
  réponses se mesurera sur un vrai téléphone après le déploiement avant de décider. L'option
  s'ajoute en une ligne, fonction par fonction.
- **Un premium qui finance le confort de tous** (décidé le 2026-12-03,
  [ADR-0007](./adr/0007-un-premium-qui-finance-le-confort.md)) : l'app reste entièrement utilisable
  gratuitement, seul le maître du jeu paie, et les revenus paient le confort de toutes les parties
  (l'instance chaude de `game`, le stockage). Le compte gratuit garde 2 scénarios (48 h après leur
  dernière modification) et 1 partie non terminée à la fois, à appliquer au lot du premium ; le
  premium en garde 10 sans expiration. Un pass de 7 jours à 0,99 €, le mois à 1,99 €, l'an à
  14,99 €, achetés par RevenueCat, jamais par un compte invité.
- **Le backend se déploie librement tant que l'app n'est pas publiée** (décidé le 2026-11-30) :
  personne ne l'utilise encore. Tout le backend des lots 1 à 10 est déployé ce jour-là (35 fonctions,
  règles Firestore et Storage, index, TTL des scénarios), pour essayer l'app de prod sur deux
  téléphones.
- **Un bouton ne se désactive jamais faute d'une condition** (décidé le 2026-12-08) : il reste
  cliquable, et le toucher dit ce qui manque (une erreur sous le champ, un message, l'offre premium).
  Seule une action en cours le rend inerte. Tous les écrans l'appliquent ; un compteur reste
  inerte à une borne de sa plage, qui n'est pas une condition manquante.
- **La retouche visuelle du lot 11b suit une direction validée** (le 2026-11-30) : le compagnon
  d'un escape game à la maison, joué debout, souvent dans la pénombre, téléphone à une main ;
  théâtral, complice, net. L'ambre ne sert qu'au temps qui reste, au cadenas qu'on tente d'ouvrir
  et à l'action principale. Le trou de serrure est la seule forme de signature. L'écran de jeu du
  maître du jeu est réorganisé autour des indices et du chat ; l'ajout d'un indice passe dans une
  feuille du bas.
- **La v1.1 enrichit le jeu sans quitter le téléphone** (décidé le 2026-11-30) : les missions par
  QR code (12a), dans les deux sens (un code résout une mission, un autre en débloque une) ; les
  règles automatiques (12b), qui n'envoient que des indices préparés ; les indices (12c), avec une
  limite facultative qui bloque l'envoi ; puis une passe de mise en scène (12d). Ni écran ni
  accessoire dans la pièce. La v1 peut sortir avant ou après : l'utilisateur décide.
- **Lot 11 découpé en 11a, 11b et 11c** (décidé le 2026-11-30) : les crashs, puis l'accessibilité,
  les animations et le soin visuel, puis les langues et la publication. **Crashlytics collecte en
  release, sans réglage** pour l'utilisateur ; aucun identifiant d'utilisateur ne lui est donné.
  **Douze langues en v1** (voir 11c). **Les liens qui ouvrent l'app (6c) passent en v1.1** : le code
  et le QR code d'une partie suffisent à la v1.
- **Lot 10 découpé en 10a et 10b** (décidé le 2026-11-29) : les scénarios, puis leurs indices
  préparés. **Un scénario est gardé 48 h après sa dernière modification** (sans expiration pour les
  premiums, plus tard : [ADR-0007](./adr/0007-un-premium-qui-finance-le-confort.md)) : le TTL de Firestore le supprime ensuite, en général dans les 24 h, et le code le tient
  pour absent dès son heure passée. L'intro s'affiche en plein écran pour tous au lancement, puis se
  relit depuis l'écran de jeu.
- **Lot 9 découpé en 9a et 9b** (décidé le 2026-11-29) : les indices texte, puis les images
  (galerie et appareil photo). Un joueur est averti d'un indice par un bandeau, le son de
  notification et une vibration ; le maître du jeu peut retirer un indice envoyé par erreur.
- **Lot 8 découpé en 8a et 8b** (décidé le 2026-11-27). Avant les scénarios (lot 10), le maître du
  jeu crée les missions d'une partie en salle d'attente, et peut en ajouter ou en modifier pendant
  la partie.
- **Lot 6 découpé en 6a, 6b et 6c** (décidé le 2026-11-26) ; le maître du jeu choisit un maximum de
  joueurs de 2 à 20, ou aucun.
- **Lot 7 découpé en 7a et 7b** (décidé le 2026-11-27). L'intro attend les scénarios (lot 10) : une
  partie créée de zéro n'en a pas.
- **Le dossier `firebase/` est dans ce dépôt** : app, règles et fonctions évoluent dans la même pull
  request, sous la même CI.
- **Profil créé par une callable idempotente** (`ensureProfile`), pas par un déclencheur Auth ;
  erreurs par une raison stable ; suppression du compte par une callable
  ([ADR-0005](./adr/0005-le-contrat-des-callables.md)).
- **Vocabulaire** : « partie » remplace « salon » (*lobby*) ; voir
  [Produit/01_VISION_ET_VOCABULAIRE.md](./Produit/01_VISION_ET_VOCABULAIRE.md).
- **Identité** : `fr.skyle.escapy` sur Android et iOS, version 2.0. iOS 18.5 minimum, iPhone en
  portrait. L'app est sombre seulement.
- **Builds debug Android** signés avec le keystore debug du sous-module privé : la clé API du projet
  Firebase n'accepte que les apps signées avec ses clés (voir
  [Common/04_BUILD.md](./Common/04_BUILD.md)).
- **Material 3** : 1.12.0-alpha03, l'alpha compilée sur Compose Multiplatform 1.12 (la dernière
  stable, 1.9.0, est compilée contre Compose 1.9). Seul `designSystem` en dépend.
- **Le site public** vit sur la branche `gh-pages` (décidé le 2026-12-02), statique, en anglais et
  en français, à la même URL ; `docs/` ne porte plus que la documentation interne.

## Décisions ouvertes

- **Présence en ligne** (« joueur connecté ») : Firestore ne la fournit pas. La Realtime Database
  pourrait servir à elle seule, si on la veut en v1.
- **Mesure sur appareils réels** : un vrai téléphone en 4G avant la mise en production ; un vrai
  iPhone avec le premier build TestFlight.
- **Données de l'ancienne version** : Firebase Auth reste le même ; ce qui doit être repris d'autre
  reste à décider.
