package de.novaclient.feature.render;

import java.util.HashMap;
import java.util.Map;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Holes of bedrock or obsidian, which protect against crystals. */
public final class HoleEspModule extends Module implements WorldEffect {
	private final NumberSetting range = number("range", "Umkreis", 12, 4, 24, 2);
	private final ColorSetting bedrock = color("bedrock", "Farbe Grundgestein", 0xFF54D6A0, false);
	private final ColorSetting obsidian = color("obsidian", "Farbe Obsidian", 0xFF9565FF, false);
	private final Map<BlockPos, Boolean> holes = new HashMap<>();
	private int ticks;

	public HoleEspModule() {
		super("hole_esp", "Holes ESP", Category.RENDER, "Zeigt sichere Löcher aus Obsidian und Grundgestein.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (ticks++ % 10 != 0) {
			return;
		}
		holes.clear();
		BlockPos center = client.player.blockPosition();
		int radius = range.asInt();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -6, -radius), center.offset(radius, 4, radius))) {
			if (!client.level.isEmptyBlock(pos) || !client.level.isEmptyBlock(pos.above()) || !client.level.isEmptyBlock(pos.above(2))) {
				continue;
			}
			boolean safe = true;
			boolean onlyBedrock = true;
			for (Direction direction : Direction.values()) {
				if (direction != Direction.UP) {
					BlockState state = client.level.getBlockState(pos.relative(direction));
					onlyBedrock &= state.is(Blocks.BEDROCK);
					safe &= state.is(Blocks.BEDROCK) || state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN);
				}
			}
			if (safe) {
				holes.put(pos.immutable(), onlyBedrock);
			}
		}
	}

	/** For the test. */
	public int count() {
		return holes.size();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		holes.forEach((pos, onlyBedrock) -> {
			int color = (onlyBedrock ? bedrock : obsidian).argb();
			canvas.column(new AABB(pos).inflate(-0.02), 0.9F, color);
			canvas.ground(Shape.GLOW, pos.getX() + 0.5, pos.getY() + 0.03, pos.getZ() + 0.5, 0.75F, 0, Colors.fade(color, 0.6F), 0.8F, 0, 0, 0);
		});
	}
}
