# Gym-Log als Android-App

Das Projekt enthält deine Web-App (Ordner `www`) als fertiges Android-Projekt (Capacitor, Ordner `android`).
Die Schriften sind eingebaut, die App läuft also komplett ohne Internet.

## Weg A: APK in der Cloud bauen (ohne Android Studio)

1. Auf https://github.com ein kostenloses Konto anlegen und ein neues, privates Repository erstellen (Name z. B. `gym-log`).
2. Das Projekt mit Git hochladen. Im entpackten Ordner:
   ```
   git init -b main
   git add .
   git commit -m "Gym-Log"
   git remote add origin https://github.com/DEIN-NAME/gym-log.git
   git push -u origin main
   ```
   (Per Browser-Upload geht es auch, aber der versteckte Ordner `.github` muss mit hochgeladen werden.)
3. Im Repository auf **Actions** gehen. Der Lauf „APK bauen“ startet automatisch und dauert etwa 5 bis 10 Minuten.
4. Nach dem Lauf unten bei **Artifacts** die Datei **Gym-Log-APK** herunterladen, entpacken und `app-debug.apk` aufs Handy übertragen.

## Weg B: Mit Android Studio bauen

1. Node.js und Android Studio installieren.
2. Im Projektordner `npm install` ausführen, danach `npx cap open android`.
3. In Android Studio: **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. Die APK liegt danach in `android/app/build/outputs/apk/debug/app-debug.apk`.

## Auf dem Handy installieren

1. `app-debug.apk` aufs Handy kopieren (USB, Cloud, E-Mail).
2. Antippen. Android fragt, ob Apps aus dieser Quelle installiert werden dürfen. Einmal erlauben.
3. Installieren und „Gym-Log“ öffnen.

## Wichtig

- Deine Trainingsdaten liegen nur in der App auf dem Handy. **Deinstallieren löscht sie.**
- Neue Versionen installierst du einfach über die alte App. Das klappt, weil alle Builds mit demselben Schlüssel (`android/app/gymlog-debug.keystore`) signiert sind. Der Schlüssel ist nur für den privaten Gebrauch gedacht, nicht für den Play Store.
- Daten aus der Web-Version übernehmen: In der Web-Version auf **Verlauf > Daten sichern > Kopieren** tippen, den Text in eine Notiz oder Nachricht an dich selbst einfügen. In der App dann **Verlauf > Daten sichern**, den Text bei „Wiederherstellen“ einfügen und auf **Zusammenführen** tippen.
- Sichere deine Daten regelmäßig auf diesem Weg. Mit der Funktion **Teilen** kannst du den Text direkt an eine andere App schicken.
- Änderungen an der App machst du in `www/index.html`. Danach `npx cap sync android` und neu bauen.
