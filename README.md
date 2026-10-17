# SaveNow

Android-App, die im **Teilen-Menü** erscheint und geteilte Dateien direkt **lokal auf dem Gerät**
in einem frei wählbaren Ordner speichert – ohne Umweg über WhatsApp, OneDrive & Co.

## Funktionen

- **Share-Ziel** für `ACTION_SEND` und `ACTION_SEND_MULTIPLE` (alle Dateitypen). Geteilter Text
  (z. B. ein Link aus Chrome) wird als `.txt` gespeichert; der Betreff wird zum Dateinamen.
- **Zielordner** über den System-Ordnerdialog (Storage Access Framework), dauerhaft gespeichert.
- **Zwei Modi**
  - *Immer in Standardordner speichern* – kein Dialog, die App ist sofort wieder weg.
  - *Jedes Mal fragen* – bei einer Datei der „Speichern unter“-Dialog, bei mehreren die Ordnerauswahl.
- **Originale Dateinamen**; bei Konflikten automatisch `name (1).ext`, `name (2).ext`, …
- **Streamendes Kopieren** auf `Dispatchers.IO` mit 256-KB-Puffer, getestet mit 1,2-GB-Dateien.
  Bei längeren Vorgängen erscheint ein kleiner Fortschrittsdialog (abbrechbar).
- **Fehlerbehandlung**: kein Ordner → Auswahl öffnet sich direkt; Ordner weg oder Berechtigung
  entzogen → Hinweis und neue Auswahl; Lesefehler/Speicher voll → verständliche Meldung pro Datei,
  die übrigen Dateien werden trotzdem gespeichert. Halb geschriebene Dateien werden entfernt.
- **Hauptscreen** mit aktuellem Ordner, Modus-Schalter, Liste der zuletzt gespeicherten Dateien
  (antippen zum Öffnen) und „Ordner öffnen“.
- Deutsch/Englisch (folgt der Systemsprache), Hell/Dunkel nach System. Monochromes Design im Stil
  der EasyTotal-App: graue Fläche, weiße Gruppen-Karten, gedeckte Akzente.

## Datenschutz

Keine Berechtigungen, kein Internetzugriff, keine Analytics. Der Dateizugriff läuft ausschließlich
über das Storage Access Framework, daher erscheint nie eine Berechtigungsabfrage.
(Im Merged Manifest steht nur die app-interne Signatur-Permission
`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` aus androidx.core, die nie abgefragt wird.)

## Bauen

Voraussetzungen: JDK 17+ und Android SDK (Platform 37). Den SDK-Pfad entweder über `ANDROID_HOME`
oder in `local.properties` (`sdk.dir=…`) angeben.

```bash
./gradlew assembleDebug
```

Die APK liegt danach unter `app/build/outputs/apk/debug/app-debug.apk`.

```bash
./gradlew testDebugUnitTest      # Unit-Tests (Namenskonflikt-Logik)
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## CI & Releases

- **CI** ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)): führt bei jedem Push und Pull
  Request die Unit-Tests aus.
- **Release** ([`.github/workflows/release.yml`](.github/workflows/release.yml)): Ein Tag `v*`
  baut eine signierte Release-APK und veröffentlicht sie als GitHub-Release. Die Versionsnummer
  kommt aus dem Tag (`v1.2.3` → versionName `1.2.3`, versionCode `10203`).

```bash
git tag v1.0.1
git push origin v1.0.1
```

Benötigte Repository-Secrets: `SIGNING_KEYSTORE_BASE64` (Keystore, base64-kodiert),
`SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`.
Lokal lässt sich eine signierte Release-APK bauen, indem dieselben Variablen gesetzt werden
(statt des Base64-Secrets `SIGNING_STORE_FILE=/pfad/zum/keystore.jks`) und dann
`./gradlew assembleRelease` läuft. Ohne diese Variablen entsteht eine unsignierte Release-APK.

## Struktur

```
app/src/main/java/com/example/savenow/
├── SaveNowApp.kt            # Application, hält die Abhängigkeiten
├── domain/                  # Reine Logik & Modelle (FileNameResolver, SharedItem, …)
├── data/                    # DataStore-Einstellungen, SAF-Ordnerzugriff, FileSaver (Kopieren)
└── ui/
    ├── main/                # Hauptscreen (MainActivity, MainViewModel, MainScreen)
    ├── receive/             # Transparente Share-Activity, Intent-Parser, Dialoge
    └── theme/
```

Tech-Stack: Kotlin, Jetpack Compose (Material 3), ViewModel + StateFlow, Coroutines,
DataStore Preferences, androidx.documentfile, minSdk 26, targetSdk 37.
