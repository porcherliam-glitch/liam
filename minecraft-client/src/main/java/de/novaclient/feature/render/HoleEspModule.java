package de.novaclient.feature.render;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.AreaScanner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Holes of bedrock or obsidian, which protect against crystals. */
public final class HoleEspModule extends Module implements WorldEffect {
	private final NumberSetting range = number("range", "Umkreis", 12, 4, 24, 2);
	private final ColorSetting bedrock = color("bedrock", "Farbe Grundgestein", 0xFF54D6A0, false);
	private final ColorSetting obsidian = color("obsidian", "Farbe Obsidian", 0xFF9565FF, false);
	private final NumberSetting height = number("height", "Höhe des Lichts", 1.7, 0.1, 4, 0.1);
	private final ModeSetting style = mode("style", "Aussehen", "Licht und Boden", "Nur Boden", "Kasten");
	private final BoolSetting wide = bool("wide", "Auch Löcher für zwei (2 Blöcke breit)", true);
	private final BoolSetting rising = bool("rising", "Licht steigt auf und ab", true);
	private final BoolSetting inside = bool("inside", "Melden, wenn du sicher stehst", false);
	private boolean wasInside;
	private final BoolSetting onlyBedrock = bool("only_bedrock", "Nur Grundgestein zeigen", false);
	private final BoolSetting walls = bool("walls", "Durch Wände", false);
	private final AreaScanner<Boolean> scanner = new AreaScanner<>(this::holeOrPair);

	public HoleEspModule() {
		super("hole_esp", "Holes ESP", Category.RENDER, "Zeigt sichere Löcher aus Obsidian und Grundgestein.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		scanner.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		scanner.tick(client, range.asInt(), 6, 4, 5);
		if (inside.on()) {
			boolean now = isHole(client.level, client.player.blockPosition()) != null;
			if (now && !wasInside) {
				Toasts.success(name(), "Du stehst in einem sicheren Loch");
			}
			wasInside = now;
		}
	}

	/** True for bedrock only, false for a hole with obsidian, null for none. */
	public static Boolean isHole(ClientLevel level, BlockPos pos) {
		if (!level.isEmptyBlock(pos)) {
			return null;
		}
		boolean bedrock = true;
		for (Direction direction : Direction.values()) {
			if (direction == Direction.UP) {
				continue;
			}
			BlockState state = level.getBlockState(pos.relative(direction));
			if (!state.is(Blocks.BEDROCK)) {
				bedrock = false;
				if (!state.is(Blocks.OBSIDIAN) && !state.is(Blocks.CRYING_OBSIDIAN)) {
					return null;
				}
			}
		}
		return level.isEmptyBlock(pos.above()) && level.isEmptyBlock(pos.above(2)) ? bedrock : null;
	}

	/** One block, or one half of a hole that is two blocks wide. */
	private Boolean holeOrPair(ClientLevel level, BlockPos pos) {
		Boolean single = isHole(level, pos);
		if (single != null || !wide.on() || !level.isEmptyBlock(pos)) {
			return single;
		}
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			BlockPos other = pos.relative(direction);
			if (level.isEmptyBlock(other) && closed(level, pos, direction) && closed(level, other, direction.getOpposite())) {
				return false;
			}
		}
		return null;
	}

	/** Strong blocks on every side except one and above. */
	private static boolean closed(ClientLevel level, BlockPos pos, Direction open) {
		for (Direction direction : Direction.values()) {
			if (direction != Direction.UP && direction != open) {
				BlockState state = level.getBlockState(pos.relative(direction));
				if (!state.is(Blocks.BEDROCK) && !state.is(Blocks.OBSIDIAN) && !state.is(Blocks.CRYING_OBSIDIAN)) {
					return false;
				}
			}
		}
		return level.isEmptyBlock(pos.above()) && level.isEmptyBlock(pos.above(2));
	}

	/** For the test. */
	public int count() {
		return scanner.found().size();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(walls.on());
		for (AreaScanner.Hit<Boolean> hole : scanner.found()) {
			if (onlyBedrock.on() && !hole.value()) {
				continue;
			}
			BlockPos pos = hole.pos();
			int color = (hole.value() ? bedrock : obsidian).argb();
			if (style.index() == 2) {
				canvas.box(new AABB(pos).inflate(-0.02), color, 0.14F, 0.018F);
				continue;
			}
			if (style.index() == 0) {
				float high = height.asFloat() * (rising.on() ? 0.78F + 0.22F * Mth.sin(AnimationManager.time() * 2 + pos.getX() + pos.getZ()) : 1);
				canvas.column(new AABB(pos).inflate(-0.02), high, color);
			}
			// A frame around the edge, visible from the side too
			double top = pos.getY() + 1.015;
			double x = pos.getX();
			double z = pos.getZ();
			Vec3[] rim = {new Vec3(x, top, z), new Vec3(x + 1, top, z), new Vec3(x + 1, top, z + 1), new Vec3(x, top, z + 1)};
			float line = (float) Math.max(0.025, canvas.distance(x, top, z) * 0.0024);
			for (int i = 0; i < 4; i++) {
				canvas.ribbon(rim[i], rim[(i + 1) % 4], line, line, color, color, 0.6F);
			}
			canvas.ground(Shape.GLOW, pos.getX() + 0.5, pos.getY() + 0.03, pos.getZ() + 0.5, 0.75F, 0, Colors.fade(color, 0.6F), 0.8F, 0, 0, 0);
		}
	}
}
