# Fonts

The fonts of `src/commonMain/composeResources/font/`, each under the
[SIL Open Font License 1.1](https://openfontlicense.org), which lets an app embed them:

- **Exo 2** (`exo2_*.ttf`), by The Exo 2 Project Authors: most of the texts.
- **Bungee** (`bungee_regular.ttf`), by The Bungee Project Authors
  ([licence](licenses/OFL-bungee.txt)): the banner of the home, in capitals.
- **Fredoka** (`fredoka_*.ttf`), by The Fredoka Project Authors
  ([licence](licenses/OFL-fredoka.txt)): the words under that banner. Taken
  from the variable font of [Google Fonts](https://fonts.google.com/specimen/Fredoka) and instanced at
  400, 500 and 600 (`fonttools varLib.instancer`), the weights the app uses.

All from [Google Fonts](https://fonts.google.com). Bungee and Fredoka draw neither Cyrillic nor CJK:
in Russian, Japanese, Korean and Chinese the system draws those letters in its own font.
