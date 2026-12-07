# L'archive d'un scénario

Un scénario s'exporte depuis son écran (« Exporter le scénario ») en un fichier `.zip`, et s'importe
depuis la liste des scénarios (« Importer un scénario »), où il s'ouvre aussitôt. L'archive sert à
garder un scénario au-delà de ses 48 heures, à le donner, ou à l'écrire à la main sur un ordinateur.
Importée, elle crée toujours un nouveau scénario, qui compte parmi les 10 de l'utilisateur.

## Contenu

- `scenario.json` : le scénario, en JSON lisible (voir plus bas).
- `hints/<id>.jpg` : l'image de chaque indice qui en a une, au chemin que nomme l'indice.

L'archive peut être faite par l'app ou par un ordinateur : compressée ou non, avec un dossier autour
de tout, avec les fichiers qu'un Mac ajoute (`__MACOSX/`, `.DS_Store`), que l'app laisse de côté.
Elle refuse une archive chiffrée, ZIP64, de plus de 64 Mo ou de plus de 200 fichiers.

## scenario.json

```json
{
    "format": "escapy-scenario",
    "version": 1,
    "title": "Le manoir",
    "durationMinutes": 60,
    "hintLimit": null,
    "intro": "Minuit sonne au manoir.",
    "introSound": "GONG",
    "epilogueWon": "Le jour se lève.",
    "epilogueLost": "La nuit tombe.",
    "character": { "name": "Le gardien", "avatarId": 12 },
    "missions": [
        {
            "id": "safe",
            "title": "Le coffre",
            "statement": "Trouvez le code du coffre.",
            "type": "CODE",
            "answers": ["0427"],
            "trigger": { "type": "ON_START" },
            "isFinal": false
        }
    ],
    "hints": [
        { "id": "rug", "text": "Regardez sous le tapis.", "missionId": "safe", "trigger": { "type": "AFTER_PLAY", "minutes": 10 } },
        { "id": "map", "text": "", "image": "hints/map.jpg" }
    ]
}
```

- `format` et `version` sont obligatoires. Une version plus récente que celle de l'app est refusée,
  avec un message qui invite à la mettre à jour.
- Une clé inconnue est ignorée, une clé absente prend sa valeur par défaut (`null`, vide, `false`).
- Les règles sont celles de l'app : titre de 3 à 40 caractères, durée de 15 à 180 minutes par pas de
  5, intro et épilogues de 3 000 caractères au plus, personnage de 1 à 30 caractères avec un avatar
  de 1 à 50, son d'intro parmi `GONG`, `SUSPENSE`, `BELLS`, limite d'indices de 1 à 20 ou `null`.
- **Missions** (30 au plus), dans leur ordre :
  - `id` : 1 à 64 lettres, chiffres, `-` ou `_`, unique ; les déclencheurs et les indices le citent.
  - `type` : `CODE` (des chiffres, 3 à 6, la même longueur pour toutes les réponses), `TEXT` (un mot
    ou une phrase, comparés sans casse, accents ni ponctuation), `QR` (un QR code imprimé, sans
    réponse).
  - `answers` : 1 à 10 réponses acceptées, aucune pour `QR`.
  - `trigger` : `ON_START`, `MANUAL`, `AFTER_MISSION` (avec `missionId`, une autre mission, sans
    cercle), `CHAT_KEYWORD` (avec `keywords`, 1 à 10 mots), `QR_SCAN`.
  - `isFinal` : les missions finales résolues font la victoire.
  - `maxAttempts` : facultatif, les mauvaises réponses qu'accepte une mission avant de se fermer, de 1
    à 10 ; jamais sur une mission finale ni `QR`. Absent ou `null` : aucune limite.
  - `solveQrToken`, `unlockQrToken` : les codes des QR codes, écrits par l'export. Gardés à l'import
    (bien formés et chacun une fois), un QR code déjà imprimé marche dans le scénario importé ; sinon
    l'app en fabrique.
- **Indices** (20 au plus), dans leur ordre :
  - `text` : 1 à 1 000 caractères, ou la légende d'une image, qui peut être vide.
  - `image` : le chemin de son image JPEG dans l'archive, ou absent. L'image est traitée comme une
    photo choisie dans l'app : redressée, réduite, réencodée, sans ses métadonnées.
  - `missionId` : la mission qu'il aide à résoudre (les indices d'une mission sont ses paliers).
  - `trigger` : ce qui l'envoie seul, `AFTER_PLAY` ou `BEFORE_END` (avec `minutes`, et peut-être
    `unlessMissionId`), `AFTER_MISSION` (avec `missionId`), ou absent (à la main seulement).

Tout le scénario est vérifié par le serveur avant d'être créé : un seul défaut refuse l'archive
entière, et rien n'est créé. Les images s'envoient ensuite ; une image qui n'arrive pas retire son
indice, et l'app le dit.

Ni le propriétaire ni les dates ne sont dans l'archive. Elle peut contenir des secrets du jeu (les
réponses, les codes des QR codes) : la donner, c'est donner le scénario entier.
