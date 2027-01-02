package de.novaclient.test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.module.Module;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

/**
 * Shows what an anticheat thinks of the modules, so that the guide can warn honestly. Needs a server that runs
 * already; the variable NOVA_AC names its folder with the pipe "in" for commands and the file "server.log".
 */
@SuppressWarnings("UnstableApiUsage")
final class AnticheatTest extends MoreModulesTest {
	private static final Pattern FAILED = Pattern.compile("failed (.+?) \\(x?(\\d+)");

	private final Path folder = Path.of(System.getenv("NOVA_AC"));

	AnticheatTest(ClientSmokeTest test, ClientGameTestContext context) {
		super(test, context, null);
	}

	@Override
	protected void command(String command) {
		try {
			Files.writeString(folder.resolve("in"), command + "\n", StandardOpenOption.WRITE);
		} catch (IOException exception) {
			throw new AssertionError(exception);
		}
	}

	private String log() {
		try {
			return new String(Files.readAllBytes(folder.resolve("server.log")), StandardCharsets.UTF_8).replaceAll("\u001B\\[[0-9;]*m", "").replaceAll("\u00A7.", "");
		} catch (IOException exception) {
			throw new AssertionError(exception);
		}
	}

	private void connect() {
		context.runOnClient(c -> {
			ServerData data = new ServerData("test", "127.0.0.1:25599", ServerData.Type.OTHER);
			ConnectScreen.startConnecting(new TitleScreen(), c, ServerAddress.parseString(data.ip), data, false, null);
		});
		context.waitFor(c -> c.level != null && c.player != null, 2400);
		for (int i = 0; i < 60 && client(c -> c.screen != null); i++) {
			context.waitTicks(10);
			NovaClient.LOGGER.info("waiting behind " + context.<String, RuntimeException>computeOnClient(c -> String.valueOf(c.screen)));
			context.runOnClient(c -> {
				if (c.screen instanceof net.minecraft.client.gui.screens.DeathScreen) {
					c.player.respawn();
				}
			});
		}
		context.waitTicks(60);
	}

	private boolean isThere() {
		return client(c -> c.level != null && c.player != null && c.getConnection() != null);
	}

	private void prepare() {
		if (!isThere()) {
			connect();
		}
		context.runOnClient(c -> Modules.all().forEach(Module::restoreDefaults));
		command("kill @e[type=!player]");
		command("fill -14 -60 -14 14 -40 14 air");
		command("fill -14 -60 15 14 -40 40 air");
		command("clear @a");
		command("effect clear @a");
		command("gamemode survival @a");
		command("tp @a 0.5 -60 0.5 0 0");
		command("effect give @a instant_health 1 10");
		command("effect give @a saturation 1 10");
		context.waitTicks(30);
		look(0, 0);
		context.waitTicks(10);
	}

	private void armed() {
		command("give @a netherite_sword");
		command("give @a cobblestone 64");
		command("give @a mace");
		command("give @a bread 16");
		context.waitTicks(10);
	}

	private void enemy(double x, double z, boolean moves) {
		command("summon husk " + x + " -60 " + z + " {" + (moves ? "" : "NoAI:1b,") + "Silent:1b,PersistenceRequired:1b,Health:400f,attributes:[{id:\"minecraft:max_health\",base:400}]}");
		context.waitTicks(10);
	}

	private void walk(int ticks) {
		input.holdKey(options -> options.keyUp);
		context.waitTicks(ticks);
		input.releaseKey(options -> options.keyUp);
	}

	/** Runs one scene and writes down what the anticheat reported. */
	private void scene(String name, Runnable setup, Runnable action, Module... modules) {
		prepare();
		setup.run();
		int from = log().length();
		for (Module module : modules) {
			if (isThere()) {
				on(module);
			}
		}
		if (isThere()) {
			action.run();
		}
		context.waitTicks(20);
		boolean kicked = !isThere();
		String text = log();
		text = text.substring(Math.min(from, text.length()));
		Map<String, Integer> found = new TreeMap<>();
		Matcher matcher = FAILED.matcher(text);
		while (matcher.find()) {
			found.merge(matcher.group(1), 1, Integer::sum);
		}
		NovaClient.LOGGER.info("ac: {} | {} | {}", name, found.isEmpty() ? "nothing" : found, kicked ? "KICKED" : "stays");
	}

	/** On your own server with the permission "grim.exempt" nothing may be reported, and the modules must work. */
	void runAllowed() {
		connect();
		int from = log().length();
		prepare();
		armed();
		command("effect give @a resistance 60 4 true");
		enemy(3.5, 5.5, true);
		on(Modules.RAGE_AURA);
		on(Modules.RAGE_STRAFE);
		on(Modules.SPIN_BOT);
		on(Modules.ANTI_KNOCKBACK);
		context.waitTicks(160);
		check(client(c -> c.level != null && c.player != null && husk(c) != null && husk(c).getHealth() < 330), "rage aura and strafe work on a paper server ("
				+ context.computeOnClient(c -> husk(c) == null ? -1F : husk(c).getHealth()) + " of 400 left)");
		shot("fx-rage-paper");
		prepare();
		armed();
		enemy(0.5, 13.5, false);
		on(Modules.TP_AURA);
		context.waitTicks(80);
		check(client(c -> husk(c) != null && husk(c).getHealth() < 370), "tp aura works there (" + context.computeOnClient(c -> husk(c) == null ? -1F : husk(c).getHealth()) + " of 400 left)");
		prepare();
		armed();
		enemy(0.5, 3.2, false);
		on(Modules.MACE_EXPLOIT);
		context.waitTicks(60);
		check(client(c -> husk(c) == null || husk(c).getHealth() < 330), "mace aura works there (" + context.computeOnClient(c -> husk(c) == null ? 0F : husk(c).getHealth()) + " of 400 left)");
		prepare();
		look(0, 0);
		on(Modules.SPEED);
		walk(40);
		double far = context.computeOnClient(c -> c.player.getZ());
		check(far > 9, String.format("speed works there (%.1f blocks in 2 s)", far));
		Map<String, Integer> found = new TreeMap<>();
		Matcher matcher = FAILED.matcher(log().substring(from));
		while (matcher.find()) {
			found.merge(matcher.group(1), 1, Integer::sum);
		}
		check(found.isEmpty() && isThere(), "a player with the permission is not checked at all " + found);
		context.runOnClient(c -> Modules.all().forEach(Module::restoreDefaults));
		context.runOnClient(c -> c.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE));
		context.waitTicks(40);
		context.setScreen(TitleScreen::new);
		context.waitTicks(5);
	}

	void run() {
		connect();
		Runnable nothing = () -> {
		};
		Runnable husk = () -> {
			armed();
			enemy(0.5, 3.2, false);
		};
		Runnable fight = () -> {
			armed();
			command("effect give @a resistance 60 4 true");
			enemy(3.5, 5.5, true);
		};
		Runnable wait = () -> context.waitTicks(120);
		scene("Ohne Modules: laufen und springen", nothing, () -> {
			input.holdKey(options -> options.keyUp);
			input.holdKey(options -> options.keyJump);
			context.waitTicks(60);
			input.releaseKey(options -> options.keyJump);
			input.releaseKey(options -> options.keyUp);
			context.waitTicks(20);
		});
		scene("ESP, Tracers, Nametags, BlockESP, Fullbright, HUD", nothing, () -> walk(60), Modules.ESP, Modules.TRACERS, Modules.NAMETAGS, Modules.BLOCK_ESP, Modules.FULLBRIGHT);
		scene("Kill Aura, weiche Kamera", husk, wait, Modules.AURA);
		scene("Kill Aura, nur für den Server", husk, () -> {
			set(Modules.AURA, "turn_mode", "Nur für den Server");
			context.waitTicks(120);
		}, Modules.AURA);
		scene("TriggerBot", husk, wait, Modules.TRIGGER_BOT);
		scene("Aim Assist und TriggerBot im Kampf", fight, () -> {
			set(Modules.AIM_ASSIST, "when", "Immer");
			context.waitTicks(120);
		}, Modules.AIM_ASSIST, Modules.TRIGGER_BOT);
		scene("Rage Aura", husk, wait, Modules.RAGE_AURA);
		scene("Anti-Aim", nothing, () -> walk(60), Modules.SPIN_BOT);
		scene("Target Strafe", fight, wait, Modules.TARGET_STRAFE);
		scene("Rage Strafe", fight, wait, Modules.RAGE_STRAFE);
		scene("Reach +1", () -> {
			armed();
			enemy(0.5, 4.7, false);
		}, () -> {
			set(Modules.REACH, "attack", 1.0);
			context.waitTicks(100);
		}, Modules.REACH, Modules.TRIGGER_BOT);
		scene("Criticals", husk, wait, Modules.CRITICALS, Modules.TRIGGER_BOT);
		scene("AntiKnockback", fight, wait, Modules.ANTI_KNOCKBACK);
		scene("TP Aura", () -> {
			armed();
			enemy(0.5, 13.5, false);
		}, wait, Modules.TP_AURA);
		scene("Mace Aura", husk, wait, Modules.MACE_EXPLOIT);
		scene("Speed", nothing, () -> walk(50), Modules.SPEED);
		scene("Fly", nothing, () -> walk(60), Modules.FLY);
		scene("NoFall", () -> {
			command("tp @a 0.5 -45 0.5 0 0");
			context.waitTicks(2);
		}, () -> context.waitTicks(50), Modules.NO_FALL);
		scene("Step", () -> {
			command("fill -3 -60 3 3 -60 20 stone");
			context.waitTicks(10);
		}, () -> walk(40), Modules.STEP);
		scene("Spider", () -> {
			command("fill -3 -60 3 3 -50 3 stone");
			context.waitTicks(10);
		}, () -> walk(50), Modules.SPIDER);
		scene("Long Jump", nothing, () -> context.waitTicks(40), Modules.LONG_JUMP);
		scene("Timer 1,2", nothing, () -> walk(100), Modules.TIMER);
		scene("Tick Shift", nothing, () -> {
			context.waitTicks(50);
			walk(50);
		}, Modules.TICK_SHIFT);
		scene("Blink", nothing, () -> walk(70), Modules.BLINK);
		scene("Fake Lag", nothing, () -> walk(60), Modules.FAKE_LAG);
		scene("NoSlowdown beim Essen", () -> {
			command("give @a golden_apple 8");
			command("effect give @a hunger 3 100");
			context.waitTicks(20);
		}, () -> {
			input.holdKey(options -> options.keyUse);
			walk(50);
			input.releaseKey(options -> options.keyUse);
		}, Modules.NO_SLOW);
		scene("Scaffold", () -> {
			command("fill -2 -61 2 2 -64 20 air");
			command("give @a cobblestone 64");
			context.waitTicks(10);
		}, () -> walk(60), Modules.SCAFFOLD);
		command("fill -2 -61 2 2 -61 20 grass_block");
		scene("Auto Walker (Wegsuche)", () -> {
			command("fill -3 -60 6 3 -59 6 stone");
			context.waitTicks(10);
		}, () -> {
			text(Modules.TRAVEL, "goal", "0 20");
			on(Modules.TRAVEL);
			context.waitTicks(120);
		});
		scene("Sword PvP Bot", fight, wait, Modules.SWORD_PVP);
		scene("Nuker", () -> {
			command("fill -3 -60 2 3 -58 4 dirt");
			context.waitTicks(10);
		}, () -> {
			set(Modules.NUKER, "filter", "Alles");
			context.waitTicks(80);
		}, Modules.NUKER);
		scene("AutoTotem und AutoArmor", () -> {
			command("give @a totem_of_undying");
			command("give @a iron_chestplate");
			context.waitTicks(10);
		}, () -> context.waitTicks(40), Modules.AUTO_TOTEM, Modules.AUTO_ARMOR);
		context.runOnClient(c -> Modules.all().forEach(Module::restoreDefaults));
		context.runOnClient(c -> c.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE));
		context.waitTicks(40);
		context.setScreen(TitleScreen::new);
		context.waitTicks(5);
	}
}
