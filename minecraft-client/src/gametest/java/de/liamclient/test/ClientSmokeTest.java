package de.liamclient.test;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import de.liamclient.LiamClient;
import de.liamclient.Modules;
import de.liamclient.gui.ClickGuiScreen;
import de.liamclient.module.Category;
import de.liamclient.module.Module;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** Starts a world and uses the client the way a player would. */
@SuppressWarnings("UnstableApiUsage")
public final class ClientSmokeTest implements FabricClientGameTest {
	private final List<String> failures = new ArrayList<>();
	private ClientGameTestContext context;
	private TestSingleplayerContext world;
	private TestInput input;

	@Override
	public void runTest(ClientGameTestContext testContext) {
		context = testContext;
		input = context.getInput();
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			world = singleplayer;
			world.getClientWorld().waitForChunksRender();
			command("gamerule advance_time false");
			command("gamerule spawn_mobs false");
			command("kill @e[type=!player]");
			home();
			context.waitTicks(20);

			hudAndMenu();
			everyModuleOnce();
			combat();
			movement();
			player();
			camera();
			comfort();
			hudEditor();
			screenshots();
			savedSettings();
		}
		if (!failures.isEmpty()) {
			throw new AssertionError("Failed checks: " + failures);
		}
		LiamClient.LOGGER.info("SMOKE TEST PASSED");
	}

	private void hudAndMenu() {
		command("item replace entity @p armor.head with minecraft:diamond_helmet");
		command("item replace entity @p weapon.mainhand with minecraft:diamond_sword");
		command("effect give @p minecraft:speed 120 1");
		context.runOnClient(c -> Modules.AURA.setKey(GLFW.GLFW_KEY_R));
		context.waitTicks(10);
		for (int i = 0; i < 4; i++) {
			input.pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
			context.waitTick();
		}
		check(client(c -> Modules.CPS.leftCps() >= 4), "left clicks are counted");
		context.waitTicks(100);
		context.takeScreenshot("01-hud");

		input.pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
		context.waitForScreen(ClickGuiScreen.class);
		context.waitTick();
		context.takeScreenshot("02-menu-combat");
		clickAt(context.computeOnClient(c -> ((ClickGuiScreen) c.screen).categoryCenter(Category.MOVEMENT)), 0);
		clickAt(context.computeOnClient(c -> ((ClickGuiScreen) c.screen).entryCenter("auto_sprint")), 0);
		check(client(c -> Modules.AUTO_SPRINT.isEnabled()), "menu switches a module on");
		context.takeScreenshot("03-menu-movement");
		clickAt(context.computeOnClient(c -> ((ClickGuiScreen) c.screen).categoryCenter(Category.COMBAT)), 0);
		clickAt(context.computeOnClient(c -> ((ClickGuiScreen) c.screen).entryCenter("aura")), 1);
		context.waitTick();
		context.takeScreenshot("04-menu-settings");
		input.pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitTick();
		input.typeChars("esp");
		context.waitTick();
		check(context.computeOnClient(c -> ((ClickGuiScreen) c.screen).entryCenter("storage_esp") != null), "search finds modules");
		context.takeScreenshot("05-menu-search");
		input.pressKey(GLFW.GLFW_KEY_ESCAPE);
		input.pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
		context.waitFor(c -> c.screen == null);

		input.holdKey(options -> options.keyUp);
		context.waitTicks(10);
		check(client(c -> c.player.isSprinting()), "auto sprint sprints");
		input.releaseKey(options -> options.keyUp);
		set(Modules.AUTO_SPRINT, false);

		set(Modules.FULLBRIGHT, false);
		context.runOnClient(c -> Modules.FULLBRIGHT.setKey(GLFW.GLFW_KEY_G));
		input.pressKey(GLFW.GLFW_KEY_G);
		context.waitTicks(3);
		check(client(c -> Modules.FULLBRIGHT.isEnabled()), "own key switches a module");
		set(Modules.FULLBRIGHT, false);
		context.runOnClient(c -> Modules.FULLBRIGHT.setKey(Module.NO_KEY));
	}

	/** Every module runs for a moment, alone and then all together: nothing may crash. */
	private void everyModuleOnce() {
		List<String> before = context.computeOnClient(c -> Modules.all().stream().filter(Module::isEnabled).map(Module::id).toList());
		int count = context.computeOnClient(c -> Modules.all().size());
		for (int i = 0; i < count; i++) {
			int index = i;
			context.runOnClient(c -> Modules.all().get(index).setEnabled(true));
			context.waitTicks(3);
			context.runOnClient(c -> Modules.all().get(index).setEnabled(false));
		}
		context.runOnClient(c -> Modules.all().forEach(module -> module.setEnabled(true)));
		context.waitTicks(40);
		context.takeScreenshot("06-everything-on");
		context.runOnClient(c -> Modules.all().forEach(module -> module.setEnabled(before.contains(module.id()))));
		check(true, count + " modules ran without a crash");
		home();
		command("gamemode survival @p");
		command("effect clear @p");
		context.waitTicks(20);
	}

	private void combat() {
		command("clear @p");
		command("item replace entity @p weapon.mainhand with minecraft:diamond_sword");
		command("summon minecraft:husk 0 -60 2 {NoAI:1b,PersistenceRequired:1b}");
		context.waitTicks(20);
		set(Modules.AURA, true);
		context.waitTicks(30);
		set(Modules.AURA, false);
		float health = world.getServer().computeOnServer(server -> {
			for (var entity : server.overworld().getAllEntities()) {
				if (entity instanceof Husk husk) {
					return husk.getHealth();
				}
			}
			return 0.0F;
		});
		check(health < 20, "aura hits the monster (health now " + health + ")");
		command("kill @e[type=!player]");

		command("give @p minecraft:totem_of_undying");
		command("give @p minecraft:iron_boots");
		context.waitTicks(5);
		set(Modules.AUTO_TOTEM, true);
		set(Modules.AUTO_ARMOR, true);
		context.waitTicks(20);
		check(client(c -> c.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)), "auto totem fills the offhand");
		check(client(c -> c.player.getItemBySlot(EquipmentSlot.FEET).is(Items.IRON_BOOTS)), "auto armor wears the boots");
		set(Modules.AUTO_TOTEM, false);
		set(Modules.AUTO_ARMOR, false);
		command("clear @p");
	}

	private void movement() {
		// Without NoFall a long drop must hurt, with it it must not.
		home();
		command("tp @p 0 -45 0");
		context.waitTicks(60);
		check(serverHealth() < 20, "control: falling hurts");
		command("effect give @p minecraft:instant_health 1 5");
		context.waitTicks(20);
		set(Modules.NO_FALL, true);
		command("tp @p 0 -45 0");
		context.waitTicks(60);
		check(serverHealth() == 20, "no fall prevents damage (health " + serverHealth() + ")");
		set(Modules.NO_FALL, false);

		home();
		command("fill -1 -60 2 1 -60 6 minecraft:stone");
		context.waitTicks(10);
		set(Modules.STEP, true);
		context.waitTick();
		input.holdKey(options -> options.keyUp);
		context.waitTicks(20);
		input.releaseKey(options -> options.keyUp);
		check(client(c -> c.player.getY() > -59.5), "step walks up a block");
		set(Modules.STEP, false);
		command("fill -1 -60 2 1 -60 6 minecraft:air");

		home();
		command("tp @p 0 -50 0");
		context.waitTick();
		context.waitTick();
		set(Modules.FLY, true);
		double start = context.computeOnClient(c -> c.player.getY());
		context.waitTicks(30);
		double end = context.computeOnClient(c -> c.player.getY());
		check(Math.abs(end - start) < 1, "fly keeps you in the air (" + start + " -> " + end + ")");
		set(Modules.FLY, false);
		context.waitTicks(40);
		command("effect give @p minecraft:instant_health 1 5");

		home();
		context.waitTicks(10);
		command("give @p minecraft:cobblestone 64");
		command("fill -1 -61 2 1 -61 8 minecraft:air");
		context.waitTicks(10);
		set(Modules.SCAFFOLD, true);
		input.holdKey(options -> options.keyUp);
		context.waitTicks(25);
		input.releaseKey(options -> options.keyUp);
		set(Modules.SCAFFOLD, false);
		context.waitTicks(10);
		check(client(c -> c.player.getY() > -60.5), "scaffold bridges a gap");
		command("fill -1 -61 2 1 -61 8 minecraft:grass_block");
		command("clear @p");

		home();
		set(Modules.SPEED, true);
		input.holdKey(options -> options.keyUp);
		context.waitTicks(12);
		check(client(c -> Math.abs(c.player.getZ() - c.player.zo) > 0.3), "speed is faster than sprinting");
		input.releaseKey(options -> options.keyUp);
		set(Modules.SPEED, false);
	}

	private void player() {
		home();
		command("clear @p");
		command("setblock 0 -59 2 minecraft:chest{Items:[{Slot:0b,id:\"minecraft:diamond\",count:5}]}");
		context.waitTicks(10);
		set(Modules.CHEST_STEALER, true);
		input.pressKey(options -> options.keyUse);
		context.waitTicks(30);
		check(client(c -> c.player.getInventory().countItem(Items.DIAMOND) == 5), "chest stealer empties the chest");
		check(client(c -> c.screen == null), "chest stealer closes the chest");
		set(Modules.CHEST_STEALER, false);
		command("setblock 0 -59 2 minecraft:air");

		command("clear @p");
		command("effect give @p minecraft:hunger 4 255");
		context.waitTicks(90);
		command("effect clear @p");
		context.waitTicks(5);
		int hungry = context.computeOnClient(c -> c.player.getFoodData().getFoodLevel());
		command("give @p minecraft:bread 16");
		context.waitTicks(5);
		set(Modules.AUTO_EAT, true);
		context.waitTicks(100);
		int fed = context.computeOnClient(c -> c.player.getFoodData().getFoodLevel());
		check(fed > hungry, "auto eat eats (food " + hungry + " -> " + fed + ")");
		set(Modules.AUTO_EAT, false);

		home();
		command("clear @p");
		command("item replace entity @p hotbar.0 with minecraft:diamond_sword");
		command("item replace entity @p hotbar.3 with minecraft:iron_pickaxe");
		command("setblock 0 -59 2 minecraft:obsidian");
		context.runOnClient(c -> c.player.getInventory().setSelectedSlot(0));
		context.waitTicks(10);
		set(Modules.AUTO_TOOL, true);
		input.holdKey(options -> options.keyAttack);
		context.waitTicks(10);
		check(client(c -> c.player.getInventory().getSelectedSlot() == 3), "auto tool takes the pickaxe");
		input.releaseKey(options -> options.keyAttack);
		context.waitTicks(3);
		check(client(c -> c.player.getInventory().getSelectedSlot() == 0), "auto tool switches back");
		set(Modules.AUTO_TOOL, false);
		command("setblock 0 -59 2 minecraft:air");
		command("clear @p");
	}

	private void camera() {
		home();
		context.waitTicks(10);
		set(Modules.FREECAM, true);
		context.waitTick();
		input.holdKey(options -> options.keyUp);
		context.waitTicks(10);
		input.releaseKey(options -> options.keyUp);
		check(client(c -> Math.abs(c.player.getZ() - 0.5) < 0.2), "freecam leaves the player in place");
		check(client(c -> c.gameRenderer.getMainCamera().position().z > 3), "freecam moves the camera");
		set(Modules.FREECAM, false);

		// The virtual screen has no window focus, which the game needs to read the mouse.
		context.runOnClient(c -> {
			c.setWindowActive(true);
			c.mouseHandler.grabMouse();
		});
		float yaw = context.computeOnClient(c -> c.player.getYRot());
		input.holdKey(GLFW.GLFW_KEY_LEFT_ALT);
		context.waitTicks(3);
		input.moveCursor(100, 0);
		context.waitTicks(2);
		input.moveCursor(300, 0);
		context.waitTicks(3);
		check(client(c -> Modules.FREELOOK.looking() && c.player.getYRot() == yaw && Math.abs(Modules.FREELOOK.yaw() - yaw) > 1),
				"freelook turns only the camera");
		input.releaseKey(GLFW.GLFW_KEY_LEFT_ALT);
		context.waitTicks(3);
		check(client(c -> c.options.getCameraType().isFirstPerson()), "freelook ends in first person");

		input.holdKey(GLFW.GLFW_KEY_C);
		context.waitTicks(10);
		check(client(c -> Modules.ZOOM.factor(1.0F) < 0.3F), "zoom zooms");
		input.releaseKey(GLFW.GLFW_KEY_C);
		context.waitTicks(10);
		check(client(c -> Modules.ZOOM.factor(1.0F) == 1.0F), "zoom ends with the key");
	}

	private void comfort() {
		home();
		command("weather rain");
		context.waitTicks(130);
		check(client(c -> c.level.getRainLevel(1) > 0.5F), "control: it rains");
		set(Modules.NO_WEATHER, true);
		check(client(c -> c.level.getRainLevel(1) == 0), "no weather hides the rain");
		set(Modules.NO_WEATHER, false);
		command("weather clear");

		context.runOnClient(c -> Modules.TIME_CHANGER.settings().getFirst().fromJson(new com.google.gson.JsonPrimitive("Mitternacht")));
		set(Modules.TIME_CHANGER, true);
		context.waitTicks(30);
		check(client(c -> c.level.getDayTime() == 18000), "time changer keeps midnight");
		set(Modules.TIME_CHANGER, false);

		command("summon minecraft:husk 0.5 -60 2.5 {NoAI:1b}");
		context.waitTicks(20);
		context.runOnClient(c -> c.player.setXRot(10));
		set(Modules.TRIGGER_BOT, true);
		context.waitTicks(30);
		set(Modules.TRIGGER_BOT, false);
		check(world.getServer().computeOnServer(server -> {
			for (var entity : server.overworld().getAllEntities()) {
				if (entity instanceof Husk husk) {
					return husk.getHealth() < 20;
				}
			}
			return true;
		}), "trigger bot hits what you look at");
		command("kill @e[type=!player]");

		set(Modules.AUTO_RESPAWN, true);
		command("kill @p");
		context.waitTicks(40);
		check(client(c -> c.screen == null && c.player.isAlive()), "auto respawn brings you back");
		set(Modules.AUTO_RESPAWN, false);
	}

	private void hudEditor() {
		home();
		input.pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
		context.waitForScreen(ClickGuiScreen.class);
		context.waitTick();
		clickAt(context.computeOnClient(c -> ((ClickGuiScreen) c.screen).editButtonCenter()), 0);
		context.waitForScreen(de.liamclient.gui.HudEditScreen.class);
		double[] from = context.computeOnClient(c -> {
			var bar = Modules.INFO_BAR;
			double scale = c.getWindow().getGuiScale();
			int width = bar.width(c, true);
			int x = bar.x(c.getWindow().getGuiScaledWidth(), width);
			int y = bar.y(c.getWindow().getGuiScaledHeight(), bar.height(c, true));
			return new double[] {(x + width / 2.0) * scale, (y + 8) * scale};
		});
		input.setCursorPos(from[0], from[1]);
		input.holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
		input.moveCursor(0, 120);
		context.waitTick();
		input.releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
		check(client(c -> Modules.INFO_BAR.relativeY() > 0.1), "a HUD box can be dragged");
		context.takeScreenshot("11-hud-editor");
		context.runOnClient(c -> Modules.INFO_BAR.setRelativePosition(0.5, 0.01));
		input.pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitForScreen(ClickGuiScreen.class);
		input.pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitFor(c -> c.screen == null);
	}

	private void screenshots() {
		home();
		command("fill -6 -60 6 6 -55 9 minecraft:stone");
		command("setblock -2 -59 8 minecraft:diamond_ore");
		command("setblock -1 -59 8 minecraft:diamond_ore");
		command("setblock 1 -58 7 minecraft:gold_ore");
		command("setblock 3 -57 8 minecraft:iron_ore");
		command("setblock 2 -59 7 minecraft:redstone_ore");
		context.waitTicks(20);
		context.takeScreenshot("07-wall");
		set(Modules.XRAY, true);
		context.waitTicks(40);
		context.takeScreenshot("08-xray");
		set(Modules.XRAY, false);
		context.waitTicks(20);

		command("setblock -3 -60 8 minecraft:chest");
		command("summon minecraft:cow -2 -60 12 {NoAI:1b}");
		command("summon minecraft:husk 3 -60 11 {NoAI:1b}");
		context.waitTicks(20);
		set(Modules.ESP, true);
		set(Modules.TRACERS, true);
		set(Modules.STORAGE_ESP, true);
		context.runOnClient(c -> Modules.TRACERS.settings().getFirst().fromJson(new com.google.gson.JsonPrimitive(true)));
		context.waitTicks(30);
		check(client(c -> Modules.STORAGE_ESP.count() >= 1), "storage esp finds the chest");
		context.takeScreenshot("09-esp");
		set(Modules.ESP, false);
		set(Modules.TRACERS, false);
		set(Modules.STORAGE_ESP, false);

		command("fill -6 -60 6 6 -55 9 minecraft:air");
		command("kill @e[type=!player]");
		home();
		context.runOnClient(c -> c.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
		set(Modules.CHINA_HAT, true);
		set(Modules.JUMP_CIRCLES, true);
		set(Modules.TRAIL, true);
		context.runOnClient(c -> c.player.setXRot(20));
		input.holdKey(options -> options.keyUp);
		context.waitTicks(15);
		input.holdKey(options -> options.keyJump);
		context.waitTicks(4);
		input.releaseKey(options -> options.keyUp);
		input.releaseKey(options -> options.keyJump);
		context.takeScreenshot("10-cosmetics");
		context.runOnClient(c -> c.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
	}

	private void savedSettings() {
		context.runOnClient(c -> LiamClient.saveConfig());
		try {
			String json = Files.readString(FabricLoader.getInstance().getConfigDir().resolve("liamclient.json"));
			check(json.contains("\"aura\"") && json.contains("\"range\"") && json.contains("\"friends\""), "settings are saved");
		} catch (IOException exception) {
			check(false, "settings file is missing");
		}
	}

	// Helpers

	private void home() {
		command("tp @p 0.5 -60 0.5 0 0");
		context.waitTicks(5);
	}

	private void command(String command) {
		world.getServer().runCommand(command);
	}

	private float serverHealth() {
		return world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().stream()
				.map(LivingEntity::getHealth).findFirst().orElse(0.0F));
	}

	private void set(Module module, boolean enabled) {
		context.runOnClient(c -> module.setEnabled(enabled));
		context.waitTick();
	}

	private void clickAt(int[] position, int button) {
		if (position == null) {
			check(false, "menu entry not found");
			return;
		}
		double scale = context.computeOnClient(c -> (double) c.getWindow().getGuiScale());
		input.setCursorPos(position[0] * scale, position[1] * scale);
		input.pressMouse(button);
		context.waitTick();
	}

	private boolean client(Predicate<Minecraft> condition) {
		return context.computeOnClient(condition::test);
	}

	private void check(boolean condition, String what) {
		if (condition) {
			LiamClient.LOGGER.info("ok: {}", what);
		} else {
			LiamClient.LOGGER.error("FAILED: {}", what);
			failures.add(what);
		}
	}
}
