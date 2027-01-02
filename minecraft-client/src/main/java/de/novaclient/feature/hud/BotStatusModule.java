package de.novaclient.feature.hud;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import de.novaclient.Modules;
import de.novaclient.feature.bot.BotModule;
import de.novaclient.module.HudModule;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.input.KeyState;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.ModuleIcons;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** Tells what the running bots are doing. */
public final class BotStatusModule extends HudModule {
	private static final float ROW = 38;
	private final BoolSetting time = bool("time", "Zeigen, wie lange der Bot schon läuft", true);
	private final BoolSetting stop = bool("stop", "Hinweis, wie man ihn anhält", true);
	private final Map<BotModule, Float> started = new IdentityHashMap<>();
	private final Anim wide = new Anim(0);

	public BotStatusModule() {
		super("bot_status", "Bot-Status", "Zeigt, was deine Bots gerade machen und wie lange schon.", 0.5, 0.135, true);
	}

	private List<BotModule> bots() {
		List<BotModule> bots = Modules.bots().stream().filter(Module::isEnabled).toList();
		started.keySet().retainAll(bots);
		bots.forEach(bot -> started.putIfAbsent(bot, AnimationManager.time()));
		return bots;
	}

	private String hint(BotModule bot) {
		return stop.on() && bot.key() != NO_KEY ? "Aus mit " + KeyState.name(bot.key()) : "";
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		List<BotModule> bots = bots();
		if (bots.isEmpty() && !preview) {
			wide.set(0);
			return 0;
		}
		float width = 220;
		for (BotModule bot : bots) {
			width = Math.max(width, Math.max(UiFont.SEMIBOLD.width(bot.name(), 12) + 60, UiFont.MEDIUM.width(bot.status(), 10.5F) + UiFont.MEDIUM.width(hint(bot), 9)) + 62);
		}
		if (wide.get() == 0) {
			wide.set(width);
		}
		return wide.glide(width, Anim.NORMAL);
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return Math.max(1, bots().size()) * ROW + 4;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		plate(canvas, 0, 0, width, height, 13);
		List<BotModule> bots = bots();
		for (int i = 0; i < Math.max(preview ? 1 : 0, bots.size()); i++) {
			BotModule bot = bots.isEmpty() ? null : bots.get(i);
			float middle = i * ROW + ROW / 2 + 2;
			// A ring that turns while the bot works
			float turn = AnimationManager.time() * 0.7F + i * 0.2F;
			canvas.shadow(12, middle - 9, 18, 18, 9, 11, Colors.fade(ThemeManager.accent(0), 0.3F));
			canvas.arc(21, middle, 13, 2, 0, 1, 0x1EFFFFFF, 0x1EFFFFFF);
			float share = bot == null ? 0.64F : bot.progress();
			if (share >= 0) {
				canvas.arc(21, middle, 13, 2, 0, Math.max(0.02F, share), ThemeManager.accent(0), ThemeManager.accent(1));
				canvas.arc(21, middle, 13, 2, turn, 0.05F, 0xA0FFFFFF, 0x30FFFFFF);
			} else {
				canvas.arc(21, middle, 13, 2, turn, 0.32F, ThemeManager.accent(0), ThemeManager.accent(1));
			}
			canvas.icon(bot == null ? "pickaxe" : ModuleIcons.of(bot), 21, middle, 14, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.4F));
			canvas.textCentered(UiFont.SEMIBOLD, 12, bot == null ? "Auto Ore Miner" : bot.name(), 43, middle - 7, ThemeManager.TEXT);
			canvas.textCentered(UiFont.MEDIUM, 10.5F, bot == null ? "Gräbt zu Diamanterz (12 m)" : bot.status(), 43, middle + 7, 0xFFA9ACBF);
			if (time.on()) {
				int seconds = bot == null ? 754 : Math.round(AnimationManager.time() - started.getOrDefault(bot, AnimationManager.time()));
				canvas.textRight(UiFont.SEMIBOLD, 10.5F, seconds >= 3600 ? String.format("%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60) : String.format("%d:%02d", seconds / 60, seconds % 60), width - 12, middle - 7,
						Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.45F));
			}
			if (bot != null && !hint(bot).isEmpty()) {
				canvas.textRight(UiFont.MEDIUM, 9, hint(bot), width - 12, middle + 7, ThemeManager.FAINT);
			}
			if (i > 0) {
				canvas.rect(12, i * ROW + 2, width - 24, 0.8F, 0, 0x14FFFFFF);
			}
		}
	}
}
