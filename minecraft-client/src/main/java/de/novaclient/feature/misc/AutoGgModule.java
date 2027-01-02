package de.novaclient.feature.misc;

import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.RangeSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class AutoGgModule extends Module {
	private final TextSetting text = text("text", "Nachricht", "gg", "mehrere mit | trennen: gg | gut gespielt");
	private final TextSetting triggers = text("triggers", "Wenn das im Chat steht", "won the game, winner:, victory!, hat gewonnen, gewinner:", "won the game, hat gewonnen");
	private final RangeSetting delay = range("delay", "Warten (Sek.)", 0.5, 1.5, 0, 10, 0.5);
	private final NumberSetting pause = number("pause", "Höchstens alle (Sek.)", 10, 5, 120, 5);
	private final BoolSetting kills = bool("kills", "Auch nach jedem besiegten Spieler", false);
	private final TextSetting killText = text("kill_text", "Text dafür", "gg {name}", "{name} = Name des Gegners");
	private final BoolSetting party = bool("party", "Feuerwerk aus Konfetti, wenn die Runde vorbei ist", true);
	private String next;
	private long lastSent;
	private int wait = -1;

	public AutoGgModule() {
		super("auto_gg", "Auto GG", Category.MISC, "Schreibt \"gg\" oder einen von mehreren eigenen Texten nach einer Runde oder einem Sieg, mit Konfetti.");
		killText.showIf(kills::on);
	}

	/** Called for every server message. */
	public void onGameMessage(String message) {
		String lower = message.toLowerCase(Locale.ROOT);
		if (isEnabled() && wait < 0 && System.currentTimeMillis() - lastSent > pause.asInt() * 1000L
				&& Arrays.stream(triggers.get().toLowerCase(Locale.ROOT).split(",")).anyMatch(part -> !part.isBlank() && lower.contains(part.trim()))) {
			String[] texts = text.get().split("\\|");
			next = texts[ThreadLocalRandom.current().nextInt(texts.length)].trim();
			celebrate();
			wait = (int) (delay.random() * 20);
			lastSent = System.currentTimeMillis();
		}
	}

	/** Called when somebody you hit has died. */
	public void onKill(LivingEntity target) {
		if (isEnabled() && kills.on() && target instanceof Player player && player.getId() >= 0 && wait < 0 && System.currentTimeMillis() - lastSent > pause.asInt() * 1000L) {
			next = killText.get().replace("{name}", player.getGameProfile().name()).trim();
			wait = (int) (delay.random() * 20);
			lastSent = System.currentTimeMillis();
		}
	}

	private void celebrate() {
		Minecraft client = Minecraft.getInstance();
		if (!party.on() || client.player == null) {
			return;
		}
		Vec3 at = client.player.position();
		for (int i = 0; i < 5; i++) {
			double angle = i * Math.PI * 2 / 5;
			int tint = Colors.fromHsv(i / 5F, 0.65F, 1, 1);
			new Particles.Kind(Model3d.CUBE).size(0.07F, 0.6F).life(70).gravity(0.012F).drag(0.95F).spin(0.25F).sway(0.01F).color(tint, Colors.mix(tint, 0xFFFFFFFF, 0.5F))
					.fountain(at.x + Math.cos(angle) * 2.4, at.y + 0.2, at.z + Math.sin(angle) * 2.4, 26, 0.5);
		}
		SoundFx.play("kills.level", 0.5F, 1);
	}

	@Override
	public void onTick(Minecraft client) {
		if (wait >= 0 && wait-- == 0 && next != null && !next.isBlank()) {
			client.getConnection().sendChat(next);
		}
	}
}
