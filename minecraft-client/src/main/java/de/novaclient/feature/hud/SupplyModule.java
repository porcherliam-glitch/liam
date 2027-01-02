package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** How many totems, crystals, apples and pearls are left. */
public final class SupplyModule extends HudModule {
	private static final Item[] ITEMS = {Items.TOTEM_OF_UNDYING, Items.END_CRYSTAL, Items.ENCHANTED_GOLDEN_APPLE, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.EXPERIENCE_BOTTLE, Items.ARROW};
	private static final float CELL = 50;

	private final BoolSetting[] shown = new BoolSetting[ITEMS.length];
	private final BoolSetting upright = bool("upright", "Untereinander", false);
	private final NumberSetting low = number("low", "Totems: Warnen ab", 2, 0, 10, 1);
	private final Map<Item, Anim> jumps = new HashMap<>();
	private final Map<Item, Integer> before = new HashMap<>();

	public SupplyModule() {
		super("supply", "Totem Counter", "Zählt Totems, Kristalle, Äpfel, Perlen und Pfeile und warnt bei den letzten Totems.", 0.5, 0.70, false);
		String[] names = {"Totems", "Endkristalle", "Verzauberte Äpfel", "Goldene Äpfel", "Enderperlen", "Erfahrungsflaschen", "Pfeile"};
		for (int i = 0; i < ITEMS.length; i++) {
			shown[i] = bool("show_" + i, names[i], true);
		}
	}

	private List<ItemStack> items(Minecraft client, boolean preview) {
		List<ItemStack> result = new ArrayList<>();
		if (client.player != null) {
			for (int i = 0; i < ITEMS.length; i++) {
				Item item = ITEMS[i];
				int count = Hotbar.count(client, item);
				if (count > 0 && shown[i].on()) {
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
		return count == 0 ? 0 : (upright.on() ? 1 : count) * CELL + 8;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return upright.on() ? items(client, preview).size() * 24 + 6 : 30;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		plate(canvas, 0, 0, width, height, 11);
		List<ItemStack> items = items(client, preview);
		for (int i = 0; i < items.size(); i++) {
			ItemStack stack = items.get(i);
			int count = client.player == null ? stack.getCount() : Math.max(stack.getCount(), Hotbar.count(client, stack.getItem()));
			float left = (upright.on() ? 0 : i * CELL) + 4;
			float middle = upright.on() ? i * 24 + 15 : height / 2;
			Anim jump = jumps.computeIfAbsent(stack.getItem(), key -> new Anim(0));
			if (before.getOrDefault(stack.getItem(), count) != count) {
				jump.set(1);
			}
			before.put(stack.getItem(), count);
			float moved = jump.to(0, 5);
			boolean few = stack.is(Items.TOTEM_OF_UNDYING) && count <= low.asInt();
			float alarm = few ? 0.5F + 0.5F * Mth.sin(AnimationManager.time() * 7) : 0;
			canvas.rect(left, middle - 10.5F, 21, 21, 7, Colors.mix(0x12FFFFFF, Colors.fade(ThemeManager.ERROR, 0.5F), alarm));
			if (moved > 0) {
				canvas.outline(left, middle - 10.5F, 21, 21, 7, 1, Colors.fade(ThemeManager.accent(0), moved));
			}
			canvas.textCentered(UiFont.SEMIBOLD, 12.5F + 3 * moved, String.valueOf(count), left + 25, middle, few ? Colors.mix(ThemeManager.ERROR, 0xFFFFFFFF, 0.4F) : Colors.mix(ThemeManager.TEXT, ThemeManager.accent(0), moved));
		}
		for (int i = 0; i < items.size(); i++) {
			canvas.item(items.get(i), (upright.on() ? 0 : i * CELL) + 6, (upright.on() ? i * 24 + 15 : height / 2) - 8.5F, 17, false);
		}
	}
}
