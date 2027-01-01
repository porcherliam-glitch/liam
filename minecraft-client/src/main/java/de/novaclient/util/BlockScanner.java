package de.novaclient.util;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

/** Looks for blocks in the loaded chunks, a little in every tick and never longer than allowed. */
public final class BlockScanner {
	private record Part(LevelChunk chunk, int index) {
	}

	private final Predicate<BlockState> wanted;
	private final int limit;
	private final Deque<Part> waiting = new ArrayDeque<>();
	private List<BlockPos> found = new ArrayList<>();
	private List<BlockPos> next = new ArrayList<>();
	private ClientLevel level;
	private int pause;
	private boolean complete;

	public BlockScanner(Predicate<BlockState> wanted, int limit) {
		this.wanted = wanted;
		this.limit = limit;
	}

	/** Forgets everything and starts again. */
	public void clear() {
		waiting.clear();
		found = new ArrayList<>();
		next = new ArrayList<>();
		pause = 0;
		complete = false;
	}

	/** The result of the last complete round. */
	public List<BlockPos> found() {
		return found;
	}

	/** True after the first complete round. */
	public boolean isComplete() {
		return complete;
	}

	/**
	 * Goes on searching.
	 *
	 * @param radius in chunks
	 * @param rest ticks between two rounds
	 * @return true when there is something new to show
	 */
	public boolean tick(Minecraft client, int radius, int rest) {
		if (level != client.level) {
			level = client.level;
			clear();
		}
		if (waiting.isEmpty()) {
			if (pause-- > 0) {
				return false;
			}
			int x = client.player.chunkPosition().x;
			int z = client.player.chunkPosition().z;
			List<LevelChunk> chunks = new ArrayList<>();
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					LevelChunk chunk = level.getChunkSource().getChunkNow(x + dx, z + dz);
					if (chunk != null) {
						chunks.add(chunk);
					}
				}
			}
			// Near chunks first
			chunks.sort(Comparator.comparingInt(chunk -> Math.max(Math.abs(chunk.getPos().x - x), Math.abs(chunk.getPos().z - z))));
			for (LevelChunk chunk : chunks) {
				for (int index = 0; index < chunk.getSections().length; index++) {
					waiting.add(new Part(chunk, index));
				}
			}
		}
		// The first round hurries, because somebody is waiting for it.
		long end = System.nanoTime() + (complete ? 700_000 : 2_500_000);
		while (!waiting.isEmpty() && System.nanoTime() < end && next.size() < limit) {
			search(waiting.poll());
		}
		if (!waiting.isEmpty() && next.size() < limit) {
			if (!complete && next.size() > found.size()) {
				// Show what is there already, the nearest chunks come first.
				found = new ArrayList<>(next);
				return true;
			}
			return false;
		}
		waiting.clear();
		found = next;
		next = new ArrayList<>();
		pause = rest;
		complete = true;
		return true;
	}

	private void search(Part part) {
		LevelChunkSection section = part.chunk.getSection(part.index);
		// The palette of a section tells without looking at 4096 blocks.
		if (section.hasOnlyAir() || !section.maybeHas(wanted)) {
			return;
		}
		int bottom = SectionPos.sectionToBlockCoord(part.chunk.getSectionYFromSectionIndex(part.index));
		int west = part.chunk.getPos().getMinBlockX();
		int north = part.chunk.getPos().getMinBlockZ();
		for (int i = 0; i < 4096; i++) {
			int x = i & 15;
			int y = i >> 8;
			int z = i >> 4 & 15;
			if (wanted.test(section.getBlockState(x, y, z))) {
				next.add(new BlockPos(west + x, bottom + y, north + z));
			}
		}
	}

	/** Forgets near places that have changed in the meantime. Returns true if there were any. */
	public boolean refresh(Minecraft client, double distance) {
		Vec3 eyes = client.player.getEyePosition();
		return found.removeIf(pos -> eyes.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < distance * distance && !wanted.test(client.level.getBlockState(pos)));
	}

	/** The closest one that is still there and not in the list of exceptions, or null. */
	public BlockPos nearest(Minecraft client, Set<BlockPos> except) {
		BlockPos best = null;
		double distance = Double.MAX_VALUE;
		Vec3 eyes = client.player.getEyePosition();
		for (BlockPos pos : found) {
			double here = eyes.distanceToSqr(Vec3.atCenterOf(pos));
			if (here < distance && !except.contains(pos) && wanted.test(client.level.getBlockState(pos))) {
				distance = here;
				best = pos;
			}
		}
		return best;
	}
}
