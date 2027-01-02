package de.novaclient.feature.misc;

import java.util.Arrays;
import java.util.stream.Stream;

import de.novaclient.fx.Combat;
import de.novaclient.fx.MusicPlayer;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Plays music while you play. */
public final class MusicModule extends Module implements WorldEffect {
	private static final String ALL = "Alle nacheinander";

	private final ModeSetting song = mode("song", "Lied", songs());
	private final ModeSetting source = mode("source", "Welche Musik", "Alles", "Nur die Lieder von NOVA", "Nur deine eigenen");
	private final NumberSetting volume = number("volume", "Lautstärke (%)", 60, 5, 100, 5);
	private final BoolSetting shuffle = bool("shuffle", "Zufällige Reihenfolge", false);
	private final BoolSetting message = bool("message", "Titel anzeigen", true);
	private final NumberSetting fade = number("fade", "Weich überblenden (Sek.)", 1.5, 0, 6, 0.5);
	private final NumberSetting calm = number("calm", "Im Kampf leiser (%)", 0, 0, 90, 5);
	private final ModeSetting show = mode("show", "Optik im Takt", "Equalizer-Ring und Wellen", "Nur Equalizer-Ring", "Nur Wellen", "Aus");
	private final NumberSetting tempo = number("tempo", "Takt deiner eigenen Lieder (BPM)", 120, 0, 220, 1);
	private final ThemedColor color = themedColor();
	private float softer = 1;
	private final BoolSetting quiet = bool("quiet", "Musik des Spiels dabei aus", true);
	private String chosen;

	public MusicModule() {
		super("music", "Music Player", Category.MISC, "Spielt sechs eigene Lieder von NOVA und deine eigenen (.ogg) mit Songtext (.lrc), weichen Übergängen und Licht im Takt.");
		action("next", "Nächstes Lied", () -> play(1));
		action("previous", "Voriges Lied", () -> play(-1));
		action("folder", "Ordner für eigene Lieder öffnen", () -> {
			MusicPlayer.scan();
			Util.getPlatform().openPath(MusicPlayer.folder());
		});
		source.showIf(() -> song.index() == 0);
		shuffle.showIf(() -> song.index() == 0);
	}

	private static String[] songs() {
		return Stream.concat(Stream.of(ALL), Arrays.stream(MusicPlayer.Included.values()).map(MusicPlayer.Included::title)).toArray(String[]::new);
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	private float loudness() {
		return volume.asFloat() / 100 * softer;
	}

	private void play(int step) {
		if (!isEnabled()) {
			setEnabled(true);
			return;
		}
		// The arrows leave the single song and go through the list again.
		song.reset();
		chosen = song.get();
		MusicPlayer.source(source.index());
		if (MusicPlayer.play(step, loudness())) {
			tell();
		}
	}

	private void tell() {
		if (message.on()) {
			Toasts.success(name(), MusicPlayer.title());
		}
	}

	@Override
	protected void onEnable(Minecraft client) {
		chosen = null;
	}

	@Override
	public void onTick(Minecraft client) {
		float wanted = Combat.target() == null ? 1 : 1 - calm.asFloat() / 100;
		softer += (wanted - softer) * 0.08F;
		MusicPlayer.set(loudness(), fade.asFloat(), tempo.asInt());
		MusicPlayer.source(song.index() > 0 ? 1 : source.index());
		if (!song.get().equals(chosen)) {
			chosen = song.get();
			if (song.index() > 0) {
				MusicPlayer.play(chosen, loudness());
				tell();
			}
		}
		if (!MusicPlayer.isPlaying()) {
			if (!(shuffle.on() && song.index() == 0 ? MusicPlayer.scan() > 0 && MusicPlayer.shuffle(loudness()) : MusicPlayer.play(0, loudness()))) {
				Toasts.error(name(), "Lege Lieder als .ogg in den Ordner config/novaclient/music");
				setEnabled(false);
				return;
			}
			tell();
		} else if (MusicPlayer.isOver()) {
			if (song.index() > 0) {
				MusicPlayer.play(0, loudness());
			} else {
				boolean other = shuffle.on() ? MusicPlayer.shuffle(loudness()) : MusicPlayer.play(1, loudness());
				if (other) {
					tell();
				}
			}
		}
		if (quiet.on()) {
			client.getMusicManager().stopPlaying();
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		MusicPlayer.stop();
	}

	/** Something like the height of one tone at this moment: every beat gives all of them new values that fall again. */
	private static float level(int band, float beats) {
		float half = beats * 2;
		int step = (int) half;
		double random = Math.sin(step * 12.9898 + band * 78.233) * 43758.5453;
		float height = (float) (random - Math.floor(random));
		// Low tones are strong on the beat, high ones in between
		float weight = band % 8 < 3 ? step % 2 == 0 ? 1 : 0.45F : 0.75F;
		return height * weight * (1 - half % 1 * 0.75F);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float beats = MusicPlayer.beats();
		if (show.index() == 3 || beats < 0 || client.options.getCameraType().isFirstPerson() && client.player.getViewXRot(partialTick) < -40) {
			return;
		}
		Vec3 feet = client.player.getPosition(partialTick);
		float pulse = MusicPlayer.pulse();
		if (show.index() != 1) {
			for (int i = 0; i < 3; i++) {
				float age = beats - (float) Math.floor(beats) + i;
				float share = age / 3;
				boolean strong = ((int) beats - i) % 4 == 0;
				canvas.ground(Shape.SHOCKWAVE, feet.x, feet.y + 0.04, feet.z, strong ? 5.5F : 3.6F, 0, Colors.fade(i % 2 == 0 ? color.argb() : ThemeManager.secondary(), (1 - share) * (strong ? 0.75F : 0.45F)), 1, share, 0.05F, 0);
			}
		}
		if (show.index() != 2) {
			int bars = 36;
			for (int i = 0; i < bars; i++) {
				double angle = i * Math.PI * 2 / bars + AnimationManager.time() * 0.25;
				float high = 0.10F + 0.95F * level(i, beats);
				Vec3 foot = new Vec3(feet.x + Math.cos(angle) * 1.35, feet.y + 0.03, feet.z + Math.sin(angle) * 1.35);
				int tint = Colors.mix(color.argb(), ThemeManager.secondary(), 0.5F + 0.5F * (float) Math.sin(angle * 2));
				// Small solid bars that keep their color, with a soft light around them
				canvas.ribbon(foot, foot.add(0, high, 0), 0.15F, 0.12F, Colors.fade(tint, 0.30F), Colors.fade(tint, 0.06F), 1);
				canvas.box(new AABB(foot.x - 0.045, foot.y, foot.z - 0.045, foot.x + 0.045, foot.y + high, foot.z + 0.045), tint, 0.75F, 0.008F);
			}
			canvas.ground(Shape.RING, feet.x, feet.y + 0.03, feet.z, 1.46F, 0, Colors.fade(color.argb(), 0.35F + 0.45F * pulse), 1, 0.93F, 0.025F, 0);
		}
	}
}
