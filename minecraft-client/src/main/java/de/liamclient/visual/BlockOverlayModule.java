package de.liamclient.visual;

import de.liamclient.gui.Theme;
import de.liamclient.module.Category;
import de.liamclient.module.Module;
import de.liamclient.module.WorldOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BlockOverlayModule extends Module implements WorldOverlay {
	public BlockOverlayModule() {
		super("block_overlay", "Block Overlay", Category.VISUAL, "Färbt den Block, den du ansiehst.");
	}

	@Override
	public void renderWorld(Minecraft client, float partialTick) {
		if (!(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockPos pos = hit.getBlockPos();
		VoxelShape shape = client.level.getBlockState(pos).getShape(client.level, pos);
		if (!shape.isEmpty()) {
			Gizmos.cuboid(shape.bounds().move(pos).inflate(0.003),
					GizmoStyle.strokeAndFill(Theme.accent(), 2.5F, Theme.fade(Theme.accent(), 0.2F)));
		}
	}
}
