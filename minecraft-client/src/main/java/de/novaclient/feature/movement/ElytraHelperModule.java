package de.novaclient.feature.movement;

import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class ElytraHelperModule extends Module {
	private final BoolSetting start = bool("start", "Automatisch losgleiten", true);
	private final BoolSetting rockets = bool("rockets", "Raketen zünden, wenn du langsam wirst", true);
	private final NumberSetting minSpeed = number("min_speed", "Zünden unter (Blöcke/s)", 18, 5, 40, 1);
	private final NumberSetting pause = number("pause", "Pause zwischen Raketen (Ticks)", 30, 10, 80, 5);
	private final BoolSetting landing = bool("landing", "Sanft landen (vor dem Boden abbremsen)", true);
	private final BoolSetting worn = bool("worn", "Warnen, wenn die Elytra fast kaputt ist", true);
	private int warned;
	private int wait;

	public ElytraHelperModule() {
		super("elytra_helper", "ElytraHelper", Category.MOVEMENT, "Öffnet die Elytra beim Fallen, zündet Raketen, landet sanft und warnt, bevor die Elytra kaputtgeht.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		wait--;
		if (player.isFallFlying()) {
			Vec3 movement = player.getDeltaMovement();
			if (landing.on() && movement.y < -0.35 && client.level.clip(new ClipContext(player.position(), player.position().add(movement.x * 8, movement.y * 8, movement.z * 8), ClipContext.Block.COLLIDER,
					ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) {
				player.setDeltaMovement(movement.x * 0.90, movement.y * 0.72, movement.z * 0.90);
			}
			ItemStack wings = player.getItemBySlot(EquipmentSlot.CHEST);
			int left = wings.getMaxDamage() - wings.getDamageValue();
			if (worn.on() && --warned <= 0 && wings.isDamageableItem() && left < 25) {
				Toasts.error(name(), "Deine Elytra hält nur noch " + left + " Sekunden");
				SoundFx.play("hit.bell", 0.6F, 0.7F);
				warned = 200;
			}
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
