package de.novaclient.feature.world;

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
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/** Chunks with many chests and other signs of a base. */
public final class BaseFinderModule extends Module implements WorldEffect {
	private record Base(Vec3 center, int count, int spawners) {
	}

	private final NumberSetting amount = number("amount", "Ab so vielen Kisten pro Chunk", 8, 2, 50, 1);
	private final BoolSetting spawners = bool("spawners", "Spawner melden", true);
	private final BoolSetting message = bool("message", "Meldung bei neuem Fund", true);
	private final ThemedColor color = themedColor();
	private final Map<Long, Base> bases = new HashMap<>();
	private final Set<Long> reported = new HashSet<>();
	private ClientLevel level;
	private int ticks;

	public BaseFinderModule() {
		super("base_finder", "Base Finder", Category.FINDER, "Markiert Chunks mit vielen Kisten oder Spawnern.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		bases.clear();
		reported.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		if (level != client.level) {
			level = client.level;
			onDisable(client);
		}
		if (ticks++ % 40 != 0) {
			return;
		}
		int radius = client.options.getEffectiveRenderDistance();
		for (int x = client.player.chunkPosition().x - radius; x <= client.player.chunkPosition().x + radius; x++) {
			for (int z = client.player.chunkPosition().z - radius; z <= client.player.chunkPosition().z + radius; z++) {
				LevelChunk chunk = client.level.getChunkSource().getChunkNow(x, z);
				if (chunk != null) {
					check(chunk);
				}
			}
		}
	}

	private void check(LevelChunk chunk) {
		int storage = 0;
		int found = 0;
		Vec3 sum = Vec3.ZERO;
		for (BlockEntity entity : chunk.getBlockEntities().values()) {
			boolean chest = entity instanceof ChestBlockEntity || entity instanceof BarrelBlockEntity || entity instanceof ShulkerBoxBlockEntity
					|| entity instanceof HopperBlockEntity || entity instanceof EnderChestBlockEntity;
			boolean spawner = spawners.on() && entity instanceof SpawnerBlockEntity;
			if (chest || spawner) {
				storage += chest ? 1 : 0;
				found += spawner ? 1 : 0;
				sum = sum.add(Vec3.atCenterOf(entity.getBlockPos()));
			}
		}
		long key = chunk.getPos().toLong();
		if (storage < amount.asInt() && found == 0) {
			bases.remove(key);
			return;
		}
		Base base = new Base(sum.scale(1.0 / (storage + found)), storage, found);
		bases.put(key, base);
		if (reported.add(key) && message.on()) {
			Toasts.success("Base Finder", text(base) + " bei " + Math.round(base.center.x) + " " + Math.round(base.center.y) + " " + Math.round(base.center.z));
		}
	}

	private static String text(Base base) {
		return base.spawners > 0 ? base.spawners + " Spawner, " + base.count + " Kisten" : base.count + " Kisten";
	}

	/** For the test. */
	public int count() {
		return bases.size();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		for (Base base : bases.values()) {
			int tint = base.spawners > 0 ? ThemeManager.ERROR : color.argb();
			double away = canvas.distance(base.center.x, base.center.y, base.center.z);
			canvas.beam(base.center.x, base.center.y, base.center.z, (float) Math.max(0.5, away * 0.01), 80, Colors.fade(tint, 0.5F), AnimationManager.time() * 0.3F);
			canvas.label(base.center.add(0, 1.5, 0), text(base), Math.round(away) + " m", tint);
		}
	}
}
