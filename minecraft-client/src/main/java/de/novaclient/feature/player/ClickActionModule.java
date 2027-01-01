package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

/** What the middle mouse button does. */
public final class ClickActionModule extends Module {
	private final ModeSetting action = mode("action", "Mittlere Maustaste", "Enderperle", "Windkugel", "Feuerwerk", "Goldener Apfel");

	public ClickActionModule() {
		super("click_action", "Click Action", Category.PLAYER, "Mittlere Maustaste wirft eine Perle, Windkugel oder Rakete und wechselt zurück.");
	}

	/** Called by the mouse mixin. A player under the crosshair belongs to the friends module. */
	public void onMiddleClick(Minecraft client) {
		if (isEnabled() && !(client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player)) {
			use(client);
		}
	}

	private void use(Minecraft client) {
		Item item = switch (action.index()) {
			case 0 -> Items.ENDER_PEARL;
			case 1 -> Items.WIND_CHARGE;
			case 2 -> Items.FIREWORK_ROCKET;
			default -> Items.GOLDEN_APPLE;
		};
		int slot = Hotbar.find(client, stack -> stack.is(item));
		if (slot < 0) {
			Toasts.error(name(), action.get() + " fehlt in der Hotbar");
			return;
		}
		Hotbar.useLooking(client, slot, client.player.getYRot(), client.player.getXRot());
	}
}
