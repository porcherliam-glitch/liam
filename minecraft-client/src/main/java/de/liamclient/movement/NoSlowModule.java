package de.liamclient.movement;

import de.liamclient.module.Category;
import de.liamclient.module.Module;

/** The player mixin does the work. */
public final class NoSlowModule extends Module {
	public NoSlowModule() {
		super("no_slow", "NoSlow", Category.MOVEMENT, "Beim Essen oder Bogenspannen nicht langsamer.");
	}
}
