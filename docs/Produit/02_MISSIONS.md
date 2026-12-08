## Missions

Une mission est une épreuve que les joueurs résolvent dans l'app. Ce document fixe ses règles. Tout
est codé (lots 8a, 8b et 12a, et les essais limités, voir [../ROADMAP.md](../ROADMAP.md)). Le
contrat des fonctions est dans [../Backend/README.md](../Backend/README.md).

**Toute la logique d'une mission vit sur le serveur** (voir
[ADR-0004](../adr/0004-firestore-et-le-serveur-source-de-verite.md)) : la comparaison d'une réponse,
le déblocage, la détection des mots-clés du chat, la victoire. Le client envoie une tentative et
affiche ce que le serveur écrit. Il ne reçoit jamais une réponse attendue, et une mission verrouillée
n'existe pas pour lui : son document n'est créé, côté partie, qu'à son déblocage. Même un client
modifié ne peut donc ni lire une réponse ni voir une mission avant l'heure.

### Types

| Type | Saisie | Comparaison |
|---|---|---|
| `CODE` | De 3 à 6 chiffres, de longueur fixe, sur des molettes façon cadenas | Exacte, comme une chaîne : les zéros de tête comptent |
| `TEXT` | Un mot ou une phrase | Normalisée : sans casse, sans accents, sans ponctuation autour des mots, espaces réduits, apostrophes typographiques et ligatures ramenées |
| `QR` | Le scan du QR code de la mission, imprimé et caché par le MJ | Le jeton du code, comparé sur le serveur ; une mission `QR` n'a pas de réponse à écrire |

- Une mission accepte **plusieurs réponses** (synonymes, orthographes), dix au plus ; les codes d'une
  mission ont tous la même longueur.
- Le client peut vérifier une saisie pour l'ergonomie (la longueur d'un code, un champ vide), jamais
  décider qu'elle est juste.
- Plus tard : choix multiple, photo validée par le MJ.

### Déclencheurs

| Déclencheur | La mission devient visible… |
|---|---|
| `MANUAL` | quand le MJ la débloque |
| `ON_START` | au lancement de la partie |
| `AFTER_MISSION(missionId)` | quand la mission ciblée est réussie |
| `CHAT_KEYWORD(mots)` | quand un joueur écrit un des mots ou une des phrases dans le chat, partie en cours |
| `QR_SCAN` | quand un membre scanne le QR code qui la déclenche, partie en cours |

Le MJ peut toujours débloquer une mission à la main, quel que soit son déclencheur, et la valider à
la place des joueurs s'ils ont trouvé « en vrai ».

- Une mission n'en suit jamais une autre qui la suit déjà, même par d'autres : un cercle ne se
  débloquerait jamais. L'éditeur ne propose pas ces missions, le serveur les refuse.
- Le MJ crée et modifie les missions en salle d'attente comme pendant la partie (une mission
  improvisée). Une mission ajoutée ou modifiée en jeu se débloque aussitôt si son déclencheur est
  déjà passé (au lancement, ou après une mission déjà réussie).
- Supprimer une mission fait passer celles qui la suivaient en déblocage manuel.
- 30 missions par partie au plus.
- **Un mot-clé du chat** se trouve en mots entiers, normalisé comme une réponse `TEXT`, tout ce qui
  n'est ni lettre ni chiffre compté comme un espace (apostrophes, traits d'union, points de
  suspension, guillemets, barres) : « l'escalier » et « escalier… » contiennent « escalier », « peu importe »
  ne contient pas « porte », une phrase se trouve dans l'ordre où elle est écrite. Seuls les
  messages des joueurs comptent : un indice du MJ qui cite le mot ne débloque rien par accident. Un
  message écrit pendant une pause ne débloque rien, comme une réponse y est refusée. Une mission a de
  1 à 10 mots-clés, de 50 caractères au plus. Un mot-clé déjà écrit avant que la mission ne soit
  créée ne compte pas : seul un nouveau message la débloque. Une mission débloquée pendant que le
  chat est ouvert s'y dit, en haut, avec une vibration (« Nouvelle mission : … », « Voir » ramène à
  l'écran de jeu), chez les joueurs comme chez le MJ : le mot qui l'a débloquée vient souvent d'y
  être écrit.

### QR codes

Le MJ imprime les QR codes de ses missions et les cache dans la maison : un code **résout** une
mission `QR`, un autre **débloque** une mission déclenchée par `QR_SCAN`. Une mission `QR`
déclenchée par `QR_SCAN` a les deux.

- Le serveur tire chaque code au hasard à la création de la mission et le garde tant qu'elle existe,
  même modifiée. Une partie créée depuis un scénario reprend ses codes : imprimés une fois, ils
  servent à chaque partie du scénario.
- Le code ne contient pas la partie : `ESCAPY-MISSION:` suivi du jeton. Il se lit avec le scanner de
  l'écran de jeu, jamais avec celui de l'accueil, qui lit les codes des parties.
- Seul le MJ voit les codes, dans l'éditeur de mission, une fois la mission enregistrée. Il les
  partage en image, le code et sous lui le titre de la mission et ce qu'il fait, pour l'imprimer,
  l'enregistrer ou l'envoyer. Les joueurs ne les reçoivent jamais.
- Les joueurs scannent depuis l'écran de jeu : le bouton de la barre du haut, toujours là pendant la
  partie (un code qui débloque n'a pas de carte), ou celui de la carte d'une mission `QR`. Un code qui
  résout ou débloque une mission referme le scanner, et l'écran de jeu dit ce qu'il a fait
  (« Mission résolue : … », « Nouvelle mission : … ») ; pas la mission finale qui fait la victoire,
  que la fin dit. Un code qui a déjà servi, le code d'une partie ou un code étranger se disent sur
  le scanner, qui reste ouvert ; les deux derniers sans être envoyés au serveur.
- Le code d'une mission encore verrouillée se lit comme un code inconnu : un joueur qui le trouve
  trop tôt n'apprend rien. Scanné de nouveau, un code ne fait rien de plus.
- Le journal du MJ dit qui a scanné quoi.

### États

Une mission est **verrouillée** (elle n'existe pas encore côté partie), **active** (visible, à
résoudre), **réussie** (avec son heure, serveur, et qui l'a résolue) ou **fermée** (ses essais sont
épuisés, voir « Essais limités »).

### Mission finale

Une ou plusieurs missions sont marquées « finale ». Les réussir toutes déclenche la victoire, que
les joueurs les aient résolues ou que le MJ les ait validées. Seule une mission réussie fait gagner :
ni une modification ni une suppression. Une partie sans mission finale ne se gagne pas, elle finit
sur le temps ou à la main.

### Essais limités

Une mission qui n'est pas essentielle à l'histoire peut n'accepter qu'un nombre d'essais : le MJ le
règle en la créant ou en la modifiant, dans un scénario comme dans une partie, de 1 à 10, sans limite
par défaut. Une partie créée depuis un scénario reprend la limite de chaque mission.

- Jamais sur une mission finale, que l'histoire attend, ni sur une mission `QR`, dont les scans ne
  comptent pas : l'éditeur ne propose pas le réglage, le serveur le refuse.
- Chaque mauvaise réponse consomme un essai ; la bonne réponse résout la mission comme sans limite.
  Le compte est celui des mauvaises réponses de la mission, tous joueurs confondus (celles du
  récapitulatif). Une réponse refusée (pause, trop de réponses dans la minute) ne compte pas.
- Les joueurs voient leurs essais restants sur la carte de la mission : un point par essai, plein
  tant qu'il reste, et le nombre en toutes lettres, que lit un lecteur d'écran ; le dernier se dit
  « Dernier essai ». Le MJ lit les essais restants sous l'état de la mission.
- La mauvaise réponse qui épuise le dernier essai **ferme** la mission : elle ne se résout plus, et
  la carte dit « Sans essai restant, la mission se ferme : l'histoire continue sans elle. ». Le
  serveur refuse toute réponse à une mission fermée (`MISSION_CLOSED`) : un joueur qui répond en
  même temps que celui qui a épuisé le dernier essai le lit en message d'erreur.
- **L'histoire continue sans elle** : les missions qui la suivent (`AFTER_MISSION`) se débloquent
  comme après une mission réussie, et une mission ajoutée en jeu après une mission fermée se débloque
  aussitôt. Une mission fermée ne fait jamais gagner, et un indice préparé qui attend sa résolution
  ne part pas.
- Le MJ garde la main : il valide une mission fermée à la place des joueurs, comme une autre. En
  jeu, relever ou retirer la limite rouvre une mission fermée ; l'abaisser sous les mauvaises
  réponses déjà données la ferme aussitôt, avec ce qui la suit.
- Le récapitulatif de fin dit « Fermée » pour une mission fermée, au lieu de « Non résolue ».

### Anti-force brute

10 réponses par mission au plus sur la minute écoulée, tous joueurs confondus, côté serveur : une
minute qui glisse, la 11e passe dès que la plus ancienne des dix a plus d'une minute. Une réponse
fausse compte. Une partie en pause refuse les réponses et les scans. Un QR code porte 80 bits tirés
au hasard : il ne se devine pas, un scan ne compte pas les essais.

### Journal du MJ

Le MJ lit le journal de la partie, dans un écran à part ouvert depuis son écran de jeu : chaque
réponse envoyée (qui, le texte, juste ou fausse), chaque mission débloquée et pourquoi (au lancement,
après une autre, à la main, par un mot-clé et qui l'a écrit, par un QR code et qui l'a scanné),
chaque mission résolue par un scan, chaque validation, chaque mission fermée faute d'essais, avec
l'heure. Les
joueurs ne le lisent pas : il contient les réponses tentées. Le journal complet de la partie (indices,
temps ajouté, fin) viendra en v1.1.

### Latence

Une réponse validée apparaît chez tous les joueurs en une centaine de millisecondes quand la
fonction est chaude (voir [ADR-0003](../adr/0003-firebase-en-kotlin-commun-avec-gitlive.md)).
Pendant l'appel, l'écran montre que la réponse est en cours de vérification, sans préjuger du
résultat.

### Idées

- Un indice préparé rattaché à une mission, ses paliers dans leur ordre, est fait (lot 12c-1) ; le MJ
  qui voit « mission bloquée depuis 10 min, envoyer l'indice ? » reste une idée. L'envoi automatique est fait (lot 12b) : un indice préparé part seul quand une
  mission est résolue, ou après un temps de jeu, ou avant la fin, sauf si une mission est résolue
  d'ici là ; le maître du jeu peut annuler un envoi automatique en cours de partie.
