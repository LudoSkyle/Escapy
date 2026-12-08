## Design system

Le thème et les composants génériques vivent dans le module `designSystem`, à part des écrans. Le
module ne dépend que de Compose et de Material 3 : un composant ne connaît ni un écran, ni un modèle
métier. Un écran choisit un composant et l'une de ses variantes ; il ne décide ni d'une couleur, ni
d'une forme, ni d'une taille de texte.

**L'identité** : sombre seulement et chaude, un seul accent vif, l'ambre (`#F5B856`), sur des
surfaces d'un brun presque noir, avec des textes crème ; la police Exo 2, à ses cinq poids (Light,
Regular, Medium, SemiBold, Bold), et pour les mots ludiques d'un écran qui accueille (l'accueil)
Bungee, en capitales, et Fredoka ; des rayons généreux, des boutons en pilule ; le trou de serrure
de l'icône. Un écran a au plus un bloc en ambre (`ESCard` `PRIMARY`) ou une carte mise en avant :
ce qu'on vient y faire d'abord (rejoindre une partie, à l'accueil).

On y trouve :

- le thème : `ESColors`, `ESTypography`, `ESShapes`, `ESSpacing`, `ESTheme` ;
- les composants génériques : `ESScreenStructure` (fond, insets, barre du haut, barre fixée en bas,
  messages), `ESTopAppBar`, `ESIconButton`, `ESButton`, `ESText`, `ESTextField`, `ESCodeField`,
  `ESDialog`, `ESBottomSheet`, `ESCard`, `ESDivider`, `ESProgressIndicator`, `ESStepper`,
  `ESSnackbarState` ;
- le catalogue `ESCatalog`, tous les composants sur un écran ;
- les polices (Exo 2, Bungee, Fredoka : licences dans `designSystem/FONTS.md`), les icônes des composants et leurs textes, dans Compose Resources.

On n'y trouve pas les composants « produit », propres à Escapy même s'ils servent dans plusieurs
écrans (la grille des avatars, la carte d'un indice, le minuteur) : ils vivent dans `shared`, sous
`ui/core/`, et arrivent avec leur lot.

```
designSystem/
├── ICONS.md                   (origine et licence des icônes)
└── src/commonMain/
    ├── kotlin/fr/skyle/escapy/designsystem/
    │   ├── theme/
    │   │   ├── ESColors.kt        (ESColors, LocalColors, valeurs des couleurs)
    │   │   ├── ESShapes.kt
    │   │   ├── ESSpacing.kt
    │   │   ├── ESTheme.kt         (composable ESTheme et objet ESTheme)
    │   │   └── ESTypography.kt    (ESTypography, LocalTypography, Exo 2, Bungee, Fredoka)
    │   ├── catalog/               (ESCatalog : tous les composants, pour un build debug)
    │   └── core/
    │       ├── bottomsheet/       (ESBottomSheet : une tâche courte avec une saisie, du bas de l'écran)
    │       ├── button/            (ESButton, ESButtonDefaults)
    │       ├── card/              (ESCard : un bloc détaché du fond, par sa couleur et son bord)
    │       ├── codefield/         (ESCodeField : un code de quelques caractères, une case chacun)
    │       ├── dialog/            (ESDialog : une question avant une action)
    │       ├── divider/           (ESDivider : une ligne décorative entre deux rangées)
    │       ├── iconbutton/        (ESIconButton : une action montrée par une icône seule)
    │       ├── progress/          (ESProgressIndicator : une attente de durée inconnue)
    │       ├── screenstructure/   (ESScreenStructure : le cadre d'un écran)
    │       ├── snackbar/          (ESSnackbarState, et son hôte interne)
    │       ├── stepper/           (ESStepper : une valeur choisie pas à pas, entre deux boutons)
    │       ├── text/              (ESText : un texte dans un style du thème)
    │       ├── textfield/         (ESTextField, ESTextFieldDefaults)
    │       └── topappbar/         (ESTopAppBar : retour, titre, actions)
    └── composeResources/
        ├── drawable/              (ic_*.xml, Tabler)
        ├── font/                  (exo2_*.ttf, bungee_regular.ttf, fredoka_*.ttf)
        ├── values/                (textes des composants, en anglais)
        └── values-fr/
```

### Thème

Les composants génériques et le thème portent le préfixe `ES`. Le composable `ESTheme` fournit les
valeurs ; l'objet `ESTheme` les lit (`ESTheme.colors`, `ESTheme.typography`, `ESTheme.shapes`,
`ESTheme.spacing`).

- **Il n'y a pas de `MaterialTheme`.** Chaque composant Material est enveloppé dans le design
  system, qui lui passe les couleurs, les formes et les styles d'`ESTheme`. Sans cela, il prendrait
  les valeurs par défaut de Material (le violet, la police du système). `ESTheme` fournit aussi ce
  que Material lit quand on ne lui donne rien : la couleur du contenu (`textPrimary`), le style de
  texte (`body`), les couleurs de sélection (l'ambre) et le ripple.
- Les valeurs sont des data classes `@Immutable`, fournies par des `staticCompositionLocalOf`.
- **Couleurs** (`ESColors`) :

  | Groupe | Couleurs | Usage |
  |---|---|---|
  | Surfaces | `background` → `surface` → `surfaceHigh` → `surfaceHighest` | l'écran, une carte sur l'écran, un contrôle sur une carte, un contrôle pressé ou choisi |
  | Contours | `outline`, `outlineVariant` | le bord d'un contrôle (champ, bouton secondaire) ; une ligne décorative (séparateur, bord d'une carte) |
  | Textes | `textPrimary`, `textSecondary`, `textTertiary` | partout ; ce qui explique ; une aide ou un exemple, jamais sur `surfaceHighest` |
  | Accents | `primary` / `onPrimary`, `primaryContainer`, `error` / `onError`, `success` | l'action principale et le focus ; un bloc clair sur l'ambre (une case d'un code), où l'on écrit en `onPrimary` ; une erreur, une action destructive ; une réussite |
  | États | `disabledContainer`, `disabledContent`, `scrim` | un contrôle inutilisable ; le voile sous un dialogue |

- **Contrastes WCAG AA**, vérifiés par `ESColorsContrastTest` : 4,5:1 pour tout texte sur toute
  surface où il se pose, 3:1 pour le bord d'un contrôle et une icône. Une couleur qui change ou un
  couple qui s'ajoute passe par ce test. Une carte se distingue du fond par son bord
  (`outlineVariant`) autant que par sa couleur : la différence de couleur seule est trop faible.
- **Typographie** (`ESTypography`, Exo 2) : `display` (64, Bold, chiffres de même largeur, le
  minuteur d'une partie), `headline` (32, Bold), `title` (24, SemiBold),
  `subtitle` (18, SemiBold), `body` (16), `bodySmall` (14), `button` (18, SemiBold, le texte d'un
  bouton), `label` (16, SemiBold, un texte court qui ressort), `caption` (13, Medium), en Exo 2 ; `banner`
  (Bungee 22, l'appel d'un écran qui accueille : « Rejoindre une partie ») et `tagline` (Fredoka 15,
  Medium, les mots sous cet appel). Bungee et Fredoka ne dessinent ni le cyrillique ni le CJK : le
  système les dessine dans sa police. Chaque interligne dépasse sa taille. Les polices se lisent dans
  Compose Resources, ce qui ne se fait que dans un composable : `escapyTypography()` est
  `@Composable`.
- **Formes** (`ESShapes`) : `small` (12 dp, un message, une case d'un code), `medium` (16 dp, un
  champ), `large` (24 dp, une carte, une tuile, un dialogue), `largeTop` (24 dp en haut seulement,
  une feuille du bas), `full` (une pilule ou un cercle : un bouton, un bouton icône).
- **Espacements** (`ESSpacing`) : `xxs` 4, `xs` 8, `s` 12, `m` 16, `l` 24, `xl` 32, `xxl` 48 dp.
  Un écran n'écrit pas de `dp` pour un espace : il prend celui du thème.
- Le fond de démarrage des deux hôtes suit `background` (`escapy_background` sur Android,
  `LaunchBackground` sur iOS) : une valeur qui change change aussi là.
- Tant que l'app n'a qu'un thème, on n'en prévoit qu'un.

### Material 3

- La version est l'alpha alignée sur notre Compose Multiplatform (voir le catalogue et la
  [feuille de route](../ROADMAP.md)).
- **Seul `designSystem` dépend de Material 3.** `shared` ne l'a pas sur son classpath : un écran
  n'appelle jamais `Text`, `Button` ou `MaterialTheme` de Material, il passe par un composant `ES…`.
  Quand un écran a besoin d'un élément qui n'existe pas encore, on crée le composant dans le design
  system, on n'ouvre pas la dépendance.
- **Aucune API Expressive** : `ExperimentalMaterial3ExpressiveApi` n'est jamais activée. Les autres
  API expérimentales (`TopAppBar`) sont permises, avec un `@OptIn(ExperimentalMaterial3Api::class)`
  local au composant.

### Composants

- **Un package par composant**, nommé comme lui en minuscules (`core/iconbutton/`).
- **Un objet `<Composant>Defaults` porte les variantes**, en `enum class Style` (les couleurs) et
  `enum class Size` (dimensions, marges). Les valeurs sont des propriétés de l'enum, `@Composable`
  quand elles lisent le thème. Le composant prend `style` et `size` **sans valeur par défaut** :
  l'appelant choisit, et la relecture voit ce qu'il a choisi. Une enum à une seule entrée est
  acceptée : c'est le point d'extension.
- `ESText` prend un `style` du thème (`ESTheme.typography.body`), sans valeur par défaut, et la
  couleur du contenu autour de lui, sauf une couleur du thème donnée. Un texte de plusieurs couleurs
  (un nom en ambre dans une phrase) se donne en `AnnotatedString`, dont les styles ne portent que
  des couleurs du thème.
- **Une hauteur est un minimum** (`heightIn(min = …)`), jamais une hauteur fixe : un composant
  grandit avec une police agrandie plutôt que de couper son texte. Une cible de toucher fait au moins
  48 dp.
- Un composant qui affiche une icône la reçoit en `Painter`. **Un bouton qui n'affiche qu'une icône
  prend un `contentDescription` obligatoire** et non nullable ; le bouton retour d'`ESTopAppBar` a le
  sien, traduit, dans le module.
- **`ESRow`** : une ligne d'une liste, dans une carte, qui ouvre quelque chose : un libellé, une
  précision facultative et un chevron. Un `badge` facultatif (un compte de ce qui attend là, des
  messages non lus) se montre avant le chevron, en ambre, et se lit par sa description.
- **`ESIconButton`** : `STANDARD` (sur le fond, dans une barre), `FILLED` (détaché de sa surface),
  `PRIMARY` (l'action principale de sa place, en ambre : envoyer un message, grisé tant que le
  message est vide), `ON_PRIMARY` (sur un bloc en ambre : sombre, l'icône en ambre).
- **`ESButton`** : `PRIMARY` (l'action principale, une par écran), `SECONDARY` (cerné), `TEXT`
  (léger, dans un dialogue ou sous un formulaire), `DESTRUCTIVE` (ce qui supprime ou fait perdre),
  `DESTRUCTIVE_TEXT` (la même chose en texte seul, en bas d'un écran, loin des gestes fréquents : la
  fin d'une partie, l'annulation d'une partie qui attend), `ON_PRIMARY` (l'action d'un bloc en
  ambre : sombre, le texte en ambre) ; `MEDIUM` (52 dp au moins) et `LARGE`. Son icône facultative
  (`icon`) suit toujours le texte, à sa droite. L'ambre ne sert qu'à
  ce qu'on regarde pendant une partie (le minuteur, le cadenas), à la victoire (le trou de serrure
  ouvert, en haut de la fin) et à l'action principale : plusieurs
  actions de même rang (envoyer chacun des indices préparés) sont `SECONDARY`. **Pendant `isLoading`, il garde sa taille et ses couleurs, montre sa
  progression à la place du texte, ignore le toucher et se lit comme désactivé** : une action n'est
  jamais envoyée deux fois. Un écran désactive aussi la touche du clavier qui enverrait le formulaire.
  **Un bouton ne se désactive jamais parce que ses conditions ne sont pas remplies** (un formulaire
  incomplet, une limite atteinte) : il reste cliquable, et le toucher dit ce qui manque (une erreur
  sous le champ, un message, l'offre premium). Seul `isLoading` le rend inerte.
- **`ESTextField`** : son `kind` (`TEXT`, `USERNAME`, `EMAIL`, `PASSWORD`, `NEW_PASSWORD`, `CODE`,
  `DIGITS`, `MESSAGE`) ouvre le bon clavier et dit au gestionnaire de mots de passe quoi remplir ; `CODE` (le
  code d'une partie) tape et s'affiche en capitales, sans correction, `TEXT` commence ses phrases par
  une capitale. `MESSAGE` (un message du chat) s'écrit sur plusieurs lignes, jusqu'à 4 avant de
  défiler : la touche du clavier va à la ligne, un bouton de l'écran envoie. `DIGITS` (le code d'une
  mission) ouvre le clavier des chiffres. **La valeur saisie ne se réécrit pas dans `onValueChange`** (capitales, filtre) : le
  clavier Android, qui compose le mot, perd alors des touches ; l'affichage passe par une
  transformation visuelle, et la valeur se nettoie à l'envoi. Sa touche d'action fait d'abord ce
  qu'elle ferait sans gestionnaire : `Done`, `Go`, `Search` et `Send` retirent le focus et ferment le
  clavier (iOS ne le fait pas seul), `Next` passe au champ suivant ; puis elle appelle `onImeAction`. Un mot de passe est masqué
  jusqu'au toucher de l'œil, dont la description dit l'action. Un `errorMessage` remplace l'aide
  (`supportingText`), colore le champ et se lit comme l'erreur du champ par le lecteur d'écran. Le
  focus se voit (bord ambre, plus épais). La touche du clavier fait `imeAction`, puis appelle
  `onImeAction`. Le libellé garde la taille que Material lui anime, dans la police Exo 2.
- **`ESCard`** : `STANDARD` (une surface cernée de `outlineVariant`) ou `PRIMARY` (en ambre, sans
  bord, son contenu en `onPrimary` : un bloc par écran au plus). Sur `PRIMARY`, les composants
  prennent leur variante `ON_PRIMARY`.
- **`ESCodeField`** : un code de quelques caractères (le code d'une partie), une case chacun, tapé
  au clavier en capitales. Un champ de texte invisible, posé sur les cases, prend le toucher et le
  clavier ; son `label` est ce qu'en dit le lecteur d'écran. Comme `ESTextField`, la valeur saisie
  ne se réécrit pas : les cases la montrent en capitales et sans espaces, et l'appelant la nettoie à
  l'envoi. Une case montre le curseur où ira le prochain caractère, les autres cases vides un tiret
  estompé, pour que le code se lise comme des cases à remplir. `STANDARD`, `ON_PRIMARY`
  (cases claires cernées de sombre, caractères sombres : la case seule se distingue trop peu de
  l'ambre ; l'erreur s'écrit sur une bande sombre, où sa couleur se lit) ou `LIGHT` (les mêmes cases
  claires, mises en avant sur le fond ou une carte : le code d'une partie, à l'accueil).
- **`ESDialog`** : `STANDARD` ou `DESTRUCTIVE` (l'action en couleur d'erreur). Pendant
  `isConfirmLoading`, l'action montre sa progression et le dialogue ne se ferme pas. Un `content`
  facultatif, sous le message, porte ce que l'utilisateur règle avant de confirmer (les minutes à
  ajouter à une partie, le texte d'un indice). L'action ne se désactive jamais parce que ce contenu
  est incomplet : confirmée, l'écran dit ce qui manque dans le dialogue ou la feuille (une erreur
  sous le champ, un rappel sous les choix), qui restent ouverts.
- **`ESBottomSheet`** : une tâche courte avec une saisie (écrire un indice), qui monte du bas de
  l'écran, au-dessus du clavier, ouverte en entier d'un coup : un titre, un message facultatif, le
  contenu à saisir, l'action et une sortie, comme `ESDialog`. On la ferme en la glissant vers le bas
  ou en touchant à côté, sauf pendant `isConfirmLoading`. Une question avant une action reste un
  `ESDialog`. **Une feuille s'ouvre toujours vide** : ce que la précédente tenait (un texte, une image
  choisie, une erreur), envoyé ou non, ne revient jamais ; l'écran le remet à zéro à chaque
  ouverture, son ViewModel compris, qui vit plus longtemps que la feuille.
- **`ESScreenStructure`** : le cadre de chaque écran, qui garde son contenu hors des barres
  système et du clavier (`safeDrawing`) et lui passe ces marges (`PaddingValues`). Un toucher hors
  d'un champ et d'un bouton retire le focus, ce qui ferme le clavier : iOS le garde sinon, sur les
  boutons qu'il cache. Une `bottomBar` facultative (le lancement d'une partie, en salle d'attente) reste fixée en bas,
  au-dessus des barres système, sur le fond de l'écran : le contenu défile au-dessus d'elle, et
  l'écran ne gère pas ses insets. Un `background` facultatif dessine sur le fond de l'écran, sous les barres
  et le contenu : la barre du haut (`ESTopAppBar`) est transparente, et
  le fond se voit au travers. Un écran affiche
  un message court par un `ESSnackbarState` (`rememberESSnackbarState()`) donné à
  `ESScreenStructure` ; `show` dit si son action a été touchée. Il ne voit jamais `Scaffold` ni
  `SnackbarHostState` de Material.
- Les previews d'un composant parcourent ses combinaisons `Style` × `Size`, avec un
  `PreviewParameterProvider`. Elles n'utilisent que des ressources du module, et `@Preview`
  directement.
- La classe `Res` générée (`fr.skyle.escapy.designsystem.resources`) est `internal` au module : une
  ressource du design system qu'un écran affiche aussi passe par un accesseur public dédié.
- **Un composant ou une variante n'est ajouté qu'avec le premier écran qui en a besoin.** Le lot 4
  a fait une exception assumée : il a construit d'avance les composants des écrans du compte
  (lot 5), pour les poser avant eux. Les composants des écrans de jeu (minuteur en chiffres
  tabulaires, saisie de code façon cadenas, carte d'un indice, victoire et défaite) arrivent avec
  leur lot.
- **`ESStepper`** : un libellé, la valeur écrite par l'écran, et un bouton de chaque côté, désactivé
  au bout de la plage : une borne n'est pas une condition qui manque, le bouton n'a rien à faire et
  l'écran le montre (la valeur ne bouge plus). La valeur est relue par le lecteur d'écran à chaque changement. À partir d'une
  police agrandie à 150 %, la valeur et ses boutons passent sous le libellé, qui sinon se couperait
  au milieu des mots. Il sert la
  durée et le maximum de joueurs d'une partie.
- **`ESChoiceRow`** : une ligne à choisir, avec un titre et une précision facultative ; `SINGLE`
  (un bouton radio, un seul choix parmi plusieurs) ou `MULTIPLE` (une case, qui se coche seule). Toute
  la ligne se touche et se lit comme un seul contrôle. Elle sert le type, le déclencheur et la
  finale d'une mission.

### Icônes

- Des icônes **Tabler**, au trait (24 dp, un trait de 2), en vectoriel XML dans
  `composeResources/drawable/`, nommées `ic_<nom>.xml`. Le module n'a que celles que ses composants
  dessinent ; les icônes d'un écran vivent dans `shared` et arrivent avec lui.
- Une icône se prend en SVG dans le jeu `tabler` d'Iconify (`<nom>`, au trait), puis devient un
  vecteur que Compose Resources lit : chaque forme devient un `path` (un cercle ou un rectangle est
  réécrit en tracé), le trait garde son épaisseur, ses bouts et ses angles (`android:strokeWidth`,
  `android:strokeLineCap`, `android:strokeLineJoin`) en `android:strokeColor="#FFFFFFFF"`, un
  remplissage devient `android:fillColor="#FFFFFFFF"` ; la couleur vient du composant. Une flèche
  dans le sens de lecture garde `android:autoMirrored="true"`. Une icône mal adaptée fait planter
  l'app à son premier affichage. Origine et licence (MIT, créditée dans l'écran « À propos ») :
  `designSystem/ICONS.md`.

### Catalogue

`ESCatalog` montre tous les composants sur un écran, pour les regarder sur un appareil. Il ne fait
pas partie de la navigation : seul un build debug l'ouvre, à la demande.

```bash
adb shell am start -n fr.skyle.escapy.debug/fr.skyle.escapy.ui.MainActivity --ez catalog true   # Android
SIMCTL_CHILD_ESCAPY_CATALOG=1 xcrun simctl launch booted fr.skyle.escapy                        # iOS
```

Un composant qui s'ajoute s'ajoute au catalogue, et se regarde sur les deux plateformes, à une
police agrandie aussi.
