# NOVA Client (Minecraft Java 1.21.11)

Ein eigener Client als **Fabric-Mod**: 289 Module, eine eigene Oberfläche, viele visuelle Effekte, ein HUD-Editor und Profile. Was in 0.9.0 an jedem einzelnen Modul neu ist, steht in [Neu in 0.9.0](NEU.md).

## Installieren (Windows)

1. **Fabric installieren:** Auf <https://fabricmc.net/use/installer/> den Installer für Windows laden, starten, als Minecraft-Version **1.21.11** wählen und auf „Installieren“ klicken. Der Minecraft-Launcher sollte dabei geschlossen sein.
2. **Fabric API laden:** Auf <https://modrinth.com/mod/fabric-api> die Datei für **1.21.11** herunterladen.
3. **Mods-Ordner öffnen:** `Windows-Taste + R` drücken, `%appdata%\.minecraft` eingeben, Enter. Dort den Ordner `mods` öffnen (falls er fehlt: neu anlegen).
4. **Beide Dateien hineinkopieren:** die Fabric API und `nova-client-1.21.11-0.9.0.jar`.
5. **Alte Version löschen:** Liegt im Ordner noch eine ältere `nova-client`-Datei oder eine, die mit `liamclient` beginnt, bitte löschen. Es darf nur eine davon im Ordner sein. Deine Einstellungen bleiben erhalten.
6. Im Minecraft-Launcher das Profil **fabric-loader-1.21.11** auswählen und spielen.

## Schnellstart

Beim ersten Öffnen des Menüs (rechte Umschalttaste) stellt NOVA drei Fragen: welcher Look (dreizehn zur Auswahl, jeder sofort live zu sehen), was du spielst und wie stark dein Computer ist. Danach passt alles zu dir. Du findest den **Schnellstart** jederzeit wieder in der Kategorie Misc.

## Bedienung

| Taste | Wirkung |
|---|---|
| **Rechte Umschalttaste** | Menü öffnen und schließen |
| **C** (halten) | Zoom |
| **Linke Alt-Taste** (halten) | Freelook |
| **Mittlere Maustaste** auf einen Spieler | Freund an/aus (Freunde werden nicht angegriffen) |
| **Eigene Taste auf „Emotes“** | Emote-Rad mit 20 Bewegungen |

### Im Menü mit der Maus

- **Schalter** auf einer Karte: Modul an oder aus (geht auch mit der mittleren Maustaste auf der Karte)
- **Klick auf die Karte:** Einstellungen öffnen
- **Tastatur-Symbol** auf der Karte: eigene Taste festlegen. Esc entfernt die Taste.
- **Stern:** Favorit
- **Einfach lostippen:** Module nach Name, Beschreibung oder anderen bekannten Namen suchen. Ein Klick auf eine Kategorie grenzt die Suche ein.
- **Kleiner Pfeil** neben einer Einstellung: nur diesen Wert zurücksetzen
- **Obere Leiste ziehen:** Fenster verschieben
- **Auge in den Einstellungen:** Live-Vorschau. Das Menü geht zur Seite, du siehst deine Figur und drehst sie mit der Maus. Jede Auswahl in einer Liste ist sofort zu sehen, wenn du mit der Maus darüberfährst.
- **Rechtsklick auf einen Regler:** Standardwert. **Rechtsklick auf eine Farbe:** kopieren, mit Umschalt einfügen.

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
- **Anzeigen:** ein- und ausblenden, dazu fertige Vorlagen: Schlank, PvP, Abenteuer, Alles, Nichts
- **Zauberstab:** aufräumen, schiebt Anzeigen auseinander, die sich überdecken
- **Uhr mit Pfeil** oder **Strg + Z:** letzte Änderung zurück
- **Pfeil im Kreis:** alles zurück an den alten Platz

### Aussehen und Profile

Unter **Settings** gibt es 6 fertige Themes und eigene Farben, dazu Deckkraft, Eckenrundung, Menü- und HUD-Größe und Animationen.

Das Modul **Nova GUI** bringt den Look auch in alle Fenster von Minecraft: Hauptmenü mit deiner Figur, Pausenmenü, Inventar, Kisten, Werkbänke, Hotbar, Herzen, Chat, Spielerliste (Tab) mit Köpfen und Ping, der Bildschirm nach dem Tod und die Item-Infos. Jeder Teil lässt sich einzeln abschalten.

Ein **Profil** merkt sich alle Module, Tasten, Einstellungen und das HUD, zum Beispiel eines pro Server. Profile kannst du laden, umbenennen, löschen, kopieren, als JSON-Datei exportieren und importieren. Zum Importieren die Datei einfach in das Menü ziehen.

Alles liegt in `.minecraft\config\novaclient`.

## Effekte

Alle Effekte siehst nur du. Farben folgen dem Theme, oder du wählst eigene.

| Modul | Was es macht |
|---|---|
| **Look-Pakete** | Ein Klick, ein ganzer Look. Zwölf Pakete: Anime, Inferno, Frost, Schatten, Galaxie, Engel, Kirschblüte, Synthwave, Gold, Leere, Regenbogen und Weihnachten. Ausschalten stellt alles zurück. |
| **Slow Hit Animation** | Langsame, schwere Schläge in 8 Stilen: weiter Bogen, von oben herab, Stich, Wirbel, Überschlag, Block und Schlag wie in der 1.7 und mehr. Dauer und Größe sind einstellbar, dein echtes Schlagtempo bleibt gleich. |
| **Slash FX** | Leuchtende Schnitte durch die Luft bei jedem Treffer: 8 Formen (auch eine Schwertwelle, die weiterfliegt) in 9 Elementen, dazu Risse im Boden bei kritischen Treffern |
| **Hit Impact** | Treffer mit Wucht: Zoom-Stoß, Farbsplitter, Speed-Linien, Bildstörung, Glasbruch oder ein Schnitt durchs Bild |
| **Power Aura** | Flammende Aura um dich oder deinen Gegner in 8 Arten: Energie, Feuer, Blitze, Schatten, Gold mit Blitzen, Eis, Kirschblüten und Regenbogen |
| **Sword Orbit** | Bis zu 12 schwebende 3D-Schwerter in 7 Anordnungen, die beim Treffer auf den Gegner losfliegen |
| **Sword Models** | 14 Waffen als 3D-Modell: Nova-Klinge, Katana, Drachenschwert, Eisklinge, Laserschwert, Königsschwert, Seelensense, Kirschblüte, Dämonenschwert, Riesenschwert, Engelsschwert, Blitzklinge, Streitaxt, Doppelklinge. An der Klinge laufen auf Wunsch Flammen, Blitze, Sterne oder Blüten entlang. |
| **Astral Weapon Trails** | Leuchtspur beim Zuschlagen in 9 Arten, zum Beispiel Lichtbogen, Feuer, Eis, Galaxie, Gold und Regenbogen |
| **Old Hitting, Sword Inspect** | Schwert blocken wie in der 1.8 und das Schwert von allen Seiten ansehen |
| **Flame Hands, EchoHand, Hand Chams** | Brennende Hände, leuchtende Nachbilder, leuchtende Hand mit Muster |
| **Wet / Snow / Dark Ground** | Pfützen, in denen sich alles spiegelt, Schnee oder ein Neon-Raster auf dem Boden |
| **Realistic Water, Waving Foliage** | Wasser mit Wellen und Spiegelungen, Pflanzen bewegen sich im Wind |
| **Shader Light** | Schatten in Ecken und Sonnenstrahlen |
| **CustomSky, Menu Background** | 9 gemalte Himmel in HD (Sternennebel, Milchstraße, Abendrot, Ringplanet, Nordlicht, Sommerhimmel, Erdaufgang, Rosa Abend, Blutmond) und 8 bewegte: Nebel, Polarlicht, Galaxie, Retro-Sonne, Schwarzes Loch, Gewitter, Traumwolken, Farbverlauf |
| **WorldColor** | Die ganze Welt in einem anderen Stil: Herbst, Kirschblüten-Land, Mars, Unterwelt, Neon-Linien, Hologramm und mehr |
| **Shader Look** | 15 Bild-Looks wie im Film: Blockbuster, Anime, Comic, Horror, Retro-Film, Winter und mehr |
| **Celestial Weather, Line Glyphs, Ambient Particles** | Sternschnuppen, leuchtende Zeichen in der Luft, 14 Arten von Partikeln: Schnee, Glühwürmchen, Schmetterlinge, Laub, Musiknoten und mehr |
| **Crystal View** | Endkristalle als Edelstein, Planet, Stern oder Herz mit Ringen |
| **Pearl Particles, Item Physic** | Leuchtspur hinter Perlen und Pfeilen, Items liegen flach am Boden |
| **Emotes, Idle Emote, Walk Style** | 20 Emotes im Emote-Rad, eigene Pausen-Bewegungen und 13 Gangarten |
| **Player Model, Headless Korblox, Skin Changer** | Andere Körperform, Outfit ohne Kopf, 9 Skins oder deine eigene Skin-Datei |
| **China Hat, Wings, Pets, Capes** | 14 Hüte, 9 Paar Flügel, 12 Begleiter (Katze, Pinguin, Drache, Axolotl, UFO …) und 24 HD-Umhänge. Eigener Umhang: `cape.png` in den Ordner `config\novaclient` legen. |
| **HitFX, KillFX, Damage Markers, TargetAura** | Treffer in 21 Arten, 14 Effekte für besiegte Gegner (Drache, Schwarzes Loch, Feuerwerk …), Schaden als Zahl und 12 Ringe um dein Ziel |
| **Hit Sounds** | 20 Töne für Treffer und 5 für Kills |
| **Totem Skins** | 6 eigene Totems mit eigenem Effekt beim Auslösen |
| **Music Player** | 6 eigene Lieder sind dabei, deine eigenen (.ogg) spielt er auch. Weiche Übergänge, Equalizer-Ring und Lichtwellen im Takt um dich. |
| **Island Lyrics, WorldLyrics** | Songtext (.lrc) als Insel oben oder in der Welt: schwebend, Wort für Wort, im Kreis um dich oder groß am Himmel |

Hüte, Flügel, Umhang, Emotes und Skins siehst du in der Außenansicht (Taste F5).

**Zu wenig FPS?** Im Modul „CustomSky“ die Qualität auf „Niedrig“ stellen, dann „Shader Light“, „Realistic Water“, „Shader Look“ und „Motion Blur“ ausschalten. Das Modul „Performance“ schaltet außerdem teure Details vom Spiel ab.

**ESP** zeigt Spieler und Mobs durch Wände: in 11 Arten, zum Beispiel als Leuchten, Hologramm, 3D-Box, Ecken oder Skelett mit echten Bewegungen, dazu auf Wunsch Lebensbalken und Blickrichtung.

## Rage (HvH)

Die Kategorie **Rage** ist für Kämpfe Client gegen Client auf Servern, die das erlauben. Alles hier fällt sofort auf.

| Modul | Was es macht |
|---|---|
| **HvH Modus** | Eine Taste für alles: schaltet die gewählten Module zusammen an und danach wieder aus. Was schon an war, bleibt an. |
| **Rage Aura** | Silent Kill Aura: trifft ringsum und durch Wände, bis 6 Blöcke weit, deine Kamera bewegt sich nicht. Ein Ziel, reihum oder alle auf einmal. |
| **Rage Strafe** | Rast um den Gegner herum: im Kreis, immer hinter ihn, unberechenbar oder rein und raus |
| **Anti-Aim** | Andere sehen dich wild gedreht: Spin, Zittern, rückwärts, zufällig |
| **TP Aura** | Trifft Gegner bis 18 Blöcke weit weg: kurz hin, zuschlagen, wieder zurück |
| **Mace Aura, Auto Stun Slam** | Streitkolben-Treffer vom Boden aus; im Fallen bricht die Axt den Schild und der Streitkolben schlägt ein |
| **Auto D-Tap, Auto Triple Tap** | Zwei oder drei Endkristalle genau im Takt, damit jeder vollen Schaden macht |
| **Web Hit** | Schlägt durch Spinnweben, Gras und Blumen hindurch |
| **Bow Rage, Bed Aura** | Pfeile in Serie mit Silent Aim; Betten als Bomben im Nether und im End |
| **Surround, Hole Filler** | Obsidian um dich herum; sichere Löcher neben Gegnern zumachen |
| **Blink, Fake Lag, Backtrack, Tick Shift, Timer** | Täuschen und Tempo |
| **Long Jump, Spider, Click TP, HitBoxes, Silent Aim** | Weite Sprünge, Wände hoch, dorthin teleportieren, wo du hinschaust, größere Trefferflächen, Treffer knapp daneben zählen |

### Auf deinem eigenen Server erlauben

Ein Anticheat meldet diese Module sofort, das ist seine Aufgabe. Auf deinem eigenen Server kannst du Spieler davon ausnehmen. Beim Anticheat **Grim** heißt das Recht `grim.exempt`, mit dem Plugin LuckPerms geht das so (in der Server-Konsole):

```
lp user DEIN_NAME permission set grim.exempt true
```

Danach einmal neu verbinden. Ohne LuckPerms gilt es für alle Spieler, wenn du das in die Datei `permissions.yml` im Server-Ordner schreibst und den Server neu startest:

```yaml
hvh.erlaubt:
  default: true
  children:
    grim.exempt: true
```

Auf fremden Servern sind Cheat-Module fast immer verboten. Dort wirst du damit gebannt.

## Bots

Alle Bots finden ihren Weg selbst: Sie laufen um Hindernisse herum, springen, schwimmen, steigen Leitern und graben oder bauen, wenn es erlaubt ist. Die Anzeige **Bot-Status** sagt dir immer, was sie gerade tun, und eine leuchtende Linie zeigt ihren Weg. Jeder Bot kann bei wenig Leben, fast kaputtem Werkzeug oder wenn ein Fremder kommt von selbst anhalten, isst bei Hunger und läuft am Ende auf Wunsch zum Start zurück.

| Bot | Was er braucht |
|---|---|
| **Sword PvP** | Schwert, am besten auch Axt (bricht Schilde) und goldene Äpfel |
| **Crystal PvP** | Endkristalle, Obsidian und Totems, am besten Diamant- oder Netherit-Rüstung mit Schutz |
| **Mace PvP** | Streitkolben und Windkugeln, dazu freien Himmel |
| **UHC PvP** | Bogen und Pfeile, Angel, Schwert |
| **SMP PvP** | Schwert, Axt, Schild in der zweiten Hand, Totems, Enderperlen |
| **Auto Walker** | Ziel eintragen, zum Beispiel `1000 -500`. Mehrere Ziele mit Strichpunkt: `100 50; 200 80` |
| **Auto Ore Miner** | Spitzhacke ab Eisen und ein paar Blöcke für Brücken. Erze in den Einstellungen wählen. |
| **Auto Area Miner** | In die Richtung schauen, in der gegraben werden soll, Breite, Länge und Tiefe einstellen |
| **Tree Farmer** | Axt und Setzlinge |
| **Auto Farm** | Samen, am besten eine Hacke |
| **Auto Builder, Printer** | Genug Blöcke im Inventar. Zwölf Formen: Haus, Turm, Pyramide, Kugel, Herz, Brücke und mehr |
| **Villager Trader** | Smaragde und das gesuchte Item, zum Beispiel `bread` |
| **Auto Elytra Pilot** | Elytra, Raketen und ein Ziel |

Die PvP-Bots und die Kill Aura sind gegen einen künstlichen Spieler getestet, der sprintet, ausweicht, mit dem Schild blockt und zurückschlägt. Sie halten Abstand, solange die Waffe lädt, und schlagen mit Sprint zu, sobald er in Reichweite kommt.

## Wenn etwas ruckelt

Das Modul **Lag Finder** (Kategorie HUD) zeigt, wie gleichmäßig das Spiel läuft und welche Module am meisten Leistung brauchen. Schalte das oberste in der Liste aus oder stell es sparsamer ein.

## Module mit eigener Taste

Diese Module tun beim Drücken der Taste genau eine Sache. Leg die Taste auf der Karte mit dem Tastatur-Symbol fest:
AutoCart, Auto Hit Crystal, Lunge Swap, Rod Swap, Auto Aggro Pearl, Auto Pearl Catch, Auto Elytra Swap, Wind Charge Hop, Home Macro, Anti Ghost, Relog, Sword Inspect, Minispiele.

## Module, die etwas von dir brauchen

| Modul | Was zu tun ist |
|---|---|
| **Build Recorder und Printer** | Build Recorder einschalten, bauen, ausschalten. Dann woanders hinschauen und Printer einschalten. |
| **Auto Hotbar** | Hotbar einräumen und in den Einstellungen auf „Jetzige Hotbar merken“ klicken |
| **Waypoints, Base Alert** | In den Einstellungen auf den Knopf „hier setzen“ klicken |
| **SpecialItemBuyer, AutoAuctionFlipper** | Item und Höchstpreis eintragen (zum Beispiel `elytra` und `50k`), dann das Auktionshaus öffnen |
| **Auto Sell, Order Dropper, Bone Dropper** | Items eintragen, zum Beispiel `bone, arrow`, oder das Item in die Hand nehmen |
| **Music Player** | Lieder als `.ogg` in den Ordner legen, den der Knopf öffnet. Songtext: gleiche Datei mit Endung `.lrc` |
| **Skin Changer, Capes, Maparts** | Eigene Bilder in den Ordner `config\novaclient` legen: `skin.png` (64 x 64), `cape.png` und `map.png` |
| **Base Finder, SusChunkFinder** | Nichts. Alle Funde stehen danach in `config\novaclient\funde.txt` |
| **Discord Activity** | Auf <https://discord.com/developers/applications> kostenlos eine Anwendung anlegen und ihre „Application ID“ eintragen |

## Module

| Kategorie | Module |
|---|---|
| Combat | Kill Aura, TriggerBot, Aim Assist, AutoClicker, AutoTotem, AutoArmor, AutoWeapon, Shield Breaker, W Tap, Aim Lock, AutoCrystal, Anchor Macro, Crystal Optimizer, Criticals, Reach, AntiKnockback, Jump Reset, Auto Bow, Auto Shield, AutoGap, AutoPot, Auto XP, AutoTrap, Mace, HoverTotem, AutoAnchor, Safe Anchor, Crystal Macro, Auto Hit Crystal, Obsidian Optimizer, AutoCart, Cart Refill, AutoWeb, AntiTrap, Anti Web, Custom Rotations, Elytra Mace, Lunge Swap, Rod Swap, KB Displacement, Hit Select, Ignore NPCs, Totem Hit, Auto Inventory Totem, Trident Assist, Auto Hotbar, Auto Aggro Pearl |
| Rage | HvH Modus, Rage Aura, Rage Strafe, Silent Aim, Anti-Aim, TP Aura, Mace Aura, Auto Stun Slam, Auto D-Tap, Auto Triple Tap, Web Hit, Bow Rage, Bed Aura, Surround, Hole Filler, Backtrack, Fake Lag, Blink, Tick Shift, Timer, HitBoxes, Long Jump, Spider, Click TP |
| Movement | Auto Sprint, Fly, Speed, Step, InventoryMove, ElytraFly, Auto Parkour, Jesus, Boat Fly, EntitySpeed, AirStuck, Null Move, Auto MLG, Target Strafe, ElytraHelper, Auto Elytra Swap, Wind Charge Hop, Auto Pearl Catch, Clutch, ElytraMotion, Trident Boost, Perfect Wind Charge |
| Player | AutoEat, AutoTool, AutoRespawn, AutoReconnect, AutoDisconnect, Auto Farm, Auto Fish, Nuker, Auto Tunnel, InvCleaner, Refill, Air Place, Home Macro, Speed Mine, Bedwars Breaker, IgnoreEntity, Click Action, Auto Crafting, Auto Drain, Auto Snatch, Build Recorder, Printer, Anti Ghost, Relog |
| Render | ESP, ItemESP, Tracers, Trajectories, Fullbright, Zoom, Freecam, Freelook, Removals, CustomCrosshair, Block Overlay, Todespunkt, Nametags, Shader Look, Hit Impact, Motion Blur, Shader Light, BlockESP, Waypoints, Logout Spots, Sound ESP, TNT Timer, Light Debug, Holes ESP, Custom FOV, Stretched Res, SmoothCamera, Custom Chat, Hide Armour, Pearl Prediction, Firework Spots, Custom Flame, No Flame, Heat Color, SkinProtect, No Explosions, No Block Rotation |
| World | CustomSky, Ambient Particles, Fog, StorageESP, XRay, Scaffold, ChestStealer, NoWeather, TimeChanger, Wet Ground, Snow Ground, Dark Ground, WorldColor, Water Color, Realistic Water, WeatherChanger, WeatherNotifier |
| Finder | Base Finder, Netherite Finder, SpawnerFinder, Amethyst Finder, Anchor Hunter, SusChunkFinder, Motion Scanner, Player Scanner, Deep Player Finder, TraderFinder, Elytra Finder, LootESP |
| Bots | Sword PvP, Crystal PvP, Mace PvP, UHC PvP, SMP PvP, Auto Walker, AutoMine, Auto Area Miner, Auto Ore Miner, Tree Farmer, Auto Builder, Auto Elytra Pilot, Villager Trader, SpecialItemBuyer, AutoAuctionFlipper, Auto Sell, Order Dropper, Bone Dropper, SpawnerProtect, Base Alert, Auto TPA, Auto Promo |
| Exploits | NoFall, NoSlowdown, Fast Use, No Break Delay, No Jump Delay |
| Misc | Schnellstart, MCFriend, Auto GG, Fake Player, Performance, Name Protect, Fake Friends, Fake FPS, Name Changer, Menu Background, Music Player, WorldLyrics, Bass Booster, 3D UI, Minispiele, Discord Activity, Nova GUI |
| HUD | Bot-Status, Lag Finder, Info-Leiste, Aktive Module, Tastenanzeige, Koordinaten, FPS, CPS, Uhr, Server-Info, Tastenliste, Effekte, Rüstung, TargetHUD, Tempo, Inventar, Totem Counter, Spieler in der Nähe, Pfeile zu Spielern, Region Map, Staff List, Click Pulse, Island Lyrics |
| Cosmetics | Look-Pakete, Sword Models, Slash FX, Sword Orbit, Power Aura, Slow Hit Animation, Astral Weapon Trails, Crystal View, Pearl Particles, Item Physic, China Hat, Wings, Capes, Pets, HitFX, Hit Sounds, Damage Markers, KillFX, TargetAura, Totem Skins, JumpFX, Player Trail, Hand Chams, ViewModel, SelfVisuals, Waving Foliage, Emotes, Idle Emote, Walk Style, Player Model, Headless Korblox, Skin Changer, Flame Hands, EchoHand, Old Hitting, Sword Inspect, Line Glyphs, Celestial Weather, Maparts |

Die Suche findet Module auch unter anderen bekannten Namen, zum Beispiel „Fastbreak“ für Speed Mine.

## Was bewusst fehlt

| Nicht dabei | Grund |
|---|---|
| FakePay, Fake Base, Fake Spawner, Fake Scoreboard, Fake Rank, FakeStats | Damit werden andere Spieler betrogen |
| Glücksspiele um Server-Geld und gezinkte Spiele (GamblingRigger, 50-50, 45-45-10, Blackjack, Baccarat, Mexican Jack, Russian Roulette) | Betrug und Glücksspiel. Dafür gibt es zehn faire Minispiele ohne Einsatz. |
| Client Spoofer, Stream Proof, Grim Speed, Anti Vanish, Anti-Cheat Detector | Der Client versteckt sich nicht vor Anti-Cheat oder Team |
| Boobs | Keine sexuellen Inhalte |
| Cosmetic Sharing | Dafür wäre ein eigener Server nötig, der Geld kostet |
| SeedAnalyzer, Media Base Finder, Amethyst Bypass, Yart, LARP-Terminal | Nicht gebaut: teils sehr aufwendig, teils ist unklar, was sie tun |

## Wichtig zu wissen

- **Sperre möglich:** Combat-, Rage-, Movement-, Exploit-, Finder- und Bot-Module sowie XRay gelten auf fast allen Servern als Cheats. Dort kannst du dafür gesperrt werden. In der eigenen Welt oder auf einem Server, der es erlaubt, ist das kein Problem.
- **Kein Verstecken:** Der Client versucht nicht, sich vor Anti-Cheat oder Screenshare-Kontrollen zu verbergen.
- **Spielregeln beachten:** Bots und Auto-Module (Farmen, Verkaufen, Werben) sind auf vielen Servern eigens verboten.
- **Grafik-Mods:** XRay, Waving Foliage und die Boden-Effekte brauchen die normale Grafik von Minecraft. Mit Sodium oder Iris ist der Client nicht getestet.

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
| `fx` | Effekte: Himmel, Nachbearbeitung, 3D-Modelle, Partikel, leuchtende Formen, Töne |
| `ui/render` | Zeichnen: ein eigener Shader für Flächen, Schatten, Schrift und Symbole |
| `ui/theme`, `ui/anim`, `ui/input` | Farben, Animationen, Tastatur und Fokus |
| `ui/component`, `ui/setting` | Bausteine: Knöpfe, Schalter, Regler, Dropdown, Farbwähler, Dialoge |
| `ui/clickgui`, `ui/hudeditor` | Das Menü und der HUD-Editor |
| `mixin` | Die Eingriffe ins Spiel |
| `tools/…` | Erzeugt Schrift und Symbole (`ui-atlas`), 3D-Modelle, Item- und Kartenbilder (`models`), Töne (`sounds`), Umhänge (`capes`), Himmel (`skies`) und Musik (`music`) neu |

Neues Modul: Klasse im passenden Ordner anlegen und in `Modules.java` zweimal eintragen (Feld und Liste). Karte, Einstellungen, Taste, Suche und Speichern kommen von selbst.

## Lizenzen

- Logo, Oberfläche, 3D-Modelle, Umhänge, Himmel, Musik und Töne sind eigene Arbeiten. Aus anderen Clients ist nichts kopiert.
- Schrift: **Geist** von Vercel, SIL Open Font License 1.1 (Text liegt in der Mod unter `assets/novaclient/textures/ui/GEIST-FONT-LICENSE.txt`).
- Viele kleine Symbole: **Lucide**, ISC-Lizenz (Text liegt in der Mod unter `assets/novaclient/textures/ui/LUCIDE-LICENSE.txt`).
