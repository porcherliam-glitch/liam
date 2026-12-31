package de.liamclient.feature;

import de.liamclient.module.Module;

/** Makes dark places bright. The lighting mixin does the work. */
public final class FullbrightModule extends Module {
	public static final float BRIGHTNESS = 16.0F;

	public FullbrightModule() {
		super("fullbright", "Helle Nacht (Fullbright)", false);
	}
}
