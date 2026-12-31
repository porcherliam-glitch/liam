package de.liamclient.hud;

import java.util.ArrayList;
import java.util.List;

import de.liamclient.module.HudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Armor and held item with their remaining durability. */
public final class ArmorModule extends HudModule {
	private static final EquipmentSlot[] SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
	};
	private static final int ROW = 18;
	private static final int WIDTH = 46;

	public ArmorModule() {
		super("armor", "Rüstung und Haltbarkeit", true, 0.99, 0.75);
	}

	@Override
	public int width(Minecraft client, boolean preview) {
		return items(client, preview).isEmpty() ? 0 : WIDTH;
	}

	@Override
	public int height(Minecraft client, boolean preview) {
		return items(client, preview).size() * ROW;
	}

	@Override
	public void draw(GuiGraphics graphics, Minecraft client, int x, int y, boolean preview) {
		int rowY = y;
		for (ItemStack stack : items(client, preview)) {
			graphics.renderItem(stack, x + 1, rowY + 1);
			if (stack.isDamageableItem()) {
				int left = stack.getMaxDamage() - stack.getDamageValue();
				graphics.drawString(client.font, String.valueOf(left), x + 20, rowY + 5, color(left, stack.getMaxDamage()));
			} else if (stack.getCount() > 1) {
				graphics.drawString(client.font, "x" + stack.getCount(), x + 20, rowY + 5, TEXT);
			}
			rowY += ROW;
		}
	}

	private static List<ItemStack> items(Minecraft client, boolean preview) {
		List<ItemStack> result = new ArrayList<>(SLOTS.length);
		if (client.player != null) {
			for (EquipmentSlot slot : SLOTS) {
				ItemStack stack = client.player.getItemBySlot(slot);
				if (!stack.isEmpty()) {
					result.add(stack);
				}
			}
		}
		if (result.isEmpty() && preview) {
			result.add(new ItemStack(Items.IRON_HELMET));
			result.add(new ItemStack(Items.IRON_CHESTPLATE));
		}
		return result;
	}

	private static int color(int left, int max) {
		double share = (double) left / max;
		if (share > 0.5) {
			return 0xFF55FF55;
		}
		return share > 0.2 ? 0xFFFFFF55 : 0xFFFF5555;
	}
}
