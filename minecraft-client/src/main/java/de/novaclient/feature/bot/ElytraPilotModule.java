package de.novaclient.feature.bot;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.ElytraSwap;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Walker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Flies to a place by itself: keeps the height, uses rockets and lands. */
public final class ElytraPilotModule extends Module {
	private final TextSetting goal = text("goal", "Ziel (X Z)", "", "zum Beispiel 1000 -500, leer = geradeaus");
	private final NumberSetting height = number("height", "Flughöhe (Y)", 180, 80, 400, 10);
	private final NumberSetting minSpeed = number("min_speed", "Rakete unter (Blöcke/s)", 22, 10, 50, 1);
	private float course;
	private int wait;
	private boolean landing;

	public ElytraPilotModule() {
		super("elytra_pilot", "Auto Elytra Pilot", Category.BOTS, "Fliegt mit Elytra und Raketen von selbst zum Ziel und landet dort.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		course = client.player == null ? 0 : client.player.getYRot();
		landing = false;
		wait = 0;
	}

	/** The target, or null to fly straight on. */
	private Vec3 target() {
		String[] parts = goal.get().trim().split("[\\s,;]+");
		try {
			return parts.length < 2 ? null : new Vec3(Double.parseDouble(parts[0]), 0, Double.parseDouble(parts[parts.length - 1]));
		} catch (NumberFormatException exception) {
			return null;
		}
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		wait--;
		if (client.screen != null) {
			return;
		}
		if (!player.isFallFlying()) {
			if (landing && player.onGround()) {
				Toasts.success(name(), "Gelandet");
				setEnabled(false);
				return;
			}
			if (!ElytraSwap.wearsElytra(client)) {
				Toasts.error(name(), "Du trägst keine Elytra");
				setEnabled(false);
			} else if (player.onGround()) {
				Walker.press(true, false, false, false, true, false, true);
			} else if (player.getDeltaMovement().y < 0 && player.tryToStartFallFlying()) {
				player.connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
				wait = 2;
			}
			return;
		}
		Vec3 target = target();
		double away = target == null ? Double.MAX_VALUE : Math.hypot(target.x - player.getX(), target.z - player.getZ());
		if (target != null) {
			course = (float) Math.toDegrees(Math.atan2(target.z - player.getZ(), target.x - player.getX())) - 90;
			landing |= away < 60;
		}
		double ground = player.getY() - client.level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());
		double speed = player.getDeltaMovement().horizontalDistance() * 20;
		float pitch;
		if (landing) {
			// Down in circles, and flat again just above the ground
			course = player.getYRot() + (away > 15 ? 0 : 7);
			pitch = ground > 25 ? 32 : ground > 7 ? 18 : -4;
		} else {
			double missing = height.get() - player.getY();
			pitch = missing > 8 ? -32 : missing > 0 ? -8 : missing < -25 ? 22 : 4;
			if (wait <= 0 && (speed < minSpeed.get() || missing > 20 && speed < 30)) {
				int rocket = Hotbar.find(client, stack -> stack.is(Items.FIREWORK_ROCKET));
				if (rocket < 0 && Hotbar.canSort(client)) {
					int from = Hotbar.findAnywhere(client, stack -> stack.is(Items.FIREWORK_ROCKET));
					if (from >= 0) {
						Hotbar.swap(client, from, 8);
					}
				} else if (rocket >= 0) {
					Hotbar.useLooking(client, rocket, course, pitch);
					wait = 25;
				}
			}
		}
		player.setYRot(player.getYRot() + Mth.clamp(Mth.wrapDegrees(course - player.getYRot()), -9, 9));
		player.setXRot(player.getXRot() + Mth.clamp(pitch - player.getXRot(), -6, 6));
	}
}
