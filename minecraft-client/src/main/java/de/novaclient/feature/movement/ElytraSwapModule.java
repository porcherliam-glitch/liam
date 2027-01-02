package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.ElytraSwap;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;

public final class ElytraSwapModule extends OneShotModule {
	private final BoolSetting start = bool("start", "Mit Elytra gleich losfliegen", false);
	private final BoolSetting rocket = bool("rocket", "Dabei eine Rakete zünden", true);

	private final BoolSetting back = bool("back", "Nach dem Landen von selbst zurück zum Brustpanzer", false);
	private boolean waiting;
	private int landed;

	public ElytraSwapModule() {
		super("elytra_swap", "Auto Elytra Swap", Category.MOVEMENT, "Eigene Taste: wechselt zwischen Elytra und Brustpanzer.");
		rocket.showIf(start::on);
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		if (step > 0) {
			return fly(client, step);
		}
		boolean elytra = ElytraSwap.wearsElytra(client);
		if (!ElytraSwap.toggle(client)) {
			return fail(elytra ? "Kein Brustpanzer im Inventar" : "Keine Elytra im Inventar");
		}
		Toasts.success(name(), elytra ? "Brustpanzer angezogen" : "Elytra angezogen");
		waiting = !elytra && back.on();
		landed = 0;
		return !elytra && start.on();
	}

	/** Runs although the module is off again: waits for the landing. */
	@Override
	public void alwaysTick(Minecraft client) {
		if (!waiting || client.player == null) {
			return;
		}
		landed = client.player.isFallFlying() ? 1 : landed > 0 && client.player.onGround() ? landed + 1 : landed;
		if (landed > 10 && client.screen == null) {
			waiting = false;
			if (ElytraSwap.wearsElytra(client) && ElytraSwap.toggle(client)) {
				Toasts.success(name(), "Gelandet: Brustpanzer wieder an");
			}
		}
	}

	/** Jumps if needed, opens the wings when falling and lights a rocket. */
	private boolean fly(Minecraft client, int step) {
		if (client.player.isFallFlying()) {
			int slot = rocket.on() ? Hotbar.find(client, stack -> stack.is(Items.FIREWORK_ROCKET)) : -1;
			if (slot >= 0) {
				Hotbar.with(client, slot, () -> client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND));
			}
			return false;
		}
		if (client.player.onGround()) {
			client.player.jumpFromGround();
		} else if (client.player.getDeltaMovement().y < 0 && client.player.tryToStartFallFlying()) {
			client.player.connection.send(new ServerboundPlayerCommandPacket(client.player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
		}
		return step < 40;
	}
}
