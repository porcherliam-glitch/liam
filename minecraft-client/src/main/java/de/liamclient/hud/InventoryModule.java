package de.liamclient.hud;

import de.liamclient.gui.Draw;
import de.liamclient.module.HudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** The three inventory rows above the hotbar, visible while playing. */
public final class InventoryModule extends HudModule {
	private static final int CELL = 17;

	public InventoryModule() {
		super("inventory_hud", "Inventar-Anzeige", "Zeigt dein Inventar auf dem Bildschirm.", 0.3, 0.75);
	}

	@Override
	public int width(Minecraft client, boolean preview) {
		return 9 * CELL + 6;
	}

	@Override
	public int height(Minecraft client, boolean preview) {
		return 3 * CELL + 6;
	}

	@Override
	public void draw(GuiGraphics graphics, Minecraft client, int x, int y, boolean preview) {
		Draw.pill(graphics, x, y, width(client, preview), height(client, preview));
		if (client.player == null) {
			return;
		}
		for (int i = 0; i < 27; i++) {
			ItemStack stack = client.player.getInventory().getItem(9 + i);
			int slotX = x + 3 + i % 9 * CELL;
			int slotY = y + 3 + i / 9 * CELL;
			graphics.renderItem(stack, slotX, slotY);
			graphics.renderItemDecorations(client.font, stack, slotX, slotY);
		}
	}
}
