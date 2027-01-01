package de.novaclient.feature.render;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/** A glowing frame around the block you look at; it glides from block to block. */
public final class BlockOverlayModule extends Module implements WorldEffect {
	private final ThemedColor color = themedColor();
	private final NumberSetting fill = number("fill", "Füllung (%)", 20, 0, 80, 5);
	private final NumberSetting width = number("width", "Linien", 3, 1, 8, 0.5);
	private final BoolSetting glide = bool("glide", "Gleitet zum nächsten Block", true);
	/** minX, minY, minZ, maxX, maxY, maxZ */
	private final double[] box = new double[6];
	private float visible;

	public BlockOverlayModule() {
		super("block_overlay", "Block Overlay", Category.RENDER, "Leuchtender Rahmen um den Block, den du ansiehst.");
	}

	private int colorAt(double phase) {
		return color.followsTheme().on() ? ThemeManager.accentWave((float) phase) : color.own().argb();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		AABB target = null;
		if (client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
			BlockPos pos = hit.getBlockPos();
			VoxelShape shape = client.level.getBlockState(pos).getShape(client.level, pos);
			if (!shape.isEmpty()) {
				target = shape.bounds().move(pos).inflate(0.008);
			}
		}
		float delta = AnimationManager.delta();
		visible += ((target != null ? 1 : 0) - visible) * Math.min(1, delta * 14);
		if (target != null) {
			double[] to = {target.minX, target.minY, target.minZ, target.maxX, target.maxY, target.maxZ};
			boolean far = Math.abs(to[0] - box[0]) + Math.abs(to[1] - box[1]) + Math.abs(to[2] - box[2]) > 6;
			double step = !glide.on() || far || visible < 0.1F ? 1 : 1 - Math.exp(-delta * 22);
			for (int i = 0; i < 6; i++) {
				box[i] += (to[i] - box[i]) * step;
			}
		}
		if (visible < 0.02F) {
			return;
		}
		float line = width.asFloat() * 0.0105F;
		for (int i = 0; i < 8; i++) {
			for (int axis = 0; axis < 3; axis++) {
				if ((i >> axis & 1) == 0) {
					int other = i | 1 << axis;
					canvas.ribbon(corner(i), corner(other), line, line, Colors.fade(colorAt(phase(i)), visible), Colors.fade(colorAt(phase(other)), visible), 0.35F);
				}
			}
		}
		float inside = fill.asFloat() / 100 * visible;
		if (inside > 0) {
			int[][] faces = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
			for (int[] face : faces) {
				canvas.face(Shape.SOLID, point(canvas, face[0]), point(canvas, face[1]), point(canvas, face[2]), point(canvas, face[3]),
						Colors.fade(colorAt(phase(face[0])), inside), Colors.fade(colorAt(phase(face[1])), inside), Colors.fade(colorAt(phase(face[2])), inside),
						Colors.fade(colorAt(phase(face[3])), inside), 0.2F, 0);
			}
		}
	}

	private static double phase(int corner) {
		return Integer.bitCount(corner) * 0.9;
	}

	private Vec3 corner(int index) {
		return new Vec3(box[(index & 1) == 0 ? 0 : 3], box[(index & 2) == 0 ? 1 : 4], box[(index & 4) == 0 ? 2 : 5]);
	}

	private Vector3f point(WorldCanvas canvas, int index) {
		return canvas.relative(corner(index));
	}
}
