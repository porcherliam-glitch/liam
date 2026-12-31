# NOVA Client (Minecraft Java 1.21.11)

Ein eigener Client als **Fabric-Mod**: 66 Module, eine eigene Oberfläche, ein HUD-Editor und Profile.

## Installieren (Windows)

1. **Fabric installieren:** Auf <https://fabricmc.net/use/installer/> den Installer für Windows laden, starten, als Minecraft-Version **1.21.11** wählen und auf „Installieren“ klicken. Der Minecraft-Launcher sollte dabei geschlossen sein.
2. **Fabric API laden:** Auf <https://modrinth.com/mod/fabric-api> die Datei für **1.21.11** herunterladen.
3. **Mods-Ordner öffnen:** `Windows-Taste + R` drücken, `%appdata%\.minecraft` eingeben, Enter. Dort den Ordner `mods` öffnen (falls er fehlt: neu anlegen).
4. **Beide Dateien hineinkopieren:** die Fabric API und `nova-client-1.21.11-0.3.0.jar`.
5. **Alte Version löschen:** Liegt im Ordner noch eine Datei, die mit `liamclient` beginnt, bitte löschen. Sonst startet Minecraft nicht. Deine alten Einstellungen übernimmt NOVA beim ersten Start.
6. Im Minecraft-Launcher das Profil **fabric-loader-1.21.11** auswählen und spielen.

## Bedienung

| Taste | Wirkung |
|---|---|
| **Rechte Umschalttaste** | Menü öffnen und schließen |
| **C** (halten) | Zoom |
| **Linke Alt-Taste** (halten) | Freelook |
| **Mittlere Maustaste** auf einen Spieler | Freund an/aus (Freunde werden nicht angegriffen) |

### Im Menü mit der Maus

- **Schalter** auf einer Karte: Modul an oder aus (geht auch mit der mittleren Maustaste auf der Karte)
- **Klick auf die Karte:** Einstellungen öffnen
- **Tastatur-Symbol** auf der Karte: eigene Taste festlegen. Esc entfernt die Taste.
- **Stern:** Favorit
- **Einfach lostippen:** Module nach Name oder Beschreibung suchen. Ein Klick auf eine Kategorie grenzt die Suche ein.
- **Kleiner Pfeil** neben einer Einstellung: nur diesen Wert zurücksetzen
- **Obere Leiste ziehen:** Fenster verschieben

### Im Menü mit der Tastatur

| Taste | Wirkung |
|---|---|
| Pfeiltasten | Karte oder Einstellung auswählen, links/rechts ändert Werte |
| Leertaste | Modul an oder aus |
| Enter | Einstellungen öffnen |
| Tab | Nächste Kategorie |
| Strg + F | Suche |
| Strg + S | Profil speichern |
| Esc | Zurück oder schließen |

### HUD-Editor

Zu finden links unten im Menü. Dort siehst du alle Anzeigen direkt im laufenden Spiel.
- **Ziehen:** verschieben. Die Anzeige rastet an Rändern, Mitte, anderen Anzeigen und am Raster ein. Mit gehaltener Umschalttaste bewegt sie sich frei.
- **Ecken ziehen** oder **Mausrad:** Größe ändern
- **Anzeigen:** ein- und ausblenden
- **Pfeil im Kreis:** alles zurück an den alten Platz

### Aussehen und Profile

Unter **Settings** gibt es 6 fertige Themes und eigene Farben, dazu Deckkraft, Eckenrundung, Menü- und HUD-Größe und Animationen.

Ein **Profil** merkt sich alle Module, Tasten, Einstellungen und das HUD, zum Beispiel eines pro Server. Profile kannst du laden, umbenennen, löschen, kopieren, als JSON-Datei exportieren und importieren. Zum Importieren die Datei einfach in das Menü ziehen.

Alles liegt in `.minecraft\config\novaclient`.

## Module

| Kategorie | Module |
|---|---|
| Combat | Aura, TriggerBot, Aim Assist, AutoClicker, AutoTotem, AutoArmor, AutoWeapon, Shield Breaker, W-Tap |
| Movement | Auto Sprint, Fly, Speed, Step, InventoryMove, ElytraFly, Auto Parkour |
| Player | AutoEat, AutoTool, AutoRespawn, AutoReconnect, AutoDisconnect |
| Render | ESP, ItemESP, Tracers, Trajectories, Fullbright, Zoom, Freecam, Freelook, Removals, Eigenes Fadenkreuz, Block Overlay, Todespunkt |
| World | StorageESP, XRay, Scaffold, ChestStealer, NoWeather, TimeChanger |
| Exploits | NoFall, NoSlow, HitBoxes, Fast Use, No Break Delay, No Jump Delay |
| Misc | Freunde, Auto GG |
| HUD | Info-Leiste, Aktive Module, Tastenanzeige, Koordinaten, FPS, CPS, Uhr, Server-Info, Tastenliste, Effekte, Rüstung, Ziel-Anzeige, Tempo, Inventar |
| Cosmetics | China Hat, Jump Circles, Player Trail, HitFX, ViewModel |

## Wichtig zu wissen

- **Sperre möglich:** Combat-, Movement-, Exploit- und XRay-Module gelten auf fast allen Servern als Cheats. Dort kannst du dafür gesperrt werden. In der eigenen Welt oder auf einem Server, der es erlaubt, ist das kein Problem.
- **Kein Verstecken:** Der Client versucht nicht, sich vor Anti-Cheat oder Screenshare-Kontrollen zu verbergen.
- **XRay und Sodium:** XRay funktioniert nur ohne Grafik-Mods wie Sodium.

## Selbst bauen

Nötig ist Java 21 (zum Beispiel <https://adoptium.net>).

```
gradlew build              -> fertige Datei in build/libs/
gradlew runClient          -> Minecraft mit der Mod zum Ausprobieren
gradlew runClientGameTest  -> automatischer Test im Spiel
```

## Aufbau des Codes (`src/main/java/de/novaclient/`)

| Ordner / Datei | Inhalt |
|---|---|
| `Modules.java` | Die Liste aller Module |
| `module`, `setting`, `config` | Grundgerüst, Einstellungen, Profile |
| `feature/…` | Die Module, ein Ordner pro Kategorie |
| `ui/render` | Zeichnen: ein eigener Shader für Flächen, Schatten, Schrift und Symbole |
| `ui/theme`, `ui/anim`, `ui/input` | Farben, Animationen, Tastatur und Fokus |
| `ui/component`, `ui/setting` | Bausteine: Knöpfe, Schalter, Regler, Dropdown, Farbwähler, Dialoge |
| `ui/clickgui`, `ui/hudeditor` | Das Menü und der HUD-Editor |
| `mixin` | Die Eingriffe ins Spiel |
| `tools/ui-atlas` | Erzeugt die Textur mit Schrift und Symbolen neu |

Neues Modul: Klasse im passenden Ordner anlegen und in `Modules.java` zweimal eintragen (Feld und Liste). Karte, Einstellungen, Taste, Suche und Speichern kommen von selbst.

## Lizenzen

- Logo, Symbole und Oberfläche sind eigene Arbeiten.
- Schrift: **Geist** von Vercel, SIL Open Font License 1.1 (Text liegt in der Mod unter `assets/novaclient/textures/ui/GEIST-FONT-LICENSE.txt`).
