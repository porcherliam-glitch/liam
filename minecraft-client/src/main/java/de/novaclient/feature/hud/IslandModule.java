package de.novaclient.feature.hud;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import de.novaclient.fx.Combat;
import de.novaclient.fx.MusicPlayer;
import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** A little island at the top: the song with its text, a fight, an effect that ends, or the time. */
public final class IslandModule extends HudModule {
	private record Content(String icon, String title, String line, int color, float share) {
	}

	private final BoolSetting fights = bool("fights", "Gegner im Kampf zeigen", true);
	private final BoolSetting effects = bool("effects", "Zeigen, wenn ein Effekt endet", true);
	private final BoolSetting numbers = bool("numbers", "Sonst Uhrzeit, FPS und Ping", true);
	private final Anim wide = new Anim(0);
	private final Anim high = new Anim(30);
	private final Anim change = new Anim(1);
	private String shownKey = "";
	private Content content;
	private long updated = -1;

	public IslandModule() {
		super("island", "Island Lyrics", "Insel oben in der Mitte: Lied mit Songtext, Gegner, endende Effekte oder Uhrzeit. Sie wächst und schrumpft weich.", 0.5, 0.11, false);
	}

	private Content find(Minecraft client, boolean preview) {
		if (MusicPlayer.isPlaying()) {
			return new Content("music", MusicPlayer.title(), MusicPlayer.line(), ThemeManager.accent(0), -1);
		}
		if (preview) {
			return new Content("music", "Mein Lied", "Hier steht der Songtext", ThemeManager.accent(0), -1);
		}
		if (client.player != null) {
			Entity target = Combat.target();
			if (fights.on() && target instanceof LivingEntity living && living.isAlive()) {
				return new Content("swords", living.getName().getString(), Math.round(living.getHealth() * 10) / 10F + " Leben", ThemeManager.ERROR, living.getHealth() / Math.max(1, living.getMaxHealth()));
			}
			if (effects.on()) {
				for (MobEffectInstance effect : client.player.getActiveEffects()) {
					if (!effect.isInfiniteDuration() && effect.getDuration() < 200) {
						return new Content("flask-round", I18n.get(effect.getDescriptionId()), "endet in " + (effect.getDuration() / 20 + 1) + " s", 0xFF000000 | effect.getEffect().value().getColor(), effect.getDuration() / 200F);
					}
				}
			}
		}
		String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
		return new Content("clock-3", numbers.on() ? time + "   ·   " + client.getFps() + " FPS   ·   " + ServerInfoModule.ping(client) + " ms" : time, "", ThemeManager.accent(0), -1);
	}

	private void update(Minecraft client, boolean preview) {
		if (updated == AnimationManager.frame()) {
			return;
		}
		updated = AnimationManager.frame();
		content = find(client, preview);
		String key = content.icon + (content.icon.equals("clock-3") ? "" : content.title);
		if (!key.equals(shownKey)) {
			shownKey = key;
			change.set(0);
		}
		change.to(1, 9);
		float text = Math.max(UiFont.SEMIBOLD.width(content.title, content.line.isEmpty() ? 12 : 10), UiFont.SEMIBOLD.width(content.line, 13));
		float target = Math.max(120, text + 74);
		if (wide.get() == 0) {
			wide.set(target);
		}
		wide.glide(target, 10);
		high.glide(content.line.isEmpty() ? 30 : 48, 10);
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		update(client, preview);
		return wide.get();
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		update(client, preview);
		return high.get();
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float boxWidth, float height, boolean preview) {
		float radius = Math.min(height / 2, 20);
		canvas.shadow(4, 6, boxWidth - 8, height - 4, radius, 16, 0x90000000);
		canvas.shadow(10, 4, boxWidth - 20, height - 6, radius, 14, Colors.fade(content.color, 0.30F));
		canvas.rect(0, 0, boxWidth, height, radius, 0xF4060609);
		canvas.spot(0, 0, boxWidth, height, radius, 0, 20, height / 2, 90, Colors.fade(content.color, 0.28F));
		canvas.outlineGradient(0, 0, boxWidth, height, radius, canvas.hairline(), Colors.fade(content.color, 0.7F), 0x22FFFFFF);
		float time = AnimationManager.time();
		float fresh = Anim.easeOut(change.get());
		boolean music = content.icon.equals("music");
		if (music) {
			// Small bars that dance to the music
			for (int i = 0; i < 5; i++) {
				float size = 4 + (height > 40 ? 14 : 9) * Math.abs(Mth.sin(time * (3.1F + i * 0.9F) + i * 1.7F));
				canvas.gradientY(14 + i * 4.6F, height / 2 - size / 2, 2.8F, size, 1.4F, ThemeManager.accent(0), ThemeManager.accent(1));
			}
		} else if (content.share >= 0) {
			canvas.arc(25, height / 2, 15, 2.6F, 0, 1, 0x24FFFFFF, 0x24FFFFFF);
			canvas.arc(25, height / 2, 15, 2.6F, 0, Mth.clamp(content.share, 0, 1), Colors.mix(content.color, 0xFFFFFFFF, 0.25F), content.color);
			canvas.icon(content.icon, 25, height / 2, 15, 0xFFFFFFFF);
		} else {
			canvas.icon(content.icon, 20, height / 2, 15, Colors.mix(content.color, 0xFFFFFFFF, 0.35F));
		}
		float middle = boxWidth / 2 + (content.share >= 0 ? 17 : music ? 15 : 10);
		canvas.save();
		canvas.opacity(fresh);
		canvas.translate(0, (1 - fresh) * 6);
		if (content.line.isEmpty()) {
			canvas.textMiddle(UiFont.SEMIBOLD, 12, content.title, middle, height / 2, ThemeManager.TEXT);
		} else {
			float line = preview || !music ? 1 : Math.min(1, MusicPlayer.lineAge() * 4);
			canvas.textMiddle(UiFont.SEMIBOLD, 10, content.title, middle, 15, 0xFFA9ACBF);
			canvas.textMiddle(UiFont.SEMIBOLD, 13, content.line, middle, 32 + 4 * (1 - line), Colors.fade(Colors.mix(content.color, 0xFFFFFFFF, 0.6F), line));
		}
		canvas.restore();
	}
}
