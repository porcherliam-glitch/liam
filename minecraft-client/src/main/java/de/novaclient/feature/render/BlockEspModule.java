package de.novaclient.feature.render;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Finds blocks of one kind in all loaded chunks. */
public final class BlockEspModule extends Module implements WorldEffect {
	public enum Kind {
		CHOICE("block_esp", "BlockESP", "Findet Erze, Spawner, Amethyst und mehr durch Wände."),
		NETHERITE("netherite_finder", "Netherite Finder", "Zeigt antiken Schutt durch Wände."),
		SPAWNER("spawner_finder", "SpawnerFinder", "Findet Spawner in allen geladenen Chunks."),
		AMETHYST("amethyst_finder", "Amethyst Finder", "Findet Amethyst-Geoden und wachsende Kristalle."),
		ANCHOR("anchor_hunter", "Anchor Hunter", "Findet Seelenanker, Verzauberungstische und Leuchtfeuer anderer Spieler.");

		private final String id;
		private final String title;
		private final String description;

		Kind(String id, String title, String description) {
			this.id = id;
			this.title = title;
			this.description = description;
		}
	}

	private static final int LIMIT = 1500;

	private final Kind purpose;
	private final BoolSetting message;

	private final ModeSetting kind;
	private final BoolSetting tracers = bool("tracers", "Linien dorthin", false);
	private final ThemedColor color = themedColor();
	private final List<BlockPos> found = new ArrayList<>();
	private final List<BlockPos> next = new ArrayList<>();
	private final List<LevelChunk> waiting = new ArrayList<>();
	private int searched = -1;

	public BlockEspModule(Kind purpose) {
		super(purpose.id, purpose.title, purpose == Kind.CHOICE ? Category.RENDER : Category.FINDER, purpose.description);
		this.purpose = purpose;
		kind = purpose == Kind.CHOICE ? mode("kind", "Was suchen", "Diamanten", "Netherit", "Smaragde", "Gold", "Eisen", "Redstone und Lapis", "Spawner", "Amethyst", "Endportal",
				"Ender- und Shulkerkisten") : null;
		message = purpose == Kind.CHOICE ? null : bool("message", "Meldung bei neuem Fund", true);
	}

	private int choice() {
		return kind == null ? 0 : kind.index();
	}

	@Override
	protected void onDisable(Minecraft client) {
		found.clear();
		next.clear();
		waiting.clear();
	}

	private boolean fits(BlockState state) {
		switch (purpose) {
			case NETHERITE:
				return state.is(Blocks.ANCIENT_DEBRIS);
			case SPAWNER:
				return state.is(Blocks.SPAWNER) || state.is(Blocks.TRIAL_SPAWNER);
			case AMETHYST:
				return state.is(Blocks.AMETHYST_CLUSTER) || state.is(Blocks.BUDDING_AMETHYST) || state.is(Blocks.LARGE_AMETHYST_BUD);
			case ANCHOR:
				return state.is(Blocks.RESPAWN_ANCHOR) || state.is(Blocks.ENCHANTING_TABLE) || state.is(Blocks.BEACON);
			default:
				break;
		}
		return switch (kind.index()) {
			case 0 -> state.is(BlockTags.DIAMOND_ORES);
			case 1 -> state.is(Blocks.ANCIENT_DEBRIS);
			case 2 -> state.is(BlockTags.EMERALD_ORES);
			case 3 -> state.is(BlockTags.GOLD_ORES);
			case 4 -> state.is(BlockTags.IRON_ORES);
			case 5 -> state.is(BlockTags.REDSTONE_ORES) || state.is(BlockTags.LAPIS_ORES);
			case 6 -> state.is(Blocks.SPAWNER) || state.is(Blocks.TRIAL_SPAWNER);
			case 7 -> state.is(Blocks.AMETHYST_CLUSTER) || state.is(Blocks.BUDDING_AMETHYST);
			case 8 -> state.is(Blocks.END_PORTAL_FRAME) || state.is(Blocks.END_PORTAL);
			default -> state.is(Blocks.ENDER_CHEST) || state.is(BlockTags.SHULKER_BOXES);
		};
	}

	@Override
	public void onTick(Minecraft client) {
		if (searched != choice()) {
			searched = choice();
			onDisable(client);
		}
		if (waiting.isEmpty()) {
			// One round is finished: show its result and start the next one.
			if (message != null && message.on() && next.size() > found.size()) {
				BlockPos pos = next.getLast();
				Toasts.success(name(), next.size() + " gefunden, zum Beispiel bei " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
			}
			found.clear();
			found.addAll(next);
			next.clear();
			int radius = client.options.getEffectiveRenderDistance();
			int x = client.player.chunkPosition().x;
			int z = client.player.chunkPosition().z;
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					LevelChunk chunk = client.level.getChunkSource().getChunkNow(x + dx, z + dz);
					if (chunk != null) {
						waiting.add(chunk);
					}
				}
			}
		}
		// A few chunks per tick, so that nothing stutters
		for (int i = 0; i < 12 && !waiting.isEmpty() && next.size() < LIMIT; i++) {
			search(waiting.removeLast());
		}
		if (next.size() >= LIMIT) {
			waiting.clear();
		}
	}

	private void search(LevelChunk chunk) {
		LevelChunkSection[] sections = chunk.getSections();
		for (int index = 0; index < sections.length; index++) {
			LevelChunkSection section = sections[index];
			// The palette of a section tells without looking at 4096 blocks.
			if (section.hasOnlyAir() || !section.maybeHas(this::fits)) {
				continue;
			}
			int bottom = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
			for (int i = 0; i < 4096; i++) {
				int x = i & 15;
				int y = i >> 8;
				int z = i >> 4 & 15;
				if (fits(section.getBlockState(x, y, z))) {
					next.add(new BlockPos(chunk.getPos().getMinBlockX() + x, bottom + y, chunk.getPos().getMinBlockZ() + z));
				}
			}
		}
	}

	/** For the test. */
	public int count() {
		return found.size();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		for (BlockPos pos : found) {
			canvas.box(new AABB(pos).inflate(-0.03), color.argb(), 0.10F, 0.018F);
			if (tracers.on()) {
				canvas.tracer(Vec3.atCenterOf(pos), 1, Colors.fade(color.argb(), 0.6F));
			}
		}
	}
}
