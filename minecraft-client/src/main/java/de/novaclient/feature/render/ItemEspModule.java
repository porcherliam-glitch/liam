package de.novaclient.feature.render;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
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
	private final BoolSetting groups = bool("groups", "Haufen zusammenfassen", true);
	private final ModeSetting pillar = mode("pillar", "Lichtsäule (Loot Beam)", "Bei wertvollen", "Bei allen", "Aus");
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
			return isValuable(stack);
		}
		return Arrays.stream(items.get().toLowerCase(Locale.ROOT).split(",")).anyMatch(part -> !part.isBlank() && name.contains(part.trim()));
	}

	private static boolean isValuable(ItemStack stack) {
		String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		return stack.getRarity() != Rarity.COMMON || stack.isEnchanted() || name.contains("diamond") || name.contains("netherite") || name.contains("emerald") || name.contains("shulker");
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
		List<ItemEntity> items = new ArrayList<>();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof ItemEntity item && shows(item)) {
				items.add(item);
			}
		}
		if (pillar.index() < 2) {
			for (ItemEntity item : items) {
				if (pillar.index() == 1 || isValuable(item.getItem())) {
					pillar(canvas, item, partialTick);
				}
			}
		}
		if (!names.on()) {
			return;
		}
		canvas.throughWalls(true);
		Set<ItemEntity> done = new HashSet<>();
		for (ItemEntity item : items) {
			Vec3 at = item.getPosition(partialTick);
			if (canvas.distance(at.x, at.y, at.z) > range.get() || !done.add(item)) {
				continue;
			}
			// Everything that lies close together gets one sign, with the best thing on top.
			ItemEntity best = item;
			int others = 0;
			int same = item.getItem().getCount();
			if (groups.on()) {
				for (ItemEntity other : items) {
					if (other != item && !done.contains(other) && other.distanceToSqr(item) < 4) {
						done.add(other);
						if (ItemStack.isSameItem(other.getItem(), best.getItem())) {
							same += other.getItem().getCount();
							continue;
						}
						others++;
						if (isValuable(other.getItem()) && !isValuable(best.getItem())) {
							best = other;
							same = other.getItem().getCount();
						}
					}
				}
			}
			String more = (same > 1 ? same + " Stück" : "") + (others > 0 ? (same > 1 ? "  +" : "+") + others + " weitere" : "");
			canvas.label(at.add(0, 0.85, 0), best.getItem().getHoverName().getString(), more.isEmpty() ? null : more, tint(best.getItem()));
		}
	}

	/** Light over a thing that lies there, as in games full of treasure. */
	private void pillar(WorldCanvas canvas, ItemEntity item, float partialTick) {
		Vec3 at = item.getPosition(partialTick);
		float time = AnimationManager.time() + item.getId() * 0.37F;
		int tint = tint(item.getItem());
		float beat = 0.8F + 0.2F * Mth.sin(time * 2.4F);
		canvas.beam(at.x, at.y + 0.05, at.z, 0.20F, 3.4F, Colors.fade(tint, 0.75F * beat), time * 0.6F);
		canvas.beam(at.x, at.y + 0.05, at.z, 0.07F, 2.6F, Colors.fade(Colors.mix(tint, 0xFFFFFFFF, 0.7F), 0.8F * beat), -time);
		canvas.ground(Shape.GLOW, at.x, at.y + 0.03, at.z, 0.85F, 0, Colors.fade(tint, 0.6F * beat), 1, 0, 0, 0);
		canvas.ground(Shape.RING, at.x, at.y + 0.04, at.z, 0.42F + 0.06F * beat, 0, tint, 1, 0.80F, 0.07F, 0);
		for (int i = 0; i < 3; i++) {
			float rise = (time * 0.5F + i / 3F) % 1;
			float angle = time * 1.3F + i * 2.1F;
			canvas.billboard(Shape.SPARK, at.x + Mth.cos(angle) * 0.24, at.y + 0.1 + rise * 1.5, at.z + Mth.sin(angle) * 0.24, 0.07F, angle, Colors.fade(Colors.mix(tint, 0xFFFFFFFF, 0.4F), 1 - rise), 1, 0, 0, 0);
		}
	}
}
