package de.liamclient.movement;

import de.liamclient.module.Category;
import de.liamclient.module.Module;

/** The input mixin does the work. */
public final class InventoryMoveModule extends Module {
	public InventoryMoveModule() {
		super("inventory_move", "InventoryMove", Category.MOVEMENT, "Laufen, während Inventar oder Kiste offen ist.");
	}
}
