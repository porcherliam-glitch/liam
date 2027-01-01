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
import net.minecraft.world.phys.Vec3;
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
		float x0 = (float) (from.x - cameraX);
		float y0 = (float) (from.y - cameraY);
		float z0 = (float) (from.z - cameraZ);
		float x1 = (float) (to.x - cameraX);
		float y1 = (float) (to.y - cameraY);
		float z1 = (float) (to.z - cameraZ);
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

	/** A place in the world as seen from the camera, for {@link #face} without a model. */
	public Vector3f relative(Vec3 place) {
		return new Vector3f((float) (place.x - cameraX), (float) (place.y - cameraY), (float) (place.z - cameraZ));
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
}
