package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.module.HudModule;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** How many totems, crystals, apples and pearls are left. */
public final class SupplyModule extends HudModule {
	private static final Item[] ITEMS = {Items.TOTEM_OF_UNDYING, Items.END_CRYSTAL, Items.ENCHANTED_GOLDEN_APPLE, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.EXPERIENCE_BOTTLE, Items.ARROW};
	private static final float CELL = 46;

	public SupplyModule() {
		super("supply", "Totem Counter", "Zählt Totems, Kristalle, Äpfel, Perlen und Pfeile.", 0.5, 0.70, false);
	}

	private static List<ItemStack> items(Minecraft client, boolean preview) {
		List<ItemStack> result = new ArrayList<>();
		if (client.player != null) {
			for (Item item : ITEMS) {
				int count = Hotbar.count(client, item);
				if (count > 0) {
					result.add(new ItemStack(item, Math.min(99, count)));
				}
			}
		}
		if (result.isEmpty() && preview) {
			result.add(new ItemStack(Items.TOTEM_OF_UNDYING, 4));
			result.add(new ItemStack(Items.ENDER_PEARL, 12));
		}
		return result;
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		int count = items(client, preview).size();
		return count == 0 ? 0 : count * CELL + 8;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return 30;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		plate(canvas, 0, 0, width, height, 9);
		List<ItemStack> items = items(client, preview);
		for (int i = 0; i < items.size(); i++) {
			canvas.textCentered(UiFont.SEMIBOLD, 12, String.valueOf(items.get(i).getCount()), i * CELL + 31, height / 2, ThemeManager.TEXT);
		}
		for (int i = 0; i < items.size(); i++) {
			canvas.item(items.get(i), i * CELL + 8, 5, 20, false);
		}
	}
}
