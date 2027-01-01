package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Puts a block between you and a loaded anchor, which catches the explosion. */
public final class SafeAnchorModule extends Module {
	public SafeAnchorModule() {
		super("safe_anchor", "Safe Anchor", Category.COMBAT, "Setzt einen Schutzblock zwischen dich und den geladenen Seelenanker.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockState state = client.level.getBlockState(hit.getBlockPos());
		if (!state.is(Blocks.RESPAWN_ANCHOR) || state.getValue(RespawnAnchorBlock.CHARGE) == 0) {
			return;
		}
		Vec3 way = client.player.position().subtract(Vec3.atBottomCenterOf(hit.getBlockPos()));
		BlockPos shield = hit.getBlockPos().relative(Direction.getApproximateNearest(way.x, 0, way.z));
		if (!client.player.getBoundingBox().intersects(new AABB(shield))) {
			Hotbar.place(client, shield, Hotbar.find(client, stack -> stack.is(Items.GLOWSTONE) || stack.is(Items.OBSIDIAN) || stack.is(Items.COBBLESTONE)));
		}
	}
}
