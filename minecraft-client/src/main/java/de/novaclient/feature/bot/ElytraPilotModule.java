package de.novaclient.feature.bot;

import java.util.Locale;

import de.novaclient.Modules;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Aim;
import de.novaclient.util.ElytraSwap;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Walker;
import de.novaclient.util.path.Goal;
import de.novaclient.util.path.Navigator;
import de.novaclient.util.path.PathFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Flies to a place by itself: takes off, keeps the height, uses rockets, avoids hills and lands. */
public final class ElytraPilotModule extends BotModule {
	private TextSetting goal;
	private ModeSetting mode;
	private NumberSetting height;
	private NumberSetting minSpeed;
	private NumberSetting landDistance;
	private BoolSetting land;
	private BoolSetting leave;
	private NumberSetting keep;
	private BoolSetting tunnel;
	private double far;
	private double pace = 30;
	private float course;
	private int wait;
	private boolean landing;
	private float[] launch;
	private BlockPos open;
	private int airborne;

	public ElytraPilotModule() {
		super("elytra_pilot", "Auto Elytra Pilot", "Startet, fliegt mit Elytra und Raketen zum Ziel, weicht Bergen aus und landet.");
	}

	@Override
	protected void describe() {
		mode = mode("mode", "Wohin", "Zum Ziel", "Geradeaus", "Zum nächsten Wegpunkt");
		goal = text("goal", "Ziel (X Z)", "", "zum Beispiel 1000 -500");
		goal.showIf(() -> mode.index() == 0);
		height = number("height", "Flughöhe (Y)", 180, 80, 400, 10);
		minSpeed = number("min_speed", "Rakete unter (Blöcke/s)", 22, 10, 50, 1);
		land = bool("land", "Am Ziel landen", true);
		landDistance = number("land_distance", "Landeanflug ab (Blöcke)", 70, 30, 200, 10);
		landDistance.showIf(land::on);
		keep = number("keep", "So viele Raketen übrig lassen", 0, 0, 64, 1);
		tunnel = bool("tunnel", "Lichtringe in Flugrichtung", true);
		leave = bool("leave", "Anhalten, wenn die Raketen leer sind", true);
	}

	@Override
	protected void onEnable(Minecraft client) {
		super.onEnable(client);
		course = client.player == null ? 0 : client.player.getYRot();
		landing = false;
		wait = 0;
		launch = null;
		open = null;
		airborne = 0;
		far = 0;
		pace = 30;
	}

	@Override
	protected boolean mayEat() {
		return false;
	}

	/** The target, or null to fly straight on. */
	private Vec3 target() {
		if (mode.index() == 1) {
			return null;
		}
		if (mode.index() == 2) {
			return Modules.WAYPOINTS.nearest();
		}
		String[] parts = goal.get().trim().split("[\\s,;]+");
		try {
			return parts.length < 2 ? null : new Vec3(Double.parseDouble(parts[0]), 0, Double.parseDouble(parts[parts.length - 1]));
		} catch (NumberFormatException exception) {
			return null;
		}
	}

	@Override
	protected void work(Minecraft client, LocalPlayer player) {
		wait--;
		Vec3 target = target();
		if (target == null && mode.index() != 1) {
			finish(mode.index() == 0 ? "Trag zuerst ein Ziel ein, zum Beispiel 1000 -500" : "Kein Wegpunkt in dieser Welt", false);
			return;
		}
		double away = target == null ? Double.MAX_VALUE : Math.hypot(target.x - player.getX(), target.z - player.getZ());
		if (!player.isFallFlying() || landing && player.isInWater()) {
			start(client, player, away);
			return;
		}
		if (target != null) {
			course = (float) Math.toDegrees(Math.atan2(target.z - player.getZ(), target.x - player.getX())) - 90;
			landing |= land.on() && away < landDistance.get();
			if (!land.on() && away < 20) {
				finish("Ziel erreicht", true);
				return;
			}
		}
		double ground = player.getY() - client.level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());
		double speed = player.getDeltaMovement().horizontalDistance() * 20;
		float pitch;
		float yaw = course;
		airborne++;
		boolean rising = launch != null && airborne < 160 && player.getY() < Math.max(client.level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ()) + 14,
				ahead(client, player) + 8);
		if (rising && !landing) {
			// Out of the trees first, in the direction that was free
			yaw = launch[0];
			pitch = launch[1];
			status("Steigt auf (Höhe " + player.getBlockY() + ")");
			if (wait <= 0 && player.getDeltaMovement().y < 0.7) {
				rocket(client, yaw, pitch);
			}
		} else if (landing) {
			// Down in circles, and flat again just above the ground
			yaw = away > 14 ? course : player.getYRot() + 35;
			pitch = ground > 30 ? 38 : ground > 10 ? 24 : ground > 4 ? 8 : -12;
			status("Landet, noch " + Math.round(ground) + " m hoch");
		} else {
			double wanted = Math.max(height.get(), ahead(client, player) + 25);
			double missing = wanted - player.getY();
			pitch = missing > 20 ? -38 : missing > 6 ? -22 : missing > 0 ? -7 : missing < -25 ? 18 : 3;
			pace += (speed - pace) * 0.02;
			String rest = "";
			if (target != null) {
				far = Math.max(far, away);
				progress(1 - away / Math.max(1, far));
				long seconds = Math.round(away / Math.max(8, pace));
				rest = ", noch " + (away > 2000 ? String.format(Locale.GERMANY, "%.1f km", away / 1000) : Math.round(away) + " m") + (seconds < 90 ? " (" + seconds + " Sek.)" : " (" + (seconds + 30) / 60 + " Min.)");
			}
			status("Fliegt" + rest + ", " + Math.round(speed) + " Blöcke/s, " + Hotbar.countAll(client, Items.FIREWORK_ROCKET) + " Raketen");
			if (wait <= 0 && (speed < minSpeed.get() || missing > 12 && player.getDeltaMovement().y < 0.45)) {
				rocket(client, yaw, pitch);
			}
		}
		Vec3 look = Vec3.directionFromRotation(pitch, yaw).scale(40);
		Aim.at(Aim.WORK, partialTick -> player.getEyePosition(partialTick).add(look), 22);
	}

	private void start(Minecraft client, LocalPlayer player, double away) {
		if (landing && (player.onGround() || player.isInWater())) {
			finish(away < 200 ? "Gelandet, noch " + Math.round(away) + " m bis zum Ziel" : "Gelandet", true);
			return;
		}
		if (!ElytraSwap.wearsElytra(client) && !ElytraSwap.toggle(client)) {
			finish("Du hast keine Elytra", false);
			return;
		}
		airborne = 0;
		if (player.onGround() && launch == null) {
			launch = free(client, player);
			if (launch == null) {
				walkOut(client, player);
				return;
			}
		}
		status("Startet");
		if (launch != null) {
			Vec3 look = Vec3.directionFromRotation(launch[1], launch[0]).scale(20);
			Aim.at(Aim.WORK, partialTick -> player.getEyePosition(partialTick).add(look), 60);
		}
		if (player.onGround()) {
			Walker.move(Vec3.ZERO, true, false, false);
			wait = 3;
		} else if (wait <= 0 && player.getDeltaMovement().y < 0.15 && player.tryToStartFallFlying()) {
			player.connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
			rocket(client, launch == null ? course : launch[0], launch == null ? -45 : launch[1]);
			wait = 14;
		}
	}

	/** The direction nearest to the goal in which the way up is free, or null. */
	private float[] free(Minecraft client, LocalPlayer player) {
		float target = course;
		Vec3 goalPlace = target();
		if (goalPlace != null) {
			target = (float) Math.toDegrees(Math.atan2(goalPlace.z - player.getZ(), goalPlace.x - player.getX())) - 90;
		}
		for (float pitch : new float[] {-42, -60, -80}) {
			for (int turn = 0; turn < 12; turn++) {
				float yaw = target + (turn % 2 == 0 ? 1 : -1) * (turn + 1) / 2 * 30;
				if (isFree(client, player, yaw, pitch)) {
					return new float[] {yaw, pitch};
				}
			}
		}
		return null;
	}

	private static boolean isFree(Minecraft client, LocalPlayer player, float yaw, float pitch) {
		Vec3 way = Vec3.directionFromRotation(pitch, yaw).scale(26);
		Vec3 side = Vec3.directionFromRotation(0, yaw + 90).scale(0.8);
		for (int a = -1; a <= 1; a++) {
			for (double height : new double[] {0.3, 2.2}) {
				Vec3 from = player.position().add(0, height + 0.6, 0).add(side.scale(a));
				if (client.level.clip(new ClipContext(from, from.add(way), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) {
					return false;
				}
			}
		}
		return true;
	}

	/** To the next place under open sky. */
	private void walkOut(Minecraft client, LocalPlayer player) {
		status("Sucht einen freien Platz zum Starten");
		BlockPos feet = player.blockPosition();
		if (open == null) {
			double best = Double.MAX_VALUE;
			for (int x = -20; x <= 20; x++) {
				for (int z = -20; z <= 20; z++) {
					boolean clear = true;
					for (int dx = -1; dx <= 1 && clear; dx++) {
						for (int dz = -1; dz <= 1 && clear; dz++) {
							clear = client.level.getHeight(Heightmap.Types.MOTION_BLOCKING, feet.getX() + x + dx, feet.getZ() + z + dz) <= feet.getY() + 2;
						}
					}
					double away = x * x + z * z;
					if (clear && away > 2 && away < best) {
						best = away;
						open = feet.offset(x, 0, z);
					}
				}
			}
			if (open == null) {
				finish("Hier ist kein freier Platz zum Starten", false);
				return;
			}
		}
		navigator.rules(PathFinder.Rules.WALK);
		Navigator.State state = navigator.go(client, Goal.column(open.getX(), open.getZ(), 1));
		if (state == Navigator.State.UNREACHABLE || state == Navigator.State.ARRIVED) {
			finish("Hier ist kein freier Platz zum Starten", false);
		}
	}

	/** The highest ground on the next 80 blocks. */
	private double ahead(Minecraft client, LocalPlayer player) {
		double yaw = Math.toRadians(course);
		double highest = Double.NEGATIVE_INFINITY;
		for (int step = 8; step <= 80; step += 8) {
			int x = Mth.floor(player.getX() - Math.sin(yaw) * step);
			int z = Mth.floor(player.getZ() + Math.cos(yaw) * step);
			if (client.level.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
				highest = Math.max(highest, client.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z));
			}
		}
		return highest;
	}

	private void rocket(Minecraft client, float yaw, float pitch) {
		if (keep.get() > 0 && Hotbar.countAll(client, Items.FIREWORK_ROCKET) <= keep.asInt() && !landing && airborne > 200) {
			Toasts.info(name(), "Nur noch " + keep.asInt() + " Raketen, landet");
			landing = true;
			return;
		}
		int slot = Hotbar.find(client, stack -> stack.is(Items.FIREWORK_ROCKET));
		if (slot < 0) {
			int from = Hotbar.canSort(client) ? Hotbar.findAnywhere(client, stack -> stack.is(Items.FIREWORK_ROCKET)) : -1;
			if (from >= 0) {
				Hotbar.swap(client, from, 8);
			} else if (leave.on() && !landing) {
				Toasts.error(name(), "Keine Raketen mehr, landet");
				landing = true;
			}
			return;
		}
		Hotbar.useLooking(client, slot, yaw, pitch);
		wait = 22;
	}

	@Override
	protected void mark(WorldCanvas canvas, Minecraft client, float partialTick) {
		LocalPlayer player = client.player;
		if (!tunnel.on() || !player.isFallFlying()) {
			return;
		}
		// Rings that come towards you along the way you really fly
		Vec3 way = player.getDeltaMovement().lengthSqr() > 0.05 ? player.getDeltaMovement().normalize() : player.getViewVector(partialTick);
		Vec3 eyes = player.getPosition(partialTick);
		double shift = player.position().dot(way) % 9;
		for (int i = 1; i <= 7; i++) {
			double away = i * 9 - shift;
			Vec3 at = eyes.add(way.scale(away));
			float strength = (float) Mth.clamp((away - 3) / 8, 0, 1) * (float) Mth.clamp((62 - away) / 20, 0, 1);
			canvas.across(Shape.RING, at, way, 2.6F, 0, Colors.fade(landing ? 0xFFFFC857 : argb(), 0.55F * strength), 1, 0.9F, 0.03F, 0);
		}
	}
}
