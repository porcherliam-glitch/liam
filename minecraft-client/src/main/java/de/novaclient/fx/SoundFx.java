package de.novaclient.fx;

import de.novaclient.NovaClient;
import de.novaclient.config.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

/** Plays the sounds of the client; all of them are made by {@code tools/sounds/build_sounds.py}. */
public final class SoundFx {
	private static long lastTick;

	private SoundFx() {
	}

	/** @param volume from 0 to 1 */
	public static void play(String name, float volume, float pitch) {
		if (volume <= 0) {
			return;
		}
		SoundEvent sound = SoundEvent.createVariableRangeEvent(NovaClient.id(name));
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
	}

	/** A sound of the menu, if the user wants them. */
	public static void menu(String name) {
		ClientSettings settings = ClientSettings.INSTANCE;
		if (settings.menuSounds()) {
			play("menu." + name, settings.menuVolume(), 1);
		}
	}

	/** The quiet clicks of a slider; never more than one every 45 milliseconds. */
	public static void menuTick() {
		long now = System.currentTimeMillis();
		if (now - lastTick > 45) {
			lastTick = now;
			menu("tick");
		}
	}
}
