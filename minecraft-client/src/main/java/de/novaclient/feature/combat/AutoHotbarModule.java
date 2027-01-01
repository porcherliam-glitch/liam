package de.novaclient.feature.combat;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.NovaClient;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Remembers what belongs where and refills it from the inventory. */
public final class AutoHotbarModule extends Module {
	private final TextSetting layout = text("layout", "Gemerkte Hotbar", "", "Mit dem Knopf unten merken");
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
		if (--wait > 0 || layout.get().isEmpty() || !Hotbar.canSort(client) || client.screen != null) {
			return;
		}
		String[] names = layout.get().split(",");
		for (int slot = 0; slot < Math.min(9, names.length); slot++) {
			String wanted = names[slot].trim();
			if (wanted.equals("-") || is(client.player.getInventory().getItem(slot), wanted)) {
				continue;
			}
			for (int from = 0; from < 36; from++) {
				boolean rightPlace = from < 9 && from < names.length && names[from].trim().equals(wanted);
				if (!rightPlace && is(client.player.getInventory().getItem(from), wanted)) {
					Hotbar.swap(client, from, slot);
					wait = 3;
					return;
				}
			}
		}
	}

	private static boolean is(ItemStack stack, String name) {
		return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals(name);
	}
}
