package de.novaclient.feature.hud;

import de.novaclient.module.HudModule;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** The three inventory rows above the hotbar, visible while playing. */
public final class InventoryModule extends HudModule {
	private static final float CELL = 24;

	public InventoryModule() {
		super("inventory_hud", "Inventar", "Zeigt dein Inventar auf dem Bildschirm.", 0.008, 0.985, false);
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return 9 * CELL + 10;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return 3 * CELL + 10;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		plate(canvas, 0, 0, width, height, 10);
		for (int i = 0; i < 27; i++) {
			canvas.rect(5 + i % 9 * CELL + 1, 5 + i / 9 * CELL + 1, CELL - 2, CELL - 2, 5, ThemeManager.SURFACE);
		}
		if (client.player != null) {
			for (int i = 0; i < 27; i++) {
				canvas.item(client.player.getInventory().getItem(9 + i), 5 + i % 9 * CELL + 3, 5 + i / 9 * CELL + 3, CELL - 6, true);
			}
		}
	}
}
