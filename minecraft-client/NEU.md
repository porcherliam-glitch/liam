# Neu in NOVA 0.9.0

Jedes der 289 Module wurde einzeln überarbeitet. Hier steht für jedes, was neu oder besser ist. Zusammen haben sie jetzt fast 3.000 Einstellungen.

## Das Wichtigste zuerst

- **Zwölf Look-Pakete** mit einem Klick, sechs davon neu: Kirschblüte, Synthwave, Gold, Leere, Regenbogen und Weihnachten
- **Live-Vorschau** im Menü: Jede Auswahl ist sofort an deiner Figur oder in der Welt zu sehen, schon wenn du mit der Maus darüberfährst
- **Neue 3D-Modelle:** sieben Begleiter (Katze, Pinguin, Drache, Axolotl, Ente, Biene und UFO), neue Hüte und Flügel
- **Neue Himmel** in HD: Erdaufgang, Rosa Abend und Blutmond, dazu ganze Welten im Herbst-, Mars- oder Neon-Look
- **Emote-Rad** mit 20 Bewegungen
- **Alle Fenster von Minecraft im NOVA-Look:** Hauptmenü, Pausenmenü, Inventar, Chat, Spielerliste und der Bildschirm nach dem Tod
- **HUD-Editor:** aufräumen mit einem Klick, fertige Vorlagen, Rückgängig mit Strg + Z. Anzeigen weichen einander von selbst aus.
- **Drei neue Minispiele:** Snake, Memory und Reaktionstest. Rekorde bleiben gespeichert.
- **Musik:** Lieder blenden weich über, dazu ein Equalizer-Ring und Lichtwellen im Takt
- **Behobene Fehler:** Rage Strafe, Bow Rage, der UHC-Bot und andere zielten bei laufenden Spielern daneben, weil ihr Tempo falsch gemessen wurde. Jetzt treffen sie.

## Combat (47)

| Modul | Was neu oder besser ist |
|---|---|
| **Kill Aura** | Trifft auf Wunsch mehrere Gegner abwechselnd, nimmt selbst die beste Waffe und passt sich an, wenn der Server laggt. Verschont Team, Haustiere und Spieler im Kreativmodus. |
| **TriggerBot** | Eigene Ladung für Axt und Streitkolben, zufällige Reaktionszeit, wartet auf Wunsch, bis der Gegner wieder verwundbar ist. |
| **Aim Assist** | Gibt nach, wenn du selbst die Maus wegziehst, und kann nur seitlich helfen. Folgt Spielern jetzt ohne Hinterherhinken. |
| **AutoClicker** | Kann nur auf Gegner klicken und Doppelklicks einstreuen. |
| **AutoTotem** | Erkennt Lebensgefahr durch Kristalle, Creeper, TNT und Fall, legt nach dem Auslösen sofort nach und zeigt, wie viele Totems übrig sind. |
| **AutoArmor** | Fehler behoben: tauscht direkt, du stehst nie mehr kurz ohne Rüstung da und brauchst keinen freien Platz. Neu: Schutz gegen Explosion, Pfeile oder Feuer bevorzugen, Goldstiefel im Nether. |
| **AutoWeapon** | Rechnet Verzauberungen mit (Schärfe, Bann gegen Untote, Nemesis der Gliederfüßer), nimmt gegen Schilde die Axt und kann schon wechseln, bevor du zuschlägst. |
| **Shield Breaker** | Zeigt und spielt einen Ton, sobald der Schild deines Gegners gebrochen ist. |
| **W Tap** | Neue Art „Kurz schleichen“ und die Option, nur bei voll geladenen Schlägen zu wirken. |
| **Aim Lock** | Lässt los, wenn du die Maus kräftig wegziehst, hält auf Wunsch auch hinter Wänden fest und zeigt Name, Leben und Entfernung über dem Ziel. |
| **AutoCrystal** | Rechnet die Bewegung des Gegners voraus, zeigt den Schaden am Kristall, kann im Takt zünden und funktioniert jetzt auch mit Schwäche-Effekt (nimmt dann das Schwert). |
| **Anchor Macro** | Zündet nicht mehr, wenn dich die Explosion selbst töten würde. |
| **Crystal Optimizer** | Fehler behoben: Mit Schwäche-Effekt verschwand der Kristall nur bei dir und war in Wahrheit noch da. |
| **Criticals** | Fehler behoben: Beim „Kleinen Sprung“ kommt der Schlag jetzt erst im Fallen und ist dadurch wirklich kritisch. Blindheit und Reiten werden beachtet. |
| **Reach** | Zeigt deine Reichweite auf Wunsch als leuchtenden Kreis am Boden, der aufleuchtet, sobald ein Gegner darin steht. |
| **AntiKnockback** | Angeln ziehen dich nicht mehr, Mobs und Spieler schieben dich nicht, Strömungen auch nicht. Dazu einstellbar: nur am Boden oder nur in der Luft. |
| **Jump Reset** | Fehler behoben: springt nicht mehr bei Feuer- oder Fallschaden, nur noch bei echten Treffern. |
| **Auto Bow** | Fehler behoben: Gegen laufende Spieler wurde nicht vorgehalten. Jetzt genaue Flugbahn mit Luftwiderstand, und die Armbrust lädt sich von selbst fertig. |
| **Auto Shield** | Blockt jetzt auch Pfeile, Feuerbälle und Creeper und lässt den Schild auf Wunsch gegen Äxte unten. |
| **AutoGap** | Isst jetzt auch goldene Äpfel aus der zweiten Hand, ohne dein Schwert wegzulegen. |
| **AutoPot** | Trinkt Heiltränke, wenn keine Wurftränke da sind, und warnt dich, sobald alle aufgebraucht sind. |
| **Auto XP** | Fehler behoben: Flaschen wurden auch für Rüstung ohne „Reparatur“ verschwendet. Neu: mehrere Flaschen auf einmal. |
| **AutoTrap** | Neu geschrieben. Fehler behoben: Das Dach wurde nie gesetzt. Jetzt drei Käfig-Arten, mehrere Blöcke pro Tick, rechnet die Bewegung voraus und zeigt die geplanten Blöcke. |
| **Mace** | Wählt bei mehreren Streitkolben den besten (Dichte bei tiefem Fall, Durchbruch gegen dicke Rüstung) und trifft auf Wunsch auch ohne genaues Zielen. |
| **HoverTotem** | Geht jetzt auch mit Schild, Endkristall und goldenem Apfel und gibt einen leisen Ton. |
| **AutoAnchor** | Fehler behoben: Ein schon stehender Anker wurde auch ohne Schaden gezündet. Rechnet jetzt die Bewegung voraus und zeigt Platz und Schaden. |
| **Safe Anchor** | Verschwendet keine Blöcke mehr: setzt den Schutz nur, wenn dich der Anker wirklich verletzen würde. |
| **Crystal Macro** | Geht jetzt auch mit Kristallen in der zweiten Hand und hat eine Grenze für den Schaden an dir selbst. |
| **Auto Hit Crystal** | Neu geschrieben: mehrere Kristalle hintereinander mit einer Taste, schützt dich vor dem eigenen Tod und gibt dir danach dein altes Item zurück. |
| **Obsidian Optimizer** | Kann jetzt auch die Seelenanker-Kette: nach dem Anker kommt Glowstone in die Hand, danach das Item zum Zünden. |
| **AutoCart** | Warnt dich, wenn dich die eigene Explosion töten würde, und gibt dir ohne Bogen dein altes Item zurück. |
| **Cart Refill** | Meldet dir, sobald die letzte TNT-Lore verbraucht ist. |
| **AutoWeb** | Neu geschrieben: auch auf Kopfhöhe, rechnet die Bewegung voraus, trifft auch Gegner auf einer Blockkante und zeigt, wohin die Weben kommen. |
| **AntiTrap** | Fehler behoben: Grub auch zu Hause Löcher in deine Wände. Jetzt nur, wenn ein Gegner in der Nähe ist (einstellbar). |
| **Anti Web** | Nimmt Schwert oder Schere, wenn kein Wassereimer da ist oder du im Nether bist. |
| **Custom Rotations** | Zeigt die Drehung für den Server jetzt auch an deiner eigenen Figur in der Außenansicht. |
| **Elytra Mace** | Rechnet laufende Gegner voraus und startet nach dem Treffer von selbst mit einer Rakete wieder durch, für den nächsten Sturzflug. |
| **Lunge Swap** | Kann vorher springen und kommt dadurch weiter, die Reichweite beim Zielen ist einstellbar. |
| **Rod Swap** | Fehler behoben: Gegen laufende Spieler flog der Haken daneben. Schlägt danach auf Wunsch sofort mit dem Schwert zu. |
| **KB Displacement** | Neue Richtungen: stößt Gegner in den nächsten Abgrund oder dorthin, wo du gerade hinläufst. |
| **Hit Select** | Neue Option: nur im Sprint zuschlagen, damit jeder Treffer den vollen Rückstoß gibt. |
| **Ignore NPCs** | Neue Namensliste: Spieler oder Figuren, die nie angegriffen werden. |
| **Totem Hit** | Neue Grenze: Bei wenig Leben bleibt das Totem immer in der Hand, auch im Nahkampf. |
| **Auto Inventory Totem** | Schließt das Inventar auf Wunsch von selbst, sobald alle Totems am Platz sind. |
| **Trident Assist** | Fehler behoben: Gegen laufende Spieler wurde nicht vorgehalten. Jetzt genaue Flugbahn mit Luftwiderstand. |
| **Auto Hotbar** | Nimmt ein ähnliches Item, wenn das gemerkte fehlt (Eisen- statt Diamantschwert), und lässt dich auf Wunsch im Kampf in Ruhe. |
| **Auto Aggro Pearl** | Fehler behoben: Gegen laufende Spieler landete die Perle dahinter. Zeigt jetzt den Landeplatz mit Magiekreis und Lichtsäule. |

## Rage (24)

| Modul | Was neu oder besser ist |
|---|---|
| **Silent Aim** | Ein Kreis um das Fadenkreuz zeigt den Bereich und wird rot, sobald ein Klick treffen würde; der Gegner bekommt eine Markierung. |
| **Backtrack** | Lichtfigur oder Spur zeigt den echten Platz, hört auf, wenn der Gegner zu weit weg oder näher kommt. |
| **Fake Lag** | Schwankende Verzögerung, nur im Kampf, sofort senden bei Treffern, und eine Lichtfigur zeigt, wo andere dich sehen. |
| **Mace Aura** | Jeder Schlag zeigt eine Lichtsäule aus der Fallhöhe, Risse im Boden und fliegende Steine. |
| **Anti-Aim** | „immer weg vom Gegner“ und „Kreis mit Pausen“, und ein Pfeil am Boden zeigt, wohin andere dich schauen sehen. |
| **HvH Modus** | Vier fertige Vorlagen (Schwert-Duell, Kristall-PvP, Streitkolben, nur verteidigen) und eine Anzeige mit Gegner und Leben am Fadenkreuz. |
| **Rage Aura** | Takt „sobald er wieder verletzbar ist“, Blickwinkel und Zahl der Ziele begrenzbar, vier Markierungen mit drehendem Ring, der beim Treffer aufleuchtet. |
| **Rage Strafe** | Fehler behoben: Die Bewegung anderer Spieler wurde nie vorausberechnet, jetzt klebt der Kreis am Gegner. Neu: mehr Abstand bei wenig Leben und ein Kreis, der deine Richtung zeigt. |
| **TP Aura** | Ein Lichtbild von dir erscheint beim Gegner, der Weg leuchtet, dazu eine einstellbare Pause zwischen den Sprüngen. |
| **Auto Stun Slam** | Zeigt im Fallen Ziel, Fallhöhe und ob erst die Axt nötig ist, dazu Risse und Druckwelle beim Einschlag. |
| **Auto D-Tap** | Sagt über dem Gegner voraus, wie viel Schaden die Serie macht und ob sie tötet, dazu ein drehender Ring auf dem Obsidian. |
| **Auto Triple Tap** | Zeigt, beim wievielten der drei Kristalle du bist, wie viel Schaden noch kommt und ob es reicht. |
| **Web Hit** | Steht jemand hinter dem Netz und dein Schlag würde treffen, wird er markiert. |
| **Bow Rage** | Fehler behoben: Laufende Spieler wurden verfehlt, weil ihr Tempo nicht gemessen wurde; jetzt zielt er genau vor. Neu: Zielpunkt und Flugbahn leuchten auf. |
| **Bed Aura** | Zeigt Bett und Schaden in der Welt und hört auf, wenn du selbst zu wenig Leben hast. |
| **Surround** | Baut auf Wunsch erst, wenn ein Gegner oder Kristall nah ist, und jeder neue Block leuchtet kurz auf. |
| **Hole Filler** | Füllt auf Wunsch nur Löcher, auf die der Gegner gerade zuläuft, mit Druckwelle beim Füllen. |
| **Blink** | Beim Ausschalten wahlweise zurück zum Anfang, Restzeit am Fadenkreuz, Lichtfigur am Start und eine leuchtende Spur. |
| **Tick Shift** | Die Ladung füllt einen Bogen am Fadenkreuz und wird grün, wenn sie voll ist; auf Wunsch erst beim Sprinten ausgeben. |
| **Long Jump** | Springt auch in deine Laufrichtung, zeigt den Landeplatz und macht Wellen beim Abspringen und Landen. |
| **Spider** | Klettert gleichmäßig, in Sprüngen oder nur mit Leertaste, mit Funken an der Wand. |
| **Click TP** | Lichtwelle und Ton bei der Ankunft und eine Vorschau vom Ziel, solange du schleichst. |
| **Timer** | Nur in der Luft oder nur beim Essen, und ein Wechsel zwischen schnell und normal. |
| **HitBoxes** | Zeigt echte und vergrößerte Fläche zusammen, rot sobald dein Schlag trifft, und auf Wunsch nur auf kurze Entfernung. |

## Movement (22)

| Modul | Was neu oder besser ist |
|---|---|
| **Auto Sprint** | Sprintet auf Wunsch auch seitlich und rückwärts oder nur im Kampf. |
| **Fly** | Weiches Anfahren und Bremsen, Licht unter den Füßen und auf Wunsch aus, sobald du getroffen wirst. |
| **Speed** | Art „kleine schnelle Hüpfer“, auf Wunsch nur im Kampf, Lichtstreifen hinter dir. |
| **Step** | Geht auf Wunsch genauso schnell wieder hinunter, statt langsam zu fallen. |
| **InventoryMove** | Du sprintest auch weiter, während das Inventar offen ist. |
| **ElytraFly** | Bremst vor Wänden und zieht hoch, damit du nicht dagegen fliegst, dazu ein einstellbares Höchsttempo. |
| **Auto Parkour** | Rechnet jeden Sprung vorher durch, springt nur, wenn du drüben landest, bleibt sonst an der Kante stehen und zeigt den Landeplatz. |
| **Jesus** | Leuchtende Ringe unter jedem Schritt und eine zweite Art: wie ein Delfin über das Wasser hüpfen. |
| **Boat Fly** | Beschleunigt weich statt ruckartig, fliegt auf Wunsch auch mit Pferd oder Lore und zieht eine Lichtspur. |
| **EntitySpeed** | Reittiere laufen bis zu vier Blöcke hohe Stufen hoch und halten auf Wunsch sofort an. |
| **AirStuck** | Plattform aus Licht unter deinen Füßen, von selbst aus nach Zeit oder bei einem Treffer. |
| **Null Move** | „abwechselnd hin und her“, damit weichst du mit A und D zugleich schnell aus. |
| **Auto MLG** | Rettet auch mit Pulverschnee, Spinnennetz, Schleim oder Heuballen und funktioniert jetzt im Nether, mit Ton zur Bestätigung. |
| **Target Strafe** | Rechnet die Bewegung des Gegners mit, hält bei wenig Leben mehr Abstand, und der Kreis zeigt deine Laufrichtung. |
| **ElytraHelper** | Bremst vor dem Boden ab, damit du sanft landest, und warnt mit Ton, bevor die Elytra kaputtgeht. |
| **Auto Elytra Swap** | Zieht nach dem Landen von selbst wieder den Brustpanzer an. |
| **Wind Charge Hop** | Bis zu vier Windkugeln nacheinander, jede schleudert dich noch höher, mit Lichtwelle. |
| **Auto Pearl Catch** | Springt auf Wunsch vorher ab (fliegt höher) und zeigt den Wurf mit einer Lichtwelle. |
| **Clutch** | Zeigt den Rettungsplatz mit Magiekreis und Lichtstrahl und meldet, was dich gerettet hat. |
| **ElytraMotion** | Autopilot, hält die Höhe auf den Block genau und bremst vor Wänden. |
| **Trident Boost** | Zusätzlicher Schub nach oben und ein Wirbel aus Licht und Blasen beim Abflug. |
| **Perfect Wind Charge** | Sprintet vor dem Absprung los, damit du weiter fliegst, mit Lichtwelle unter den Füßen. |

## Player (24)

| Modul | Was neu oder besser ist |
|---|---|
| **AutoEat** | Fortschritt beim Essen am Fadenkreuz und eine Meldung, wenn du kein Essen mehr hast. |
| **AutoTool** | Holt Werkzeug auch aus dem Inventar, nimmt Schwert oder Schere für Spinnweben und behält es auf Wunsch noch kurz in der Hand. |
| **AutoRespawn** | Lichtwelle beim Wiedereinstieg und auf Wunsch ein Zähler, wie oft du gestorben bist. |
| **AutoReconnect** | Ein Kreis auf dem Trennbildschirm zählt herunter, mit Servername und Nummer des Versuchs. |
| **AutoDisconnect** | Statt zu gehen auch einen Befehl wie /home schicken oder nur warnen, reagiert auf Wunsch auch auf ein verbrauchtes Totem. |
| **Auto Farm** | Streut auf Wunsch Knochenmehl auf unreife Pflanzen, und bei jeder Ernte fliegen Blätter. |
| **Auto Fish** | Wirft neu aus, wenn der Haken an Land liegt, und zeigt Ringe, Biss und Anzahl der Fänge am Haken. |
| **Nuker** | Vier Formen (Kugel, Würfel, Gang, nur unter dir), Fortschritt wächst im Block von Rot nach Grün. |
| **Auto Tunnel** | Nimmt sichtbare Erze an den Wänden mit (nicht neben Lava) und zählt sie. |
| **InvCleaner** | Eigene Listen für Müll und Ausnahmen, räumt auf Wunsch erst auf, wenn das Inventar voll wird, und meldet, wie viel weg ist. |
| **Refill** | Füllt auch die zweite Hand auf und meldet auf Wunsch, wenn etwas ganz aufgebraucht ist. |
| **Air Place** | Gedrückt halten setzt weiter, auf Wunsch immer auf derselben Höhe, schönere Vorschau mit Entfernung. |
| **Home Macro** | Mehrere Befehle nacheinander mit Pause (durch Strichpunkt getrennt), auch Chat-Nachrichten, mit Anzeige. |
| **Speed Mine** | Ein Ring am Fadenkreuz zeigt den Fortschritt, auf Wunsch nur mit passendem Werkzeug. |
| **Bedwars Breaker** | Zeigt das Bett durch Wände mit Fortschritt in Prozent. |
| **IgnoreEntity** | Auch durch friedliche Tiere und sterbende Gegner, auf Wunsch nur mit Werkzeug oder Block in der Hand. |
| **Click Action** | Neun Items (neu: Goldäpfel, Chorusfrucht, Wurftrank, Erfahrung oder dein eigenes), holt sie auch aus dem Inventar und wirft auf Wunsch gerade nach unten. |
| **Auto Crafting** | Hört nach einer gewünschten Menge auf, schließt die Werkbank und meldet, wie viele Stück es waren. |
| **Auto Drain** | Zeigt die nächste Wasserquelle und meldet am Ende, wie viele entfernt wurden. |
| **Auto Snatch** | Klickt nicht in Server-Menüs, nimmt auf Wunsch nur bessere Rüstung und meldet genau, was du bekommen hast. |
| **Build Recorder** | Neun Speicherplätze für Aufnahmen, und alle aufgenommenen Blöcke leuchten mit Anzahl. |
| **Printer** | Baut auch spiegelverkehrt, und jeder gesetzte Block funkelt. |
| **Anti Ghost** | Eine Lichtwelle zeigt den Bereich, der neu geladen wurde. |
| **Relog** | Wartet auf Wunsch ein paar Sekunden, bevor es sich wieder verbindet. |

## Render (37)

| Modul | Was neu oder besser ist |
|---|---|
| **ESP** | Vier Füllungen (Sternenhimmel, Feuer, Regenbogen, Wellen), 2D-Rahmen, Ring am Boden, Farben nach Leben, Entfernung oder Team, und eine andere Farbe, sobald du jemanden treffen kannst. |
| **ItemESP** | Lichtsäulen über wertvollen Items (Loot Beam) in der Farbe ihrer Seltenheit, und Haufen bekommen ein gemeinsames Schild statt vieler übereinander. |
| **Tracers** | Linien können unten am Bildschirm oder an deinen Füßen beginnen, Farben nach Entfernung oder Leben, Strich durch den ganzen Körper. |
| **Trajectories** | Fehler behoben: Deine eigene Bewegung und der höhere Wurf von Tränken fehlten, die Linie stimmte dann nicht. Neu: Flugzeit, Mehrfachschuss der Armbrust, Angel, vier Arten von Linien. |
| **Fullbright** | Hellt auf Wunsch nur dunkle Stellen oder Höhlen auf, der Tag draußen bleibt natürlich. |
| **Zoom** | Fernglas, Zielfernrohr mit Skala oder weicher Rand, dazu Entfernungsmesser und Anzeige der Stärke. |
| **Freecam** | Das Mausrad ändert das Tempo, und deine Figur ist mit Ring, Lichtstrahl, Entfernung und Leben markiert. |
| **Freelook** | Abstand einstellbar und mit dem Mausrad änderbar, die Kamera gleitet heraus und dreht danach weich zurück. |
| **Removals** | Von 4 auf 13 Effekte erweitert: jetzt auch Eis-Rand, Portal, Übelkeit, Blindheit, Fernrohr-Rand, Totem-Animation, Punkteliste und Bossbalken. |
| **CustomCrosshair** | Neu geschrieben: elf Formen mit weichen Kanten, Leuchten, langsames Drehen, Ladering für den Schlag und ein Zeichen bei Treffern (gold bei kritischen). |
| **Block Overlay** | Vier Formen (Rahmen, Ecken, nur die Seite, Hologramm), ein Kasten, der beim Abbauen von Rot nach Grün wächst, und auf Wunsch der Name des Blocks. |
| **Todespunkt** | Zählt die fünf Minuten herunter, bis deine Items verschwinden, warnt in der letzten Minute und zeigt auf Wunsch eine Linie dorthin. |
| **Nametags** | Neu geschrieben und jetzt immer gestochen scharf: Kopf, Rüstung und Items mit Haltbarkeit, Verzauberungen, Ping-Balken, goldene Extra-Herzen und rotes Aufblitzen bei Treffern. |
| **Shader Look** | Jetzt 14 fertige Looks (neu: Blockbuster, Anime, Neon-Nacht, Goldene Stunde, Retro-Film, Comic, Horror, Winter, Kirschblüte), dazu Schärfe, Filmkorn, Farbsäume, Kino-Balken und einstellbare Stärke. |
| **Motion Blur** | Neue Art: nur wenn du die Kamera drehst, im Stehen bleibt das Bild ganz scharf. |
| **Shader Light** | Kamera-Unschärfe (Ferne wird weich, scharf ist, was du ansiehst) und Sonnenstrahlen in eigener Farbe. |
| **BlockESP** | „Alle Erze (bunt)“ und eine eigene Blockliste, jeder Block leuchtet in seiner echten Farbe, sanftes Pulsieren, und der nächste Fund wird beschriftet. |
| **Waypoints** | Eigene Namen und Farben, schwebender Kristall, Laufzeit bis zum Ziel, Punkte der Oberwelt umgerechnet im Nether, Anzeige auf der Karte und Meldung beim Ankommen. |
| **Logout Spots** | Wer sich ausloggt, hinterlässt einen kleinen Geist mit Magiekreis, dazu Leben und Rüstung. |
| **Sound ESP** | Neu geschrieben: Geräusche haben Arten mit Symbol und Farbe (Schritte, Kisten, Türen, Kampf, Perlen), und Bögen am Fadenkreuz zeigen, was hinter dir passiert. |
| **TNT Timer** | Neu geschrieben: ablaufender Ring, jetzt auch Creeper, TNT-Loren und Endkristalle, und eine laute Warnung, wenn dich die Explosion töten würde. |
| **Light Debug** | Weiche Kacheln und kleine Totenköpfe als Aussehen, zum Rand hin blasser, und eine Meldung, sobald alles hell ist. |
| **Holes ESP** | Findet auch Löcher für zwei, das Licht atmet, und auf Wunsch kommt eine Meldung, sobald du sicher stehst. |
| **Custom FOV** | Weiche Übergänge, der Bogen zoomt auf Wunsch weiter heran, und beim Elytra-Flug wird die Sicht weiter. |
| **Stretched Res** | Fertige Formate (4:3, 5:4, 16:10), weicher Wechsel und die Option „nur im Kampf“. |
| **Smooth Camera** | Neu geschrieben: eigene, stufenlos einstellbare Glättung statt der festen von Minecraft, und „nur ohne Gegner“. |
| **Custom Chat** | Neu gestaltet: dunkles Glas mit runden Ecken, Nachrichten gleiten hinein, gleiche werden zusammengefasst (x3), 1000 Zeilen Verlauf und Wörter zum Ausblenden. |
| **Hide Armour** | Helm, Brustplatte, Hose und Schuhe einzeln ausblendbar, auf Wunsch nur bei Freunden. |
| **Pearl Prediction** | Perlen von Gegnern rot, von Freunden grün, Ring zählt bis zur Landung, und eine Warnung, wenn jemand bei dir landet. |
| **Firework Spots** | Zeigt jetzt auch, in welche Richtung jemand losgeflogen ist, mit wandernden Lichtpunkten. |
| **Custom Flame** | Flackernder Lichtschein am Bildrand, solange du brennst, passend zur Farbe der Flammen. |
| **No Flame** | Auf Wunsch brennen auch deine eigene Figur und andere Figuren nicht mehr sichtbar. |
| **Heat Color** | Farbverlauf des Themas, Regenbogen oder weißer Blitz statt einer festen Farbe. |
| **SkinProtect** | Jeder Spieler bekommt auf Wunsch einen eigenen von neun Skins, Freunde behalten ihren, Umhänge können mit verschwinden. |
| **No Explosions** | Wählbar, was verschwindet (große Wolken, Rauch, Totem-Funken), und der Knall wird leiser. |
| **No Block Rotation** | Auch Gras und Blumen stehen überall gleich, damit verrät wirklich nichts mehr deinen Ort. |
| **Hit Impact** | „Glas zerbricht“ und „Bildstörung“ als Art, dazu ein Herzschlag am Bildrand, wenn du wenig Leben hast. |

## World (17)

| Modul | Was neu oder besser ist |
|---|---|
| **StorageESP** | Was du schon geöffnet hast, wird grau, Namen und Entfernung, Lichtstrahl über der nächsten Kiste und sanftes Pulsieren. |
| **XRay** | Vier fertige Auswahlen (Diamant und Netherit, alle Erze, Kisten, Basen finden) und ein Timer, der XRay von selbst ausschaltet. |
| **Scaffold** | Anzahl der Blöcke am Fadenkreuz (wird rot, wenn es knapp wird), jeder neue Block leuchtet kurz auf, und wählbar, welcher Stapel zuerst benutzt wird. |
| **ChestStealer** | Klickt nicht mehr in Menüs von Servern, lässt Plunder liegen, nimmt auf Wunsch nur bessere Ausrüstung und meldet, wie viel er genommen hat. |
| **NoWeather** | Schaltet auch das Geräusch von Regen und Donner und das Aufleuchten der Blitze ab. |
| **TimeChanger** | Weicher Übergang, die echte Uhrzeit von deinem PC und ein wählbarer Mond (Vollmond, Halbmond, Neumond). |
| **CustomSky** | Drei neue HD-Himmel (Erdaufgang mit Stadtlichtern, Rosa Abend, Blutmond), drehbar, Sternschnuppen, und der Himmel kann nach Tageszeit oder jede Minute wechseln. |
| **Fog** | Nebelschwaden über dem Boden, Farbe nach Tageszeit oder durch alle Farben, und der Nebel kann langsam atmen. |
| **Ambient Particles** | Von 7 auf 14 Arten erweitert (neu: Schmetterlinge, Herbstblätter, Federn, Musiknoten, Konfetti, Kristallstaub, Monde und Sterne), mit Wind, und sie weichen dir aus. |
| **Wet Ground** | Ringe von Regentropfen einstellbar, und die Blöcke müssen nicht mehr dunkler werden. |
| **Snow Ground** | Spiegelndes Eis zwischen dem Schnee und einstellbares Glitzern. |
| **Dark Ground** | Lichtwellen laufen von dir weg, Größe der Felder wählbar, in der Ferne zweite Farbe. |
| **WorldColor** | Jetzt acht Welten: Herbst (nur Grünes wird bunt), Kirschblüten-Land, Mars, Unterwelt mit glühenden Rissen, Neon-Linien, Hologramm, Grau mit Rot und deine Farbe. |
| **Water Color** | Sieben fertige Farben (Karibik, Tiefsee, Gift, Erdbeere, Lava, Tinte, Lavendel). |
| **Realistic Water** | Fünf fertige Gewässer (Karibik, offenes Meer, Bergsee, leuchtende Bucht, Sumpf) und Plankton, das in den Wellen leuchtet. |
| **WeatherChanger** | Schnee und Schneesturm überall, Gewitter mit Blitzen am Himmel und Donner, Stärke einstellbar. |
| **WeatherNotifier** | Sagt, wie lange Regen oder Gewitter gedauert hat, und gibt passende Tipps. |

## Finder (12)

| Modul | Was neu oder besser ist |
|---|---|
| **Base Finder** | Zählt auch Betten, Öfen, Zaubertische und Leuchtfeuer, ein Pfeil am Fadenkreuz zeigt zum nächsten Fund, und alles steht danach in funde.txt. |
| **Netherite Finder** | Antiker Schrott leuchtet orange und pulsiert, der nächste ist beschriftet, und ein Pfeil zeigt hin, wenn er hinter dir liegt. |
| **SpawnerFinder** | Blaues Pulsieren, Pfeil zum nächsten Spawner, Meldung mit Ton beim ersten Fund wählbar. |
| **Amethyst Finder** | Kristalle leuchten lila, Anzahl und Entfernung am nächsten, Pfeil dorthin, auch wenn er nicht im Bild ist. |
| **Anchor Hunter** | Seelenanker und weinender Obsidian in Lila, Pfeil zum nächsten und Meldung beim ersten Fund wählbar. |
| **SusChunkFinder** | Drei Anzeigen (Lichtwand, Rahmen, Lichtsäule mit Magiekreis), Pfeil zum nächsten Fund, und jeder Fund steht in funde.txt. |
| **Motion Scanner** | Schreibt dazu, was sich bewegt (Tür, Kolben, Feld, Redstone) und wie oft, häufige Orte leuchten gelb. |
| **Player Scanner** | Sagt Ausrüstung dazu (Netherit, Totem, Streitkolben), ein Pfeil zeigt zum nächsten Spieler, auf Wunsch Meldung beim Weggehen. |
| **Deep Player Finder** | Lichtfigur mit Strahl über Spielern tief unter der Erde, Pfeil zum nächsten und Ausrüstung in der Meldung. |
| **TraderFinder** | Lichtfigur mit Strahl, Meldung mit Ton und Koordinaten, Pfeil zum Händler, bei Dorfbewohnern steht der Beruf dabei. |
| **Elytra Finder** | Meldung mit Ton und Koordinaten bei jeder neuen Elytra, Strahl darüber und ein Pfeil dorthin. |
| **LootESP** | Gleiche Items nebeneinander werden zusammengezählt, und ein Pfeil zeigt zum nächsten wertvollen Fund. |

## Bots (22)

| Modul | Was neu oder besser ist |
|---|---|
| **Sword PvP** | Kann zwischen allen Laufmustern wechseln, wirft Heiltränke, hört nach einer Zahl von Siegen auf, und der Ring am Gegner zeigt sein Leben. |
| **Crystal PvP** | Schreibt den erwarteten Schaden an jeden Kristall, wirft Heiltränke, zieht sich auf Wunsch zurück, Lebensring am Gegner. |
| **Mace PvP** | Bricht einen Schild im Flug erst mit der Axt und schlägt im selben Sturz mit dem Streitkolben zu, zielt genauer auf laufende Spieler. |
| **UHC PvP** | Pfeile treffen jetzt auch laufende Spieler (Flugbahn neu berechnet), Heiltränke und Rückzug bei wenig Leben. |
| **SMP PvP** | Zieht sich mit Enderperle zurück, wenn es knapp wird, Perlen landen vor dem laufenden Gegner, Gegner nach letztem Treffer wählbar. |
| **AutoMine** | Zählt die Blöcke, hört nach einer gewünschten Menge oder bei vollem Inventar auf, der Fortschritt wächst sichtbar im Block. |
| **Auto Area Miner** | Prozent und geschätzte Restzeit, der Bereich leert sich sichtbar von oben, am Ende läuft er auf Wunsch zurück, und er meldet unerreichbare Blöcke. |
| **Auto Ore Miner** | Wertvollstes Erz zuerst wählbar, Aufhören nach einer Menge, Abrechnung am Ende (was und wie viel), alle bekannten Erze werden gezeigt, Rückweg zum Start. |
| **Auto Walker** | Mehrere Ziele nacheinander oder als Patrouille im Kreis, geschätzte Laufzeit, Fortschritt im Ring und Lichtwelle bei der Ankunft. |
| **Tree Farmer** | Streut auf Wunsch Knochenmehl, zeigt Stämme und Pflanzplätze, Blätter fliegen beim Fällen, Fortschritt und Rückweg zum Start. |
| **Auto Builder** | Jeder gesetzte Block funkelt, damit du siehst, woran er gerade baut. Vier neue Formen: Pyramide, Kugel, runder Turm und Herz. Eine Lichtwelle läuft durch alles, was noch fehlt, mit Prozent-Anzeige. |
| **Auto Elytra Pilot** | Restzeit, Entfernung und Raketen in der Anzeige, lässt auf Wunsch Raketen für den Rückweg übrig, und Lichtringe zeigen die Flugrichtung. |
| **Villager Trader** | Nur bestimmte Berufe besuchen, Aufhören nach einer Menge, Abrechnung in Smaragden, und besuchte Dorfbewohner haben einen grünen Ring. |
| **SpecialItemBuyer** | Öffnet das Auktionshaus selbst, blättert durch die Seiten, rechnet pro Stück, hört nach einer Zahl von Käufen auf und zeigt am Ende die Summe. |
| **AutoAuctionFlipper** | Blättert durch die Seiten und rechnet am Ende aus, was du bezahlt hast und wie viel Gewinn zu erwarten ist. |
| **Auto Sell** | Behält eine gewünschte Menge, Pause zwischen zwei Verkäufen einstellbar, meldet, wie viel verkauft wurde. |
| **Order Dropper** | Auf Wunsch nur volle Stapel, behält eine gewünschte Menge und meldet, wie viel geliefert wurde. |
| **Bone Dropper** | Behält eine gewünschte Menge und meldet am Ende, wie viel weggeworfen wurde. |
| **SpawnerProtect** | Nimmt die Spitzhacke mit Behutsamkeit, rettet auch Shulker- und Enderkisten, danach Server verlassen oder Befehl wie /home, mit Schutzkreis in der Welt. |
| **Base Alert** | Ein roter Pfeil zeigt sofort zum Eindringling, mit Name, Entfernung und Ausrüstung. Der Schutzkreis deiner Basis ist in der Welt zu sehen und wird bei Alarm rot. |
| **Auto TPA** | Lehnt Fremde auf Wunsch gleich ab, wartet das Ende eines Kampfes ab und meldet, wer angenommen wurde. |
| **Auto Promo** | Mehrere Texte abwechselnd oder zufällig, nur ab einer Mindestzahl von Spielern, mit Meldung. |

## Exploits (5)

| Modul | Was neu oder besser ist |
|---|---|
| **NoFall** | Lichtwelle bei der Landung, größer je tiefer der Fall, und auf Wunsch die Anzeige, wie viele Herzen gespart wurden. |
| **NoSlowdown** | Auch auf Seelensand und Honig und auf Wunsch beim Schleichen volles Tempo. |
| **Fast Use** | Eigene Auswahl für Wurfsachen, gilt auch für die zweite Hand, Blöcke auf Wunsch nur beim Bewegen schnell (kein Verbauen im Stehen). |
| **No Break Delay** | Schützt Kisten, Öfen und Betten vor versehentlichem Abbauen, auf Wunsch nur bei derselben Block-Sorte. |
| **No Jump Delay** | Wählbar, wann es wirkt (Sprinten, niedrige Decke, Kampf), und die Pause ist einstellbar. |

## Misc (17)

| Modul | Was neu oder besser ist |
|---|---|
| **Schnellstart** | Dreizehn Looks mit Bild zur Auswahl (vorher sieben), jeder ist sofort live hinter dem Fenster zu sehen. |
| **MCFriend** | Ein schlagendes 3D-Herz über Freunden, Meldung, wenn sie kommen oder gehen, und Freunde lassen sich per Namen eintragen. |
| **Auto GG** | Mehrere Texte zufällig, auf Wunsch auch nach jedem besiegten Spieler mit seinem Namen, und Konfetti-Fontänen nach der Runde. |
| **Fake Player** | Zuckt bei Treffern, fällt nach einer wählbaren Zahl um (mit deinem Kill-Effekt) und kommt wieder, eigene Ausrüstung, Schild, schaut dich an. |
| **Performance** | VSync aus und keine Obergrenze, Biom-Übergänge aus, Sichtweite begrenzen, und nach fünf Sekunden steht da, wie viele FPS es gebracht hat. |
| **Name Protect** | Versteckt auf Wunsch auch alle anderen Namen (Spieler 1, 2, 3 …), ideal für Videos. |
| **Fake Friends** | Bis zu acht Freunde mit eigenen Namen, sie springen und schleichen mit, tragen deine Rüstung und reden in Sprechblasen. |
| **Fake FPS** | Fester Wert mit echter wirkender Schwankung oder einfach 9999. |
| **Name Changer** | Dein Name mit laufendem Farbverlauf: deine Farbe, Regenbogen, Gold, Eis oder Feuer, auch fett. |
| **Menu Background** | Der Himmel folgt sanft der Maus, auf Wunsch jedes Mal ein anderer, Helligkeit einstellbar. |
| **Nova GUI** | Neues Modul: alle Fenster von Minecraft im NOVA-Look (Knöpfe, Regler, Inventar, Kisten, Item-Infos, Hotbar, Herzen, Bossbalken, Punkteliste, Schrift). Dazu eine Spielerliste mit Köpfen, Ping-Zahlen und Herz bei Freunden, ein Bildschirm nach dem Tod mit Ort, Zeit und Glut und der Ladebildschirm in deinen Farben. |
| **Music Player** | Lieder blenden weich ineinander, die Lautstärke wirkt sofort und wird im Kampf auf Wunsch leiser, dazu ein Equalizer-Ring und Lichtwellen im Takt um dich. |
| **WorldLyrics** | Vier Arten (schwebend, Wort für Wort zum Mitsingen, im Kreis um dich, groß am Himmel), wippt im Takt und zeigt am Anfang den Titel. |
| **Bass Booster** | Ganzer Equalizer mit Bass, Mitten, Höhen und Grenze in Hertz, und das Bild wippt im Takt der Musik. |
| **3D UI** | Das Fenster schwebt ganz leicht, und zwei Lichter laufen in deinen Farben um den Rand. |
| **Minispiele** | Drei neue Spiele: Snake, Memory und Reaktionstest. Neues Fenster mit Symbolen, Konfetti bei Siegen, und deine Rekorde bleiben gespeichert. |
| **Discord Activity** | Eigene zweite Zeile mit Platzhaltern (Ort, Leben, FPS, Spieler, Lied), eigenes Bild und ein Knopf mit Link. |

## HUD (23)

| Modul | Was neu oder besser ist |
|---|---|
| **Info-Leiste** | Neu gestaltet: Symbole, Licht im Logo, Kapsel-Form, TPS, Farben bei schlechtem Ping oder wenig FPS, und die Leiste rückt unter Bossbalken. |
| **Aktive Module** | Zeigt die gewählte Art hinter dem Namen, Symbole, Regenbogen- und Kategorie-Farben, Leuchten hinter dem Text und leuchtende Streifen. |
| **Tastenanzeige** | Tasten sinken beim Drücken ein, Art „Welle“, Schleichen und Sprinten, und ein Feld, das deine Mausbewegung zeigt. |
| **Koordinaten** | Kompass-Leiste, die sich mit dir dreht, und eine Kachel-Form. Zahlen sind hell, Beschriftung zurückhaltend. |
| **FPS** | Live-Kurve der letzten Bilder, Kachel-Form, und das Symbol wird bei wenig FPS gelb oder rot. |
| **CPS** | Zwei Balken, die mit deinen Klicks wachsen, und auf Wunsch dein Rekord. |
| **Uhr** | Datum, Spieldauer und ein Symbol, das Sonne oder Mond zeigt. |
| **Server-Info** | Zeigt das Tempo des Servers (TPS) und färbt das Symbol nach der Qualität der Verbindung. |
| **Tastenliste** | Jedes Modul mit eigenem Symbol, Tasten als kleine Kappen, Zeilen gleiten weich hinein, auf Wunsch nur aktive. |
| **Effekte** | Mit den Bildern der Effekte, ablaufendem Balken in der Farbe des Tranks, Blinken am Ende, Warnung, und die doppelten Minecraft-Symbole verschwinden. |
| **Rüstung** | Ringe um die Rüstungsteile, leuchtende Balken, Teile kurz vor dem Ende pulsieren rot und warnen mit Ton. |
| **TargetHUD** | Neu gestaltet: Kopf des Gegners (bei Mobs das Spawn-Ei), drei Formen (Karte, Ring, Schmal), Aufblitzen bei Treffern, goldene Extra-Herzen, Balken „wer liegt vorne“, und es kann neben dem Gegner schweben. |
| **Tempo** | Echter Tacho mit leuchtendem Zeiger, km/h und ruhigere Zahlen. |
| **Inventar** | Freie Plätze werden gezählt, neue Items leuchten auf, und es kann nur dann erscheinen, wenn sich etwas ändert. |
| **Totem Counter** | Fehler behoben: über 99 Stück wurden falsch gezählt. Neu: Zahlen springen bei Änderung, und die letzten Totems blinken rot. |
| **Spieler in der Nähe** | Köpfe der Spieler, Lebensbalken, Pfeil in ihre Richtung und auf Wunsch eine Meldung, wenn jemand dazukommt. |
| **Pfeile zu Spielern** | Vier Formen (Pfeil, Bogen, Kopf des Spielers, Radar) und Rot als Warnung, wenn jemand dicht hinter dir ist. Bewegt sich jetzt flüssig mit. |
| **Region Map** | Runde Karte, die sich mit dir dreht, Relief mit Licht und Wassertiefe, Köpfe der Spieler, Monster, Wegpunkte am Rand und Norden in Rot. |
| **Staff List** | Köpfe und Farben je Rang, dazu eine Meldung, wenn jemand vom Team kommt oder geht. |
| **Bot-Status** | Neu gestaltet: drehender Ring mit dem Symbol des Bots, Laufzeit und Hinweis, mit welcher Taste er stoppt. Ohne Bot ist die Anzeige wirklich weg. |
| **Lag Finder** | Neu gestaltet: echte Kurve mit Warnlinie, Speicher, Server-Tempo, FPS groß und Symbole je Modul. |
| **Click Pulse** | Doppelring, Strahlen und Funken, zweite Farbe für Rechtsklick, Größe einstellbar, auf Wunsch nur bei Treffern. |
| **Island Lyrics** | Die Insel wächst und schrumpft weich und zeigt jetzt auch Gegner mit Lebensring, endende Effekte sowie Uhrzeit, FPS und Ping. |

## Cosmetics (39)

| Modul | Was neu oder besser ist |
|---|---|
| **China Hat** | Von 6 auf 14 Hüte erweitert (neu in 3D: Nikolausmütze, Zylinder, Hasenohren, Kopfhörer, Wikingerhelm, Pilzhut, Blumenkranz und der klassische Lichthut), schief aufsetzbar, auch für Freunde. |
| **JumpFX** | Jetzt neun Formen (neu: Waben, Blüte, Stern, Risse, dreifacher Ring, Lichtsäule), auch beim Landen, nach tiefem Fall größer, Teilchen dazu wählbar. |
| **Player Trail** | Von 5 auf 26 Arten erweitert (neu: Regenbogen-Band, Doppelhelix, Blitz, leuchtende Schritte, Flammen am Boden, Schmetterlinge, Kirschblüten …) und wählbar, wann die Spur erscheint. |
| **HitFX** | Jetzt 20 Arten (neu: Kirschblüten, Schmetterlinge, Blitze, Totenköpfe, Federn, Münzen …), fünf Flugarten, Lichtschweife, und schwere Teile hüpfen auf dem Boden. |
| **Look-Pakete** | Von 6 auf 12 Pakete erweitert (neu: Kirschblüte, Synthwave, Gold, Leere, Regenbogen, Weihnachten), dazu wählbar, ob Umhang, Hut und Bild-Look mitkommen. |
| **Slash FX** | Jetzt neun Elemente (neu: Regenbogen, Kirschblüte, Gift, Gold) und acht Formen (neu: Stern, fliegende Schwertwelle, Kreisschnitt am Boden), mit passenden Teilchen. |
| **Power Aura** | Acht Arten (neu: Goldene Kraft mit Blitzen, Eis, Kirschblüten-Wirbel, Regenbogen) und schwebende Steine um dich herum. |
| **Sword Orbit** | Sieben Anordnungen (neu: Flügel aus Schwertern, Schild vor dir, Rad hinter dir), und bei kritischen Treffern regnet es Schwerter auf den Gegner. |
| **Slow Hit Animation** | 13 Stile (neu: Samurai-Zug, Kreuzschlag, Peitsche, Bohrer, Hammer) und abwechselnd von links und rechts. |
| **ViewModel** | Sechs fertige Vorlagen, die Hand kann sanft schweben, zwei neue Schlag-Animationen. |
| **Wings** | Von 4 auf 9 Flügelpaare erweitert (neu in 3D: Kristall, Schmetterling, Klingen, Phönix, Schatten), passende Teilchen fallen herab, Öffnung und Höhe einstellbar, auch für Freunde. |
| **Capes** | Acht neue HD-Umhänge (Synthwave, Große Wellen, Gold-Marmor, Herzen, Schwarzes Loch, Carbon, Matrix, Prisma), jedes eigene Bild als cape.png, automatischer Wechsel, auch für Freunde. |
| **Pets** | Sieben neue Begleiter in 3D (Drache mit schlagenden Flügeln, Katze, Pinguin, Axolotl, Ente, Biene, UFO), vier Arten zu folgen, eigener Name, sie freuen sich über Treffer und schlafen ein. |
| **Hand Chams** | Vier neue Muster (Sternenhimmel, Feuer, Regenbogen, Wellen) und fünf Farb-Arten, zum Beispiel grün bis rot nach deinem Leben. |
| **Hit Sounds** | Beim Auswählen hörst du den Ton sofort, Treffer in Folge können immer höher klingen, eigene Lautstärke für Kills. |
| **Damage Markers** | Vier Bewegungen (auch als Summe über dem Gegner), Plakette oder Herz, kritische Treffer in Gold mit Stern, Dauer einstellbar. |
| **KillFX** | Von 5 auf 13 Effekte erweitert (neu: Schwarzes Loch, Eiskristalle, Phönix, Schmetterlinge, Kirschblüten-Wirbel, Totenschädel, Feuerwerk, Himmelsstrahl) plus „jedes Mal ein anderer“. |
| **TargetAura** | Von 5 auf 12 Arten erweitert (neu: Doppelhelix, Käfig aus Licht, Totenköpfe, Sternenkranz, Schwerter, Scanner, Krone), Lichtkreis am Boden, und die Farbe kann das Leben anzeigen. |
| **Totem Skins** | Sechs Effekte, wenn ein Totem rettet (Engelsflügel, Lichtsäule, Schmetterlinge, Herzen, Goldregen), auch bei anderen Spielern. |
| **Sword Models** | Flammen, Blitze, Kirschblüten, Sterne und mehr an der Klinge, leuchtende Klinge, je nach Material ein anderes Schwert oder nach jedem Kill ein neues, auch für Streitkolben. |
| **Astral Weapon Trails** | Neun Arten (neu: Eis, Kirschblüte, Gold, Galaxie, Zwei Farben), helle Kante an der Spitze und Funken, die von der Klinge fallen. |
| **Crystal View** | Neun Formen (neu: Schneeflocke, Geist, Flamme, Münze, Seifenblase), 0 bis 4 Ringe, zerspringt in deiner Farbe und wird auf Wunsch rot, wenn er gefährlich ist. |
| **Pearl Particles** | Fünf Spuren (Lichtband, Doppelhelix, Regenbogen, Komet, nur Teilchen), 19 Teilchen-Arten, Lichtblitz beim Einschlag, Farbe nach Geschoss. |
| **Item Physic** | Gegenstände hüpfen beim Aufkommen zweimal, schaukeln im Wasser und können größer angezeigt werden. |
| **Emotes** | Zwölf neue Emotes (Floss, Salto, Breakdance, Herz, Luftgitarre, Liegestütze …), ein schickes Auswahlrad auf Tastendruck und passende Noten, Herzen oder Funken dazu. |
| **Idle Emote** | Hinsetzen, Liegestütze oder ständiger Wechsel, wenn du stehen bleibst. |
| **Walk Style** | Von 6 auf 13 Gangarten erweitert (neu: Anime-Sprint, Moonwalk, Roboter, Betrunken, Pinguin, Gorilla, Laufsteg), Stärke einstellbar. |
| **Player Model** | Zehn Formen (neu: kopfüber, lang und dünn, rund wie ein Ballon, winziger Kopf, lange Arme), Stärke einstellbar, auf Wunsch sehen alle anderen auch so aus. |
| **Headless Korblox** | Flamme, Geist, Planet oder Kristall statt dem Kopf, und wählbar, welches Bein aus Knochen ist. |
| **Skin Changer** | HD-Skins (128 x 128 und größer), deine skin.png wird beim Speichern sofort neu geladen, und auf Wunsch jede Minute ein anderer Skin. |
| **Flame Hands** | Sieben Arten (neu: Eis, Kirschblüten, Schatten, Herzen), Helligkeit einstellbar, auf Wunsch nur im Kampf. |
| **EchoHand** | Fünf Farbwelten (Regenbogen, Feuer, Eis …) und wählbar, ob die Nachbilder immer oder nur beim Zuschlagen erscheinen. |
| **Old Hitting** | Sieben Haltungen (neu: Schild, kreisendes Schwert, ruhig und tief), blockt auf Wunsch von selbst im Kampf und schwingt beim Schlagen aus. |
| **Sword Inspect** | Sechs Bewegungen (neu: um den Finger, Gruß, nah vor die Augen) plus Zufall, dazu ein leises Klingen. |
| **Line Glyphs** | Fünf Arten (neu: weiche Schlangen, Sternbilder, schwebende Runen, Spiralen), Tempo und Dicke einstellbar, auf Wunsch nur im Kampf. |
| **Celestial Weather** | Acht Arten (neu: Meteore mit Einschlag und Kratern, leuchtender Regen mit Ringen am Boden, Kirschblüten, Goldregen, Kristalle, Herzen, Federn). |
| **Maparts** | Jedes Bild von deinem PC als map.png, automatischer Wechsel oder auf jeder Karte ein anderes. |
| **Waving Foliage** | Fünf Windstärken vom sanften Hauch bis zum Sturm, vier Tempos, Blätter und Gras einzeln wählbar. |
| **SelfVisuals** | Eigene Farbe, Regenbogen, Farbverlauf oder die Farbe deines Lebens, auf Wunsch leuchtet auch dein Reittier. |
