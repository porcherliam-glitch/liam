package de.novaclient.fx;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Locale;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import org.lwjgl.system.MemoryUtil;

/** The 3D models, shaped by {@code tools/models/build_models.py}. They are loaded when first needed and stay on the graphics card. */
public enum Model3d {
	HEART, STAR, CRYSTAL, SNOWFLAKE, PETAL, BUBBLE, CUBE, GHOST, FLAME, PLANET, PLANET_RING,
	/** Simple versions for particles, which are small but many. */
	SNOWFLAKE_SMALL, HEART_SMALL, STAR_SMALL, BUBBLE_SMALL, PETAL_SMALL, CUBE_SMALL, GHOST_SMALL,
	FEATHER_WING, FEATHER_WING_RIGHT, DRAGON_WING, DRAGON_WING_RIGHT,
	CROWN, HORNS, CAT_EARS, HALO, STRAW_HAT, WIZARD_HAT,
	KATANA, ROYAL_SWORD, NOVA_BLADE, DRAGON_SWORD, ICE_SWORD, LASER_SWORD, SCYTHE, BLOSSOM_SWORD,
	DEMON_SWORD, BUSTER_SWORD, ANGEL_SWORD, STORM_BLADE, WAR_AXE, TWIN_BLADE,
	/** Turns around an end crystal. */
	ORBIT_RING,
	COIN,
	/** Like the flame, but without a face. */
	FIRE,
	SANTA_HAT, TOP_HAT, BUNNY_EARS, HEADPHONES, VIKING_HELMET, MUSHROOM_HAT, FLOWER_CROWN,
	/** Companions; the wings of the bee are drawn on their own, because they move. */
	DUCK, BEE, BEE_WING, MINI_DRAGON, CAT, PENGUIN, AXOLOTL, UFO,
	BUTTERFLY_WING, BUTTERFLY_WING_RIGHT, CRYSTAL_WING, CRYSTAL_WING_RIGHT, BLADE_WING, BLADE_WING_RIGHT;

	static final VertexFormat FORMAT = VertexFormat.builder()
			.add("Position", VertexFormatElement.POSITION)
			.add("Color", VertexFormatElement.COLOR)
			.add("UV0", VertexFormatElement.UV0)
			.add("UV1", VertexFormatElement.UV1)
			.add("Normal", VertexFormatElement.NORMAL)
			.padding(1)
			.build();

	/** A loaded model. The indices are sorted: solid parts, then fur, then glass and light. */
	record Mesh(GpuBuffer vertices, GpuBuffer indices, int solid, int fur, int glass) {
	}

	private Mesh mesh;

	Mesh mesh() {
		if (mesh == null) {
			String path = "/assets/novaclient/models3d/" + name().toLowerCase(Locale.ROOT) + ".mesh";
			try (InputStream stream = Model3d.class.getResourceAsStream(path)) {
				if (stream == null) {
					throw new IllegalStateException("Missing model " + path);
				}
				mesh = read(stream.readAllBytes());
			} catch (IOException exception) {
				throw new UncheckedIOException(exception);
			}
		}
		return mesh;
	}

	/** See {@code build_models.py} for the format. */
	private Mesh read(byte[] bytes) throws IOException {
		int count;
		int solid;
		int fur;
		int glass;
		float scale;
		float textureScale;
		try (DataInputStream header = new DataInputStream(new ByteArrayInputStream(bytes))) {
			count = header.readInt();
			solid = header.readInt();
			fur = header.readInt();
			glass = header.readInt();
			scale = header.readFloat();
			textureScale = header.readFloat();
		}
		ByteBuffer file = ByteBuffer.wrap(bytes);
		int positions = 24;
		int colors = positions + count * 6;
		int textures = colors + count * 4;
		int materials = textures + count * 4;
		int extras = materials + count;
		int normals = extras + count * 2;
		int first = normals + count * 3;
		int size = FORMAT.getVertexSize();
		ByteBuffer vertices = MemoryUtil.memAlloc(count * size).order(ByteOrder.nativeOrder());
		ByteBuffer indices = MemoryUtil.memAlloc((solid + fur + glass) * 2).order(ByteOrder.nativeOrder());
		try {
			for (int i = 0; i < count; i++) {
				for (int axis = 0; axis < 3; axis++) {
					vertices.putFloat(file.getShort(positions + i * 6 + axis * 2) * scale);
				}
				vertices.put(bytes, colors + i * 4, 4);
				vertices.putFloat(file.getShort(textures + i * 4) * textureScale);
				vertices.putFloat(file.getShort(textures + i * 4 + 2) * textureScale);
				vertices.putShort(bytes[materials + i]);
				vertices.putShort(file.getShort(extras + i * 2));
				vertices.put(bytes, normals + i * 3, 3);
				vertices.put((byte) 0);
			}
			for (int i = 0; i < solid + fur + glass; i++) {
				indices.putShort(file.getShort(first + i * 2));
			}
			return new Mesh(
					RenderSystem.getDevice().createBuffer(() -> "NOVA model " + name(), GpuBuffer.USAGE_VERTEX, vertices.flip()),
					RenderSystem.getDevice().createBuffer(() -> "NOVA model " + name() + " indices", GpuBuffer.USAGE_INDEX, indices.flip()),
					solid, fur, glass);
		} finally {
			MemoryUtil.memFree(vertices);
			MemoryUtil.memFree(indices);
		}
	}
}
