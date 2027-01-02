package de.novaclient.feature.world;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class StorageEspModule extends Module implements WorldEffect {
	private record Found(BlockPos pos, AABB box, int color, String name) {
	}

	private final BoolSetting chests = bool("chests", "Kisten und Fässer", true);
	private final BoolSetting special = bool("special", "Ender- und Shulkerkisten", true);
	private final BoolSetting hoppers = bool("hoppers", "Trichter", true);
	private final BoolSetting spawners = bool("spawners", "Spawner", true);
	private final BoolSetting tracers = bool("tracers", "Linien dorthin", false);
	private final NumberSetting fill = number("fill", "Füllung (%)", 16, 0, 60, 2);
	private final NumberSetting line = number("line", "Dicke der Linien", 2, 0, 8, 0.5);
	private final NumberSetting radius = number("radius", "Suchen bis (Chunks)", 16, 1, 32, 1);
	private final BoolSetting more = bool("more", "Öfen und Braustände", false);
	private final ModeSetting label = mode("label", "Beschriftung", "Keine", "Nur beim nächsten", "Bei allen");
	private final BoolSetting opened = bool("opened", "Schon geöffnete Kisten grau zeigen", true);
	private final BoolSetting pulse = bool("pulse", "Sanft pulsieren", true);
	private final BoolSetting beam = bool("beam", "Lichtstrahl über dem nächsten", false);
	private final ColorSetting chestColor = color("chest_color", "Farbe Kisten", 0xFFFFAA33, false);
	private final ColorSetting enderColor = color("ender_color", "Farbe Enderkisten", 0xFFAA55FF, false);
	private final ColorSetting shulkerColor = color("shulker_color", "Farbe Shulkerkisten", 0xFFFF55CC, false);
	private final ColorSetting spawnerColor = color("spawner_color", "Farbe Spawner", 0xFFFF3333, false);
	private final List<Found> found = new ArrayList<>();
	private final Set<Long> emptied = new HashSet<>();
	private ClientLevel emptiedIn;
	private BlockPos looked;
	private int ticks;

	public StorageEspModule() {
		super("storage_esp", "StorageESP", Category.WORLD, "Markiert Kisten, Fässer und Spawner. Was du schon geöffnet hast, wird grau.");
	}

	@Override
	protected void onEnable(Minecraft client) {
		ticks = 0;
		found.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		if (emptiedIn != client.level) {
			emptiedIn = client.level;
			emptied.clear();
		}
		// The block you looked at when a container opens is the one you opened.
		if (client.screen == null) {
			looked = client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos().immutable() : null;
		} else if (looked != null && client.player.containerMenu != client.player.inventoryMenu) {
			remember(client, looked);
			looked = null;
		}
		// Searching once per second is enough.
		if (ticks++ % 20 != 0) {
			return;
		}
		found.clear();
		int radius = Math.min(this.radius.asInt(), client.options.getEffectiveRenderDistance());
		int centerX = client.player.chunkPosition().x;
		int centerZ = client.player.chunkPosition().z;
		for (int x = centerX - radius; x <= centerX + radius; x++) {
			for (int z = centerZ - radius; z <= centerZ + radius; z++) {
				LevelChunk chunk = client.level.getChunkSource().getChunkNow(x, z);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity entity : chunk.getBlockEntities().values()) {
					int color = color(entity);
					if (color != 0) {
						BlockPos pos = entity.getBlockPos();
						VoxelShape shape = entity.getBlockState().getShape(client.level, pos);
						found.add(new Found(pos.immutable(), (shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos)).inflate(0.01), color, entity.getBlockState().getBlock().getName().getString()));
					}
				}
			}
		}
	}

	public int count() {
		return found.size();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		float time = AnimationManager.time();
		Found nearest = null;
		double best = Double.MAX_VALUE;
		for (Found entry : found) {
			boolean done = opened.on() && emptied.contains(entry.pos.asLong());
			int tint = done ? 0xFF6A6D7C : entry.color;
			Vec3 middle = entry.box.getCenter();
			double away = canvas.distance(middle.x, middle.y, middle.z);
			if (!done && away < best) {
				best = away;
				nearest = entry;
			}
			float beat = pulse.on() && !done ? 0.7F + 0.3F * Mth.sin(time * 2.6F - (float) away * 0.25F) : 1;
			canvas.box(entry.box, tint, fill.asFloat() / 100 * (done ? 0.4F : 0.5F + 0.7F * beat), line.asFloat() * 0.009F);
			if (label.index() == 2) {
				canvas.label(new Vec3(middle.x, entry.box.maxY + 0.25, middle.z), entry.name, Math.round(away) + " m" + (done ? "  ·  geöffnet" : ""), tint);
			}
			if (tracers.on() && !done) {
				canvas.tracer(middle, 1, Colors.fade(entry.color, 0.6F));
			}
		}
		if (nearest != null) {
			Vec3 top = nearest.box.getCenter();
			if (label.index() == 1) {
				canvas.label(new Vec3(top.x, nearest.box.maxY + 0.25, top.z), nearest.name, Math.round(best) + " m", nearest.color);
			}
			if (beam.on()) {
				canvas.beam(top.x, nearest.box.maxY, top.z, 0.25F, 40, Colors.fade(nearest.color, 0.6F), time * 0.4F);
			}
		}
	}

	private void remember(Minecraft client, BlockPos pos) {
		emptied.add(pos.asLong());
		// The other half of a double chest
		BlockState state = client.level.getBlockState(pos);
		if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
			emptied.add(pos.relative(ChestBlock.getConnectedDirection(state)).asLong());
		}
	}

	/** For the test. */
	public boolean isOpened(BlockPos pos) {
		return emptied.contains(pos.asLong());
	}

	private int color(BlockEntity entity) {
		return switch (entity) {
			case ChestBlockEntity chest -> chests.on() ? chestColor.argb() : 0;
			case BarrelBlockEntity barrel -> chests.on() ? Colors.mix(chestColor.argb(), 0xFF804020, 0.4F) : 0;
			case EnderChestBlockEntity ender -> special.on() ? enderColor.argb() : 0;
			case ShulkerBoxBlockEntity shulker -> special.on() ? shulkerColor.argb() : 0;
			case HopperBlockEntity hopper -> hoppers.on() ? 0xFFAEB4C4 : 0;
			case SpawnerBlockEntity spawner -> spawners.on() ? spawnerColor.argb() : 0;
			case AbstractFurnaceBlockEntity furnace -> more.on() ? 0xFF8E93A8 : 0;
			case BrewingStandBlockEntity stand -> more.on() ? 0xFFE0C060 : 0;
			default -> 0;
		};
	}
}
