package de.novaclient.feature.hud;

import java.util.List;

import de.novaclient.Modules;
import de.novaclient.feature.bot.BotModule;
import de.novaclient.module.HudModule;
import de.novaclient.module.Module;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** Tells what the running bots are doing. */
public final class BotStatusModule extends HudModule {
	private static final float ROW = 34;

	public BotStatusModule() {
		super("bot_status", "Bot-Status", "Zeigt, was deine Bots gerade machen.", 0.5, 0.135, true);
	}

	private static List<BotModule> bots() {
		return Modules.bots().stream().filter(Module::isEnabled).toList();
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		float width = preview ? 210 : 0;
		for (BotModule bot : bots()) {
			width = Math.max(width, Math.max(UiFont.SEMIBOLD.width(bot.name(), 11.5F), UiFont.MEDIUM.width(bot.status(), 10.5F)) + 48);
		}
		return width;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return Math.max(1, bots().size()) * ROW + 4;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		plate(canvas, 0, 0, width, height, 10);
		List<BotModule> bots = bots();
		for (int i = 0; i < Math.max(preview ? 1 : 0, bots.size()); i++) {
			String name = bots.isEmpty() ? "Auto Ore Miner" : bots.get(i).name();
			String status = bots.isEmpty() ? "Gräbt zu Diamanterz (12 m)" : bots.get(i).status();
			float middle = i * ROW + ROW / 2 + 2;
			// A dot that breathes while the bot works
			float beat = 0.5F + 0.5F * Mth.sin(AnimationManager.time() * 4 + i);
			canvas.shadow(13, middle - 4, 8, 8, 4, 8, Colors.fade(ThemeManager.accent(0), 0.35F + 0.5F * beat));
			canvas.circle(17, middle, 4, ThemeManager.accent(0));
			canvas.textCentered(UiFont.SEMIBOLD, 11.5F, name, 32, middle - 7, ThemeManager.TEXT);
			canvas.textCentered(UiFont.MEDIUM, 10.5F, status, 32, middle + 7, ThemeManager.MUTED);
		}
	}
}
