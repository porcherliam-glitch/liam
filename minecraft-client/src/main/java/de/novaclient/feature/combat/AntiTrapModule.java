package de.novaclient.feature.combat;

import java.util.List;
import java.util.function.Predicate;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Miner;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Digs you out of cages and cobwebs. */
public final class AntiTrapModule extends Module {
	private final BoolSetting webs;
	private final boolean water;
	private final BoolSetting enemy;
	private final NumberSetting near;
	private int wait;
	private BlockPos flood;

	/** @param water only for cobwebs, with a bucket of water */
	public AntiTrapModule(boolean water) {
		super(water ? "anti_web" : "anti_trap", water ? "Anti Web" : "AntiTrap", Category.COMBAT,
				water ? "Spült Spinnweben um dich mit dem Wassereimer weg." : "Gräbt dich aus Käfigen und Spinnweben heraus.");
		this.water = water;
		this.webs = water ? null : bool("webs", "Auch Spinnweben", true);
		this.enemy = water ? null : bool("enemy", "Nur wenn ein Gegner in der Nähe ist", true);
		this.near = water ? null : number("near", "So nah (Blöcke)", 12, 3, 40, 1);
		if (!water) {
			near.showIf(enemy::on);
		}
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null || --wait > 0) {
			return;
		}
		BlockPos feet = client.player.blockPosition();
		if (water) {
			flood(client, feet);
			return;
		}
		if (enemy.on() && Targets.nearest(client, near.get(), true, entity -> Targets.matches(entity, true, true, false)) == null) {
			return; // At home nobody wants holes in the wall.
		}
		for (BlockPos pos : List.of(feet, feet.above())) {
			if (webs.on() && client.level.getBlockState(pos).is(Blocks.COBWEB)) {
				dig(client, pos, stack -> stack.is(ItemTags.SWORDS) || stack.is(Items.SHEARS));
				return;
			}
		}
		if (!isSolid(client, feet.above(2))) {
			return;
		}
		BlockPos weakest = null;
		float fastest = 0;
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			BlockPos side = feet.relative(direction);
			BlockPos upper = side.above();
			if (!isSolid(client, side) && !isSolid(client, upper)) {
				return; // There is a way out.
			}
			BlockPos block = isSolid(client, upper) ? upper : side;
			float speed = client.level.getBlockState(block).getDestroyProgress(client.player, client.level, block);
			if (speed > fastest) {
				fastest = speed;
				weakest = block;
			}
		}
		if (weakest != null) {
			dig(client, weakest, stack -> stack.is(ItemTags.PICKAXES));
		}
	}

	private static boolean isSolid(Minecraft client, BlockPos pos) {
		return !client.level.getBlockState(pos).getCollisionShape(client.level, pos).isEmpty();
	}

	private static void dig(Minecraft client, BlockPos pos, Predicate<ItemStack> tool) {
		int slot = Hotbar.find(client, tool);
		if (slot >= 0) {
			Hotbar.select(client, slot);
		}
		Miner.dig(client, pos);
	}

	private void flood(Minecraft client, BlockPos feet) {
		int bucket = Hotbar.find(client, stack -> stack.is(Items.BUCKET));
		if (flood != null) {
			for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, -1, -1), feet.offset(1, 3, 1))) {
				if (bucket >= 0 && client.level.getFluidState(pos).isSource()) {
					float[] rotation = Rotations.to(client.player, Vec3.atCenterOf(pos));
					Hotbar.useLooking(client, bucket, rotation[0], rotation[1]);
					break;
				}
			}
			flood = null;
			wait = 5;
			return;
		}
		int full = Hotbar.find(client, stack -> stack.is(Items.WATER_BUCKET));
		if (full < 0 || client.level.dimension() == Level.NETHER) {
			// Without water the sword has to do it.
			for (BlockPos pos : List.of(feet, feet.above())) {
				if (client.level.getBlockState(pos).is(Blocks.COBWEB)) {
					dig(client, pos, stack -> stack.is(ItemTags.SWORDS) || stack.is(Items.SHEARS));
					return;
				}
			}
			return;
		}
		if (full >= 0 && (client.level.getBlockState(feet).is(Blocks.COBWEB) || client.level.getBlockState(feet.above()).is(Blocks.COBWEB))) {
			// Water above the head washes everything away.
			BlockPos above = client.level.getBlockState(feet.above()).is(Blocks.COBWEB) ? feet.above(2) : feet.above();
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				BlockPos wall = above.relative(direction);
				if (isSolid(client, wall)) {
					use(client, full, wall, direction.getOpposite());
					return;
				}
			}
			use(client, full, feet.below(), Direction.UP);
		}
	}

	private void use(Minecraft client, int slot, BlockPos block, Direction side) {
		Vec3 point = Vec3.atCenterOf(block).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5);
		float[] rotation = Rotations.to(client.player, point);
		Hotbar.useLooking(client, slot, rotation[0], rotation[1]);
		flood = block.relative(side);
		wait = 6;
	}
}
