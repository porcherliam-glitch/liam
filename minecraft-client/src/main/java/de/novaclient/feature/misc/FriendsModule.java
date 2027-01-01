package de.novaclient.feature.misc;

import de.novaclient.NovaClient;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.ui.component.Toasts;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public final class FriendsModule extends Module {
	public FriendsModule() {
		super("friends", "MCFriend", Category.MISC, "Mittlere Maustaste auf einen Spieler: Freund an/aus.");
		defaults(true, NO_KEY);
	}

	/** Called by the mouse mixin. */
	public void onMiddleClick(Minecraft client) {
		if (isEnabled() && client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player player) {
			String name = player.getGameProfile().name();
			boolean added = Friends.toggle(name);
			Toasts.success(name, added ? "Ist jetzt dein Freund" : "Ist kein Freund mehr");
			NovaClient.config().changed();
		}
	}
}
