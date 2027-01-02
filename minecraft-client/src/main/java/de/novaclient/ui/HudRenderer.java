package de.novaclient.ui;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.Window;
import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.feature.render.ZoomModule;
import de.novaclient.fx.ScreenOverlay;
import de.novaclient.mixin.BossHealthOverlayAccessor;
import de.novaclient.mixin.ToastManagerAccessor;
import de.novaclient.module.HudModule;
import de.novaclient.module.Module;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.clickgui.Preview;
import de.novaclient.ui.component.NovaScreen;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.hudeditor.HudEditorScreen;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.UiScale;
import de.novaclient.ui.skin.TabList;
import de.novaclient.util.CostMeter;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Draws all enabled displays, messages and the closing animation of the menu during the game. */
public final class HudRenderer implements HudElement {
	private final Canvas canvas = new Canvas();
	private final Map<HudModule, Anim> presence = new IdentityHashMap<>();
	private final Anim bossRoom = new Anim(0);
	private final Anim toastRoom = new Anim(0);
	private final Map<HudModule, Anim> shifts = new IdentityHashMap<>();
	/** Where the displays were in the last picture, in real pixels. */
	private final Map<HudModule, float[]> places = new IdentityHashMap<>();
	private final List<float[]> taken = new ArrayList<>();

	@Override
	public void render(GuiGraphics graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		Window window = client.getWindow();
		// The editor draws the displays itself; F3 needs the space.
		if (client.player != null && !(client.screen instanceof HudEditorScreen) && !Preview.isOn() && !client.getDebugOverlay().showDebugScreen()) {
			canvas.begin(graphics, 1);
			float units = UiScale.hud();
			canvas.save();
			canvas.scale(units, 0, 0);
			Modules.CUSTOM_FLAME.drawGlow(canvas, client, window.getWidth() / units, window.getHeight() / units);
			canvas.restore();
			for (Module module : Modules.overlays()) {
				if (module.isEnabled() || module instanceof ZoomModule) {
					drawOverlay(module, client, window.getWidth() / units, window.getHeight() / units, units, delta.getGameTimeDeltaPartialTick(false));
				}
			}
			// Messages of the game come in at the upper right; displays there move down for a moment.
			int toasts = ((ToastManagerAccessor) client.getToastManager()).nova$visible().size();
			toastRoom.glide(Math.min(toasts, 3) * 32 * window.getGuiScale(), Anim.NORMAL);
			taken.clear();
			for (HudModule module : Modules.hud()) {
				// Displays that somebody has moved stay; the others go around them.
				if (module.isEnabled() && module.takesRoom() && !module.isAtHome() && places.get(module) != null) {
					taken.add(places.get(module));
				}
			}
			for (HudModule module : Modules.hud()) {
				if (module.isEnabled()) {
					drawModule(module, client, window.getWidth(), window.getHeight());
				}
			}
			if (!(client.screen instanceof NovaScreen)) {
				float scale = UiScale.menu();
				canvas.save();
				canvas.scale(scale, 0, 0);
				Toasts.render(canvas, window.getWidth() / scale, window.getHeight() / scale);
				canvas.restore();
			}
			canvas.end();
		}
		NovaScreen.renderLeaving(graphics);
	}

	private void drawModule(HudModule module, Minecraft client, float screenWidth, float screenHeight) {
		long start = System.nanoTime();
		try {
			float width = module.width(client, false);
			Anim appear = presence.computeIfAbsent(module, key -> new Anim(0));
			if (width <= 0) {
				appear.set(0);
				places.remove(module);
				return;
			}
			float visible = Anim.easeOut(appear.to(1, Anim.NORMAL));
			float height = module.height(client, false);
			float scale = module.pixelsPerUnit();
			canvas.save();
			// The bars of bosses belong to the top edge; displays there make room.
			boolean above = module.relativeY() < 0.25 && Math.abs(module.relativeX() - 0.5) < 0.22;
			int bars = above ? ((BossHealthOverlayAccessor) client.gui.getBossOverlay()).nova$events().size() : 0;
			bossRoom.glide(Math.min(bars, 4) * 19 * client.getWindow().getGuiScale(), Anim.SLOW);
			float x = module.x(screenWidth, width * scale);
			boolean corner = module.relativeX() > 0.7 && module.relativeY() < 0.25;
			float y = module.y(screenHeight, height * scale) + (above ? bossRoom.get() : 0) + (corner ? toastRoom.get() : 0);
			boolean home = module.isAtHome() && module.takesRoom();
			float shift = home ? HudRoom.shift(taken, x, y, width * scale, height * scale, screenHeight, 5 * UiScale.hud(), module.relativeY() < 0.5) : 0;
			float[] place = {x, y + shift, width * scale, height * scale};
			if (home) {
				taken.add(place);
			}
			places.put(module, place);
			if (TabList.covers(place)) {
				canvas.restore();
				return;
			}
			Anim moving = shifts.computeIfAbsent(module, key -> new Anim(shift));
			if (visible < 0.2F) {
				moving.set(shift);
			}
			canvas.translate(Math.round(x), Math.round(y + moving.glide(shift, Anim.NORMAL)));
			canvas.scale(scale, 0, 0);
			if (visible < 1) {
				canvas.opacity(visible);
				canvas.scale(0.9F + 0.1F * visible, width / 2, height / 2);
			}
			module.draw(canvas, client, width, height, false);
			canvas.restore();
			CostMeter.draw(module, System.nanoTime() - start);
		} catch (RuntimeException exception) {
			// One broken display must not crash the game.
			NovaClient.LOGGER.error("Display {} failed, switching it off", module.id(), exception);
			module.setEnabled(false);
			canvas.begin(canvas.target(), 1);
		}
	}

	private void drawOverlay(Module module, Minecraft client, float width, float height, float units, float partialTick) {
		long start = System.nanoTime();
		try {
			canvas.save();
			canvas.scale(units, 0, 0);
			((ScreenOverlay) module).renderScreen(canvas, client, width, height, partialTick);
			canvas.restore();
			CostMeter.draw(module, System.nanoTime() - start);
		} catch (RuntimeException exception) {
			NovaClient.LOGGER.error("Overlay {} failed, switching it off", module.id(), exception);
			module.setEnabled(false);
			canvas.begin(canvas.target(), 1);
		}
	}
}
