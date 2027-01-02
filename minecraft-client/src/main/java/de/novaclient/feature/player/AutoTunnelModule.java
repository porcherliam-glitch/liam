package de.novaclient.feature.player;

import de.novaclient.feature.bot.BotModule;
import de.novaclient.feature.world.XRayModule;
import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Aim;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Miner;
import de.novaclient.util.Walker;
import de.novaclient.util.Work;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Digs a tunnel straight ahead and walks through it. */
public final class AutoTunnelModule extends BotModule {
	private NumberSetting height;
	private NumberSetting width;
	private NumberSetting goal;
	private BoolSetting torches;
	private NumberSetting torchDistance;
	private BoolSetting bridge;
	private BoolSetting ores;
	private int found;
	private Direction ahead = Direction.NORTH;
	private BlockPos start;
	private int lastTorch;

	public AutoTunnelModule() {
		super("auto_tunnel", "Auto Tunnel", Category.PLAYER, "Gräbt einen Tunnel geradeaus, nimmt Erze an den Wänden mit, setzt Fackeln und stoppt vor Lava.");
	}

	@Override
	protected void describe() {
		height = number("height", "Höhe", 2, 2, 5, 1);
		width = number("width", "Breite", 1, 1, 5, 2);
		goal = number("goal", "Länge (0 = endlos)", 0, 0, 1000, 10);
		torches = bool("torches", "Fackeln setzen", true);
		torchDistance = number("torch_distance", "Abstand der Fackeln", 9, 4, 20, 1);
		torchDistance.showIf(torches::on);
		bridge = bool("bridge", "Löcher im Boden schließen", true);
		ores = bool("ores", "Erze an den Wänden mitnehmen", true);
	}

	@Override
	protected void onEnable(Minecraft client) {
		super.onEnable(client);
		start = null;
		lastTorch = 0;
		found = 0;
		if (client.player != null) {
			ahead = client.player.getDirection();
		}
	}

	@Override
	protected boolean mayReturn() {
		return true;
	}

	@Override
	protected void work(Minecraft client, LocalPlayer player) {
		BlockPos feet = player.blockPosition();
		if (start == null) {
			start = feet;
		}
		int done = Math.abs(ahead.getAxis() == Direction.Axis.X ? feet.getX() - start.getX() : feet.getZ() - start.getZ());
		if (goal.get() > 0) {
			progress(done / goal.get());
		}
		if (goal.asInt() > 0 && done >= goal.asInt()) {
			finish("Der Tunnel ist " + done + " Blöcke lang", true);
			return;
		}
		status("Gräbt, " + done + " Blöcke geschafft" + (found > 0 ? ", " + found + " Erze" : ""));
		if (ores.on()) {
			for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-3, -1, -3), feet.offset(3, height.asInt() + 1, 3))) {
				if (XRayModule.isOre(client.level.getBlockState(pos)) && Miner.inReach(client, pos) && Work.visiblePoint(client, pos) != null && !Miner.nextToLava(client, pos)) {
					if (Work.mine(client, pos.immutable(), turnSpeed()) == Work.Result.DONE) {
						found++;
					}
					return;
				}
			}
		}
		// Always along the line of the first step
		BlockPos line = ahead.getAxis() == Direction.Axis.X ? new BlockPos(feet.getX(), start.getY(), start.getZ()) : new BlockPos(start.getX(), start.getY(), feet.getZ());
		Direction side = ahead.getClockWise();
		int half = width.asInt() / 2;
		for (int step = 1; step <= 2; step++) {
			for (BlockPos pos : BlockPos.betweenClosed(line.relative(ahead, step).offset(-1, -1, -1), line.relative(ahead, step).offset(1, height.asInt(), 1))) {
				if (client.level.getFluidState(pos).is(FluidTags.LAVA)) {
					finish("Lava voraus, angehalten", false);
					return;
				}
			}
			for (int y = height.asInt() - 1; y >= 0; y--) {
				for (int a = -half; a <= half; a++) {
					BlockPos pos = line.relative(ahead, step).relative(side, a).above(y);
					if (client.level.getBlockState(pos).getCollisionShape(client.level, pos).isEmpty()) {
						continue;
					}
					if (client.level.getBlockState(pos).getDestroySpeed(client.level, pos) < 0) {
						finish("Unzerstörbarer Block voraus", false);
						return;
					}
					if (Miner.inReach(client, pos)) {
						Work.Result result = Work.mine(client, pos, turnSpeed());
						if (result == Work.Result.IMPOSSIBLE) {
							continue;
						}
						if (step == 2 && result == Work.Result.BUSY) {
							walk(client, player, line.relative(ahead, 1), 0.6);
						}
						return;
					}
				}
			}
			BlockPos ground = line.relative(ahead, step).below();
			if (client.level.getBlockState(ground).canBeReplaced()) {
				int blocks = Hotbar.blocks(client);
				if (!bridge.on() || blocks < 0) {
					finish(bridge.on() ? "Loch voraus, aber keine Blöcke dabei" : "Loch voraus, angehalten", false);
					return;
				}
				if (Work.place(client, ground, blocks, turnSpeed()) != Work.Result.IMPOSSIBLE) {
					return;
				}
			}
		}
		if (torches.on() && done - lastTorch >= torchDistance.asInt()) {
			int torch = Hotbar.find(client, stack -> stack.is(Items.TORCH));
			BlockPos place = line.relative(ahead.getOpposite());
			if (torch >= 0 && client.level.isEmptyBlock(place) && client.level.getBlockState(place.below()).isFaceSturdy(client.level, place.below(), Direction.UP)) {
				if (Work.useOn(client, place.below(), Direction.UP, torch, 80) != Work.Result.BUSY) {
					lastTorch = done;
				}
				return;
			}
			lastTorch = done;
		}
		walk(client, player, line.relative(ahead, 2), 1);
		Aim.at(Aim.WALK, Vec3.atCenterOf(line.relative(ahead, 5)).add(0, 0.6, 0), turnSpeed() * 0.5F);
	}

	private static void walk(Minecraft client, LocalPlayer player, BlockPos to, double speed) {
		Vec3 way = Vec3.atBottomCenterOf(to).subtract(player.position()).multiply(1, 0, 1);
		if (way.length() > 0.2) {
			Walker.move(way.normalize().scale(speed), player.horizontalCollision && player.onGround(), false, false);
		}
	}
}
