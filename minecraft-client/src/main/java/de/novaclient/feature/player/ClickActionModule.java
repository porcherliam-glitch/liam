package de.novaclient.feature.player;

import java.util.Locale;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

/** What the middle mouse button does. */
public final class ClickActionModule extends Module {
	private final ModeSetting action = mode("action", "Mittlere Maustaste", "Enderperle", "Windkugel", "Feuerwerk", "Goldener Apfel", "Verzauberter Goldapfel", "Chorusfrucht", "Wurftrank", "Erfahrungsflasche", "Eigenes Item (unten)");
	private final TextSetting own = text("own", "Eigenes Item", "", "zum Beispiel snowball");
	private final ModeSetting aim = mode("aim", "Werfen", "Wohin du schaust", "Gerade nach unten", "Gerade nach oben");
	private final BoolSetting fetch = bool("fetch", "Auch aus dem Inventar holen", true);

	public ClickActionModule() {
		super("click_action", "Click Action", Category.PLAYER, "Mittlere Maustaste wirft oder benutzt ein Item deiner Wahl und wechselt zurück, auch aus dem Inventar.");
		own.showIf(() -> action.index() == 8);
	}

	/** Called by the mouse mixin. A player under the crosshair belongs to the friends module. */
	public void onMiddleClick(Minecraft client) {
		if (isEnabled() && !(client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player)) {
			use(client);
		}
	}

	private Item item() {
		return switch (action.index()) {
			case 0 -> Items.ENDER_PEARL;
			case 1 -> Items.WIND_CHARGE;
			case 2 -> Items.FIREWORK_ROCKET;
			case 3 -> Items.GOLDEN_APPLE;
			case 4 -> Items.ENCHANTED_GOLDEN_APPLE;
			case 5 -> Items.CHORUS_FRUIT;
			case 6 -> Items.SPLASH_POTION;
			case 7 -> Items.EXPERIENCE_BOTTLE;
			default -> BuiltInRegistries.ITEM.getOptional(Identifier.tryParse(own.get().isBlank() ? "air" : own.get().trim().toLowerCase(Locale.ROOT))).orElse(Items.AIR);
		};
	}

	private void use(Minecraft client) {
		Item item = item();
		int slot = Hotbar.find(client, stack -> stack.is(item));
		if (slot < 0 && fetch.on() && Hotbar.canSort(client)) {
			int from = Hotbar.findAnywhere(client, stack -> stack.is(item));
			if (from >= 9) {
				Hotbar.swap(client, from, 8);
				slot = 8;
			}
		}
		if (slot < 0 || item == Items.AIR) {
			Toasts.error(name(), (action.index() == 8 ? own.get() : action.get()) + " fehlt");
			return;
		}
		Hotbar.useLooking(client, slot, client.player.getYRot(), aim.index() == 1 ? 90 : aim.index() == 2 ? -90 : client.player.getXRot());
	}
}
