package de.novaclient.util;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;

/** Looks at all blocks of a box around the player, spread over several ticks. */
public final class AreaScanner<T> {
	/** What a place is worth showing, or null. */
	@FunctionalInterface
	public interface Check<T> {
		T test(ClientLevel level, BlockPos pos);
	}

	public record Hit<T>(BlockPos pos, T value) {
	}

	private final Check<T> check;
	private List<Hit<T>> found = List.of();
	private List<Hit<T>> next = new ArrayList<>();
	private BlockPos center;
	private int radius;
	private int index;
	private int pause;

	public AreaScanner(Check<T> check) {
		this.check = check;
	}

	public List<Hit<T>> found() {
		return found;
	}

	public void clear() {
		found = List.of();
		next = new ArrayList<>();
		center = null;
		pause = 0;
	}

	public void tick(Minecraft client, int newRadius, int down, int up, int rest) {
		if (center == null) {
			if (pause-- > 0) {
				return;
			}
			center = client.player.blockPosition();
			radius = newRadius;
			index = 0;
		}
		int width = radius * 2 + 1;
		int height = down + up + 1;
		int all = width * width * height;
		long end = System.nanoTime() + 400_000;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		while (index < all) {
			if ((index & 63) == 0 && System.nanoTime() > end) {
				return;
			}
			int layer = index / (width * width);
			int rest2 = index % (width * width);
			pos.set(center.getX() - radius + rest2 % width, center.getY() - down + layer, center.getZ() - radius + rest2 / width);
			T value = check.test(client.level, pos);
			if (value != null) {
				next.add(new Hit<>(pos.immutable(), value));
			}
			index++;
		}
		found = next;
		next = new ArrayList<>();
		center = null;
		pause = rest;
	}
}
