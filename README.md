# Feder Pad für Android

Listen, wiederkehrende Aufgaben und Erinnerungen. Gegenstück zu Feder Pad auf dem Laptop (Fedora).

**Herunterladen:** [neueste Version](https://github.com/Lianeh-pixel/feder-pad-android/releases/latest), dort die `.apk` antippen.

## So hängt alles zusammen
- Jede Liste ist eine Textdatei (`Haushalt.md`, `Einkaufen.md` …) im HiDrive-Ordner **Notizen**.
- Auf dem Laptop liegt der Ordner in `~/HiDrive/Notizen` (rclone).
- Auf dem Handy gleicht die App **Files** den Ordner nach `HiDrive/Notizen` ab. Feder Pad liest und schreibt dort.
  Feder Pad braucht dafür keine eigene HiDrive-Anmeldung.

## Einrichten
1. In Files bei HiDrive den Ordner „Notizen“ zum Abgleich anhaken.
2. Feder Pad öffnen, „Ordner wählen“, dann `HiDrive › Notizen` auswählen.

Der Signierschlüssel liegt nicht im Projekt, sondern als GitHub-Geheimnis (`PAD_KEYSTORE_B64`, `PAD_KEYSTORE_PASSWORD`).
