// The page of a link to a game: https://<site>/join/<code>. An app that holds the link opens it
// before this page; otherwise the page shows the code, opens the app by its scheme on a tap, and
// leads to the store. The code is checked as the app checks it, and written as text only.
(function () {
  "use strict";

  var ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
  var LENGTH = 6;

  var TEXTS = {
    en: {
      title: "Join a game of Escapy",
      codeLabel: "Code of the game",
      open: "Open in Escapy",
      install: "No app yet? Install Escapy, then type this code on its home screen.",
      iphone: "Escapy is coming soon to the App Store.",
      store: "Get it on Google Play",
      invalid: "This link does not lead to a game. Ask the game master for its code."
    },
    fr: {
      title: "Rejoindre une partie Escapy",
      codeLabel: "Code de la partie",
      open: "Ouvrir dans Escapy",
      install: "Pas encore l’app ? Installez Escapy, puis entrez ce code depuis son accueil.",
      iphone: "Escapy arrive bientôt sur l’App Store.",
      store: "Disponible sur Google Play",
      invalid: "Ce lien ne mène à aucune partie. Demandez son code au maître du jeu."
    },
    de: {
      title: "Einem Escapy-Spiel beitreten",
      codeLabel: "Code des Spiels",
      open: "In Escapy öffnen",
      install: "Noch keine App? Installiere Escapy und gib diesen Code auf dem Startbildschirm ein.",
      iphone: "Escapy kommt bald in den App Store.",
      store: "Jetzt bei Google Play",
      invalid: "Dieser Link führt zu keinem Spiel. Frag den Spielleiter nach dem Code."
    },
    es: {
      title: "Unirse a una partida de Escapy",
      codeLabel: "Código de la partida",
      open: "Abrir en Escapy",
      install: "¿Aún no tienes la app? Instala Escapy y escribe este código en su pantalla de inicio.",
      iphone: "Escapy llegará pronto a la App Store.",
      store: "Disponible en Google Play",
      invalid: "Este enlace no lleva a ninguna partida. Pide el código al director de juego."
    },
    it: {
      title: "Unisciti a una partita di Escapy",
      codeLabel: "Codice della partita",
      open: "Apri in Escapy",
      install: "Non hai ancora l’app? Installa Escapy, poi inserisci questo codice nella schermata iniziale.",
      iphone: "Escapy arriverà presto sull’App Store.",
      store: "Disponibile su Google Play",
      invalid: "Questo link non porta a nessuna partita. Chiedi il codice al game master."
    },
    ja: {
      title: "Escapy のゲームに参加",
      codeLabel: "ゲームのコード",
      open: "Escapy で開く",
      install: "アプリをお持ちでない方は、Escapy をインストールしてホーム画面でこのコードを入力してください。",
      iphone: "Escapy は近日 App Store に登場します。",
      store: "Google Play で手に入れよう",
      invalid: "このリンクはゲームにつながっていません。ゲームマスターにコードを聞いてください。"
    },
    ko: {
      title: "Escapy 게임 참가",
      codeLabel: "게임 코드",
      open: "Escapy에서 열기",
      install: "아직 앱이 없나요? Escapy를 설치한 뒤 홈 화면에서 이 코드를 입력하세요.",
      iphone: "Escapy가 곧 App Store에 출시됩니다.",
      store: "Google Play에서 받기",
      invalid: "이 링크는 게임으로 연결되지 않습니다. 게임 마스터에게 코드를 물어보세요."
    },
    nl: {
      title: "Doe mee aan een Escapy-spel",
      codeLabel: "Code van het spel",
      open: "Openen in Escapy",
      install: "Nog geen app? Installeer Escapy en typ deze code op het startscherm.",
      iphone: "Escapy komt binnenkort naar de App Store.",
      store: "Ontdek het op Google Play",
      invalid: "Deze link leidt niet naar een spel. Vraag de spelleider om de code."
    },
    pt: {
      title: "Entrar em uma partida do Escapy",
      codeLabel: "Código da partida",
      open: "Abrir no Escapy",
      install: "Ainda não tem o app? Instale o Escapy e digite este código na tela inicial.",
      iphone: "O Escapy chega em breve à App Store.",
      store: "Disponível no Google Play",
      invalid: "Este link não leva a nenhuma partida. Peça o código ao mestre do jogo."
    },
    ru: {
      title: "Присоединиться к игре Escapy",
      codeLabel: "Код игры",
      open: "Открыть в Escapy",
      install: "Ещё нет приложения? Установите Escapy и введите этот код на главном экране.",
      iphone: "Escapy скоро появится в App Store.",
      store: "Доступно в Google Play",
      invalid: "Эта ссылка не ведёт к игре. Спросите код у ведущего."
    },
    tr: {
      title: "Bir Escapy oyununa katıl",
      codeLabel: "Oyun kodu",
      open: "Escapy’de aç",
      install: "Uygulama henüz yok mu? Escapy’yi yükleyin ve bu kodu ana ekranda girin.",
      iphone: "Escapy yakında App Store’da.",
      store: "Google Play’den edinin",
      invalid: "Bu bağlantı bir oyuna çıkmıyor. Kodu oyun yöneticisinden isteyin."
    },
    zh: {
      title: "加入 Escapy 游戏",
      codeLabel: "游戏代码",
      open: "在 Escapy 中打开",
      install: "还没有应用？安装 Escapy，然后在主屏幕输入此代码。",
      iphone: "Escapy 即将登陆 App Store。",
      store: "在 Google Play 上获取",
      invalid: "此链接没有指向任何游戏。请向游戏主持人索取代码。"
    }
  };

  function language() {
    var preferred = navigator.languages && navigator.languages.length ? navigator.languages : [navigator.language || "en"];
    for (var i = 0; i < preferred.length; i++) {
      var tag = String(preferred[i]).toLowerCase().split("-")[0];
      if (TEXTS[tag]) return tag;
    }
    return "en";
  }

  // The code of the path, cleaned as the app cleans it, or null
  function codeOf(pathname) {
    var segments = pathname.split("/").filter(function (segment) { return segment.length > 0; });
    if (segments.length !== 2 || segments[0] !== "join") return null;
    var code;
    try {
      code = decodeURIComponent(segments[1]).replace(/\s+/g, "").toUpperCase();
    } catch (error) {
      return null;
    }
    if (code.length !== LENGTH) return null;
    for (var i = 0; i < code.length; i++) {
      if (ALPHABET.indexOf(code.charAt(i)) < 0) return null;
    }
    return code;
  }

  function show(id, text) {
    var element = document.getElementById(id);
    if (text !== undefined) element.textContent = text;
    element.hidden = false;
    return element;
  }

  var lang = language();
  var texts = TEXTS[lang];
  document.documentElement.lang = lang;
  document.title = texts.title;
  document.getElementById("title").textContent = texts.title;

  var code = codeOf(window.location.pathname);
  if (code === null) {
    show("invalid", texts.invalid);
    return;
  }

  show("game");
  document.getElementById("code-label").textContent = texts.codeLabel;
  document.getElementById("code").textContent = code.slice(0, 3) + " " + code.slice(3);
  // The app opens on a tap only, never on its own
  var open = document.getElementById("open");
  open.textContent = texts.open;
  open.href = "escapy://join/" + code;

  // An iPad asks for the page of a Mac: its touch screen tells it apart
  var userAgent = navigator.userAgent;
  var isIphone = !/Android/.test(userAgent) &&
    (/iPhone|iPad|iPod/.test(userAgent) || (/Macintosh/.test(userAgent) && navigator.maxTouchPoints > 1));
  if (isIphone) {
    show("install", texts.iphone);
  } else {
    show("install", texts.install);
    show("store", texts.store);
  }
})();
