package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.module.WorldOverlay;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BlockOverlayModule extends Module implements WorldOverlay {
	private final ThemedColor color = themedColor();
	private final NumberSetting fill = number("fill", "Füllung (%)", 20, 0, 80, 5);

	public BlockOverlayModule() {
		super("block_overlay", "Block Overlay", Category.RENDER, "Färbt den Block, den du ansiehst.");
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
					GizmoStyle.strokeAndFill(color.argb(), 2.5F, Colors.fade(color.argb(), fill.asFloat() / 100)));
		}
	}
}
