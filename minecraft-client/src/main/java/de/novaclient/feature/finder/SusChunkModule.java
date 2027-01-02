package de.novaclient.feature.finder;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import de.novaclient.fx.Marks;
import de.novaclient.fx.ScreenOverlay;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Finds;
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
public final class SusChunkModule extends Module implements WorldEffect, ScreenOverlay {
	private record Trace(int x, int z, int points, String reason) {
	}

	private final NumberSetting least = number("least", "Ab so vielen Spuren", 4, 1, 40, 1);
	private final BoolSetting plants = bool("plants", "Lange gewachsene Pflanzen", true);
	private final ModeSetting look = mode("look", "Anzeige", "Lichtwand", "Nur Rahmen am Boden", "Lichtsäule");
	private final BoolSetting pointer = bool("pointer", "Pfeil zum nächsten Fund", true);
	private final BoolSetting save = bool("save", "Funde in funde.txt aufschreiben", true);
	private final BoolSetting message = bool("message", "Meldung bei neuem Fund", true);
	private final ThemedColor color = themedColor();
	private final Map<Long, Trace> traces = new HashMap<>();
	private final Set<Long> checked = new HashSet<>();
	private final Deque<LevelChunk> waiting = new ArrayDeque<>();
	private ClientLevel level;

	public SusChunkModule() {
		super("sus_chunks", "SusChunkFinder", Category.FINDER, "Markiert Chunks mit Spuren von Spielern, zeigt den Weg und schreibt sie auf (ChunkFinder, Bloodhound).");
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
		if (save.on()) {
			Finds.write(name(), trace.reason, new Vec3(chunk.getPos().getMiddleBlockX(), 64, chunk.getPos().getMiddleBlockZ()));
		}
		if (message.on()) {
			Toasts.success(name(), trace.reason + " bei " + chunk.getPos().getMiddleBlockX() + " " + chunk.getPos().getMiddleBlockZ());
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		double y = client.player.getY() - 3;
		for (Trace trace : traces.values()) {
			int tint = Colors.mix(color.argb(), ThemeManager.ERROR, Mth.clamp(trace.points / 40F, 0, 1));
			double middleX = trace.x * 16 + 8;
			double middleZ = trace.z * 16 + 8;
			float beat = 0.75F + 0.25F * Mth.sin(AnimationManager.time() * 2 + trace.x + trace.z);
			if (look.index() == 2) {
				canvas.beam(middleX, y, middleZ, 1.2F, 60, Colors.fade(tint, 0.6F * beat), AnimationManager.time() * 0.3F);
				canvas.ground(Shape.RUNE, middleX, y + 0.1, middleZ, 6, 0, Colors.fade(tint, beat), 1, 0, 0, AnimationManager.time() * 0.3F);
			} else {
				canvas.column(new AABB(trace.x * 16, y, trace.z * 16, trace.x * 16 + 16, y, trace.z * 16 + 16), look.index() == 0 ? 8 * beat : 0.4F, tint);
			}
			canvas.throughWalls(true);
			canvas.label(new Vec3(trace.x * 16 + 8, y + 6, trace.z * 16 + 8), trace.reason, Math.round(canvas.distance(trace.x * 16 + 8, y, trace.z * 16 + 8)) + " m", tint);
			canvas.throughWalls(false);
		}
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		if (!pointer.on()) {
			return;
		}
		Vec3 you = client.player.position();
		traces.values().stream().min(Comparator.comparingDouble(trace -> Math.hypot(trace.x * 16 + 8 - you.x, trace.z * 16 + 8 - you.z))).ifPresent(trace -> {
			Vec3 place = new Vec3(trace.x * 16 + 8, you.y, trace.z * 16 + 8);
			Marks.pointer(canvas, client, width, height, place, "Spur " + Math.round(place.distanceTo(you)) + " m", color.argb(), 2);
		});
	}
}
