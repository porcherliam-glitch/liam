package de.novaclient.feature.world;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class XRayModule extends Module {
	/** Read very often and from the chunk building threads, so these are plain static values. */
	public static volatile boolean active;
	private static volatile Set<Block> shown = Set.of();

	private final List<BoolSetting> kinds = new ArrayList<>();
	private final BoolSetting containers;
	private final BoolSetting spawners;
	private final BoolSetting liquids;
	private final TextSetting more;
	private final ModeSetting preset;
	private final NumberSetting seconds;
	private long started;
	private String built = "";

	public XRayModule() {
		super("xray", "XRay", Category.WORLD, "Zeigt nur noch Erze und was du willst durch die Wände, mit vier fertigen Auswahlen.");
		preset = mode("preset", "Auswahl", "Eigene Auswahl", "Nur Diamant und Netherit", "Alle Erze", "Nur Kisten und Spawner", "Basen finden");
		seconds = number("seconds", "Nach ... Sekunden von selbst aus (0 = nie)", 0, 0, 120, 5);
		heading("Was zeigen");
		String[] ids = {"diamond", "netherite", "emerald", "gold", "iron", "redstone", "lapis", "coal", "copper", "quartz"};
		String[] names = {"Diamant", "Netherit", "Smaragd", "Gold", "Eisen", "Redstone", "Lapis", "Kohle", "Kupfer", "Quarz"};
		for (int i = 0; i < ids.length; i++) {
			kinds.add(bool(ids[i], names[i], true));
		}
		containers = bool("containers", "Kisten und Fässer", true);
		spawners = bool("spawners", "Spawner", true);
		liquids = bool("liquids", "Lava", false);
		more = text("more", "Weitere Blöcke", "", "zum Beispiel amethyst_block, obsidian");
		kinds.forEach(kind -> kind.showIf(() -> preset.index() == 0));
		containers.showIf(() -> preset.index() == 0);
		spawners.showIf(() -> preset.index() == 0);
	}

	private static final List<TagKey<Block>> TAGS = List.of(BlockTags.DIAMOND_ORES, BlockTags.EMERALD_ORES, BlockTags.GOLD_ORES, BlockTags.IRON_ORES, BlockTags.REDSTONE_ORES, BlockTags.LAPIS_ORES,
			BlockTags.COAL_ORES, BlockTags.COPPER_ORES);
	private static final int[] TAG_OF_KIND = {0, 2, 3, 4, 5, 6, 7, 8};

	private boolean shows(int kind) {
		return switch (preset.index()) {
			case 0 -> kinds.get(kind).on();
			case 1 -> kind < 2;
			case 2 -> true;
			default -> false;
		};
	}

	private String choice() {
		StringBuilder text = new StringBuilder(more.get()).append(preset.index());
		kinds.forEach(kind -> text.append(kind.on() ? '1' : '0'));
		return text.append(containers.on()).append(spawners.on()).append(liquids.on()).toString();
	}

	private void collect() {
		built = choice();
		Set<Block> blocks = new HashSet<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			BlockState state = block.defaultBlockState();
			for (int i = 0; i < TAGS.size(); i++) {
				if (shows(TAG_OF_KIND[i]) && state.is(TAGS.get(i))) {
					blocks.add(block);
				}
			}
		}
		if (shows(1)) {
			blocks.add(Blocks.ANCIENT_DEBRIS);
		}
		if (shows(9)) {
			blocks.add(Blocks.NETHER_QUARTZ_ORE);
		}
		if (preset.index() == 0 ? containers.on() : preset.index() >= 3) {
			blocks.addAll(List.of(Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.ENDER_CHEST, Blocks.BARREL));
		}
		if (preset.index() == 0 ? spawners.on() : preset.index() == 3) {
			blocks.addAll(List.of(Blocks.SPAWNER, Blocks.TRIAL_SPAWNER));
		}
		if (preset.index() == 4) {
			// What only players put somewhere
			for (Block block : BuiltInRegistries.BLOCK) {
				BlockState state = block.defaultBlockState();
				if (state.is(BlockTags.SHULKER_BOXES) || state.is(BlockTags.BEDS) || state.is(BlockTags.ANVIL)) {
					blocks.add(block);
				}
			}
			blocks.addAll(List.of(Blocks.HOPPER, Blocks.ENCHANTING_TABLE, Blocks.BEACON, Blocks.FURNACE, Blocks.CRAFTING_TABLE, Blocks.BREWING_STAND, Blocks.RESPAWN_ANCHOR, Blocks.OBSIDIAN, Blocks.PISTON, Blocks.DISPENSER,
					Blocks.OBSERVER, Blocks.NETHER_PORTAL));
		}
		if (liquids.on()) {
			blocks.add(Blocks.LAVA);
		}
		for (String name : more.get().toLowerCase(Locale.ROOT).split(",")) {
			Identifier id = name.isBlank() ? null : Identifier.tryParse(name.trim());
			if (id != null) {
				BuiltInRegistries.BLOCK.getOptional(id).ifPresent(blocks::add);
			}
		}
		shown = Set.copyOf(blocks);
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		collect();
		started = System.currentTimeMillis();
		active = true;
		rebuild(client);
	}

	@Override
	protected void onDisable(Minecraft client) {
		active = false;
		rebuild(client);
	}

	@Override
	public void onTick(Minecraft client) {
		if (seconds.get() > 0 && System.currentTimeMillis() - started > seconds.get() * 1000) {
			setEnabled(false);
			return;
		}
		if (client.screen == null && !built.equals(choice())) {
			collect();
			rebuild(client);
		}
	}

	private static void rebuild(Minecraft client) {
		if (client.level != null) {
			client.levelRenderer.allChanged();
		}
	}

	public static boolean isVisible(BlockState state) {
		return shown.contains(state.getBlock());
	}

	/** Any ore, for the nuker. */
	public static boolean isOre(BlockState state) {
		return state.is(Blocks.ANCIENT_DEBRIS) || state.is(Blocks.NETHER_QUARTZ_ORE) || TAGS.stream().anyMatch(state::is);
	}
}
