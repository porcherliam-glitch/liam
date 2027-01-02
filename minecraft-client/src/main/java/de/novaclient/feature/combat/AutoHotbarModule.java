package de.novaclient.feature.combat;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.NovaClient;
import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Remembers what belongs where and refills it from the inventory. */
public final class AutoHotbarModule extends Module {
	private final TextSetting layout = text("layout", "Gemerkte Hotbar", "", "Mit dem Knopf unten merken");
	private final BoolSetting similar = bool("similar", "Sonst ein ähnliches Item nehmen (z. B. anderes Schwert)", true);
	private final BoolSetting calm = bool("calm", "Nicht mitten im Kampf", false);
	private final NumberSetting pause = number("pause", "Pause (Ticks)", 3, 1, 20, 1);
	private int wait;

	public AutoHotbarModule() {
		super("auto_hotbar", "Auto Hotbar", Category.COMBAT, "Merkt sich deine Hotbar und räumt sie immer wieder so ein.");
		action("remember", "Jetzige Hotbar merken", this::remember);
	}

	/** For the button and the test. */
	public void remember() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		List<String> names = new ArrayList<>();
		for (int slot = 0; slot < 9; slot++) {
			ItemStack stack = client.player.getInventory().getItem(slot);
			names.add(stack.isEmpty() ? "-" : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
		}
		layout.set(String.join(",", names));
		NovaClient.config().changed();
		Toasts.success(name(), "Hotbar gemerkt");
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0 || layout.get().isEmpty() || !Hotbar.canSort(client) || client.screen != null || calm.on() && Combat.target() != null) {
			return;
		}
		String[] names = layout.get().split(",");
		for (int slot = 0; slot < Math.min(9, names.length); slot++) {
			String wanted = names[slot].trim();
			if (wanted.equals("-") || is(client.player.getInventory().getItem(slot), wanted)) {
				continue;
			}
			int from = search(client, names, wanted, false);
			if (from < 0 && similar.on() && !isSimilar(client.player.getInventory().getItem(slot), wanted)) {
				from = search(client, names, wanted, true);
			}
			if (from >= 0) {
				Hotbar.swap(client, from, slot);
				wait = pause.asInt();
				return;
			}
		}
	}

	private static boolean is(ItemStack stack, String name) {
		return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals(name);
	}

	private static int search(Minecraft client, String[] names, String wanted, boolean loose) {
		for (int from = 0; from < 36; from++) {
			ItemStack stack = client.player.getInventory().getItem(from);
			boolean fits = loose ? isSimilar(stack, wanted) : is(stack, wanted);
			boolean rightPlace = from < 9 && from < names.length && (loose ? isSimilar(stack, names[from].trim()) : names[from].trim().equals(wanted));
			if (fits && !rightPlace) {
				return from;
			}
		}
		return -1;
	}

	/** An iron sword instead of a diamond one: the last word of the name is the same. */
	private static boolean isSimilar(ItemStack stack, String name) {
		if (stack.isEmpty() || !name.contains("_")) {
			return false;
		}
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith(name.substring(name.lastIndexOf('_')));
	}
}
