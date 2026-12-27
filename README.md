# Feder Note für Android

Listen, wiederkehrende Aufgaben und Erinnerungen. Gegenstück zu Feder Note auf dem Laptop (Fedora).

**Herunterladen:** [neueste Version](https://github.com/Lianeh-pixel/feder-pad-android/releases/latest), dort die `.apk` antippen.

## So hängt alles zusammen
- Jede Liste ist eine Textdatei (`Haushalt.md`, `Einkaufen.md` …) im HiDrive-Ordner **Dokumente/Notes**.
- Auf dem Laptop liegt der Ordner in `~/HiDrive/Dokumente/Notes` (rclone).
- Auf dem Handy gleicht die App **Files** den Ordner `Dokumente` (mit Unterordnern) nach `HiDrive/Dokumente` ab. Notes liest und schreibt dort.
  Feder Note braucht dafür keine eigene HiDrive-Anmeldung.

## Einrichten
1. In Files bei HiDrive den Ordner „Dokumente“ zum Abgleich anhaken.
2. Notes öffnen, „Ordner wählen“, dann `HiDrive › Dokumente › Notes` auswählen (Ordner „Notes“ vorher anlegen, falls er fehlt).

Der Signierschlüssel liegt nicht im Projekt, sondern als GitHub-Geheimnis (`PAD_KEYSTORE_B64`, `PAD_KEYSTORE_PASSWORD`).
