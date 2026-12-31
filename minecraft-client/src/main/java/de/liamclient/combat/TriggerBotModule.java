package de.liamclient.combat;

import de.liamclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.EntityHitResult;

public final class TriggerBotModule extends TargetingModule {
	public TriggerBotModule() {
		super("trigger_bot", "TriggerBot", "Schlägt zu, sobald dein Fadenkreuz auf einem Gegner ist.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen == null && !client.player.isUsingItem() && client.hitResult instanceof EntityHitResult hit
				&& isTarget(hit.getEntity()) && Targets.ready(client)) {
			Targets.attack(client, hit.getEntity());
		}
	}
}
