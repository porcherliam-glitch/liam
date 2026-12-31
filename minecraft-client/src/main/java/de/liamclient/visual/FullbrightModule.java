package de.liamclient.visual;

import de.liamclient.module.Category;
import de.liamclient.module.Module;

/** Makes dark places bright. The lighting mixin does the work. */
public final class FullbrightModule extends Module {
	public static final float BRIGHTNESS = 16.0F;

	public FullbrightModule() {
		super("fullbright", "Fullbright", Category.VISUAL, "Macht Nacht und Höhlen hell.");
	}
}
