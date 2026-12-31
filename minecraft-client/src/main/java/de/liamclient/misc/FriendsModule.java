package de.liamclient.misc;

import de.liamclient.LiamClient;
import de.liamclient.gui.Notifications;
import de.liamclient.module.Category;
import de.liamclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public final class FriendsModule extends Module {
	public FriendsModule() {
		super("friends", "Freunde", Category.MISC, "Mittlere Maustaste auf einen Spieler: Freund an/aus.");
	}

	/** Called by the mouse mixin. */
	public void onMiddleClick(Minecraft client) {
		if (isEnabled() && client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player player) {
			String name = player.getGameProfile().name();
			boolean added = Friends.toggle(name);
			Notifications.show(name + (added ? " ist jetzt dein Freund" : " ist kein Freund mehr"), added);
			LiamClient.saveConfig();
		}
	}
}
