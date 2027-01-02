package de.novaclient.feature.render;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import de.novaclient.fx.Cells;
import de.novaclient.fx.Marks;
import de.novaclient.fx.ScreenOverlay;
import de.novaclient.fx.SoundFx;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.BlockScanner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Finds blocks of one kind in all loaded chunks. */
public final class BlockEspModule extends Module implements WorldEffect, ScreenOverlay {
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
	private final TextSetting own;
	private final BoolSetting tracers = bool("tracers", "Linien dorthin", false);
	private final BoolSetting natural = bool("natural", "Jeder Block in seiner eigenen Farbe", true);
	private final BoolSetting names = bool("names", "Nächsten Fund beschriften", true);
	private final BoolSetting pulse = bool("pulse", "Sanft pulsieren", true);
	private final BoolSetting pointer = bool("pointer", "Pfeil zum nächsten Fund, wenn er nicht im Bild ist", true);
	private final BoolSetting tell = bool("tell", "Ersten Fund melden", false);
	private boolean told;
	private final ThemedColor color = themedColor();
	private final BlockScanner scanner = new BlockScanner(this::fits, LIMIT);
	private final NumberSetting radius;
	private final NumberSetting fill;
	private final NumberSetting line;
	private final BoolSetting merge;
	private final NumberSetting most;
	private List<Cells.Cell> cells = List.of();
	private final Map<Long, Integer> paints = new HashMap<>();
	private BlockPos nearest;
	private String nearestName = "";
	private String ownBefore = "";
	private boolean merged;
	private int known;
	private int searched = -1;

	public BlockEspModule(Kind purpose) {
		super(purpose.id, purpose.title, purpose == Kind.CHOICE ? Category.RENDER : Category.FINDER, purpose.description);
		this.purpose = purpose;
		kind = purpose == Kind.CHOICE ? mode("kind", "Was suchen", "Diamanten", "Netherit", "Smaragde", "Gold", "Eisen", "Redstone und Lapis", "Spawner", "Amethyst", "Endportal",
				"Ender- und Shulkerkisten", "Alle Erze (bunt)", "Kupfer und Kohle", "Eigene Liste") : null;
		own = purpose == Kind.CHOICE ? text("own", "Eigene Blöcke", "", "zum Beispiel diamond_block, hopper") : null;
		if (own != null) {
			own.showIf(() -> kind.index() == 12);
		}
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
			case 9 -> state.is(Blocks.ENDER_CHEST) || state.is(BlockTags.SHULKER_BOXES);
			case 10 -> state.is(Blocks.ANCIENT_DEBRIS) || state.is(BlockTags.DIAMOND_ORES) || state.is(BlockTags.EMERALD_ORES) || state.is(BlockTags.GOLD_ORES) || state.is(BlockTags.IRON_ORES) || state.is(BlockTags.REDSTONE_ORES)
					|| state.is(BlockTags.LAPIS_ORES);
			case 11 -> state.is(BlockTags.COPPER_ORES) || state.is(BlockTags.COAL_ORES);
			default -> {
				String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
				yield !own.get().isBlank() && Arrays.stream(own.get().toLowerCase(Locale.ROOT).split(",")).map(String::trim).anyMatch(part -> !part.isEmpty() && (name.equals(part) || name.equals(part.replace(' ', '_'))));
			}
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
		if (own != null && !own.get().equals(ownBefore)) {
			ownBefore = own.get();
			scanner.clear();
		}
		if (client.player.tickCount % 10 == 0) {
			findNearest(client);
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
		paints.clear();
		for (BlockPos pos : blocks) {
			paints.put(pos.asLong(), paint(client.level.getBlockState(pos)));
		}
	}

	/** The color people know a block by. */
	public static int paint(BlockState state) {
		if (state.is(BlockTags.DIAMOND_ORES)) {
			return 0xFF55E8F2;
		} else if (state.is(BlockTags.EMERALD_ORES)) {
			return 0xFF3DF07F;
		} else if (state.is(BlockTags.GOLD_ORES)) {
			return 0xFFFFD84A;
		} else if (state.is(BlockTags.IRON_ORES)) {
			return 0xFFE8C2A6;
		} else if (state.is(BlockTags.REDSTONE_ORES)) {
			return 0xFFFF3A3A;
		} else if (state.is(BlockTags.LAPIS_ORES)) {
			return 0xFF4A78FF;
		} else if (state.is(BlockTags.COPPER_ORES)) {
			return 0xFFE98453;
		} else if (state.is(BlockTags.COAL_ORES)) {
			return 0xFF8D93A6;
		} else if (state.is(Blocks.ANCIENT_DEBRIS)) {
			return 0xFFFF7A3D;
		} else if (state.is(Blocks.SPAWNER) || state.is(Blocks.TRIAL_SPAWNER)) {
			return 0xFF5FA8FF;
		} else if (state.is(Blocks.AMETHYST_CLUSTER) || state.is(Blocks.BUDDING_AMETHYST) || state.is(Blocks.LARGE_AMETHYST_BUD)) {
			return 0xFFC48BFF;
		} else if (state.is(Blocks.RESPAWN_ANCHOR) || state.is(Blocks.CRYING_OBSIDIAN)) {
			return 0xFFB04DFF;
		} else if (state.is(Blocks.ENCHANTING_TABLE)) {
			return 0xFFFF4D6A;
		} else if (state.is(Blocks.BEACON)) {
			return 0xFF8BF4FF;
		} else if (state.is(Blocks.ENDER_CHEST)) {
			return 0xFF2BE0B0;
		}
		return 0;
	}

	private void findNearest(Minecraft client) {
		nearest = null;
		double best = Double.MAX_VALUE;
		for (BlockPos pos : scanner.found()) {
			double away = pos.distSqr(client.player.blockPosition());
			if (away < best) {
				best = away;
				nearest = pos;
			}
		}
		if (nearest == null) {
			told = false;
		} else {
			nearestName = client.level.getBlockState(nearest).getBlock().getName().getString();
			if (tell.on() && !told) {
				told = true;
				Toasts.success(name(), nearestName + " in " + Math.round(Math.sqrt(nearest.distSqr(client.player.blockPosition()))) + " m Entfernung");
				SoundFx.play("hit.pling", 0.5F, 1.2F);
			}
		}
	}

	/** For the test. */
	public int count() {
		return scanner.found().size();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		float time = AnimationManager.time();
		for (Cells.Cell cell : cells) {
			int tint = tint(cell.x(), cell.y(), cell.z());
			float beat = pulse.on() ? 0.72F + 0.28F * Mth.sin(time * 2.6F - (float) canvas.distance(cell.x(), cell.y(), cell.z()) * 0.22F) : 1;
			canvas.cell(cell, Colors.fade(tint, 0.55F + 0.45F * beat), fill.asFloat() / 100 * (0.6F + 0.8F * beat), line.asFloat() * 0.009F);
			if (tracers.on()) {
				canvas.tracer(cell.center(), 1, Colors.fade(tint, 0.6F));
			}
		}
		if (names.on() && nearest != null) {
			Vec3 place = Vec3.atCenterOf(nearest).add(0, 1.05, 0);
			int found = scanner.found().size();
			canvas.label(place, nearestName, Math.round(canvas.distance(place.x, place.y, place.z)) + " m" + (found > 1 ? "  ·  " + found + " gefunden" : ""), tint(nearest.getX(), nearest.getY(), nearest.getZ()));
		}
	}

	private int tint(int x, int y, int z) {
		int own = natural.on() ? paints.getOrDefault(BlockPos.asLong(x, y, z), 0) : 0;
		return own == 0 ? color.argb() : own;
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		if (pointer.on() && nearest != null) {
			Vec3 place = Vec3.atCenterOf(nearest);
			Marks.pointer(canvas, client, width, height, place, nearestName + " " + Math.round(place.distanceTo(client.player.position())) + " m", tint(nearest.getX(), nearest.getY(), nearest.getZ()), 1);
		}
	}
}
