package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.util.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public final class ShieldBreakerModule extends Module {
	private int previousSlot = -1;

	public ShieldBreakerModule() {
		super("shield_breaker", "Shield Breaker", Category.COMBAT, "Wechselt zur Axt, wenn dein Gegner blockt.");
	}

	@Override
	public void onTick(Minecraft client) {
		boolean blocking = client.screen == null && client.hitResult instanceof EntityHitResult hit
				&& hit.getEntity() instanceof Player player && player.isBlocking();
		if (blocking && previousSlot < 0) {
			int axe = Items.bestHotbarSlot(client, stack -> stack.is(ItemTags.AXES) ? 1 : 0);
			if (axe >= 0 && axe != client.player.getInventory().getSelectedSlot()) {
				previousSlot = client.player.getInventory().getSelectedSlot();
				client.player.getInventory().setSelectedSlot(axe);
			}
		} else if (!blocking && previousSlot >= 0) {
			client.player.getInventory().setSelectedSlot(previousSlot);
			previousSlot = -1;
		}
	}
}
