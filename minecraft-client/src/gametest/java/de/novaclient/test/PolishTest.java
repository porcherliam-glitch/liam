package de.novaclient.test;

import de.novaclient.Modules;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** What was repaired or added in the big overhaul, one category after the other: -PnovaTest=polish-combat and so on. */
@SuppressWarnings("UnstableApiUsage")
final class PolishTest extends MoreModulesTest {
	PolishTest(ClientSmokeTest test, ClientGameTestContext context, TestSingleplayerContext world) {
		super(test, context, world);
	}

	void run(String part) {
		if (part.equals("polish") || part.contains("combat")) {
			combat();
		}
		if (part.contains("worn")) {
			wornThings();
		}
		if (part.contains("fx")) {
			effects();
		}
		if (part.contains("world")) {
			landscape();
		}
		if (part.contains("emotes")) {
			emotes();
		}
		if (part.contains("packs")) {
			packs();
		}
		if (part.contains("windows")) {
			newWindows();
		}
		if (part.contains("moves")) {
			movesAndBots();
		}
		if (part.equals("polish") || part.contains("render")) {
			render();
		}
	}

	private void combat() {
		fresh();
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
		husk(0.5, 3.0, 100);
		look(0, 10);
		set(Modules.CRITICALS, "type", "Kleiner Sprung");
		on(Modules.CRITICALS);
		context.waitTicks(20);
		context.runOnClient(c -> c.gameMode.attack(c.player, husk(c)));
		boolean waits = huskHealth() == 100;
		context.waitTicks(14);
		// 8 damage and half of it again; the husk has two points of armor
		check(waits && huskHealth() < 90, "the small jump makes the hit critical (" + huskHealth() + " of 100 left)");

		fresh();
		command("item replace entity @p armor.chest with minecraft:iron_chestplate");
		command("fill 0 -60 0 0 -60 0 minecraft:air");
		command("give @p minecraft:dirt 2304");
		command("item replace entity @p inventory.5 with minecraft:diamond_chestplate");
		context.waitTicks(6);
		on(Modules.AUTO_ARMOR);
		context.waitTicks(12);
		check(client(c -> c.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE) && c.player.containerMenu.getCarried().isEmpty()),
				"auto armor changes the chestplate although the inventory is full");

		fresh();
		command("item replace entity @p hotbar.1 with minecraft:obsidian 64");
		husk(0.5, 3.5, 100);
		set(Modules.AUTO_TRAP, "per_tick", 4.0);
		on(Modules.AUTO_TRAP);
		context.waitTicks(20);
		check(block(0, -58, 3).is(Blocks.OBSIDIAN) && block(0, -60, 4).is(Blocks.OBSIDIAN) && block(1, -59, 3).is(Blocks.OBSIDIAN), "auto trap also builds the roof");
		shot("polish-trap");
		off(Modules.AUTO_TRAP);
		command("fill -4 -60 -2 4 -56 8 minecraft:air");
		repairGround();

		fresh();
		command("item replace entity @p hotbar.0 with minecraft:iron_sword");
		command("item replace entity @p hotbar.1 with minecraft:iron_axe[minecraft:enchantments={\"minecraft:smite\":5}]");
		command("item replace entity @p hotbar.2 with minecraft:diamond_sword");
		husk(0.5, 2.8, 100);
		look(0, 15);
		set(Modules.AUTO_WEAPON, "when", "Sobald du einen Gegner ansiehst");
		on(Modules.AUTO_WEAPON);
		context.waitTicks(6);
		check(client(c -> c.player.getInventory().getSelectedSlot() == 1), "auto weapon knows that smite is best against the undead");

		fresh();
		check(client(c -> de.novaclient.util.ServerClock.tps() > 3), "the speed of the server is measured (" + context.computeOnClient(c -> de.novaclient.util.ServerClock.tps()) + ")");
		fresh();
	}

	private void forest() {
		command("fill -8 -60 9 8 -56 9 minecraft:stone_bricks");
		command("setblock -3 -60 6 minecraft:oak_log");
		command("setblock -3 -59 6 minecraft:diamond_ore");
		command("setblock 3 -60 7 minecraft:gold_ore");
		command("setblock 4 -60 7 minecraft:emerald_ore");
		command("setblock 5 -59 9 minecraft:redstone_ore");
	}

	private void render() {
		fresh();
		context.getInput().resizeWindow(1280, 720);
		forest();
		husk(-1.2, 5.0, 40);
		command("summon minecraft:zombie 1.6 -60 5.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,equipment:{head:{id:\"minecraft:diamond_helmet\"},chest:{id:\"minecraft:iron_chestplate\"},mainhand:{id:\"minecraft:netherite_sword\"}}}");
		command("summon minecraft:item 3.4 -60 4.4 {Item:{id:\"minecraft:elytra\",count:1},PickupDelay:32767,Motion:[0.0,0.0,0.0]}");
		command("summon minecraft:item -3.3 -60 4 {Item:{id:\"minecraft:diamond\",count:12},PickupDelay:32767,Motion:[0.0,0.0,0.0]}");
		look(0, 4);
		context.waitTicks(10);
		set(Modules.ESP, "extra", "2D-Rahmen");
		set(Modules.NAMETAGS, "mobs", true);
		on(Modules.ESP);
		on(Modules.NAMETAGS);
		on(Modules.ITEM_ESP);
		set(Modules.BLOCK_ESP, "kind", "Alle Erze (bunt)");
		on(Modules.BLOCK_ESP);
		on(Modules.CROSSHAIR);
		context.waitTicks(30);
		shot("render-marks");
		check(client(c -> Modules.BLOCK_ESP.count() >= 4), "block esp finds all ores at once (" + context.computeOnClient(c -> Modules.BLOCK_ESP.count()) + ")");
		for (String style : new String[] {"Sternenhimmel", "Feuer", "Regenbogen", "Wellen"}) {
			set(Modules.ESP, "style", style);
			set(Modules.ESP, "extra", style.equals("Feuer") ? "Skelett" : style.equals("Wellen") ? "Ring am Boden" : "Nichts");
			context.waitTicks(4);
			shot("render-esp-" + style.toLowerCase(java.util.Locale.ROOT));
		}
		off(Modules.ESP);
		off(Modules.NAMETAGS);
		off(Modules.BLOCK_ESP);
		on(Modules.PICTURE);
		for (String look : new String[] {"Blockbuster", "Anime", "Neon-Nacht", "Goldene Stunde", "Retro-Film", "Comic", "Horror", "Winter", "Kirschblüte"}) {
			set(Modules.PICTURE, "look", look);
			context.waitTicks(3);
			shot("render-look-" + look.toLowerCase(java.util.Locale.ROOT).replace(' ', '-'));
		}
		off(Modules.PICTURE);
		set(Modules.SHADER_LIGHT, "focus", 90.0);
		on(Modules.SHADER_LIGHT);
		context.waitTicks(6);
		shot("render-focus");
		off(Modules.SHADER_LIGHT);
		for (String style : new String[] {"Glas zerbricht", "Bildstörung"}) {
			set(Modules.HIT_IMPACT, "style", style);
			set(Modules.HIT_IMPACT, "length", 300.0);
			on(Modules.HIT_IMPACT);
			context.runOnClient(c -> Modules.HIT_IMPACT.onKill());
			context.waitTick();
			shot("render-hit-" + style.substring(0, 4).toLowerCase(java.util.Locale.ROOT));
			off(Modules.HIT_IMPACT);
		}
		command("item replace entity @p hotbar.0 with minecraft:splash_potion[minecraft:potion_contents={potion:\"minecraft:healing\"}]");
		command("summon minecraft:tnt 3 -60 7 {fuse:70}");
		command("summon minecraft:creeper -4 -60 7 {NoAI:1b,Silent:1b,ignited:0b}");
		look(0, -12);
		on(Modules.TRAJECTORIES);
		on(Modules.TNT_TIMER);
		context.waitTicks(8);
		shot("render-path");
		off(Modules.TRAJECTORIES);
		command("kill @e[type=!player]");
		off(Modules.TNT_TIMER);
		look(0, 30);
		for (String style : new String[] {"Ganzer Rahmen", "Nur Ecken", "Hologramm"}) {
			set(Modules.BLOCK_OVERLAY, "style", style);
			on(Modules.BLOCK_OVERLAY);
			context.waitTicks(8);
			shot("render-block-" + style.substring(0, 4).toLowerCase(java.util.Locale.ROOT).strip());
		}
		context.runOnClient(c -> Modules.BLOCK_OVERLAY.setEnabled(false));
		on(Modules.CUSTOM_CHAT);
		for (int i = 0; i < 3; i++) {
			command("tellraw @p {\"text\":\"Alex: Wer hat Lust auf PvP?\"}");
		}
		command("tellraw @p {\"text\":\"Steve: Player0 kommst du?\"}");
		context.waitTicks(12);
		shot("render-chat");
		check(client(c -> Modules.CUSTOM_CHAT.isEnabled()), "the new chat can be drawn");
		look(0, 4);
		set(Modules.ZOOM, "scope", "Zielfernrohr");
		context.getInput().holdKey(org.lwjgl.glfw.GLFW.GLFW_KEY_C);
		context.waitTicks(16);
		shot("render-scope");
		context.getInput().releaseKey(org.lwjgl.glfw.GLFW.GLFW_KEY_C);
		command("fill -8 -60 9 8 -56 9 minecraft:air");
		command("fill -8 -60 1 8 -56 9 minecraft:air");
		repairGround();
		fresh();
		context.getInput().resizeWindow(854, 480);
	}

	private void photoStudio(int width, int height) {
		fresh();
		context.getInput().resizeWindow(width, height);
		command("fill -7 -60 -7 7 -54 7 minecraft:air");
		command("fill -7 -61 -7 7 -61 7 minecraft:polished_deepslate");
		command("fill -7 -60 -7 7 -54 -7 minecraft:black_concrete");
		command("fill -7 -60 7 7 -54 7 minecraft:black_concrete");
		command("fill -7 -60 -7 -7 -54 7 minecraft:black_concrete");
		command("fill 7 -60 -7 7 -54 7 minecraft:black_concrete");
		context.runOnClient(c -> c.options.hideGui = true);
		look(180, 8);
		context.waitTicks(10);
	}

	private static String plain(String name) {
		return name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-zäöüß]+", "-");
	}

	/** One photo per choice of a setting. */
	private void gallery(de.novaclient.module.Module module, String setting, String prefix, int ticks) {
		java.util.List<String> names = context.computeOnClient(c -> ((de.novaclient.setting.ModeSetting) module.settings().stream().filter(one -> one.id().equals(setting)).findFirst().orElseThrow()).options());
		on(module);
		for (String name : names) {
			set(module, setting, name);
			context.waitTicks(ticks);
			shot(prefix + "-" + plain(name));
		}
		off(module);
	}

	private void wornThings() {
		photoStudio(640, 480);
		context.runOnClient(c -> {
			c.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
			c.options.fov().set(45);
		});
		gallery(Modules.CHINA_HAT, "type", "hut", 3);
		on(Modules.PET);
		set(Modules.PET, "size", 220.0);
		set(Modules.PET, "label", "Funki");
		gallery(Modules.PET, "type", "tier", 5);
		context.runOnClient(c -> c.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
		gallery(Modules.WINGS, "type", "fluegel", 4);
		gallery(Modules.CAPE, "design", "umhang", 12);
		gallery(Modules.SWORD_ORBIT, "form", "orbit", 4);
		gallery(Modules.POWER_AURA, "style", "aura", 6);
		gallery(Modules.KORBLOX, "instead", "kopf", 2);
		gallery(Modules.PLAYER_MODEL, "shape", "form", 2);
		context.runOnClient(c -> {
			c.options.hideGui = false;
			c.options.fov().set(70);
			c.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
		});
	}

	private void emotes() {
		photoStudio(480, 480);
		context.runOnClient(c -> c.options.fov().set(60));
		context.runOnClient(c -> c.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
		set(Modules.EMOTES, "wheel", false);
		set(Modules.EMOTES, "camera", false);
		gallery(Modules.EMOTES, "emote", "emote", 9);
		context.runOnClient(c -> c.options.hideGui = false);
		context.getInput().resizeWindow(1280, 720);
		set(Modules.EMOTES, "wheel", true);
		on(Modules.EMOTES);
		context.waitTicks(6);
		check(client(c -> c.screen instanceof de.novaclient.ui.emote.EmoteWheelScreen), "the key opens the wheel of emotes");
		context.getInput().setCursorPos(640 + 130, 360 - 60);
		context.waitTicks(6);
		shot("emote-rad");
		context.getInput().pressMouse(0);
		context.waitTicks(4);
		check(client(c -> c.screen == null && Modules.EMOTES.isEnabled() && !Modules.EMOTES.isChoosing()), "a click on the wheel plays an emote");
		context.runOnClient(c -> Modules.EMOTES.setEnabled(false));
		on(Modules.EMOTES);
		context.waitTicks(4);
		context.runOnClient(c -> c.screen.onClose());
		context.waitTicks(3);
		check(client(c -> !Modules.EMOTES.isEnabled()), "closing the wheel plays nothing");
		context.runOnClient(c -> {
			c.options.fov().set(70);
			c.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
		});
	}

	private void effects() {
		photoStudio(640, 480);
		look(0, 12);
		for (String name : context.computeOnClient(c -> ((de.novaclient.setting.ModeSetting) Modules.KILL_EFFECT.settings().stream().filter(one -> one.id().equals("type")).findFirst().orElseThrow()).options())) {
			if (name.startsWith("Jedes")) {
				continue;
			}
			set(Modules.KILL_EFFECT, "type", name);
			look(0, name.equals("Feuerwerk") ? -14 : 12);
			on(Modules.KILL_EFFECT);
			husk(0, 3.8, 20);
			context.waitTicks(2);
			context.runOnClient(c -> {
				for (net.minecraft.world.entity.Entity entity : c.level.entitiesForRendering()) {
					if (entity instanceof net.minecraft.world.entity.monster.zombie.Husk husk) {
						Modules.KILL_EFFECT.onKill(husk);
					}
				}
			});
			command("tp @e[type=minecraft:husk] 0 -300 0");
			context.waitTicks(name.equals("Feuerwerk") ? 17 : name.equals("Blitz") ? 3 : 13);
			shot("kill-" + plain(name));
			off(Modules.KILL_EFFECT);
			context.waitTicks(2);
		}
		command("kill @e[type=!player]");
		husk(0, 3.4, 200);
		context.waitTicks(4);
		context.runOnClient(c -> {
			for (net.minecraft.world.entity.Entity entity : c.level.entitiesForRendering()) {
				if (entity instanceof net.minecraft.world.entity.monster.zombie.Husk husk) {
					de.novaclient.fx.Combat.onAttack(c, husk);
				}
			}
		});
		gallery(Modules.TARGET_RING, "type", "ring", 5);
		for (String name : new String[] {"Ein Schnitt", "Stern aus Schnitten", "Schwertwelle fliegt weiter", "Kreisschnitt am Boden"}) {
			set(Modules.SLASH_FX, "form", name);
			set(Modules.SLASH_FX, "length", 400.0);
			set(Modules.SLASH_FX, "element", name.startsWith("Stern") ? "Kirschblüte" : name.startsWith("Schwert") ? "Gold" : name.startsWith("Kreis") ? "Gift" : "Regenbogen");
			on(Modules.SLASH_FX);
			hitHusk();
			context.waitTicks(5);
			shot("schnitt-" + plain(name));
			off(Modules.SLASH_FX);
		}
		for (String name : new String[] {"Kirschblüten", "Schmetterlinge", "Totenköpfe", "Münzen", "Federn", "Regenbogen"}) {
			set(Modules.HIT_PARTICLES, "type", name);
			set(Modules.HIT_PARTICLES, "amount", 40.0);
			on(Modules.HIT_PARTICLES);
			hitHusk();
			context.waitTicks(4);
			shot("treffer-" + plain(name));
			off(Modules.HIT_PARTICLES);
			context.waitTicks(20);
		}
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
		command("tp @e[type=minecraft:husk] 0 -300 0");
		context.runOnClient(c -> c.options.hideGui = false);
		gallery(Modules.SWORDS, "blade", "klinge", 8);
		context.runOnClient(c -> c.options.hideGui = true);
		command("kill @e[type=!player]");
		look(0, 20);
		on(Modules.JUMP_CIRCLES);
		set(Modules.JUMP_CIRCLES, "duration", 40.0);
		set(Modules.JUMP_CIRCLES, "size", 2.0);
		context.runOnClient(c -> c.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
		for (String name : context.computeOnClient(c -> ((de.novaclient.setting.ModeSetting) Modules.JUMP_CIRCLES.settings().stream().filter(one -> one.id().equals("type")).findFirst().orElseThrow()).options())) {
			set(Modules.JUMP_CIRCLES, "type", name);
			context.getInput().holdKeyFor(o -> o.keyJump, 2);
			context.waitTicks(8);
			shot("sprung-" + plain(name));
			context.waitTicks(36);
		}
		off(Modules.JUMP_CIRCLES);
		command("fill -7 -60 -7 7 -54 7 minecraft:air");
		look(0, -8);
		set(Modules.CELESTIAL_WEATHER, "amount", 14.0);
		gallery(Modules.CELESTIAL_WEATHER, "kind", "himmel", 40);
		gallery(Modules.LINE_GLYPHS, "style", "zeichen", 24);
		context.runOnClient(c -> {
			c.options.hideGui = false;
			c.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
		});
	}

	private void hitHusk() {
		context.runOnClient(c -> {
			for (net.minecraft.world.entity.Entity entity : c.level.entitiesForRendering()) {
				if (entity instanceof net.minecraft.world.entity.monster.zombie.Husk husk) {
					de.novaclient.fx.Combat.onAttack(c, husk);
				}
			}
		});
	}

	private void landscape() {
		fresh();
		context.getInput().resizeWindow(960, 540);
		command("fill -24 -60 2 24 -40 44 minecraft:air");
		command("fill -24 -61 2 24 -61 44 minecraft:grass_block");
		command("fill -10 -63 9 8 -61 20 minecraft:water");
		command("fill -10 -64 9 8 -64 20 minecraft:sand");
		command("setblock -8 -62 12 minecraft:sea_lantern");
		for (int[] tree : new int[][] {{-13, 14}, {12, 16}, {-6, 25}, {4, 27}, {17, 26}, {-18, 24}}) {
			command("place feature minecraft:" + (tree[0] % 2 == 0 ? "oak" : "fancy_oak") + " " + tree[0] + " -60 " + tree[1]);
		}
		command("fill -3 -60 30 4 -56 34 minecraft:stone_bricks");
		command("fill 9 -60 8 12 -58 11 minecraft:red_terracotta");
		for (int i = 0; i < 26; i++) {
			int x = (i * 37) % 30 - 15;
			int z = 3 + (i * 17) % 6;
			command("setblock " + x + " -60 " + z + " minecraft:" + (i % 3 == 0 ? "poppy" : i % 3 == 1 ? "short_grass" : "cornflower") + " keep");
		}
		look(0, 9);
		context.runOnClient(c -> c.options.hideGui = true);
		context.waitTicks(60);
		shot("welt-normal");
		gallery(Modules.WORLD_COLOR, "look", "welt", 2);
		on(Modules.SNOW_GROUND);
		context.waitTicks(3);
		shot("welt-schnee");
		set(Modules.WEATHER_CHANGER, "weather", "Schneesturm");
		on(Modules.WEATHER_CHANGER);
		context.waitTicks(30);
		shot("welt-schneesturm");
		off(Modules.WEATHER_CHANGER);
		off(Modules.SNOW_GROUND);
		on(Modules.WET_GROUND);
		context.waitTicks(30);
		shot("welt-nass");
		off(Modules.WET_GROUND);
		on(Modules.DARK_GROUND);
		context.waitTicks(8);
		shot("welt-raster");
		off(Modules.DARK_GROUND);
		// Earth and moon stand in the north of the pictures
		set(Modules.SKY, "turn", 180.0);
		on(Modules.SKY);
		for (String sky : new String[] {"HD Erdaufgang", "HD Rosa Abend", "HD Blutmond"}) {
			set(Modules.SKY, "style", sky);
			context.waitFor(c -> de.novaclient.fx.SkyPictures.isReady(de.novaclient.fx.SkyStyle.of(sky)), 400);
			look(0, -14);
			context.waitTicks(4);
			shot("himmel-" + plain(sky));
			if (sky.equals("HD Rosa Abend")) {
				look(0, 9);
				gallery(Modules.REALISTIC_WATER, "preset", "wasser", 3);
			}
		}
		look(0, 9);
		command("time set midnight");
		set(Modules.REALISTIC_WATER, "preset", "Leuchtende Bucht");
		on(Modules.REALISTIC_WATER);
		context.waitTicks(20);
		shot("wasser-nachts");
		off(Modules.REALISTIC_WATER);
		command("time set noon");
		off(Modules.SKY);
		set(Modules.FOG, "type", "Nur Bodennebel");
		set(Modules.FOG, "mist", 90.0);
		on(Modules.FOG);
		context.waitTicks(20);
		shot("nebel-boden");
		off(Modules.FOG);
		for (String kind : new String[] {"Schmetterlinge", "Herbstblätter", "Konfetti", "Musiknoten"}) {
			set(Modules.WORLD_PARTICLES, "type", kind);
			set(Modules.WORLD_PARTICLES, "amount", 500.0);
			set(Modules.WORLD_PARTICLES, "range", 12.0);
			on(Modules.WORLD_PARTICLES);
			context.waitTicks(3);
			shot("luft-" + plain(kind));
			off(Modules.WORLD_PARTICLES);
		}
		context.runOnClient(c -> c.options.hideGui = false);
		works();
	}

	/** The pictures for the first start, and a check that every look finds all its parts. */
	private void packs() {
		fresh();
		context.getInput().resizeWindow(1200, 822);
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
		for (int[] tree : new int[][] {{-13, 15}, {13, 16}, {-7, 26}, {8, 28}, {19, 24}, {-20, 22}}) {
			command("place feature minecraft:" + (tree[0] % 2 == 0 ? "oak" : "fancy_oak") + " " + tree[0] + " -60 " + tree[1]);
		}
		look(0, 1);
		context.runOnClient(c -> {
			c.options.hideGui = true;
			c.options.fov().set(58);
			c.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
		});
		context.waitTicks(40);
		shot("paket-schlicht");
		for (String pack : context.computeOnClient(c -> Modules.LOOK_PACK.names())) {
			set(Modules.LOOK_PACK, "pack", pack);
			on(Modules.LOOK_PACK);
			context.waitTicks(4);
			context.waitFor(c -> Modules.SKY.settings().stream().filter(one -> one.id().equals("style")).allMatch(one -> {
				var style = de.novaclient.fx.SkyStyle.of((String) one.get());
				return style.picture() == null || de.novaclient.fx.SkyPictures.isReady(style);
			}), 900);
			context.waitTicks(45);
			shot("paket-" + plain(pack).replace("\u00fc", "ue"));
			works(Modules.LOOK_PACK, Modules.SWORDS, Modules.CAPE);
			check(client(c -> Modules.CAPE.isEnabled() && Modules.SWORDS.isEnabled()), "the look " + pack + " is complete");
		}
		off(Modules.LOOK_PACK);
		context.runOnClient(c -> {
			c.options.hideGui = false;
			c.options.fov().set(70);
			c.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
		});
		command("fill -30 -60 8 30 -45 40 minecraft:air");
		fresh();
	}

	private static de.novaclient.ui.clickgui.ClickGuiScreen menu(net.minecraft.client.Minecraft client) {
		return (de.novaclient.ui.clickgui.ClickGuiScreen) client.screen;
	}

	/** Field, name, category and description of every module, for the list that comes with the client. */
	private void writeModules() {
		context.runOnClient(c -> {
			StringBuilder text = new StringBuilder();
			try {
				for (java.lang.reflect.Field field : Modules.class.getFields()) {
					if (field.get(null) instanceof de.novaclient.module.Module module) {
						text.append(field.getName()).append('\t').append(module.name()).append('\t').append(module.category().title()).append('\t').append(module.description()).append('\t')
								.append(module.settings().size()).append('\n');
					}
				}
				java.nio.file.Files.writeString(c.gameDirectory.toPath().resolve("modules.tsv"), text);
			} catch (ReflectiveOperationException | java.io.IOException exception) {
				throw new IllegalStateException(exception);
			}
		});
	}

	/** Every window that is new or looks different in 0.9. */
	private void newWindows() {
		fresh();
		writeModules();
		context.getInput().resizeWindow(1600, 900);
		context.runOnClient(c -> c.options.guiScale().set(3));
		context.waitTicks(5);

		// The list of players, with some that do not exist
		context.runOnClient(c -> {
			String[] names = {"Luna", "Milo", "DragonSlayer", "xX_Nova_Xx", "Kira", "Finn", "BuilderTom", "Ella", "Redstoner", "PvP_Max", "Mia", "Leo", "Enderqueen", "Jonas"};
			for (int i = 0; i < names.length; i++) {
				var info = new net.minecraft.client.multiplayer.PlayerInfo(new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(names[i].getBytes()), names[i]), false);
				try {
					var latency = net.minecraft.client.multiplayer.PlayerInfo.class.getDeclaredField("latency");
					latency.setAccessible(true);
					latency.setInt(info, (i * 53) % 260 + 12);
					var listed = net.minecraft.client.multiplayer.ClientPacketListener.class.getDeclaredField("listedPlayers");
					listed.setAccessible(true);
					@SuppressWarnings("unchecked")
					var all = (java.util.Set<net.minecraft.client.multiplayer.PlayerInfo>) listed.get(c.player.connection);
					all.add(info);
				} catch (ReflectiveOperationException exception) {
					throw new IllegalStateException(exception);
				}
			}
			c.gui.getTabList().setHeader(net.minecraft.network.chat.Component.literal("Willkommen auf dem NOVA Server").withColor(0xB79CFF));
			c.gui.getTabList().setFooter(net.minecraft.network.chat.Component.literal("nova.example  -  viel Spass!").withColor(0x8FD8FF));
			if (!de.novaclient.feature.misc.Friends.contains("Luna")) {
				de.novaclient.feature.misc.Friends.toggle("Luna");
			}
		});
		context.getInput().holdKey(options -> options.keyPlayerList);
		context.waitTicks(14);
		shot("fenster-spielerliste");
		context.getInput().releaseKey(options -> options.keyPlayerList);
		context.runOnClient(c -> {
			de.novaclient.feature.misc.Friends.toggle("Luna");
			c.gui.getTabList().reset();
		});
		check(client(c -> Modules.GUI_THEME.players()), "the list of players is drawn in the style of the client");

		// The end of a life
		context.setScreen(() -> new net.minecraft.client.gui.screens.DeathScreen(net.minecraft.network.chat.Component.literal("Steve wurde von einem Creeper in die Luft gesprengt"), false,
				net.minecraft.client.Minecraft.getInstance().player));
		context.waitTicks(40);
		shot("fenster-tod");
		check(client(c -> c.screen != null && c.screen.children().size() == 3), "the screen after a death has one more button");
		context.setScreen(() -> null);

		// Displays make room for each other, in the game and in the editor
		context.runOnClient(c -> {
			c.options.guiScale().set(0);
			Modules.hud().forEach(module -> {
				module.resetLayout();
				module.setEnabled(true);
			});
		});
		command("effect give @p minecraft:speed 90 1");
		context.waitTicks(40);
		shot("hud-alles-an");
		context.setScreen(() -> new de.novaclient.ui.hudeditor.HudEditorScreen(new de.novaclient.ui.clickgui.ClickGuiScreen()));
		context.waitTicks(16);
		shot("hud-editor");
		int covered = context.computeOnClient(c -> {
			var editor = (de.novaclient.ui.hudeditor.HudEditorScreen) c.screen;
			int count = 0;
			var modules = Modules.hud();
			for (int i = 0; i < modules.size(); i++) {
				if (!modules.get(i).takesRoom()) {
					continue;
				}
				float[] a = editor.boxOf(modules.get(i));
				for (int j = 0; j < i; j++) {
					if (!modules.get(j).takesRoom()) {
						continue;
					}
					float[] b = editor.boxOf(modules.get(j));
					if (a[0] + 2 < b[0] + b[2] && a[0] + a[2] > b[0] + 2 && a[1] + 2 < b[1] + b[3] && a[1] + a[3] > b[1] + 2) {
						de.novaclient.NovaClient.LOGGER.info("covered: {} by {}", modules.get(i).id(), modules.get(j).id());
						count++;
					}
				}
			}
			return count;
		});
		check(covered <= 3, "displays make room for each other (" + covered + " of them still cover something)");
		context.setScreen(() -> null);
		context.runOnClient(c -> Modules.hud().forEach(module -> module.restoreDefaults()));

		// Small games
		context.runOnClient(c -> Modules.hud().forEach(module -> module.setEnabled(false)));
		context.setScreen(de.novaclient.ui.games.GamesScreen::new);
		context.waitTicks(10);
		shot("spiele-karten");
		context.runOnClient(c -> ((de.novaclient.ui.games.GamesScreen) c.screen).choose(7));
		context.waitTicks(3);
		context.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE);
		context.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN);
		context.waitTicks(16);
		shot("spiele-snake");
		context.runOnClient(c -> ((de.novaclient.ui.games.GamesScreen) c.screen).choose(8));
		context.waitTicks(8);
		shot("spiele-reaktion");
		context.runOnClient(c -> ((de.novaclient.ui.games.GamesScreen) c.screen).choose(9));
		context.getInput().setCursorPos(860, 430);
		context.waitTicks(4);
		context.getInput().pressMouse(0);
		context.getInput().setCursorPos(1000, 430);
		context.waitTicks(4);
		context.getInput().pressMouse(0);
		context.waitTicks(8);
		shot("spiele-memory");
		check(client(c -> c.screen instanceof de.novaclient.ui.games.GamesScreen), "the small games stay open");
		context.setScreen(() -> null);

		// First start, settings, a list with live preview
		context.setScreen(de.novaclient.ui.clickgui.WelcomeScreen::new);
		context.waitTicks(16);
		shot("fenster-willkommen");
		context.setScreen(() -> null);
		context.getInput().setCursorPos(1000, 420);
		context.setScreen(de.novaclient.ui.clickgui.ClickGuiScreen::new);
		context.waitTicks(16);
		shot("menue-start");
		context.runOnClient(c -> menu(c).openSettingsPage());
		context.waitTicks(16);
		shot("menue-einstellungen");
		context.runOnClient(c -> menu(c).showModule(Modules.WAYPOINTS));
		context.waitTicks(16);
		shot("menue-modul");
		context.setScreen(() -> null);
		context.runOnClient(c -> c.options.guiScale().set(0));
		context.getInput().resizeWindow(854, 480);
		fresh();
	}

	/** What bots, finders and the music show in the world. */
	private void movesAndBots() {
		fresh();
		context.getInput().resizeWindow(1280, 720);
		look(0, 20);
		context.runOnClient(c -> c.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
		on(Modules.MUSIC);
		context.waitTicks(40);
		for (int i = 0; i < 3; i++) {
			context.waitTicks(5);
			shot("musik-ring-" + i);
		}
		works(Modules.MUSIC);
		set(Modules.WORLD_LYRICS, "style", "Im Kreis um dich");
		on(Modules.WORLD_LYRICS);
		off(Modules.MUSIC);
		on(Modules.MUSIC);
		context.waitTicks(30);
		shot("musik-text-kreis");
		off(Modules.MUSIC);
		off(Modules.WORLD_LYRICS);
		on(Modules.FAKE_FRIENDS);
		set(Modules.FAKE_FRIENDS, "count", 6.0);
		context.waitTicks(30);
		shot("freunde");
		off(Modules.FAKE_FRIENDS);
		context.runOnClient(c -> c.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		command("fill -4 -63 4 4 -61 12 minecraft:stone");
		command("setblock 2 -60 6 minecraft:diamond_ore");
		command("setblock -2 -60 7 minecraft:diamond_ore");
		command("give @p minecraft:diamond_pickaxe");
		look(0, 25);
		set(Modules.AREA_MINER, "width", 5.0);
		set(Modules.AREA_MINER, "length", 5.0);
		on(Modules.AREA_MINER);
		context.waitTicks(90);
		shot("bot-bereich");
		works(Modules.AREA_MINER);
		off(Modules.AREA_MINER);
		command("give @p minecraft:stone_bricks 1024");
		set(Modules.AUTO_BUILDER, "shape", "Herz");
		set(Modules.AUTO_BUILDER, "size", 7.0);
		set(Modules.AUTO_BUILDER, "delay", 0.0);
		command("tp @p 0.5 -60 -8.5 0 -8");
		context.waitTicks(4);
		on(Modules.AUTO_BUILDER);
		context.waitTicks(60);
		shot("bot-herz");
		works(Modules.AUTO_BUILDER);
		off(Modules.AUTO_BUILDER);
		command("tp @p 0.5 -60 0.5 0 0");
		command("fill -6 -60 -8 6 -48 8 minecraft:air");
		repairGround();
		command("summon minecraft:wandering_trader 3 -60 8 {NoAI:1b}");
		look(0, 5);
		on(Modules.TRADER_FINDER);
		on(Modules.SPAWNER_PROTECT);
		command("setblock -2 -60 4 minecraft:spawner");
		context.waitTicks(20);
		shot("finder-haendler");
		works(Modules.TRADER_FINDER, Modules.SPAWNER_PROTECT);
		context.getInput().resizeWindow(854, 480);
		fresh();
	}
}
