package de.novaclient.fx;

import java.util.OptionalDouble;
import java.util.OptionalInt;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.render.UiPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Collects shapes in the world and draws them with two calls: one for everything that can be hidden by
 * blocks and one for what is seen through walls. Positions are world positions, sizes are in blocks.
 */
public final class WorldCanvas {
	private static final Matrix4f IDENTITY = new Matrix4f();

	private final ByteBufferBuilder memory = new ByteBufferBuilder(1 << 18);
	private final ByteBufferBuilder wallMemory = new ByteBufferBuilder(1 << 16);
	private BufferBuilder buffer;
	private BufferBuilder wallBuffer;
	private final FrustumIntersection frustum = new FrustumIntersection();
	private boolean culling;
	/** Half the width of the thinnest visible line at a distance of one block. */
	private float thinnest = 0.0011F;
	private boolean throughWalls;
	private double cameraX;
	private double cameraY;
	private double cameraZ;
	private final Vector3f right = new Vector3f();
	private final Vector3f up = new Vector3f();
	private final Vector3f look = new Vector3f();
	private final Vector3f corner = new Vector3f();
	private final Matrix4f pose = new Matrix4f();
	private boolean posed;
	private int count;
	private final Models models = new Models();

	/** For the hand: coordinates are the ones of the picture, without a place in the world. */
	/** True if a ball around a place is outside of the picture. */
	private boolean isOutside(double x, double y, double z, double radius) {
		// The picture shakes a little while walking, hence the reserve.
		return culling && !frustum.testSphere((float) (x - cameraX), (float) (y - cameraY), (float) (z - cameraZ), (float) radius + 0.5F);
	}

	void beginScreen() {
		cameraX = cameraY = cameraZ = 0;
		Matrix4f back = new Matrix4f(RenderSystem.getModelViewMatrix()).invert();
		back.transformDirection(right.set(1, 0, 0));
		back.transformDirection(up.set(0, 1, 0));
		back.transformDirection(look.set(0, 0, -1));
		throughWalls = false;
		posed = false;
		count = 0;
		culling = false;
		models.begin();
	}

	void begin(CameraRenderState camera) {
		cameraX = camera.pos.x;
		cameraY = camera.pos.y;
		cameraZ = camera.pos.z;
		Quaternionf rotation = new Quaternionf(camera.orientation);
		rotation.transform(right.set(1, 0, 0));
		rotation.transform(up.set(0, 1, 0));
		rotation.transform(look.set(0, 0, -1));
		throughWalls = false;
		posed = false;
		count = 0;
		frustum.set(SkyPainter.toScreen(), false);
		thinnest = SkyPainter.pixel() * 0.75F;
		culling = true;
		models.begin();
	}

	/** The following shapes are also visible behind blocks. */
	public void throughWalls(boolean value) {
		throughWalls = value;
	}

	/**
	 * The following {@link #face} calls use coordinates of their own around a place in the world.
	 * Change the returned matrix to turn and scale them; end with {@link #endModel()}.
	 */
	public Matrix4f model(double x, double y, double z) {
		posed = true;
		return pose.translation((float) (x - cameraX), (float) (y - cameraY), (float) (z - cameraZ));
	}

	/** Moves a matrix to a place in the world, without turning. */
	public Matrix4f place(Matrix4f matrix, double x, double y, double z) {
		return matrix.translation((float) (x - cameraX), (float) (y - cameraY), (float) (z - cameraZ));
	}

	/** Turns the front of a model (z) towards the camera, staying upright. */
	public Matrix4f faceCamera(Matrix4f matrix, double x, double z) {
		return matrix.rotateY((float) Math.atan2(cameraX - x, cameraZ - z));
	}

	public Vector3f right() {
		return right;
	}

	public Vector3f up() {
		return up;
	}

	/** Like {@link #place}, but turned as the picture: x to the right, y up, z towards the eye. */
	public Matrix4f axes(Matrix4f matrix, float x, float y, float z) {
		return matrix.set(right.x, right.y, right.z, 0, up.x, up.y, up.z, 0, -look.x, -look.y, -look.z, 0, x, y, z, 1);
	}

	public void endModel() {
		posed = false;
	}

	/** Distance from the camera in blocks. */
	public double distance(double x, double y, double z) {
		return Math.sqrt((x - cameraX) * (x - cameraX) + (y - cameraY) * (y - cameraY) + (z - cameraZ) * (z - cameraZ));
	}

	public Vec3 camera() {
		return new Vec3(cameraX, cameraY, cameraZ);
	}

	private BufferBuilder buffer() {
		if (throughWalls) {
			if (wallBuffer == null) {
				wallBuffer = new BufferBuilder(wallMemory, VertexFormat.Mode.QUADS, UiPipeline.FORMAT);
			}
			return wallBuffer;
		}
		if (buffer == null) {
			buffer = new BufferBuilder(memory, VertexFormat.Mode.QUADS, UiPipeline.FORMAT);
		}
		return buffer;
	}

	private void vertex(float x, float y, float z, int color, float u, float v, int shape, float param, float glow, float aux, float phase) {
		if (posed) {
			pose.transformPosition(corner.set(x, y, z));
			x = corner.x;
			y = corner.y;
			z = corner.z;
		}
		buffer().addVertex(x, y, z).setColor(color).setUv(u, v)
				.setUv1(shape, Math.round(param * 1000)).setUv2(Math.round(glow * 1000), Math.round(aux * 1000)).setLineWidth(phase);
	}

	/**
	 * Draws a 3D model at the place set with {@link #model}.
	 *
	 * @param time moves flames, feathers and the like, in seconds
	 * @param light brightness of the surroundings from 0 to 1, see {@link Body#light}
	 * @param glowing draws the shape as pure light
	 */
	public void draw(Model3d model, Matrix4f place, int color, float time, float light, boolean glowing) {
		if (isBehind(place.m30(), place.m31(), place.m32())) {
			return;
		}
		models.add(model, place, color, time, light, glowing);
	}

	/** True for places so far behind the camera that nothing of them can be seen, even with the widest view. */
	private boolean isBehind(float x, float y, float z) {
		float ahead = x * look.x + y * look.y + z * look.z;
		return ahead < 0 && ahead * ahead > 9 || ahead < 0.12F * Math.sqrt(x * x + y * y + z * z) && x * x + y * y + z * z > 16;
	}

	/** Like {@link #draw}, for things in hands, which are never behind the camera. */
	void drawHeld(Model3d model, Matrix4f place, int color, float time, float light) {
		models.add(model, place, color, time, light, false);
	}

	// Shapes that face the camera

	/** @param glow 0 covers what is behind it, 1 only adds light */
	public void billboard(Shape shape, double x, double y, double z, float size, float rotation, int color, float glow, float param,
			float aux, float phase) {
		if (color >>> 24 == 0 || size <= 0 || size < 1 && isBehind((float) (x - cameraX), (float) (y - cameraY), (float) (z - cameraZ))) {
			return;
		}
		float cos = (float) Math.cos(rotation) * size;
		float sin = (float) Math.sin(rotation) * size;
		float ax = right.x * cos + up.x * sin;
		float ay = right.y * cos + up.y * sin;
		float az = right.z * cos + up.z * sin;
		float bx = up.x * cos - right.x * sin;
		float by = up.y * cos - right.y * sin;
		float bz = up.z * cos - right.z * sin;
		quad((float) (x - cameraX), (float) (y - cameraY), (float) (z - cameraZ), ax, ay, az, bx, by, bz,
				shape.ordinal(), color, glow, param, aux, phase);
	}

	/**
	 * Looks exactly like a {@link #billboard} at this place but is drawn nearer to the camera, so that the ground does
	 * not cut through it. Walls in front of it still hide it.
	 *
	 * @param share how much of the distance stays, from 0 to 1
	 */
	public void front(Shape shape, double x, double y, double z, float size, float rotation, int color, float glow, float param, float aux, float phase, float share) {
		billboard(shape, cameraX + (x - cameraX) * share, cameraY + (y - cameraY) * share, cameraZ + (z - cameraZ) * share, size * share, rotation, color, glow, param, aux, phase);
	}

	public void glow(double x, double y, double z, float size, int color) {
		billboard(Shape.GLOW, x, y, z, size, 0, color, 1, 0.5F, 0, 0);
	}

	// Shapes lying flat

	public void ground(Shape shape, double x, double y, double z, float size, float rotation, int color, float glow, float param, float aux,
			float phase) {
		if (color >>> 24 == 0) {
			return;
		}
		float cos = (float) Math.cos(rotation) * size;
		float sin = (float) Math.sin(rotation) * size;
		quad((float) (x - cameraX), (float) (y - cameraY), (float) (z - cameraZ), cos, 0, sin, -sin, 0, cos,
				shape.ordinal(), color, glow, param, aux, phase);
	}

	/** A quad around a middle with two half axes; local runs from -1 to 1. */
	private void quad(float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, int shape, int color,
			float glow, float param, float aux, float phase) {
		vertex(x - ax - bx, y - ay - by, z - az - bz, color, -1, -1, shape, param, glow, aux, phase);
		vertex(x + ax - bx, y + ay - by, z + az - bz, color, 1, -1, shape, param, glow, aux, phase);
		vertex(x + ax + bx, y + ay + by, z + az + bz, color, 1, 1, shape, param, glow, aux, phase);
		vertex(x - ax + bx, y - ay + by, z - az + bz, color, -1, 1, shape, param, glow, aux, phase);
		count++;
	}

	/** An upright column that turns with the camera. */
	public void beam(double x, double y, double z, float halfWidth, float height, int color, float phase) {
		float cx = (float) (x - cameraX);
		float cy = (float) (y - cameraY);
		float cz = (float) (z - cameraZ);
		float length = (float) Math.sqrt(cx * cx + cz * cz) + 1.0E-4F;
		float sx = -cz / length * halfWidth;
		float sz = cx / length * halfWidth;
		int shape = Shape.BEAM.ordinal();
		vertex(cx - sx, cy, cz - sz, color, -1, 0, shape, 0, 1, 0, phase);
		vertex(cx + sx, cy, cz + sz, color, 1, 0, shape, 0, 1, 0, phase);
		vertex(cx + sx, cy + height, cz + sz, color, 1, 1, shape, 0, 1, 0, phase);
		vertex(cx - sx, cy + height, cz - sz, color, -1, 1, shape, 0, 1, 0, phase);
		count++;
	}

	/** One piece of a glowing line that always shows its full width to the camera. */
	public void ribbon(Vec3 from, Vec3 to, float fromWidth, float toWidth, int fromColor, int toColor, float glow) {
		line((float) (from.x - cameraX), (float) (from.y - cameraY), (float) (from.z - cameraZ), (float) (to.x - cameraX), (float) (to.y - cameraY), (float) (to.z - cameraZ), fromWidth, toWidth,
				fromColor, toColor, glow);
	}

	/** Coordinates relative to the camera. */
	private void line(float x0, float y0, float z0, float x1, float y1, float z1, float fromWidth, float toWidth, int fromColor, int toColor, float glow) {
		corner.set(x1 - x0, y1 - y0, z1 - z0).cross((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2);
		if (corner.lengthSquared() < 1.0E-9F) {
			return;
		}
		corner.normalize();
		float sx = corner.x;
		float sy = corner.y;
		float sz = corner.z;
		int shape = Shape.RIBBON.ordinal();
		vertex(x0 - sx * fromWidth, y0 - sy * fromWidth, z0 - sz * fromWidth, fromColor, 0, -1, shape, 0, glow, 0, 0);
		vertex(x0 + sx * fromWidth, y0 + sy * fromWidth, z0 + sz * fromWidth, fromColor, 0, 1, shape, 0, glow, 0, 0);
		vertex(x1 + sx * toWidth, y1 + sy * toWidth, z1 + sz * toWidth, toColor, 1, 1, shape, 0, glow, 0, 0);
		vertex(x1 - sx * toWidth, y1 - sy * toWidth, z1 - sz * toWidth, toColor, 1, -1, shape, 0, glow, 0, 0);
		count++;
	}

	/** An upright band of light between two places. */
	public void veil(Vec3 from, Vec3 to, float height, int fromColor, int toColor) {
		float x0 = (float) (from.x - cameraX);
		float y0 = (float) (from.y - cameraY);
		float z0 = (float) (from.z - cameraZ);
		float x1 = (float) (to.x - cameraX);
		float y1 = (float) (to.y - cameraY);
		float z1 = (float) (to.z - cameraZ);
		int shape = Shape.SOLID.ordinal();
		vertex(x0, y0, z0, fromColor, 0, 0, shape, 0, 1, 0, 0);
		vertex(x0, y0 + height, z0, Colors.fade(fromColor, 0.35F), 0, 1, shape, 0, 1, 0, 0);
		vertex(x1, y1 + height, z1, Colors.fade(toColor, 0.35F), 1, 1, shape, 0, 1, 0, 0);
		vertex(x1, y1, z1, toColor, 1, 0, shape, 0, 1, 0, 0);
		count++;
	}

	/** Half the width of a ribbon whose bright middle shall be so many pixels wide at this place. */
	public float pixels(Vec3 place, float count) {
		return (float) (thinnest / 0.75F * distance(place.x, place.y, place.z) * count * 1.5F);
	}

	/** A place in the world as seen from the camera, for {@link #face} without a model. */
	public Vector3f relative(Vec3 place) {
		return new Vector3f((float) (place.x - cameraX), (float) (place.y - cameraY), (float) (place.z - cameraZ));
	}

	// Ready-made marks

	private static final int[][] SIDES = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};

	private static Vec3 corner(AABB box, int index) {
		return new Vec3((index & 1) == 0 ? box.minX : box.maxX, (index & 2) == 0 ? box.minY : box.maxY, (index & 4) == 0 ? box.minZ : box.maxZ);
	}

	/**
	 * A glowing frame.
	 *
	 * @param fill opacity of the sides
	 * @param line half width of the edges; they never get thinner than a pixel or so
	 */
	public void box(AABB box, int color, float fill, float line) {
		double x = (box.minX + box.maxX) / 2;
		double y = (box.minY + box.maxY) / 2;
		double z = (box.minZ + box.maxZ) / 2;
		if (!isOutside(x, y, z, box.getSize() * 0.9)) {
			block(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, distance(x, y, z), 0x3F, 0xFFFFFF, color, fill, line);
		}
	}

	/** Lines and sides of a box; the bits say which of them are drawn. */
	private void block(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, double away, int sides, int edges, int color, float fill, float line) {
		float[] x = {(float) (minX - cameraX), (float) (maxX - cameraX)};
		float[] y = {(float) (minY - cameraY), (float) (maxY - cameraY)};
		float[] z = {(float) (minZ - cameraZ), (float) (maxZ - cameraZ)};
		float width = (float) Math.max(line, away * thinnest);
		int top = Colors.mix(color, 0xFFFFFFFF, 0.30F);
		if (away < 90 && line > 0) {
			for (int i = 0; i < 8; i++) {
				for (int axis = 0; axis < 3; axis++) {
					if ((i >> axis & 1) == 0 && (edges >> i * 3 + axis & 1) != 0) {
						int other = i | 1 << axis;
						line(x[i & 1], y[i >> 1 & 1], z[i >> 2 & 1], x[other & 1], y[other >> 1 & 1], z[other >> 2 & 1], width, width, (i & 2) == 0 ? color : top, (other & 2) == 0 ? color : top,
								0.45F);
					}
				}
			}
		}
		float strength = away < 90 ? fill : Math.max(fill, 0.3F);
		if (strength <= 0) {
			return;
		}
		int low = Colors.fade(color, strength);
		int high = Colors.fade(top, strength * 0.35F);
		int id = Shape.SOLID.ordinal();
		for (int side = 0; side < 6; side++) {
			if ((sides >> side & 1) == 0) {
				continue;
			}
			for (int k = 0; k < 4; k++) {
				int c = SIDES[side][k];
				vertex(x[c & 1], y[c >> 1 & 1], z[c >> 2 & 1], (c & 2) == 0 ? low : high, k >> 1, k == 0 || k == 3 ? -1 : 1, id, 0, 0.5F, 0, 0);
			}
			count++;
		}
	}

	/**
	 * One block of a group: only the sides and edges that belong to the outside of the whole group.
	 *
	 * @param cell made by {@link Cells}
	 */
	public void cell(Cells.Cell cell, int color, float fill, float line) {
		double x = cell.x() + 0.5;
		double y = cell.y() + 0.5;
		double z = cell.z() + 0.5;
		if (!isOutside(x, y, z, 0.9)) {
			block(cell.x(), cell.y(), cell.z(), cell.x() + 1, cell.y() + 1, cell.z() + 1, distance(x, y, z), cell.sides(), cell.edges(), color, fill, line);
		}
	}

	/** Light that rises from the edges of a place on the ground. */
	public void column(AABB box, float height, int color) {
		Vec3[] corners = {new Vec3(box.minX, box.minY, box.minZ), new Vec3(box.maxX, box.minY, box.minZ), new Vec3(box.maxX, box.minY, box.maxZ),
				new Vec3(box.minX, box.minY, box.maxZ)};
		for (int i = 0; i < 4; i++) {
			Vec3 from = corners[i];
			Vec3 to = corners[(i + 1) % 4];
			Vector3f a = relative(from);
			Vector3f b = relative(to);
			Vector3f c = relative(to.add(0, height, 0));
			Vector3f d = relative(from.add(0, height, 0));
			int low = Colors.fade(color, 0.55F);
			face(Shape.SOLID, a, d, c, b, low, 0, 0, low, 0.9F, 0);
			ribbon(from, to, 0.02F, 0.02F, color, color, 0.7F);
		}
	}

	/** A name plate that keeps about the same size on the screen. Its lower edge is at the place. */
	public void label(Vec3 place, String title, String sub, int color) {
		float unit = (float) (0.00236 * Math.max(3, distance(place.x, place.y, place.z)));
		float titleWidth = UiFont.SEMIBOLD.width(title, 12);
		float subWidth = sub == null ? 0 : UiFont.MEDIUM.width(sub, 10);
		float width = Math.max(titleWidth, subWidth) + 20;
		float height = sub == null ? 20 : 31;
		float middle = height / 2 * unit;
		plate(place.x, place.y, place.z, 0, middle, (width + 2) * unit, (height + 2) * unit, 7 * unit, Colors.fade(color, 0.55F));
		plate(place.x, place.y, place.z, 0, middle, width * unit, height * unit, 6 * unit, 0xE60B0C14);
		plate(place.x, place.y, place.z, (-width / 2 + 5) * unit, middle, 2 * unit, (height - 10) * unit, unit, color);
		text(UiFont.SEMIBOLD, title, place.x, place.y, place.z, 12 * unit, 2 * unit, middle + (sub == null ? 0 : 6) * unit, 0xFFFFFFFF, false);
		if (sub != null) {
			text(UiFont.MEDIUM, sub, place.x, place.y, place.z, 10 * unit, 2 * unit, middle - 7.5F * unit, 0xFFA5A8BD, false);
		}
	}

	/** A line from the crosshair to a place, equally thick everywhere on the screen. */
	public void tracer(Vec3 to, float thickness, int color) {
		tracer(to, thickness, color, 0);
	}

	/** @param down how far below the crosshair the line starts; 0.6 is about the lower edge of the picture */
	public void tracer(Vec3 to, float thickness, int color, float down) {
		double ahead = (to.x - cameraX) * look.x + (to.y - cameraY) * look.y + (to.z - cameraZ) * look.z;
		Vec3 start = new Vec3(cameraX + look.x - up.x * down, cameraY + look.y - up.y * down, cameraZ + look.z - up.z * down);
		Vec3 end = to;
		if (ahead < 0.2) {
			// The part behind the camera cannot be seen; end the line where it leaves the picture.
			double share = (1 - 0.2) / (1 - ahead);
			end = start.lerp(to, share);
		}
		// About a pixel for thickness one, and a little more on large screens
		float thin = Math.max(0.0011F * thickness, thinnest * Math.max(1, thickness * 0.8F));
		float width = (float) (thin * Math.max(0.2, Math.max(0.2, ahead)));
		// A soft glow around a bright core
		ribbon(start, end, thin * 3.2F, width * 3.2F, 0, Colors.fade(color, 0.30F), 1);
		ribbon(start, end, thin, width, Colors.fade(color, 0.25F), color, 0.6F);
	}

	/** A shape that lies flat on a surface. */
	public void decal(Shape shape, Vec3 place, Direction side, float size, float rotation, int color, float glow, float param, float aux, float phase) {
		float nx = side.getStepX();
		float ny = side.getStepY();
		float nz = side.getStepZ();
		float cos = (float) Math.cos(rotation) * size;
		float sin = (float) Math.sin(rotation) * size;
		// Two axes that lie in the surface
		float ux = Math.abs(nx) > 0.5F ? 0 : 1;
		float uz = Math.abs(nx) > 0.5F ? 1 : 0;
		float vx = ny * uz;
		float vy = nz * ux - nx * uz;
		float vz = -ny * ux;
		float away = 0.03F;
		quad((float) (place.x - cameraX) + nx * away, (float) (place.y - cameraY) + ny * away, (float) (place.z - cameraZ) + nz * away,
				ux * cos + vx * sin, vy * sin, uz * cos + vz * sin, vx * cos - ux * sin, vy * cos, vz * cos - uz * sin, shape.ordinal(), color, glow, param, aux, phase);
	}

	/** A shape that stands across a direction, like a gate on a way. */
	public void across(Shape shape, Vec3 place, Vec3 way, float size, float rotation, int color, float glow, float param, float aux, float phase) {
		Vec3 side = way.cross(new Vec3(0, 1, 0));
		side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
		Vec3 top = side.cross(way).normalize();
		float cos = (float) Math.cos(rotation) * size;
		float sin = (float) Math.sin(rotation) * size;
		Vec3 a = side.scale(cos).add(top.scale(sin));
		Vec3 b = top.scale(cos).subtract(side.scale(sin));
		quad((float) (place.x - cameraX), (float) (place.y - cameraY), (float) (place.z - cameraZ), (float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, shape.ordinal(), color, glow, param,
				aux, phase);
	}

	// Free faces, in camera coordinates or inside a model

	/** Four corners with their own colors; local goes around as (0,-1) (0,1) (1,1) (1,-1). */
	public void face(Shape shape, Vector3f a, Vector3f b, Vector3f c, Vector3f d, int colorA, int colorB, int colorC, int colorD, float glow,
			float phase) {
		int id = shape.ordinal();
		vertex(a.x, a.y, a.z, colorA, 0, -1, id, 0, glow, 0, phase);
		vertex(b.x, b.y, b.z, colorB, 0, 1, id, 0, glow, 0, phase);
		vertex(c.x, c.y, c.z, colorC, 1, 1, id, 0, glow, 0, phase);
		vertex(d.x, d.y, d.z, colorD, 1, -1, id, 0, glow, 0, phase);
		count++;
	}

	// Text

	/**
	 * Text facing the camera, centered on a place in the world.
	 *
	 * @param size height of the font in blocks
	 * @param shiftX moves it to the right, in blocks
	 */
	public void text(UiFont font, String text, double x, double y, double z, float size, float shiftX, float shiftY, int color, boolean outline) {
		float startX = shiftX - font.width(text, size) / 2;
		float baseline = shiftY - font.capHeight(size) / 2;
		float cx = (float) (x - cameraX);
		float cy = (float) (y - cameraY);
		float cz = (float) (z - cameraZ);
		int shape = Shape.TEXT.ordinal();
		float edge = outline ? 1 : 0;
		font.layout(text, size, (left, top, rightSide, bottom, u0, v0, u1, v1) -> {
			textVertex(cx, cy, cz, startX + left, baseline - top, color, u0, v0, shape, edge);
			textVertex(cx, cy, cz, startX + left, baseline - bottom, color, u0, v1, shape, edge);
			textVertex(cx, cy, cz, startX + rightSide, baseline - bottom, color, u1, v1, shape, edge);
			textVertex(cx, cy, cz, startX + rightSide, baseline - top, color, u1, v0, shape, edge);
			count++;
		});
	}

	private void textVertex(float cx, float cy, float cz, float dx, float dy, int color, float u, float v, int shape, float edge) {
		vertex(cx + right.x * dx + up.x * dy, cy + right.y * dx + up.y * dy, cz + right.z * dx + up.z * dy, color, u, v, shape, edge, 0, 0, 0);
	}

	/** Rounded rectangle facing the camera; all lengths in blocks. */
	public void plate(double x, double y, double z, float shiftX, float shiftY, float width, float height, float radius, int color) {
		float cx = (float) (x - cameraX) + right.x * shiftX + up.x * shiftY;
		float cy = (float) (y - cameraY) + right.y * shiftX + up.y * shiftY;
		float cz = (float) (z - cameraZ) + right.z * shiftX + up.z * shiftY;
		float w = width / 2;
		float h = height / 2;
		// The shader measures in heights: the plate is "aspect" wide and 1 high.
		float aspect = w / h;
		float corner = radius / h;
		int shape = Shape.PLATE.ordinal();
		// A tenth, because long plates would not fit into the 16 bits of this number.
		float packed = aspect / 10;
		vertex(cx - right.x * w - up.x * h, cy - right.y * w - up.y * h, cz - right.z * w - up.z * h, color, -aspect, -1, shape, corner, 0, packed, 0);
		vertex(cx + right.x * w - up.x * h, cy + right.y * w - up.y * h, cz + right.z * w - up.z * h, color, aspect, -1, shape, corner, 0, packed, 0);
		vertex(cx + right.x * w + up.x * h, cy + right.y * w + up.y * h, cz + right.z * w + up.z * h, color, aspect, 1, shape, corner, 0, packed, 0);
		vertex(cx - right.x * w + up.x * h, cy - right.y * w + up.y * h, cz - right.z * w + up.z * h, color, -aspect, 1, shape, corner, 0, packed, 0);
		count++;
	}

	// Drawing

	int count() {
		return count + models.count();
	}

	int triangles() {
		return count * 2 + models.triangles();
	}

	void finish(RenderTarget target) {
		models.finish(target);
		draw(FxPipelines.WORLD, buffer, target);
		draw(FxPipelines.WORLD_THROUGH_WALLS, wallBuffer, target);
		buffer = null;
		wallBuffer = null;
	}

	private static void draw(RenderPipeline pipeline, BufferBuilder builder, RenderTarget target) {
		if (builder == null) {
			return;
		}
		try (MeshData mesh = builder.build()) {
			if (mesh == null) {
				return;
			}
			GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
					.writeTransform(RenderSystem.getModelViewMatrix(), new Vector4f(1, 1, 1, 1), new Vector3f(), IDENTITY);
			GpuBuffer vertices = UiPipeline.FORMAT.uploadImmediateVertexBuffer(mesh.vertexBuffer());
			RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
			GpuBuffer indexBuffer = indices.getBuffer(mesh.drawState().indexCount());
			TextureSetup atlas = UiFont.texture();
			try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
					.createRenderPass(() -> "NOVA world effects", target.getColorTextureView(), OptionalInt.empty(), target.getDepthTextureView(),
							OptionalDouble.empty())) {
				pass.setPipeline(pipeline);
				RenderSystem.bindDefaultUniforms(pass);
				pass.setUniform("DynamicTransforms", transforms);
				pass.bindTexture("Sampler0", atlas.texure0(), atlas.sampler0());
				pass.setVertexBuffer(0, vertices);
				pass.setIndexBuffer(indexBuffer, indices.type());
				pass.drawIndexed(0, 0, mesh.drawState().indexCount(), 1);
			}
		}
	}

	/** Angle around the y axis with which a model that looks towards +z faces the camera. */
	public float yawTo(double x, double z) {
		return (float) Math.atan2(cameraX - x, cameraZ - z);
	}
}
