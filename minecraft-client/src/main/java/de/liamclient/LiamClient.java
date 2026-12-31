package de.liamclient;

import com.mojang.blaze3d.platform.InputConstants;
import de.liamclient.config.ConfigManager;
import de.liamclient.gui.ClickGuiScreen;
import de.liamclient.gui.HudRenderer;
import de.liamclient.gui.Notifications;
import de.liamclient.module.Module;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LiamClient implements ClientModInitializer {
	public static final String MOD_ID = "liamclient";
	public static final String NAME = "Liam Client";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static ConfigManager config;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		KeyMapping menuKey = key("key.liamclient.menu", GLFW.GLFW_KEY_RIGHT_SHIFT, category);
		Modules.ZOOM.bind(key("key.liamclient.zoom", GLFW.GLFW_KEY_C, category));
		Modules.FREELOOK.bind(key("key.liamclient.freelook", GLFW.GLFW_KEY_LEFT_ALT, category));

		config = new ConfigManager(FabricLoader.getInstance().getConfigDir().resolve("liamclient.json"));
		config.load();

		HudElementRegistry.addLast(id("hud"), new HudRenderer());
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (graphics, delta) -> {
			if (Modules.CROSSHAIR.isEnabled()) {
				Modules.CROSSHAIR.draw(graphics, Minecraft.getInstance());
			} else {
				vanilla.render(graphics, delta);
			}
		});

		ClientTickEvents.START_CLIENT_TICK.register(client -> {
			boolean inWorld = client.player != null && client.level != null && client.gameMode != null;
			for (Module module : Modules.all()) {
				module.alwaysTick(client);
				if (inWorld && module.isEnabled()) {
					module.onTick(client);
				}
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.consumeClick()) {
				if (client.screen == null) {
					client.setScreen(new ClickGuiScreen());
				}
			}
		});

		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world.isClientSide()) {
				Minecraft client = Minecraft.getInstance();
				Modules.TARGET_HUD.setTarget(entity);
				Modules.W_TAP.onAttack(client);
				Modules.HIT_PARTICLES.onAttack(client, entity);
			}
			return InteractionResult.PASS;
		});
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) {
				Modules.AUTO_GG.onGameMessage(message.getString());
			}
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> saveConfig());
	}

	/** Switches the modules bound to a key. Called by the keyboard mixin while playing. */
	public static void onKeyPressed(int key) {
		boolean changed = false;
		for (Module module : Modules.all()) {
			if (module.key() == key && module.toggleable()) {
				module.toggle();
				Notifications.show(module.name() + (module.isEnabled() ? " an" : " aus"), module.isEnabled());
				changed = true;
			}
		}
		if (changed) {
			saveConfig();
		}
	}

	private static KeyMapping key(String name, int code, KeyMapping.Category category) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping(name, InputConstants.Type.KEYSYM, code, category));
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static void saveConfig() {
		config.save();
	}
}
