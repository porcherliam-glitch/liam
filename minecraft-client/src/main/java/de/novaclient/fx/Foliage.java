package de.novaclient.fx;

import java.util.Map;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import de.novaclient.Modules;
import de.novaclient.mixin.BufferBuilderAccessor;
import de.novaclient.mixin.ByteBufferBuilderAccessor;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.lwjgl.system.MemoryUtil;

/** Marks the vertices of plants while a chunk is built, so that the terrain shader can move them. */
public final class Foliage {
	private Foliage() {
	}

	public static boolean isPlant(BlockState state) {
		return state.getBlock() instanceof LeavesBlock || state.getBlock() instanceof VegetationBlock;
	}

	/** How many vertices every layer has so far. */
	public static int[] counts(Map<ChunkSectionLayer, BufferBuilder> layers) {
		int[] counts = new int[ChunkSectionLayer.values().length];
		layers.forEach((layer, builder) -> counts[layer.ordinal()] = ((BufferBuilderAccessor) builder).nova$vertices());
		return counts;
	}

	/** Marks everything that was added to the layers since then. */
	public static void mark(Map<ChunkSectionLayer, BufferBuilder> layers, int[] before, BlockState state, BlockPos pos) {
		boolean leaves = state.getBlock() instanceof LeavesBlock;
		int mark = Modules.WAVING_FOLIAGE.mark();
		// The upper half of tall plants moves as a whole, otherwise it would come off the lower one.
		boolean whole = state.hasProperty(DoublePlantBlock.HALF) && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER;
		float middle = (pos.getY() & 15) + 0.4F;
		layers.forEach((layer, builder) -> {
			BufferBuilderAccessor access = (BufferBuilderAccessor) builder;
			ByteBufferBuilderAccessor memory = (ByteBufferBuilderAccessor) access.nova$buffer();
			int size = DefaultVertexFormat.BLOCK.getVertexSize();
			int light = DefaultVertexFormat.BLOCK.getOffset(VertexFormatElement.UV2);
			long start = memory.nova$pointer() + memory.nova$nextResultOffset();
			for (int i = before[layer.ordinal()]; i < access.nova$vertices(); i++) {
				long vertex = start + (long) i * size;
				if (leaves) {
					MemoryUtil.memPutShort(vertex + light, (short) (MemoryUtil.memGetShort(vertex + light) | mark));
				} else if (whole || MemoryUtil.memGetFloat(vertex + 4) > middle) {
					MemoryUtil.memPutShort(vertex + light + 2, (short) (MemoryUtil.memGetShort(vertex + light + 2) | mark));
				}
			}
		});
	}
}
