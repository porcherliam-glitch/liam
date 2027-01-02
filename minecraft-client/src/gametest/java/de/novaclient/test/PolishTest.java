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
}
