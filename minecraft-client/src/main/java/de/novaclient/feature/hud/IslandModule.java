package de.novaclient.feature.hud;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import de.novaclient.fx.MusicPlayer;
import de.novaclient.module.HudModule;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** A little island at the top: the song with its text, or what just happened. */
public final class IslandModule extends HudModule {
	public IslandModule() {
		super("island", "Island Lyrics", "Insel oben in der Mitte mit Lied, Songtext und Uhrzeit.", 0.5, 0.11, false);
	}

	private static String title(boolean preview) {
		return MusicPlayer.isPlaying() ? MusicPlayer.title() : preview ? "Mein Lied" : "";
	}

	private static String line(boolean preview) {
		return MusicPlayer.isPlaying() ? MusicPlayer.line() : preview ? "Hier steht der Songtext" : "";
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		float text = Math.max(UiFont.SEMIBOLD.width(title(preview), 11), UiFont.SEMIBOLD.width(line(preview), 13));
		return Math.max(150, text + 76);
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return line(preview).isEmpty() ? 28 : 44;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float boxWidth, float height, boolean preview) {
		canvas.shadow(4, 5, boxWidth - 8, height - 4, height / 2, 16, 0x90000000);
		canvas.rect(0, 0, boxWidth, height, Math.min(height / 2, 18), 0xF2060609);
		canvas.outlineGradient(0, 0, boxWidth, height, Math.min(height / 2, 18), canvas.hairline(), Colors.fade(ThemeManager.accent(0), 0.6F), Colors.fade(ThemeManager.accent(1), 0.3F));
		float time = AnimationManager.time();
		boolean music = MusicPlayer.isPlaying() || preview;
		// Small bars that dance to the music
		for (int i = 0; i < 4; i++) {
			float size = music ? 4 + 9 * Math.abs(Mth.sin(time * (3.1F + i * 0.9F) + i * 1.7F)) : 3;
			canvas.gradientY(15 + i * 5, height / 2 - size / 2, 3, size, 1.5F, ThemeManager.accent(0), ThemeManager.accent(1));
		}
		String title = title(preview);
		String line = line(preview);
		float middle = boxWidth / 2 + 8;
		if (title.isEmpty()) {
			canvas.textMiddle(UiFont.SEMIBOLD, 12, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), middle, height / 2, ThemeManager.TEXT);
		} else if (line.isEmpty()) {
			canvas.textMiddle(UiFont.SEMIBOLD, 12, title, middle, height / 2, ThemeManager.TEXT);
		} else {
			float fresh = preview ? 1 : Math.min(1, MusicPlayer.lineAge() * 4);
			canvas.textMiddle(UiFont.MEDIUM, 9.5F, title, middle, 13, ThemeManager.MUTED);
			canvas.textMiddle(UiFont.SEMIBOLD, 13, line, middle, 29 + 4 * (1 - fresh), Colors.fade(Colors.mix(ThemeManager.accent(0.3F), 0xFFFFFFFF, 0.55F), fresh));
		}
	}
}
