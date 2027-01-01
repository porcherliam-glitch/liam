package de.novaclient.feature.misc;

import de.novaclient.fx.MusicPlayer;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/** Plays your own songs while you play. */
public final class MusicModule extends Module {
	private final NumberSetting volume = number("volume", "Lautstärke (%)", 60, 5, 100, 5);
	private final BoolSetting quiet = bool("quiet", "Musik des Spiels dabei aus", true);

	public MusicModule() {
		super("music", "Music Player", Category.MISC, "Spielt deine eigenen Lieder (.ogg) mit Songtext (.lrc).");
		action("folder", "Ordner für Lieder öffnen", () -> {
			MusicPlayer.scan();
			Util.getPlatform().openPath(MusicPlayer.folder());
		});
		action("next", "Nächstes Lied", () -> play(1));
		action("previous", "Voriges Lied", () -> play(-1));
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	private void play(int step) {
		if (!isEnabled()) {
			setEnabled(true);
		} else if (MusicPlayer.play(step, volume.asFloat() / 100)) {
			Toasts.success(name(), MusicPlayer.title());
		}
	}

	@Override
	public void onTick(Minecraft client) {
		if (!MusicPlayer.isPlaying()) {
			if (!MusicPlayer.play(0, volume.asFloat() / 100)) {
				Toasts.error(name(), "Lege Lieder als .ogg in den Ordner config/novaclient/music");
				setEnabled(false);
				return;
			}
			Toasts.success(name(), MusicPlayer.title());
		} else if (MusicPlayer.isOver()) {
			MusicPlayer.play(1, volume.asFloat() / 100);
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
