package de.novaclient.feature.combat;

import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public final class ShieldBreakerModule extends Module {
	private final BoolSetting attack = bool("attack", "Gleich selbst zuschlagen", false);
	private final NumberSetting reaction = number("reaction", "Reaktionszeit (Ticks)", 0, 0, 10, 1);
	private final NumberSetting hold = number("hold", "Axt danach halten (Ticks)", 0, 0, 20, 1);
	private final BoolSetting tell = bool("tell", "Anzeigen, wenn der Schild gebrochen ist", true);
	private int previousSlot = -1;
	private boolean blocked;
	private int seen;
	private int wait;

	public ShieldBreakerModule() {
		super("shield_breaker", "Shield Breaker", Category.COMBAT, "Wechselt zur Axt, wenn dein Gegner blockt.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (previousSlot >= 0 && client.player != null) {
			Hotbar.select(client, previousSlot);
		}
		previousSlot = -1;
	}

	@Override
	public void onTick(Minecraft client) {
		Entity target = client.screen == null && client.hitResult instanceof EntityHitResult hit ? hit.getEntity() : null;
		boolean blocking = target instanceof Player player && player.isBlocking();
		seen = blocking ? seen + 1 : 0;
		// Right after a hit with the axe the shield is down: that is the moment to strike.
		if (tell.on() && blocked && !blocking && target != null && client.player.getMainHandItem().is(ItemTags.AXES) && client.player.getAttackStrengthScale(0) < 0.4F) {
			Toasts.success(name(), "Schild von " + target.getName().getString() + " ist für 5 Sekunden unten");
			SoundFx.play("hit.glass", 0.6F, 1.1F);
		}
		blocked = blocking;
		if (blocking && seen > reaction.asInt()) {
			wait = hold.asInt();
			if (previousSlot < 0) {
				int axe = Hotbar.find(client, stack -> stack.is(ItemTags.AXES));
				if (axe >= 0 && axe != client.player.getInventory().getSelectedSlot()) {
					previousSlot = client.player.getInventory().getSelectedSlot();
					Hotbar.select(client, axe);
					// The server needs to know the axe first.
					return;
				}
			}
			if (attack.on() && client.player.getMainHandItem().is(ItemTags.AXES) && client.player.getAttackStrengthScale(0) > 0.2F) {
				Targets.attack(client, target);
			}
		} else if (!blocking && previousSlot >= 0 && --wait < 0) {
			Hotbar.select(client, previousSlot);
			previousSlot = -1;
		}
	}
}
