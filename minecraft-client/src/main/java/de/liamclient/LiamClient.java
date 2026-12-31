package de.liamclient;

import com.mojang.blaze3d.platform.InputConstants;
import de.liamclient.config.ConfigManager;
import de.liamclient.feature.AutoSprintModule;
import de.liamclient.feature.FullbrightModule;
import de.liamclient.feature.ZoomModule;
import de.liamclient.gui.ClickGuiScreen;
import de.liamclient.hud.ArmorModule;
import de.liamclient.hud.ClockModule;
import de.liamclient.hud.CoordinatesModule;
import de.liamclient.hud.CpsModule;
import de.liamclient.hud.FpsModule;
import de.liamclient.hud.HudRenderer;
import de.liamclient.hud.KeystrokesModule;
import de.liamclient.hud.PingModule;
import de.liamclient.module.Module;
import de.liamclient.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LiamClient implements ClientModInitializer {
	public static final String MOD_ID = "liamclient";
	public static final String NAME = "Liam Client";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final ModuleManager MODULES = new ModuleManager();
	private static final CpsModule CPS = new CpsModule();
	private static final FullbrightModule FULLBRIGHT = new FullbrightModule();
	private static ZoomModule zoom;
	private static ConfigManager config;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.liamclient.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
		KeyMapping zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.liamclient.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, category));
		zoom = new ZoomModule(zoomKey);

		MODULES.add(new FpsModule());
		MODULES.add(new CoordinatesModule());
		MODULES.add(CPS);
		MODULES.add(new KeystrokesModule(CPS));
		MODULES.add(new PingModule());
		MODULES.add(new ArmorModule());
		MODULES.add(new ClockModule());
		MODULES.add(zoom);
		MODULES.add(new AutoSprintModule());
		MODULES.add(FULLBRIGHT);

		config = new ConfigManager(FabricLoader.getInstance().getConfigDir().resolve("liamclient.json"));
		config.load(MODULES);

		HudElementRegistry.addLast(id("hud"), new HudRenderer(MODULES));

		ClientTickEvents.START_CLIENT_TICK.register(client -> {
			for (Module module : MODULES.all()) {
				module.tick(client);
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.consumeClick()) {
				if (client.screen == null) {
					client.setScreen(new ClickGuiScreen(MODULES));
				}
			}
		});
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static ModuleManager modules() {
		return MODULES;
	}

	public static CpsModule cps() {
		return CPS;
	}

	public static ZoomModule zoom() {
		return zoom;
	}

	public static FullbrightModule fullbright() {
		return FULLBRIGHT;
	}

	public static void saveConfig() {
		config.save(MODULES);
	}
}
