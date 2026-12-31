package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;

/** Makes dark places bright. The lighting mixin does the work. */
public final class FullbrightModule extends Module {
	public static final float BRIGHTNESS = 16.0F;

	public FullbrightModule() {
		super("fullbright", "Fullbright", Category.RENDER, "Macht Nacht und Höhlen hell.");
	}
}
