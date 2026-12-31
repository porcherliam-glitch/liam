package de.novaclient.feature.world;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.WorldOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

public final class StorageEspModule extends Module implements WorldOverlay {
	private record Found(BlockPos pos, int color) {
	}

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
						found.add(new Found(entity.getBlockPos(), color));
					}
				}
			}
		}
	}

	public int count() {
		return found.size();
	}

	@Override
	public void renderWorld(Minecraft client, float partialTick) {
		for (Found entry : found) {
			Gizmos.cuboid(entry.pos(), GizmoStyle.stroke(entry.color(), 2.0F)).setAlwaysOnTop();
		}
	}

	private static int color(BlockEntity entity) {
		return switch (entity) {
			case ChestBlockEntity chest -> 0xFFFFAA33;
			case EnderChestBlockEntity ender -> 0xFFAA55FF;
			case ShulkerBoxBlockEntity shulker -> 0xFFFF55CC;
			case BarrelBlockEntity barrel -> 0xFFC08040;
			case HopperBlockEntity hopper -> 0xFF999999;
			case SpawnerBlockEntity spawner -> 0xFFFF3333;
			default -> 0;
		};
	}
}
