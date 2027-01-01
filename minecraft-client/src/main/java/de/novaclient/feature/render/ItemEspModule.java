package de.novaclient.feature.render;

import java.util.Arrays;
import java.util.Locale;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec3;

public final class ItemEspModule extends Module implements WorldEffect {
	private final ColorSetting color = color("color", "Farbe", 0xFFFFFFFF, false);
	private final BoolSetting rarity = bool("rarity", "Farbe nach Seltenheit", true);
	private final BoolSetting names = bool("names", "Name und Anzahl zeigen", true);
	private final NumberSetting range = number("range", "Namen bis (Blöcke)", 32, 4, 96, 4);
	private final ModeSetting filter = mode("filter", "Welche Items", "Alle", "Nur wertvolle", "Nur diese");
	private final TextSetting items = text("items", "Items", "", "zum Beispiel diamond, totem");

	public ItemEspModule() {
		super("item_esp", "ItemESP", Category.RENDER, "Umrisse und Namen von liegenden Gegenständen.");
		range.showIf(names::on);
		items.showIf(() -> filter.index() == 2);
	}

	/** Should this one glow? */
	public boolean shows(ItemEntity item) {
		if (filter.index() == 0) {
			return true;
		}
		ItemStack stack = item.getItem();
		String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		if (filter.index() == 1) {
			return stack.getRarity() != Rarity.COMMON || stack.isEnchanted() || name.contains("diamond") || name.contains("netherite") || name.contains("emerald") || name.contains("shulker");
		}
		return Arrays.stream(items.get().toLowerCase(Locale.ROOT).split(",")).anyMatch(part -> !part.isBlank() && name.contains(part.trim()));
	}

	/** Outline color without alpha. */
	public int color(ItemEntity item) {
		return tint(item.getItem()) & 0xFFFFFF;
	}

	private int tint(ItemStack stack) {
		Integer special = stack.getRarity().color().getColor();
		return rarity.on() && stack.getRarity() != Rarity.COMMON && special != null ? 0xFF000000 | special : color.argb();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!names.on()) {
			return;
		}
		canvas.throughWalls(true);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof ItemEntity item && shows(item)) {
				Vec3 at = item.getPosition(partialTick).add(0, 0.75, 0);
				if (canvas.distance(at.x, at.y, at.z) <= range.get()) {
					int count = item.getItem().getCount();
					canvas.label(at, item.getItem().getHoverName().getString(), count > 1 ? count + " Stück" : null, tint(item.getItem()));
				}
			}
		}
	}
}
