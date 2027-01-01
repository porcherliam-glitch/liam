package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Armor and held item with their remaining durability. */
public final class ArmorModule extends HudModule {
	private static final EquipmentSlot[] SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
	};
	private static final float ROW = 24;
	private static final float COLUMN = 66;

	private final ModeSetting direction = mode("direction", "Anordnung", "Untereinander", "Nebeneinander");
	private final BoolSetting percent = bool("percent", "Haltbarkeit in Prozent", false);

	private final BoolSetting hand = bool("hand", "Auch das Item in der Hand", true);
	private final BoolSetting offhand = bool("offhand", "Auch die zweite Hand", false);
	private final BoolSetting number = bool("number", "Zahl zeigen", true);
	private final NumberSetting warn = number("warn", "Warnen unter (%)", 10, 0, 50, 5);
	private final Set<EquipmentSlot> warned = EnumSet.noneOf(EquipmentSlot.class);

	@Override
	public void onTick(Minecraft client) {
		for (EquipmentSlot slot : SLOTS) {
			ItemStack stack = client.player.getItemBySlot(slot);
			boolean weak = slot.isArmor() && stack.isDamageableItem() && (1 - stack.getDamageValue() / (double) stack.getMaxDamage()) * 100 < warn.get();
			if (weak && warned.add(slot)) {
				Toasts.error(name(), stack.getHoverName().getString() + " geht gleich kaputt");
			} else if (!weak) {
				warned.remove(slot);
			}
		}
	}

	public ArmorModule() {
		super("armor", "Rüstung", "Rüstung und Haltbarkeit.", 0.992, 0.8, true);
	}

	private boolean vertical() {
		return direction.is("Untereinander");
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		int count = items(client, preview).size();
		return count == 0 ? 0 : (vertical() ? 1 : count) * COLUMN + 4;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return (vertical() ? items(client, preview).size() : 1) * ROW + 6;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		plate(canvas, 0, 0, width, height, 9);
		List<ItemStack> items = items(client, preview);
		for (int i = 0; i < items.size(); i++) {
			ItemStack stack = items.get(i);
			float x = (vertical() ? 0 : i * COLUMN) + 32;
			float y = (vertical() ? i * ROW : 0) + 3 + ROW / 2;
			if (stack.isDamageableItem()) {
				int left = stack.getMaxDamage() - stack.getDamageValue();
				float share = (float) left / stack.getMaxDamage();
				String text = percent.on() ? Math.round(share * 100) + " %" : String.valueOf(left);
				float line = number.on() ? y + 6 : y - 1;
				if (number.on()) {
					canvas.textCentered(UiFont.SEMIBOLD, 11.5F, text, x, y - 2, ThemeManager.TEXT);
				}
				canvas.rect(x, line, 30, 2, 1, 0x30FFFFFF);
				canvas.rect(x, line, 30 * share, 2, 1, color(share));
			} else if (stack.getCount() > 1) {
				canvas.textCentered(UiFont.SEMIBOLD, 11.5F, "× " + stack.getCount(), x, y, ThemeManager.TEXT);
			}
		}
		// All items after all texts, so the drawing is split only once.
		for (int i = 0; i < items.size(); i++) {
			canvas.item(items.get(i), (vertical() ? 0 : i * COLUMN) + 7, (vertical() ? i * ROW : 0) + 5, 20, false);
		}
	}

	private List<ItemStack> items(Minecraft client, boolean preview) {
		List<ItemStack> result = new ArrayList<>(SLOTS.length);
		if (client.player != null) {
			for (EquipmentSlot slot : SLOTS) {
				ItemStack stack = client.player.getItemBySlot(slot);
				if (!stack.isEmpty() && (slot != EquipmentSlot.MAINHAND || hand.on()) && (slot != EquipmentSlot.OFFHAND || offhand.on())) {
					result.add(stack);
				}
			}
		}
		if (result.isEmpty() && preview) {
			result.add(new ItemStack(Items.IRON_HELMET));
			result.add(new ItemStack(Items.IRON_CHESTPLATE));
			result.add(new ItemStack(Items.IRON_LEGGINGS));
			result.add(new ItemStack(Items.IRON_BOOTS));
		}
		return result;
	}

	/** Green, over yellow, to red. */
	private static int color(float share) {
		return share > 0.5F ? Colors.mix(ThemeManager.WARNING, ThemeManager.SUCCESS, share * 2 - 1)
				: Colors.mix(ThemeManager.ERROR, ThemeManager.WARNING, share * 2);
	}
}
