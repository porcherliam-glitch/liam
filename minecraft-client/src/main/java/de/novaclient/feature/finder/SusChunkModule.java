package de.novaclient.feature.finder;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVinesBlock;
import net.minecraft.world.level.block.KelpBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Chunks with traces of players: placed blocks where nature puts none, or plants that had a lot of time to grow. */
public final class SusChunkModule extends Module implements WorldEffect {
	private record Trace(int x, int z, int points, String reason) {
	}

	private final NumberSetting least = number("least", "Ab so vielen Spuren", 4, 1, 40, 1);
	private final BoolSetting plants = bool("plants", "Lange gewachsene Pflanzen", true);
	private final BoolSetting message = bool("message", "Meldung bei neuem Fund", true);
	private final ThemedColor color = themedColor();
	private final Map<Long, Trace> traces = new HashMap<>();
	private final Set<Long> checked = new HashSet<>();
	private final Deque<LevelChunk> waiting = new ArrayDeque<>();
	private ClientLevel level;

	public SusChunkModule() {
		super("sus_chunks", "SusChunkFinder", Category.FINDER, "Markiert Chunks mit Spuren von Spielern (ChunkFinder, Bloodhound).");
	}

	@Override
	protected void onEnable(Minecraft client) {
		traces.clear();
		checked.clear();
		waiting.clear();
	}

	/** For the test. */
	public int count() {
		return traces.size();
	}

	@Override
	public void onTick(Minecraft client) {
		if (level != client.level) {
			level = client.level;
			onEnable(client);
		}
		if (waiting.isEmpty() && client.player.tickCount % 20 == 0) {
			int radius = client.options.getEffectiveRenderDistance();
			for (int x = client.player.chunkPosition().x - radius; x <= client.player.chunkPosition().x + radius; x++) {
				for (int z = client.player.chunkPosition().z - radius; z <= client.player.chunkPosition().z + radius; z++) {
					LevelChunk chunk = client.level.getChunkSource().getChunkNow(x, z);
					if (chunk != null && checked.add(chunk.getPos().toLong())) {
						waiting.add(chunk);
					}
				}
			}
		}
		long end = System.nanoTime() + 500_000;
		while (!waiting.isEmpty() && System.nanoTime() < end) {
			check(waiting.poll());
		}
	}

	/** Blocks that nature does not make, at least not there. */
	private static boolean isPlaced(BlockState state, int y) {
		if (state.is(Blocks.DEEPSLATE)) {
			return state.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y;
		}
		return y < 40 && (state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH) || state.is(Blocks.CRAFTING_TABLE) || state.is(Blocks.FURNACE) || state.is(Blocks.LADDER))
				|| state.is(Blocks.REDSTONE_LAMP) || state.is(Blocks.PISTON) || state.is(Blocks.STICKY_PISTON) || state.is(Blocks.OBSERVER) || state.is(Blocks.REPEATER)
				|| state.is(Blocks.ENDER_CHEST) || state.is(Blocks.SOUL_TORCH) || state.is(BlockTags.SHULKER_BOXES) || state.is(Blocks.ENCHANTING_TABLE) || state.is(Blocks.BEACON);
	}

	private static boolean isOld(BlockState state) {
		return state.is(Blocks.KELP) && state.getValue(KelpBlock.AGE) >= 24
				|| state.is(Blocks.CAVE_VINES) && state.getValue(CaveVinesBlock.AGE) >= 24;
	}

	private void check(LevelChunk chunk) {
		int points = 0;
		int old = 0;
		LevelChunkSection[] sections = chunk.getSections();
		for (int index = 0; index < sections.length; index++) {
			int bottom = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
			if (sections[index].hasOnlyAir() || !sections[index].maybeHas(state -> isPlaced(state, bottom) || plants.on() && isOld(state))) {
				continue;
			}
			for (int i = 0; i < 4096; i++) {
				BlockState state = sections[index].getBlockState(i & 15, i >> 8, i >> 4 & 15);
				if (isPlaced(state, bottom)) {
					points++;
				} else if (plants.on() && isOld(state)) {
					old++;
				}
			}
		}
		if (points + old / 2 < least.asInt()) {
			return;
		}
		Trace trace = new Trace(chunk.getPos().x, chunk.getPos().z, points + old / 2, points >= old / 2 ? points + " gesetzte Blöcke" : old + " alte Pflanzen");
		traces.put(chunk.getPos().toLong(), trace);
		if (message.on()) {
			Toasts.success(name(), trace.reason + " bei " + chunk.getPos().getMiddleBlockX() + " " + chunk.getPos().getMiddleBlockZ());
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		double y = client.player.getY() - 3;
		for (Trace trace : traces.values()) {
			int tint = Colors.mix(color.argb(), ThemeManager.ERROR, Mth.clamp(trace.points / 40F, 0, 1));
			canvas.column(new AABB(trace.x * 16, y, trace.z * 16, trace.x * 16 + 16, y, trace.z * 16 + 16), 8, tint);
			canvas.throughWalls(true);
			canvas.label(new Vec3(trace.x * 16 + 8, y + 6, trace.z * 16 + 8), trace.reason, Math.round(canvas.distance(trace.x * 16 + 8, y, trace.z * 16 + 8)) + " m", tint);
			canvas.throughWalls(false);
		}
	}
}
