package de.liamclient.test;

import java.nio.file.Files;
import java.nio.file.Path;

import de.liamclient.LiamClient;
import de.liamclient.gui.ClickGuiScreen;
import de.liamclient.gui.HudEditScreen;
import de.liamclient.module.HudModule;
import de.liamclient.module.Module;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

/** Starts a world and uses every feature the way a player would. */
@SuppressWarnings("UnstableApiUsage")
public final class ClientSmokeTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		TestInput input = context.getInput();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getClientWorld().waitForChunksRender();
			world.getServer().runCommand("item replace entity @a armor.head with minecraft:diamond_helmet");
			world.getServer().runCommand("item replace entity @a armor.chest with minecraft:iron_chestplate");
			world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:diamond_sword");
			context.waitTicks(40);
			context.takeScreenshot("01-hud");

			for (int i = 0; i < 4; i++) {
				input.pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
				context.waitTick();
			}
			check(context.computeOnClient(client -> LiamClient.cps().leftCps()) >= 4, "left clicks are counted");

			// Menu: open with right shift, switch entries with real mouse clicks.
			input.pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
			context.waitForScreen(ClickGuiScreen.class);
			context.waitTick();
			context.takeScreenshot("02-menu");
			clickEntry(context, "auto_sprint");
			check(enabled(context, "auto_sprint"), "menu switches auto sprint on");
			input.pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
			context.waitFor(client -> client.screen == null);

			input.holdKey(options -> options.keyUp);
			context.waitTicks(10);
			check(context.computeOnClient(client -> client.player.isSprinting()), "auto sprint makes the player sprint");
			context.takeScreenshot("03-sprint-and-keys");
			input.releaseKey(options -> options.keyUp);

			// Zoom
			input.holdKey(GLFW.GLFW_KEY_C);
			context.waitTicks(10);
			check(context.computeOnClient(client -> LiamClient.zoom().factor(1.0F)) < 0.3F, "zoom key zooms in");
			context.takeScreenshot("04-zoom");
			input.releaseKey(GLFW.GLFW_KEY_C);
			context.waitTicks(10);
			check(context.computeOnClient(client -> LiamClient.zoom().factor(1.0F)) == 1.0F, "zoom ends with the key");

			// Fullbright at night
			world.getServer().runCommand("time set midnight");
			context.waitTicks(40);
			context.takeScreenshot("05-night");
			context.runOnClient(client -> LiamClient.fullbright().setEnabled(true));
			context.waitTicks(10);
			context.takeScreenshot("06-night-fullbright");

			// HUD editor: drag the FPS box to the middle of the screen.
			input.pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
			context.waitForScreen(ClickGuiScreen.class);
			context.runOnClient(client -> client.setScreen(new HudEditScreen(LiamClient.modules(), client.screen)));
			context.waitForScreen(HudEditScreen.class);
			double[] from = context.computeOnClient(client -> {
				HudModule fps = hud("fps");
				double scale = client.getWindow().getGuiScale();
				int width = fps.width(client, true);
				int height = fps.height(client, true);
				int x = fps.x(client.getWindow().getGuiScaledWidth(), width);
				int y = fps.y(client.getWindow().getGuiScaledHeight(), height);
				return new double[] {(x + width / 2.0) * scale, (y + height / 2.0) * scale};
			});
			input.setCursorPos(from[0], from[1]);
			input.holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
			context.waitTick();
			input.moveCursor(200, 100);
			context.waitTick();
			input.releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
			context.waitTick();
			check(context.computeOnClient(client -> hud("fps").relativeX()) > 0.1, "dragging moves a HUD box");
			context.takeScreenshot("07-hud-editor");
			input.pressKey(GLFW.GLFW_KEY_ESCAPE);
			context.waitForScreen(ClickGuiScreen.class);
			input.pressKey(GLFW.GLFW_KEY_ESCAPE);
			context.waitFor(client -> client.screen == null);

			Path config = FabricLoader.getInstance().getConfigDir().resolve("liamclient.json");
			try {
				String json = Files.readString(config);
				check(json.contains("auto_sprint") && json.contains("\"x\""), "settings are saved");
			} catch (java.io.IOException exception) {
				throw new AssertionError("settings file is missing", exception);
			}
			LiamClient.LOGGER.info("SMOKE TEST PASSED");
		}
	}

	private static void clickEntry(ClientGameTestContext context, String id) {
		double[] position = context.computeOnClient(client -> {
			ClickGuiScreen screen = (ClickGuiScreen) client.screen;
			int index = LiamClient.modules().all().stream().map(Module::id).toList().indexOf(id);
			int[] center = screen.entryCenter(index);
			double scale = client.getWindow().getGuiScale();
			return new double[] {center[0] * scale, center[1] * scale};
		});
		context.getInput().setCursorPos(position[0], position[1]);
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	private static boolean enabled(ClientGameTestContext context, String id) {
		return context.computeOnClient(client -> LiamClient.modules().all().stream()
				.anyMatch(module -> module.id().equals(id) && module.isEnabled()));
	}

	private static HudModule hud(String id) {
		return LiamClient.modules().hudModules().stream().filter(module -> module.id().equals(id)).findFirst().orElseThrow();
	}

	private static void check(boolean condition, String what) {
		if (!condition) {
			throw new AssertionError("Failed: " + what);
		}
		LiamClient.LOGGER.info("ok: {}", what);
	}
}
