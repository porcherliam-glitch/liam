package de.novaclient.feature.render;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.mixin.MultiPlayerGameModeAccessor;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/** A glowing frame around the block you look at; it glides from block to block. */
public final class BlockOverlayModule extends Module implements WorldEffect {
	private final ThemedColor color = themedColor();
	private final ModeSetting style = mode("style", "Form", "Ganzer Rahmen", "Nur Ecken", "Nur die Seite, die du ansiehst", "Hologramm");
	private final NumberSetting fill = number("fill", "Füllung (%)", 20, 0, 80, 5);
	private final NumberSetting width = number("width", "Linien", 3, 1, 8, 0.5);
	private final BoolSetting glide = bool("glide", "Gleitet zum nächsten Block", true);
	private final BoolSetting digging = bool("digging", "Fortschritt beim Abbauen zeigen", true);
	private final BoolSetting named = bool("named", "Name des Blocks darüber", false);
	private final Anim progress = new Anim(0);
	private Direction side = Direction.UP;
	/** minX, minY, minZ, maxX, maxY, maxZ */
	private final double[] box = new double[6];
	private float visible;

	public BlockOverlayModule() {
		super("block_overlay", "Block Overlay", Category.RENDER, "Leuchtender Rahmen um den Block, den du ansiehst, mit Fortschritt beim Abbauen.");
	}

	private int colorAt(double phase) {
		return color.followsTheme().on() ? ThemeManager.accentWave((float) phase) : color.own().argb();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		AABB target = null;
		if (client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
			BlockPos pos = hit.getBlockPos();
			side = hit.getDirection();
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
		float dug = digging.on() && client.gameMode != null && client.gameMode.isDestroying() ? ((MultiPlayerGameModeAccessor) client.gameMode).nova$destroyProgress() : 0;
		float done = progress.glide(Math.min(1, dug), dug > 0 ? 24 : 12);
		if (done > 0.02F) {
			mining(canvas, done, line);
		}
		if (named.on() && target != null && client.hitResult instanceof BlockHitResult hit) {
			canvas.label(new Vec3((box[0] + box[3]) / 2, box[4] + 0.42, (box[2] + box[5]) / 2), client.level.getBlockState(hit.getBlockPos()).getBlock().getName().getString(),
					done > 0.02F ? Math.round(done * 100) + " %" : null, colorAt(0));
		}
		if (style.index() == 2) {
			face(canvas, line);
			return;
		}
		if (style.index() == 3) {
			hologram(canvas, line);
			return;
		}
		if (style.index() == 1) {
			for (int i = 0; i < 8; i++) {
				for (int axis = 0; axis < 3; axis++) {
					Vec3 from = corner(i);
					Vec3 to = from.lerp(corner(i ^ 1 << axis), 0.26);
					int paint = Colors.fade(colorAt(phase(i)), visible);
					canvas.ribbon(from, to, line * 1.3F, line * 1.3F, paint, Colors.fade(paint, 0.75F), 0.45F);
				}
			}
		}
		for (int i = 0; i < 8 && style.index() == 0; i++) {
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

	/** A second box grows inside, from red to green, and its light gets stronger. */
	private void mining(WorldCanvas canvas, float done, float line) {
		int paint = done < 0.5F ? Colors.mix(0xFFFF4D5E, 0xFFFFC857, done * 2) : Colors.mix(0xFFFFC857, 0xFF5BE584, done * 2 - 1);
		Vec3 middle = new Vec3((box[0] + box[3]) / 2, (box[1] + box[4]) / 2, (box[2] + box[5]) / 2);
		double x = (box[3] - box[0]) / 2 * done;
		double y = (box[4] - box[1]) / 2 * done;
		double z = (box[5] - box[2]) / 2 * done;
		AABB inner = new AABB(middle.x - x, middle.y - y, middle.z - z, middle.x + x, middle.y + y, middle.z + z);
		canvas.throughWalls(true);
		canvas.box(inner, Colors.fade(paint, visible), 0.16F, line * 0.8F);
		canvas.throughWalls(false);
		canvas.box(inner.inflate(0.004), Colors.fade(paint, visible), 0.10F + 0.25F * done, line);
	}

	private void face(WorldCanvas canvas, float line) {
		int axis = side.getAxis().ordinal();
		int bit = 1 << axis;
		boolean far = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
		int[] around = {0, 1 << (axis + 1) % 3, 1 << (axis + 1) % 3 | 1 << (axis + 2) % 3, 1 << (axis + 2) % 3};
		int[] edge = new int[4];
		for (int i = 0; i < 4; i++) {
			edge[i] = around[i] | (far ? bit : 0);
		}
		for (int i = 0; i < 4; i++) {
			canvas.ribbon(corner(edge[i]), corner(edge[(i + 1) % 4]), line, line, Colors.fade(colorAt(phase(edge[i])), visible), Colors.fade(colorAt(phase(edge[(i + 1) % 4])), visible), 0.4F);
		}
		float inside = fill.asFloat() / 100 * visible;
		canvas.face(Shape.SOLID, point(canvas, edge[0]), point(canvas, edge[1]), point(canvas, edge[2]), point(canvas, edge[3]), Colors.fade(colorAt(phase(edge[0])), inside), Colors.fade(colorAt(phase(edge[1])), inside),
				Colors.fade(colorAt(phase(edge[2])), inside), Colors.fade(colorAt(phase(edge[3])), inside), 0.3F, 0);
	}

	/** Thin layers that wander upwards through the block. */
	private void hologram(WorldCanvas canvas, float line) {
		float time = AnimationManager.time() * 0.35F;
		for (int layer = 0; layer < 4; layer++) {
			float share = (time + layer / 4F) % 1;
			double y = Mth.lerp(share, box[1], box[4]);
			float strength = Mth.sin(share * Mth.PI) * visible;
			// The same wave runs over the side you look at, from the middle outwards.
			wave(canvas, share, line, strength);
			Vec3[] ring = {new Vec3(box[0], y, box[2]), new Vec3(box[3], y, box[2]), new Vec3(box[3], y, box[5]), new Vec3(box[0], y, box[5])};
			for (int i = 0; i < 4; i++) {
				int paint = Colors.fade(colorAt(share * 3), strength);
				canvas.ribbon(ring[i], ring[(i + 1) % 4], line * 0.9F, line * 0.9F, paint, paint, 0.7F);
			}
		}
		for (int i = 0; i < 8; i++) {
			for (int axis = 0; axis < 3; axis++) {
				Vec3 from = corner(i);
				canvas.ribbon(from, from.lerp(corner(i ^ 1 << axis), 0.18), line, line, Colors.fade(colorAt(phase(i)), visible), 0, 0.6F);
			}
		}
	}

	/** A frame on the side you look at that grows from the middle to the edge. */
	private void wave(WorldCanvas canvas, float share, float line, float strength) {
		int axis = side.getAxis().ordinal();
		int near = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 << axis : 0;
		int[] around = {near, near | 1 << (axis + 1) % 3, near | 1 << (axis + 1) % 3 | 1 << (axis + 2) % 3, near | 1 << (axis + 2) % 3};
		Vec3 middle = corner(around[0]).lerp(corner(around[2]), 0.5);
		for (int i = 0; i < 4; i++) {
			int paint = Colors.fade(colorAt(share * 3), strength);
			canvas.ribbon(middle.lerp(corner(around[i]), share), middle.lerp(corner(around[(i + 1) % 4]), share), line * 0.8F, line * 0.8F, paint, paint, 0.7F);
		}
	}

	/** True if the thin black lines of the game must not be drawn as well. */
	public boolean hidesOutline() {
		return isEnabled() && visible > 0.3F;
	}
}
