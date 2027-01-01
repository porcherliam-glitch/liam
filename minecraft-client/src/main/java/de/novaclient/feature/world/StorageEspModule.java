package de.novaclient.feature.world;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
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
		int radius = client.options.getEffectiveRenderDistance();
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
			canvas.box(entry.box, entry.color, fill.asFloat() / 100, 0.018F);
			if (tracers.on()) {
				canvas.tracer(entry.box.getCenter(), 1, Colors.fade(entry.color, 0.6F));
			}
		}
	}

	private int color(BlockEntity entity) {
		return switch (entity) {
			case ChestBlockEntity chest -> chests.on() ? 0xFFFFAA33 : 0;
			case BarrelBlockEntity barrel -> chests.on() ? 0xFFC08040 : 0;
			case EnderChestBlockEntity ender -> special.on() ? 0xFFAA55FF : 0;
			case ShulkerBoxBlockEntity shulker -> special.on() ? 0xFFFF55CC : 0;
			case HopperBlockEntity hopper -> hoppers.on() ? 0xFFAEB4C4 : 0;
			case SpawnerBlockEntity spawner -> spawners.on() ? 0xFFFF3333 : 0;
			default -> 0;
		};
	}
}
