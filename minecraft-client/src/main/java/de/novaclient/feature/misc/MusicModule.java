package de.novaclient.feature.misc;

import java.util.Arrays;
import java.util.stream.Stream;

import de.novaclient.fx.MusicPlayer;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/** Plays music while you play. */
public final class MusicModule extends Module {
	private static final String ALL = "Alle nacheinander";

	private final ModeSetting song = mode("song", "Lied", songs());
	private final ModeSetting source = mode("source", "Welche Musik", "Alles", "Nur die Lieder von NOVA", "Nur deine eigenen");
	private final NumberSetting volume = number("volume", "Lautstärke (%)", 60, 5, 100, 5);
	private final BoolSetting shuffle = bool("shuffle", "Zufällige Reihenfolge", false);
	private final BoolSetting message = bool("message", "Titel anzeigen", true);
	private final BoolSetting quiet = bool("quiet", "Musik des Spiels dabei aus", true);
	private String chosen;

	public MusicModule() {
		super("music", "Music Player", Category.MISC, "Spielt sechs eigene Lieder von NOVA und deine eigenen (.ogg) mit Songtext (.lrc).");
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
		return volume.asFloat() / 100;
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
}
