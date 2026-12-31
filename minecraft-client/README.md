# Liam Client (Minecraft Java 1.21.11)

Ein eigener kleiner Client als **Fabric-Mod**: Anzeigen auf dem Bildschirm, ein Menü und ein paar Komfortfunktionen.

## Installieren (Windows)

1. **Fabric installieren:** Auf <https://fabricmc.net/use/installer/> den Installer für Windows laden, starten, als Minecraft-Version **1.21.11** wählen und auf „Installieren“ klicken. Der Minecraft-Launcher sollte dabei geschlossen sein.
2. **Fabric API laden:** Auf <https://modrinth.com/mod/fabric-api> die Datei für **1.21.11** herunterladen.
3. **Mods-Ordner öffnen:** `Windows-Taste + R` drücken, `%appdata%\.minecraft` eingeben, Enter. Dort den Ordner `mods` öffnen (falls er fehlt: neu anlegen).
4. **Beide Dateien hineinkopieren:** die Fabric API und `liamclient-1.21.11-0.1.0.jar`.
5. Im Minecraft-Launcher das Profil **fabric-loader-1.21.11** auswählen und spielen.

## Bedienung

| Taste | Wirkung |
|---|---|
| **Rechte Umschalttaste** | Menü öffnen und schließen |
| **C** (halten) | Zoom |

Im Menü schaltest du jede Funktion mit einem Klick an oder aus. Über **„Anzeigen verschieben“** ziehst du die Kästen mit der Maus an die gewünschte Stelle. Die Einstellungen werden automatisch gespeichert (`.minecraft\config\liamclient.json`). Beide Tasten kannst du unter *Optionen > Steuerung* ändern.

## Funktionen

| Funktion | Am Anfang |
|---|---|
| FPS-Anzeige | an |
| Koordinaten mit Blickrichtung | an |
| CPS (Klicks pro Sekunde, links und rechts) | an |
| Tastenanzeige (WASD, Maustasten, Leertaste) | an |
| Ping | an |
| Rüstung und Haltbarkeit | an |
| Uhrzeit | aus |
| Zoom | an |
| Automatisch sprinten | aus |
| Helle Nacht (Fullbright) | aus |

**Hinweis für Server:** Manche Server verbieten einzelne Funktionen (vor allem Fullbright, Zoom oder Auto-Sprint). Sieh vorher in die Serverregeln.

## Selbst bauen

Nötig ist Java 21 (zum Beispiel <https://adoptium.net>).

```
gradlew build              -> fertige Datei in build/libs/
gradlew runClient          -> Minecraft mit der Mod zum Ausprobieren
gradlew runClientGameTest  -> automatischer Test im Spiel
```

## Aufbau des Codes (`src/main/java/de/liamclient/`)

| Ordner | Inhalt |
|---|---|
| `module` | Grundgerüst: eine Funktion = ein `Module`, eine Anzeige = ein `HudModule` |
| `hud` | Die Anzeigen |
| `feature` | Zoom, Auto-Sprint, Fullbright |
| `gui` | Menü und Verschiebe-Ansicht |
| `mixin` | Die drei Eingriffe ins Spiel (Zoom, Klicks, Helligkeit) |
| `config` | Speichern und Laden der Einstellungen |

Neue Funktion: Klasse in `hud` oder `feature` anlegen und in `LiamClient` mit `MODULES.add(...)` eintragen. Menü und Speichern übernehmen sie von selbst.
