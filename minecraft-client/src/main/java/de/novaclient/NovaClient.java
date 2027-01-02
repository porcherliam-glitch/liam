package de.novaclient;

import com.mojang.blaze3d.platform.InputConstants;
import de.novaclient.config.ConfigManager;
import de.novaclient.fx.Combat;
import de.novaclient.fx.Fx;
import de.novaclient.fx.SoundFx;
import de.novaclient.module.Module;
import de.novaclient.ui.HudRenderer;
import de.novaclient.ui.clickgui.ClickGuiScreen;
import de.novaclient.ui.clickgui.WelcomeScreen;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.UiPipeline;
import de.novaclient.util.Aim;
import de.novaclient.util.CostMeter;
import de.novaclient.util.Miner;
import de.novaclient.util.ServerClock;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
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

public final class NovaClient implements ClientModInitializer {
	public static final String MOD_ID = "novaclient";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static ConfigManager config;
	private static KeyMapping menuKey;
	private static String version;

	@Override
	public void onInitializeClient() {
		UiPipeline.init();
		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.novaclient.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
		version = FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow().getMetadata().getVersion().getFriendlyString();
		config = new ConfigManager(FabricLoader.getInstance().getConfigDir());
		config.loadAll();

		HudElementRegistry.addLast(id("hud"), new HudRenderer());
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (graphics, delta) -> {
			if (Modules.CROSSHAIR.isEnabled()) {
				Modules.CROSSHAIR.draw(graphics, Minecraft.getInstance());
			} else {
				vanilla.render(graphics, delta);
			}
		});

		ClientTickEvents.START_CLIENT_TICK.register(client -> {
			Miner.tick();
			Aim.tick();
			for (Module module : Modules.all()) {
				module.alwaysTick(client);
				// Asked again for every module, because one of them may leave the world.
				if (module.isEnabled() && client.player != null && client.level != null && client.gameMode != null) {
					long start = System.nanoTime();
					try {
						module.onTick(client);
					} catch (RuntimeException exception) {
						// One broken module must never take the whole game down.
						LOGGER.error("Module {} failed, switching it off", module.id(), exception);
						Toasts.error(module.name(), "Es gab einen Fehler, das Module ist jetzt aus");
						module.setEnabled(false);
					}
					CostMeter.tick(module, System.nanoTime() - start);
				}
			}
			Fx.tick(client);
			config.tick();
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.consumeClick()) {
				if (client.screen == null) {
					client.setScreen(WelcomeScreen.isNeeded() ? new WelcomeScreen() : new ClickGuiScreen());
					SoundFx.menu("open");
				}
			}
		});

		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world.isClientSide()) {
				Minecraft client = Minecraft.getInstance();
				Modules.TARGET_HUD.setTarget(entity);
				if (Modules.HIT_SELECT.blocks(entity)) {
					return InteractionResult.FAIL;
				}
				if (Modules.CRITICALS.delays(client, entity)) {
					return InteractionResult.FAIL;
				}
				Modules.W_TAP.onAttack(client);
				Modules.TOTEM_HIT.onAttack();
				Modules.KB_DISPLACEMENT.beforeAttack(client, entity);
				Modules.CRITICALS.beforeAttack(client, entity);
				Modules.MACE_EXPLOIT.beforeAttack(client, entity);
				Modules.CRYSTAL_OPTIMIZER.onAttack(entity);
				Combat.onAttack(client, entity);
			}
			return InteractionResult.PASS;
		});
		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> ServerClock.reset());
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) {
				Modules.AUTO_GG.onGameMessage(message.getString());
				Modules.AUTO_TPA.onMessage(message.getString());
			}
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> config.close());
	}

	/** Switches the modules bound to a key. Called by the keyboard mixin while playing. */
	public static void onKeyPressed(int key) {
		for (Module module : Modules.all()) {
			if (module.key() == key && !module.worksWhileHeld()) {
				module.toggle();
				Toasts.module(module.name(), module.isEnabled());
				SoundFx.menu(module.isEnabled() ? "on" : "off");
				config.changed();
			}
		}
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static ConfigManager config() {
		return config;
	}

	public static KeyMapping menuKey() {
		return menuKey;
	}

	public static String version() {
		return version;
	}
}
