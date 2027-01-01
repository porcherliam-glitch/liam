package de.novaclient.feature.world;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class StorageEspModule extends Module implements WorldEffect {
	private record Found(AABB box, int color) {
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
	private final BoolSetting label = bool("label", "Entfernung zeigen", false);
	private final ColorSetting chestColor = color("chest_color", "Farbe Kisten", 0xFFFFAA33, false);
	private final ColorSetting enderColor = color("ender_color", "Farbe Enderkisten", 0xFFAA55FF, false);
	private final ColorSetting shulkerColor = color("shulker_color", "Farbe Shulkerkisten", 0xFFFF55CC, false);
	private final ColorSetting spawnerColor = color("spawner_color", "Farbe Spawner", 0xFFFF3333, false);
	private final List<Found> found = new ArrayList<>();
	private int ticks;

	public StorageEspModule() {
		super("storage_esp", "StorageESP", Category.WORLD, "Markiert Kisten, Fässer und Spawner.");
	}

	@Override
	protected void onEnable(Minecraft client) {
		ticks = 0;
		found.clear();
	}

	@Override
	public void onTick(Minecraft client) {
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
						found.add(new Found((shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos)).inflate(0.01), color));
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
		for (Found entry : found) {
			canvas.box(entry.box, entry.color, fill.asFloat() / 100, line.asFloat() * 0.009F);
			if (label.on()) {
				Vec3 top = entry.box.getCenter().add(0, 0.9, 0);
				canvas.label(top, Math.round(canvas.distance(top.x, top.y, top.z)) + " m", null, entry.color);
			}
			if (tracers.on()) {
				canvas.tracer(entry.box.getCenter(), 1, Colors.fade(entry.color, 0.6F));
			}
		}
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
