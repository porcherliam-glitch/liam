package de.novaclient.fx;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

/** Sends every sound through an equalizer as well that only lets low tones pass. Runs on the sound thread. */
public final class Bass {
	private static long context;
	private static int effect;
	private static int slot;
	private static boolean broken;
	private static float current = -1;

	private Bass() {
	}

	/** Called whenever a sound starts. */
	public static void apply(int source) {
		if (broken || !Modules.BASS_BOOSTER.isEnabled() && slot == 0) {
			return;
		}
		try {
			if (!prepare()) {
				return;
			}
			boolean on = Modules.BASS_BOOSTER.isEnabled();
			float gain = Modules.BASS_BOOSTER.gain();
			float sum = gain + Modules.BASS_BOOSTER.border() * 100 + Modules.BASS_BOOSTER.middle() * 1.0E5F + Modules.BASS_BOOSTER.high() * 1.0E6F;
			if (on && sum != current) {
				current = sum;
				EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_LOW_GAIN, gain);
				EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_LOW_CUTOFF, Modules.BASS_BOOSTER.border());
				EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_MID1_GAIN, Modules.BASS_BOOSTER.middle());
				EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_MID2_GAIN, Modules.BASS_BOOSTER.middle());
				EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_HIGH_GAIN, Modules.BASS_BOOSTER.high());
				EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_EFFECT, effect);
			}
			AL11.alSource3i(source, EXTEfx.AL_AUXILIARY_SEND_FILTER, on ? slot : EXTEfx.AL_EFFECTSLOT_NULL, 0, EXTEfx.AL_FILTER_NULL);
			check();
		} catch (RuntimeException exception) {
			broken = true;
			NovaClient.LOGGER.warn("The bass booster does not work with this sound card", exception);
		}
	}

	/** True if the equalizer exists, for the test. */
	public static boolean isReady() {
		return slot != 0 && !broken;
	}

	private static boolean prepare() {
		long now = ALC10.alcGetCurrentContext();
		if (now == 0) {
			return false;
		}
		if (now == context && slot != 0) {
			return true;
		}
		if (!ALC10.alcIsExtensionPresent(ALC10.alcGetContextsDevice(now), "ALC_EXT_EFX")) {
			throw new IllegalStateException("No effects");
		}
		context = now;
		current = -1;
		AL10.alGetError();
		effect = EXTEfx.alGenEffects();
		EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_EQUALIZER);
		EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_LOW_CUTOFF, 180);
		// Middle and high tones already come directly.
		EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_MID1_GAIN, EXTEfx.AL_EQUALIZER_MIN_MID1_GAIN);
		EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_MID2_GAIN, EXTEfx.AL_EQUALIZER_MIN_MID2_GAIN);
		EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_HIGH_GAIN, EXTEfx.AL_EQUALIZER_MIN_HIGH_GAIN);
		slot = EXTEfx.alGenAuxiliaryEffectSlots();
		check();
		return true;
	}

	private static void check() {
		int error = AL10.alGetError();
		if (error != AL10.AL_NO_ERROR) {
			throw new IllegalStateException("OpenAL error " + error);
		}
	}
}
