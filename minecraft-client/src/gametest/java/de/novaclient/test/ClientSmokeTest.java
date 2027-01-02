package de.novaclient.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.config.ConfigManager;
import de.novaclient.feature.misc.Friends;
import de.novaclient.module.Module;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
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
	private TestServerContext dedicated;
	private TestInput input;

	@Override
	public void runTest(ClientGameTestContext testContext) {
		testContext.runOnClient(c -> de.novaclient.ui.clickgui.WelcomeScreen.remember());
		context = testContext;
		input = context.getInput();
		String part = System.getProperty("nova.test", "all");
		if (part.equals("all") || part.equals("sky")) {
			context.waitTicks(50);
			check(brightness(context.takeScreenshot("fx-title")) > 12, "the title screen has its own background");
		}
		if (part.equals("gui") || part.equals("gui-outside")) {
			GuiTest.outside(context);
		}
		// Without a graphics card the background would slow down loading the world.
		context.runOnClient(c -> Modules.MENU_BACKGROUND.setEnabled(false));
		// A small world is enough and loads quickly without a graphics card.
		context.runOnClient(c -> {
			c.options.renderDistance().set(4);
			c.options.simulationDistance().set(5);
			// Cheap and few pictures while loading leave the processor to the world.
			c.options.menuBackgroundBlurriness().set(0);
			c.options.framerateLimit().set(20);
		});
		if (part.equals("all") || part.equals("server")) {
			server();
		}
		if (part.equals("server")) {
			if (!failures.isEmpty()) {
				throw new AssertionError("Failed checks: " + failures);
			}
			NovaClient.LOGGER.info("SMOKE TEST PASSED");
			return;
		}
		if (part.equals("anticheat") || part.equals("allowed")) {
			AnticheatTest test = new AnticheatTest(this, context);
			if (part.equals("allowed")) {
				test.runAllowed();
				if (!failures.isEmpty()) {
					throw new AssertionError("Failed checks: " + failures);
				}
			} else {
				test.run();
			}
			NovaClient.LOGGER.info("SMOKE TEST PASSED");
			return;
		}
		if (part.startsWith("rage")) {
			rage(part);
			return;
		}
		if (part.startsWith("real")) {
			real(part);
			return;
		}
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			world = singleplayer;
			context.runOnClient(c -> c.options.framerateLimit().set(260));
			world.getClientWorld().waitForChunksRender();
			command("gamerule advance_time false");
			command("gamerule spawn_mobs false");
			command("gamerule mob_drops false");
			command("kill @e[type=!player]");
			home();
			context.waitTicks(20);
			for (de.novaclient.module.Category category : de.novaclient.module.Category.values()) {
				NovaClient.LOGGER.info("modules in {}: {}", category.title(),
						Modules.all().stream().filter(module -> module.category() == category).map(Module::name).collect(java.util.stream.Collectors.joining(", ")));
			}
			InterfaceTest interfaceTest = new InterfaceTest(this, context);

			// The parts do not depend on each other, so they can run in several games at once: -PnovaTest=interface, features, sky, worn, fights, looks,
			// weapons, ground, figure, marks, fighting, moving, working, tricks, moves, finding, bots, chores, sound or server.
			boolean all = part.equals("all");
			EffectsTest effects = new EffectsTest(this, context);
			if (all || part.equals("sky")) {
				effects.files();
				effects.skies();
			}
			if (all || part.startsWith("gui")) {
				new GuiTest(this, context, world).run(all ? "gui" : part);
			}
			if (all || part.startsWith("polish")) {
				new PolishTest(this, context, world).run(all ? "polish" : part);
			}
			if (all || part.startsWith("wow")) {
				new EffectsTest(this, context).wow(all ? "wow" : part);
			}
			if (all || part.equals("worn")) {
				effects.worn();
			}
			if (all || part.equals("fights")) {
				effects.fights();
			}
			if (all || part.equals("looks")) {
				effects.looks();
			}
			if (all || part.equals("weapons")) {
				effects.weapons();
			}
			if (all || part.equals("ground")) {
				effects.ground();
			}
			if (all || part.equals("figure")) {
				effects.figure();
			}
			ModulesTest modules = new ModulesTest(this, context, world);
			if (all || part.equals("marks")) {
				modules.marks();
			}
			if (all || part.equals("fighting")) {
				modules.fighting();
			}
			if (all || part.equals("moving")) {
				modules.moving();
			}
			if (all || part.equals("working")) {
				modules.working();
			}
			MoreModulesTest more = new MoreModulesTest(this, context, world);
			if (all || part.equals("tricks")) {
				more.tricks();
			}
			if (all || part.equals("moves")) {
				more.moves();
			}
			if (all || part.equals("finding")) {
				more.finding();
			}
			if (all || part.equals("bots")) {
				more.bots();
			}
			if (all || part.equals("sound")) {
				more.sound();
			}
			if (all || part.equals("extras")) {
				new SettingsTest(this, context, world).extras();
			}
			if (all || part.equals("chores")) {
				more.chores();
			}
			if (all || part.equals("interface") || part.equals("start")) {
				interfaceTest.quickStart();
			}
			if (all || part.equals("interface")) {
				interfaceTest.menu();
				interfaceTest.hudEditor();
				interfaceTest.profiles();
				interfaceTest.speed();
				interfaceTest.resolutions();
			}
			if (all || part.equals("features")) {
				everyModuleOnce();
				combat();
				movement();
				player();
				camera();
				comfort();
				screenshots();
				savedSettings();
				olderAndDamagedFiles();
			}
		}
		if (!failures.isEmpty()) {
			throw new AssertionError("Failed checks: " + failures);
		}
		NovaClient.LOGGER.info("SMOKE TEST PASSED");
	}

	/** The parts that need a normal world: -PnovaTest=real-costs and the like. */
	private void real(String part) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> {
			settings.setSeed("nova");
			settings.setAllowCommands(true);
		}).create()) {
			world = singleplayer;
			context.runOnClient(c -> {
				c.options.framerateLimit().set(260);
				c.options.renderDistance().set(part.equals("real-costs") ? 8 : 5);
			});
			if (!part.equals("real-costs")) {
				// Without a graphics card a small picture makes the game many times faster.
				context.getInput().resizeWindow(480, 270);
			}
			// The near landscape is enough to start; the rest follows while the test goes on.
			context.waitFor(c -> {
				for (int x = -3; x <= 3; x++) {
					for (int z = -3; z <= 3; z++) {
						if (!c.level.getChunkSource().hasChunk(c.player.chunkPosition().x + x, c.player.chunkPosition().z + z)) {
							return false;
						}
					}
				}
				return true;
			}, 12_000);
			command("gamerule advance_time false");
			command("time set noon");
			context.waitTicks(20);
			context.takeScreenshot("fx-real-start");
			RealWorldTest test = new RealWorldTest(this, context, world);
			switch (part) {
				case "real-combat" -> new RealCombatTest(this, context, world).combat();
				case "real-seeing" -> new RealCombatTest(this, context, world).seeing();
				case "real-costs" -> test.costs();
				case "real-gallery" -> test.gallery();
				case "real-walk" -> test.walking();
				case "real-fight" -> test.fighting(false);
				case "real-smash" -> test.fighting(true);
				case "real-strafe" -> test.strafing();
				case "real-work" -> test.working();
				case "real-craft" -> test.crafting();
				default -> throw new AssertionError(part);
			}
			// Nothing may be on the way any more when the world closes.
			context.runOnClient(c -> Modules.all().forEach(Module::restoreDefaults));
			context.waitTicks(20);
		}
		if (!failures.isEmpty()) {
			throw new AssertionError("Failed checks: " + failures);
		}
		NovaClient.LOGGER.info("SMOKE TEST PASSED");
	}

	/** The rage modules on a server of its own, which checks every movement. */
	private void rage(String part) {
		try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
			dedicated = server;
			try (TestServerConnection connection = server.connect()) {
				connection.getClientWorld().waitForChunksRender();
				command("gamerule advance_time false");
				command("gamerule spawn_mobs false");
				command("gamerule mob_drops false");
				command("time set noon");
				context.waitTicks(20);
				new RageTest(this, context, null).run(part);
				context.runOnClient(c -> Modules.all().forEach(Module::restoreDefaults));
				context.waitTicks(20);
			}
		}
		dedicated = null;
		if (!failures.isEmpty()) {
			throw new AssertionError("Failed checks: " + failures);
		}
		NovaClient.LOGGER.info("SMOKE TEST PASSED");
	}

	/** On a real server: leaving and coming back, which a world of your own cannot show. */
	private void server() {
		try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
			try (TestServerConnection connection = server.connect()) {
				connection.getClientWorld().waitForChunksRender();
				context.waitTicks(20);
				int before = context.computeOnClient(c -> System.identityHashCode(c.level));
				set(Modules.RELOG, true);
				context.waitFor(c -> c.level != null && c.player != null && System.identityHashCode(c.level) != before, 600);
				context.waitTicks(20);
				check(client(c -> c.getCurrentServer() != null && !Modules.RELOG.isEnabled()), "relog leaves the server and comes back");
			}
		}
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
		// One of them opens a window.
		context.setScreen(() -> null);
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
		float health = host().computeOnServer(server -> {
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
		context.waitTicks(8);
		check(client(c -> c.options.getCameraType().isFirstPerson()), "freelook ends in first person");

		input.holdKey(GLFW.GLFW_KEY_C);
		context.waitTicks(10);
		check(client(c -> Modules.ZOOM.factor() < 0.3F), "zoom zooms");
		input.releaseKey(GLFW.GLFW_KEY_C);
		context.waitTicks(40);
		check(client(c -> Modules.ZOOM.factor() == 1.0F), "zoom ends with the key");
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
		// The sun moves softly to its new place
		context.waitTicks(80);
		check(client(c -> c.level.getDayTime() == 18000), "time changer keeps midnight");
		set(Modules.TIME_CHANGER, false);

		command("summon minecraft:husk 0.5 -60 2.5 {NoAI:1b}");
		context.waitTicks(20);
		context.runOnClient(c -> c.player.setXRot(10));
		set(Modules.TRIGGER_BOT, true);
		context.waitTicks(30);
		set(Modules.TRIGGER_BOT, false);
		check(host().computeOnServer(server -> {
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
		context.runOnClient(c -> NovaClient.config().save());
		try {
			Path folder = FabricLoader.getInstance().getConfigDir().resolve("novaclient");
			String profile = Files.readString(folder.resolve("profiles").resolve("Standard.json"));
			String client = Files.readString(folder.resolve("client.json"));
			check(profile.contains("\"aura\"") && profile.contains("\"range\"") && client.contains("\"friends\""), "settings are saved");
		} catch (IOException exception) {
			check(false, "settings file is missing");
		}
	}

	/** Settings of the previous version are taken over, damaged files are kept and never stop the game. */
	private void olderAndDamagedFiles() {
		try {
			Path folder = Files.createTempDirectory("nova-test");
			Files.writeString(folder.resolve("liamclient.json"), """
					{"modules": {
					  "aura": {"enabled": false, "key": 82, "settings": {"range": 4.5}},
					  "esp": {"enabled": true, "settings": {"player_color": 12, "monsters": false}},
					  "zoom": {"enabled": true, "key": -1, "settings": {}}},
					 "friends": ["AlterFreund"]}""");
			context.runOnClient(c -> new ConfigManager(folder).loadAll());
			check(client(c -> Modules.AURA.key() == 82 && Modules.AURA.settings().stream()
							.anyMatch(setting -> setting.id().equals("range") && setting.toJson().getAsDouble() == 4.5)
					&& Modules.ESP.isEnabled() && Friends.all().contains("AlterFreund")), "settings of the old version are taken over");
			check(client(c -> Modules.ZOOM.key() == GLFW.GLFW_KEY_C), "zoom gets its default key");
			check(Files.exists(folder.resolve("novaclient/profiles/Standard.json")) && Files.exists(folder.resolve("liamclient.json")),
					"the old file stays untouched");

			Files.writeString(folder.resolve("novaclient/client.json"), "{ kaputt");
			Files.writeString(folder.resolve("novaclient/profiles/Standard.json"), "[1, 2");
			context.runOnClient(c -> new ConfigManager(folder).loadAll());
			check(client(c -> !Modules.ESP.isEnabled() && !Modules.AURA.isModified()), "damaged files lead to default settings");
			check(Files.exists(folder.resolve("novaclient/client.json.defekt"))
					&& Files.exists(folder.resolve("novaclient/profiles/Standard.json.defekt")), "damaged files are kept as a copy");
			context.runOnClient(c -> NovaClient.config().restoreDefaults());
		} catch (IOException exception) {
			check(false, "temporary settings folder: " + exception);
		}
	}

	// Helpers

	/** Average brightness of the upper left corner of a picture, from 0 to 255. */
	static double brightness(Path picture) {
		try {
			java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(picture.toFile());
			double sum = 0;
			int size = Math.min(image.getWidth(), image.getHeight()) / 5;
			for (int x = 0; x < size; x++) {
				for (int y = 0; y < size; y++) {
					int color = image.getRGB(x, y);
					sum += ((color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF)) / 3.0;
				}
			}
			return sum / size / size;
		} catch (IOException exception) {
			return -1;
		}
	}

	void home() {
		command("tp @p 0.5 -60 0.5 0 0");
		context.waitTicks(5);
	}

	/** The server of the own world, or the separate one. */
	TestServerContext host() {
		return dedicated != null ? dedicated : world.getServer();
	}

	void command(String command) {
		host().runCommand(command);
	}

	private float serverHealth() {
		return host().computeOnServer(server -> server.getPlayerList().getPlayers().stream()
				.map(LivingEntity::getHealth).findFirst().orElse(0.0F));
	}

	private void set(Module module, boolean enabled) {
		context.runOnClient(c -> module.setEnabled(enabled));
		context.waitTick();
	}

	private boolean client(Predicate<Minecraft> condition) {
		return context.computeOnClient(condition::test);
	}

	void check(boolean condition, String what) {
		if (condition) {
			NovaClient.LOGGER.info("ok: {}", what);
		} else {
			NovaClient.LOGGER.error("FAILED: {}", what);
			failures.add(what);
		}
	}
}
