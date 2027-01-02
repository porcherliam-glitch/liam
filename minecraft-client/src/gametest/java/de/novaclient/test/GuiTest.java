package de.novaclient.test;

import java.util.List;

import de.novaclient.Modules;
import de.novaclient.module.Module;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;

/** Opens the windows of Minecraft one after the other to see how they look: -PnovaTest=gui or gui-windows, gui-bars. */
@SuppressWarnings("UnstableApiUsage")
final class GuiTest extends MoreModulesTest {
	GuiTest(ClientSmokeTest test, ClientGameTestContext context, TestSingleplayerContext world) {
		super(test, context, world);
	}

	/** Before there is a world. */
	static void outside(ClientGameTestContext context) {
		context.getInput().resizeWindow(1600, 900);
		context.runOnClient(c -> c.options.guiScale().set(3));
		context.waitTicks(30);
		context.takeScreenshot("gui-title");
		context.setScreen(() -> new net.minecraft.client.gui.screens.options.OptionsScreen(new TitleScreen(), Minecraft.getInstance().options));
		context.waitTicks(10);
		context.takeScreenshot("gui-options");
		context.setScreen(() -> new net.minecraft.client.gui.screens.options.SoundOptionsScreen(new TitleScreen(), Minecraft.getInstance().options));
		context.waitTicks(10);
		context.takeScreenshot("gui-sounds");
		context.setScreen(() -> new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(new TitleScreen()));
		context.waitTicks(10);
		context.takeScreenshot("gui-servers");
		net.minecraft.client.gui.screens.worldselection.CreateWorldScreen[] made = new net.minecraft.client.gui.screens.worldselection.CreateWorldScreen[1];
		context.runOnClient(c -> net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(c, () -> c.setScreen(new TitleScreen())));
		context.waitTicks(40);
		context.takeScreenshot("gui-create");
		context.setScreen(TitleScreen::new);
		context.runOnClient(c -> c.options.guiScale().set(0));
		context.getInput().resizeWindow(854, 480);
		context.waitTicks(5);
	}

	void run(String part) {
		context.getInput().resizeWindow(1600, 900);
		context.runOnClient(c -> {
			c.options.guiScale().set(3);
			c.options.menuBackgroundBlurriness().set(5);
		});
		context.waitTicks(5);
		if (part.equals("gui") || part.contains("windows")) {
			windows();
		}
		if (part.equals("gui") || part.contains("bars")) {
			bars();
		}
		if (part.equals("gui") || part.contains("menu")) {
			menu();
		}
		if (part.equals("gui") || part.contains("hud")) {
			hud();
		}
		context.runOnClient(c -> c.options.guiScale().set(0));
		context.getInput().resizeWindow(854, 480);
		context.waitTicks(5);
	}

	private void things() {
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword[minecraft:enchantments={\"minecraft:sharpness\":5,\"minecraft:fire_aspect\":2}]");
		command("item replace entity @p hotbar.1 with minecraft:diamond_pickaxe[minecraft:damage=600]");
		command("item replace entity @p hotbar.2 with minecraft:ender_pearl 16");
		command("item replace entity @p hotbar.3 with minecraft:golden_apple 32");
		command("item replace entity @p hotbar.4 with minecraft:end_crystal 64");
		command("item replace entity @p hotbar.5 with minecraft:obsidian 64");
		command("item replace entity @p hotbar.8 with minecraft:cooked_beef 41");
		command("item replace entity @p weapon.offhand with minecraft:totem_of_undying");
		command("item replace entity @p inventory.0 with minecraft:enchanted_golden_apple 5");
		command("item replace entity @p inventory.4 with minecraft:elytra");
		command("item replace entity @p inventory.10 with minecraft:mace");
		command("item replace entity @p inventory.13 with minecraft:oak_planks 64");
		command("item replace entity @p inventory.20 with minecraft:redstone 50");
		command("item replace entity @p inventory.24 with minecraft:shield");
		command("item replace entity @p armor.head with minecraft:netherite_helmet");
		command("item replace entity @p armor.chest with minecraft:diamond_chestplate");
		command("item replace entity @p armor.legs with minecraft:iron_leggings");
		command("item replace entity @p armor.feet with minecraft:golden_boots");
	}

	private void windows() {
		fresh();
		things();
		context.waitTicks(6);
		context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(10);
		hover(0, 1);
		shot("gui-inventory");
		context.runOnClient(c -> c.player.closeContainer());
		command("gamemode creative @p");
		context.waitTicks(4);
		context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(Minecraft.getInstance().player, Minecraft.getInstance().player.connection.enabledFeatures(), false));
		context.waitTicks(10);
		shot("gui-creative");
		context.runOnClient(c -> c.player.closeContainer());
		command("gamemode survival @p");
		String[] blocks = {"chest", "crafting_table", "furnace[lit=true]", "brewing_stand", "enchanting_table", "anvil", "beacon", "hopper", "dispenser", "shulker_box", "grindstone", "stonecutter", "loom",
				"cartography_table", "smithing_table", "crafter"};
		command("fill -3 -60 5 3 -58 7 minecraft:bookshelf");
		for (String block : blocks) {
			String name = block.contains("[") ? block.substring(0, block.indexOf('[')) : block;
			command("setblock 0 -60 2 minecraft:" + block + " destroy");
			if (name.equals("chest") || name.equals("shulker_box") || name.equals("dispenser") || name.equals("hopper")) {
				command("item replace block 0 -60 2 container.0 with minecraft:diamond 12");
				command("item replace block 0 -60 2 container.3 with minecraft:emerald 7");
			}
			if (name.equals("furnace")) {
				command("item replace block 0 -60 2 container.0 with minecraft:raw_iron 12");
				command("item replace block 0 -60 2 container.1 with minecraft:coal 7");
			}
			if (name.equals("brewing_stand")) {
				command("item replace block 0 -60 2 container.4 with minecraft:blaze_powder 12");
				command("item replace block 0 -60 2 container.3 with minecraft:nether_wart 7");
				command("item replace block 0 -60 2 container.0 with minecraft:potion[minecraft:potion_contents={potion:\"minecraft:water\"}]");
			}
			context.waitTicks(3);
			world.getServer().runOnServer(server -> {
				var player = server.getPlayerList().getPlayers().getFirst();
				BlockPos pos = new BlockPos(0, -60, 2);
				player.openMenu(player.level().getBlockState(pos).getMenuProvider(player.level(), pos));
			});
			context.waitTicks(name.equals("furnace") || name.equals("brewing_stand") ? 60 : 12);
			shot("gui-" + name);
			context.runOnClient(c -> c.player.closeContainer());
			context.waitTicks(3);
		}
		command("setblock 0 -60 2 minecraft:air");
		command("fill -3 -60 5 3 -58 7 minecraft:air");
		context.setScreen(() -> new net.minecraft.client.gui.screens.PauseScreen(true));
		context.waitTicks(10);
		shot("gui-pause");
		context.setScreen(() -> new net.minecraft.client.gui.screens.advancements.AdvancementsScreen(Minecraft.getInstance().player.connection.getAdvancements()));
		context.waitTicks(10);
		shot("gui-advancements");
		context.setScreen(() -> new net.minecraft.client.gui.screens.options.OptionsScreen(null, Minecraft.getInstance().options));
		context.waitTicks(10);
		shot("gui-options-world");
		context.setScreen(() -> null);
		check(client(c -> Modules.GUI_THEME.isEnabled()), "the windows of the game can be drawn in the style of the client");
	}

	/** Puts the mouse on a place of the player's inventory. */
	private void hover(int column, int row) {
		double[] at = context.computeOnClient(c -> {
			double scale = (double) c.getWindow().getScreenWidth() / c.getWindow().getGuiScaledWidth();
			double left = (c.getWindow().getGuiScaledWidth() - 176) / 2.0;
			double top = (c.getWindow().getGuiScaledHeight() - 166) / 2.0;
			return new double[] {(left + 16 + column * 18) * scale, (top + 74 + row * 18) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(6);
	}

	private void bars() {
		fresh();
		things();
		command("effect give @p minecraft:absorption 60 1 true");
		command("effect give @p minecraft:strength 60 1");
		command("effect give @p minecraft:speed 60 1");
		command("xp add @p 300 points");
		command("damage @p 7 minecraft:generic");
		command("bossbar add nova:test \"Der Wachende Ritter\"");
		command("bossbar set nova:test color purple");
		command("bossbar set nova:test style notched_10");
		command("bossbar set nova:test value 64");
		command("bossbar set nova:test players @a");
		command("scoreboard objectives add punkte dummy \"NOVA Server\"");
		command("scoreboard objectives setdisplay sidebar punkte");
		command("scoreboard players set Kills punkte 17");
		command("scoreboard players set Tode punkte 3");
		command("scoreboard players set Coins punkte 4200");
		command("tellraw @p {\"text\":\"Willkommen auf dem Server! Schöne Schrift: äöüß ÄÖÜ 0123456789\"}");
		context.runOnClient(c -> {
			c.player.getInventory().setSelectedSlot(4);
			c.getToastManager().addToast(net.minecraft.client.gui.components.toasts.SystemToast.multiline(c, net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
					net.minecraft.network.chat.Component.literal("Nova GUI"), net.minecraft.network.chat.Component.literal("Meldungen im neuen Look")));
		});
		context.waitTicks(25);
		shot("gui-hud-hearts");
		set(Modules.GUI_THEME, "bars", "Balken");
		context.waitTicks(12);
		shot("gui-hud-bars");
		Modules.GUI_THEME.setEnabled(true);
		context.runOnClient(c -> Modules.GUI_THEME.setEnabled(false));
		context.waitTicks(6);
		shot("gui-hud-off");
		context.runOnClient(c -> Modules.GUI_THEME.setEnabled(true));
		command("bossbar remove nova:test");
		command("scoreboard objectives remove punkte");
		fresh();
	}

	private static de.novaclient.ui.clickgui.ClickGuiScreen menu(Minecraft client) {
		return (de.novaclient.ui.clickgui.ClickGuiScreen) client.screen;
	}

	private void menu() {
		fresh();
		context.runOnClient(c -> {
			for (Module module : List.of(Modules.AURA, Modules.AUTO_TOTEM, Modules.AUTO_SPRINT, Modules.ESP, Modules.SWORDS, Modules.WINGS, Modules.CAPE, Modules.HIT_PARTICLES, Modules.KEYSTROKES)) {
				module.setEnabled(true);
			}
			Modules.AURA.setFavorite(true);
			Modules.WINGS.setFavorite(true);
			Modules.AURA.setKey(org.lwjgl.glfw.GLFW.GLFW_KEY_R);
			Modules.SKY.setEnabled(true);
		});
		context.getInput().setCursorPos(1000, 420);
		context.setScreen(de.novaclient.ui.clickgui.ClickGuiScreen::new);
		context.runOnClient(c -> menu(c).showHome());
		context.waitTicks(20);
		shot("menu-home");
		context.runOnClient(c -> menu(c).showModule(Modules.AURA));
		context.waitTicks(20);
		shot("menu-settings");
		context.runOnClient(c -> menu(c).showModule(Modules.AURA));
		context.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
		context.waitTicks(20);
		shot("menu-cards");
		context.runOnClient(c -> de.novaclient.config.ClientSettings.INSTANCE.switchLayout());
		context.waitTicks(15);
		shot("menu-list");
		context.runOnClient(c -> {
			de.novaclient.config.ClientSettings.INSTANCE.switchLayout();
			menu(c).showPreview(Modules.WINGS);
		});
		context.waitTicks(25);
		shot("menu-preview");
		context.getInput().setCursorPos(500, 500);
		context.getInput().holdMouse(org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
		context.getInput().setCursorPos(200, 520);
		context.waitTicks(3);
		context.getInput().releaseMouse(org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
		shot("menu-preview-turned");
		check(client(c -> de.novaclient.ui.clickgui.Preview.isOn()), "the live preview is open");
		context.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
		context.waitTicks(8);
		check(client(c -> !de.novaclient.ui.clickgui.Preview.isOn() && c.screen != null && c.options.getCameraType().isFirstPerson()), "escape leads from the preview back to the menu");
		context.setScreen(() -> null);
		context.waitTicks(5);
		fresh();
	}

	/** Every display once in its usual form and once in another one. */
	private void hud() {
		fresh();
		things();
		context.runOnClient(c -> c.options.guiScale().set(2));
		command("effect give @p minecraft:strength 90 1");
		command("effect give @p minecraft:speed 45 1");
		command("effect give @p minecraft:regeneration 12 0");
		command("effect give @p minecraft:absorption 60 1 true");
		command("xp set @p 12 levels");
		husk(0.5, 4.5, 40);
		command("summon minecraft:cow 6 -60 9 {NoAI:1b}");
		command("summon minecraft:zombie -8 -60 -5 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
		look(0, 4);
		context.runOnClient(c -> {
			for (de.novaclient.module.HudModule module : Modules.hud()) {
				module.setEnabled(true);
			}
			Modules.AUTO_MINE.restoreDefaults();
			Modules.SWORDS.setEnabled(true);
			Modules.ESP.setEnabled(true);
			Modules.SKY.setEnabled(true);
			Modules.LAG_FINDER.setRelativePosition(0.55, 0.05);
			Modules.REGION_MAP.setRelativePosition(0.3, 0.03);
			Modules.INVENTORY.setRelativePosition(0.20, 0.97);
			Modules.SUPPLY.setRelativePosition(0.5, 0.86);
			Modules.TARGET_HUD.setRelativePosition(0.68, 0.55);
			Modules.STAFF_LIST.setRelativePosition(0.99, 0.5);
			Modules.ISLAND.setRelativePosition(0.5, 0.2);
			Modules.POTIONS.setRelativePosition(0.008, 0.45);
			Modules.KEYSTROKES.setRelativePosition(0.008, 0.78);
			Modules.TARGET_HUD.setTarget(husk(c));
		});
		context.runOnClient(c -> c.gameMode.attack(c.player, husk(c)));
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(3);
		context.getInput().holdKey(options -> options.keyLeft);
		context.waitTicks(22);
		shot("hud-all");
		check(client(c -> Modules.hud().stream().allMatch(Module::isEnabled)), "all displays can be drawn at the same time");
		set(Modules.COORDINATES, "form", "Kompass");
		set(Modules.SPEED_DISPLAY, "form", "Tacho");
		set(Modules.FPS, "form", "Kachel");
		set(Modules.CPS, "form", "Kachel");
		set(Modules.CLOCK, "form", "Kachel");
		set(Modules.ARMOR, "form", "Mit Ring");
		set(Modules.ARMOR, "direction", "Nebeneinander");
		set(Modules.TARGET_HUD, "form", "Ring");
		set(Modules.ARROWS, "form", "Radar");
		set(Modules.INFO_BAR, "form", "Einzelne Kapseln");
		set(Modules.ARRAY_LIST, "paint", "Nach Kategorie");
		set(Modules.ARRAY_LIST, "icons", true);
		set(Modules.KEYSTROKES, "press", "Welle");
		set(Modules.KEYSTROKES, "aim", true);
		set(Modules.REGION_MAP, "form", "Eckig");
		context.runOnClient(c -> {
			Modules.ARROWS.setRelativePosition(0.9, 0.35);
			Modules.SPEED_DISPLAY.setRelativePosition(0.9, 0.9);
			Modules.ARMOR.setRelativePosition(0.55, 0.78);
			Modules.LAG_FINDER.setEnabled(false);
			Modules.hud().forEach(module -> module.settings().stream().filter(s -> s.id().equals("plate_style")).forEach(s -> ((de.novaclient.setting.ModeSetting) s).set("Nordlicht")));
			Modules.hud().forEach(module -> module.settings().stream().filter(s -> s.id().equals("border")).forEach(s -> ((de.novaclient.setting.ModeSetting) s).set("Lauflicht")));
		});
		context.waitTicks(20);
		shot("hud-other");
		context.getInput().releaseKey(options -> options.keyUp);
		context.getInput().releaseKey(options -> options.keyLeft);
		check(client(c -> Modules.hud().stream().filter(module -> module != Modules.LAG_FINDER).allMatch(Module::isEnabled)), "the other forms of the displays can be drawn");
		fresh();
	}
}
