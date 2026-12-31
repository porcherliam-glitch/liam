# Liam Client (Minecraft Java 1.21.11)

Ein eigener Client als **Fabric-Mod** mit 64 Einträgen im Menü: Kampf, Bewegung, Spieler, Optik, Kosmetik und Anzeigen.

## Installieren (Windows)

1. **Fabric installieren:** Auf <https://fabricmc.net/use/installer/> den Installer für Windows laden, starten, als Minecraft-Version **1.21.11** wählen und auf „Installieren“ klicken. Der Minecraft-Launcher sollte dabei geschlossen sein.
2. **Fabric API laden:** Auf <https://modrinth.com/mod/fabric-api> die Datei für **1.21.11** herunterladen.
3. **Mods-Ordner öffnen:** `Windows-Taste + R` drücken, `%appdata%\.minecraft` eingeben, Enter. Dort den Ordner `mods` öffnen (falls er fehlt: neu anlegen).
4. **Beide Dateien hineinkopieren:** die Fabric API und `liamclient-1.21.11-0.2.0.jar`. Eine ältere `liamclient`-Datei vorher löschen.
5. Im Minecraft-Launcher das Profil **fabric-loader-1.21.11** auswählen und spielen.

## Bedienung

| Taste | Wirkung |
|---|---|
| **Rechte Umschalttaste** | Menü öffnen und schließen |
| **C** (halten) | Zoom |
| **Linke Alt-Taste** (halten) | Freelook |
| **Mittlere Maustaste** auf einen Spieler | Freund an/aus (Freunde werden nicht angegriffen) |

Im Menü:
- **Linksklick** auf ein Modul: an oder aus
- **Rechtsklick** oder Pfeil: Einstellungen und **eigene Taste** für das Modul
- **Stern:** zu den Favoriten
- **Einfach tippen:** Module suchen
- **HUD ändern:** Anzeigen mit der Maus verschieben

Alles wird in `.minecraft\config\liamclient.json` gespeichert.

## Module

| Kategorie | Module |
|---|---|
| Kampf | Aura, TriggerBot, Aim Assist, AutoClicker, AutoTotem, AutoArmor, AutoWeapon, Shield Breaker, HitBoxes, W-Tap |
| Bewegung | Auto Sprint, Fly, Speed, NoFall, Step, NoSlow, InventoryMove, No Jump Delay, ElytraFly, Auto Parkour, Scaffold |
| Spieler | AutoEat, AutoTool, AutoRespawn, AutoReconnect, ChestStealer, Fast Use, No Break Delay, AutoDisconnect, Auto GG |
| Optik | ESP, ItemESP, StorageESP, Tracers, Trajectories, XRay, Fullbright, Zoom, Freecam, Freelook, NoWeather, TimeChanger, Removals, Eigenes Fadenkreuz, Block Overlay, Todespunkt |
| Kosmetik | China Hat, Jump Circles, Player Trail, HitFX, ViewModel |
| Anzeigen | Info-Leiste, Koordinaten, Tastenanzeige, CPS, Rüstung, Tastenliste, Aktive Module, Trank-Anzeige, Ziel-Anzeige, Tempo, Inventar |
| Sonstiges | Freunde, Client-Einstellungen (Farbe, Meldungen) |

## Wichtig zu wissen

- **Sperre möglich:** Kampf-, Bewegungs- und XRay-Module gelten auf fast allen Servern als Cheats. Dort kannst du dafür gesperrt werden. In der eigenen Welt oder auf einem Server, der es erlaubt, ist das kein Problem.
- **Kein Verstecken:** Der Client versucht nicht, sich vor Anti-Cheat oder Screenshare-Kontrollen zu verbergen.
- **XRay und Sodium:** XRay funktioniert nur ohne Grafik-Mods wie Sodium.

## Selbst bauen

Nötig ist Java 21 (zum Beispiel <https://adoptium.net>).

```
gradlew build              -> fertige Datei in build/libs/
gradlew runClient          -> Minecraft mit der Mod zum Ausprobieren
gradlew runClientGameTest  -> automatischer Test im Spiel
```

## Aufbau des Codes (`src/main/java/de/liamclient/`)

| Ordner / Datei | Inhalt |
|---|---|
| `Modules.java` | Die Liste aller Module |
| `module`, `setting`, `config` | Grundgerüst, Einstellungen, Speichern |
| `gui` | Menü, Farben, Verschiebe-Ansicht, Meldungen |
| `combat`, `movement`, `player`, `visual`, `cosmetic`, `hud`, `misc` | Die Module |
| `mixin` | Die Eingriffe ins Spiel |

Neues Modul: Klasse im passenden Ordner anlegen und in `Modules.java` zweimal eintragen (Feld und Liste). Menü, Taste und Speichern kommen von selbst.
