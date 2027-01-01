package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.item.Items;

public final class ElytraHelperModule extends Module {
	private final BoolSetting start = bool("start", "Automatisch losgleiten", true);
	private final BoolSetting rockets = bool("rockets", "Raketen zünden, wenn du langsam wirst", true);
	private final NumberSetting minSpeed = number("min_speed", "Zünden unter (Blöcke/s)", 18, 5, 40, 1);
	private final NumberSetting pause = number("pause", "Pause zwischen Raketen (Ticks)", 30, 10, 80, 5);
	private int wait;

	public ElytraHelperModule() {
		super("elytra_helper", "ElytraHelper", Category.MOVEMENT, "Öffnet die Elytra beim Fallen und zündet Raketen von selbst.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		wait--;
		if (player.isFallFlying()) {
			if (rockets.on() && wait <= 0 && client.screen == null && player.getDeltaMovement().length() * 20 < minSpeed.get()) {
				int slot = Hotbar.find(client, stack -> stack.is(Items.FIREWORK_ROCKET));
				if (slot >= 0) {
					Hotbar.useLooking(client, slot, player.getYRot(), player.getXRot());
					wait = pause.asInt();
				}
			}
		} else if (start.on() && !player.onGround() && player.fallDistance > 1 && !player.isInWater() && player.tryToStartFallFlying()) {
			player.connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
			wait = 5;
		}
	}
}
