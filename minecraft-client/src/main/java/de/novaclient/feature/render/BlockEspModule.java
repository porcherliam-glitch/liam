package de.novaclient.feature.render;

import java.util.Comparator;
import java.util.List;

import de.novaclient.fx.Cells;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.BlockScanner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
	private final BlockScanner scanner = new BlockScanner(this::fits, LIMIT);
	private final NumberSetting radius;
	private final NumberSetting fill;
	private final NumberSetting line;
	private final BoolSetting merge;
	private final NumberSetting most;
	private List<Cells.Cell> cells = List.of();
	private boolean merged;
	private int known;
	private int searched = -1;

	public BlockEspModule(Kind purpose) {
		super(purpose.id, purpose.title, purpose == Kind.CHOICE ? Category.RENDER : Category.FINDER, purpose.description);
		this.purpose = purpose;
		kind = purpose == Kind.CHOICE ? mode("kind", "Was suchen", "Diamanten", "Netherit", "Smaragde", "Gold", "Eisen", "Redstone und Lapis", "Spawner", "Amethyst", "Endportal",
				"Ender- und Shulkerkisten") : null;
		message = purpose == Kind.CHOICE ? null : bool("message", "Meldung bei neuem Fund", true);
		radius = number("radius", "Suchen bis (Chunks)", 8, 1, 24, 1);
		fill = number("fill", "Füllung (%)", 10, 0, 60, 2);
		line = number("line", "Dicke der Linien", 2, 0, 8, 0.5);
		merge = bool("merge", "Nebeneinander liegende Blöcke verbinden", true);
		most = number("most", "Höchstens so viele zeigen", 1500, 50, 6000, 50);
	}

	private int choice() {
		return kind == null ? 0 : kind.index();
	}

	@Override
	protected void onEnable(Minecraft client) {
		scanner.clear();
		known = 0;
	}

	@Override
	protected void onDisable(Minecraft client) {
		cells = List.of();
		scanner.clear();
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
		if (merged != merge.on() && scanner.isComplete()) {
			show(client);
		}
		if (client.player.tickCount % 4 == 0 && scanner.refresh(client, 16)) {
			show(client);
		}
		if (searched != choice()) {
			searched = choice();
			scanner.clear();
		}
		if (scanner.tick(client, Math.min(radius.asInt(), client.options.getEffectiveRenderDistance()), 20)) {
			show(client);
			int now = scanner.found().size();
			if (message != null && message.on() && now > known && scanner.isComplete()) {
				BlockPos pos = scanner.found().getLast();
				Toasts.success(name(), now + " gefunden, zum Beispiel bei " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
			}
			known = scanner.isComplete() ? now : known;
		}
	}

	private void show(Minecraft client) {
		List<BlockPos> blocks = scanner.found();
		if (blocks.size() > most.asInt()) {
			// The nearest ones
			BlockPos center = client.player.blockPosition();
			blocks = blocks.stream().sorted(Comparator.comparingDouble(pos -> pos.distSqr(center))).limit(most.asInt()).toList();
		}
		merged = merge.on();
		cells = Cells.of(blocks, merged);
	}

	/** For the test. */
	public int count() {
		return scanner.found().size();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		int tint = color.argb();
		for (Cells.Cell cell : cells) {
			canvas.cell(cell, tint, fill.asFloat() / 100, line.asFloat() * 0.009F);
			if (tracers.on()) {
				canvas.tracer(cell.center(), 1, Colors.fade(tint, 0.6F));
			}
		}
	}
}
