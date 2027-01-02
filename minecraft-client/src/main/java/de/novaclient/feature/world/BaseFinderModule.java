package de.novaclient.feature.world;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import de.novaclient.fx.Marks;
import de.novaclient.fx.ScreenOverlay;
import de.novaclient.fx.Shape;
import de.novaclient.fx.SoundFx;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Finds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BedBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/** Chunks with many chests and other signs of a base. */
public final class BaseFinderModule extends Module implements WorldEffect, ScreenOverlay {
	private record Base(Vec3 center, int count, int spawners, int points, String signs) {
	}

	private final NumberSetting amount = number("amount", "Ab so vielen Kisten pro Chunk", 8, 2, 50, 1);
	private final BoolSetting spawners = bool("spawners", "Spawner melden", true);
	private final BoolSetting more = bool("more", "Auch Betten, Öfen, Zaubertische und Leuchtfeuer zählen", true);
	private final BoolSetting pointer = bool("pointer", "Pfeil am Fadenkreuz zum nächsten Fund", true);
	private final BoolSetting save = bool("save", "Funde in funde.txt aufschreiben", true);
	private final BoolSetting message = bool("message", "Meldung bei neuem Fund", true);
	private final ThemedColor color = themedColor();
	private final Map<Long, Base> bases = new HashMap<>();
	private final Set<Long> reported = new HashSet<>();
	private ClientLevel level;
	private int ticks;

	public BaseFinderModule() {
		super("base_finder", "Base Finder", Category.FINDER, "Findet Basen an Kisten, Spawnern, Betten und Zaubertischen, zeigt den Weg mit einem Pfeil und schreibt alles auf.");
		action("open", "Ordner mit funde.txt öffnen", Finds::openFolder);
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
		int other = 0;
		Set<String> signs = new LinkedHashSet<>();
		Vec3 sum = Vec3.ZERO;
		for (BlockEntity entity : chunk.getBlockEntities().values()) {
			boolean chest = entity instanceof ChestBlockEntity || entity instanceof BarrelBlockEntity || entity instanceof ShulkerBoxBlockEntity
					|| entity instanceof HopperBlockEntity || entity instanceof EnderChestBlockEntity;
			boolean spawner = spawners.on() && entity instanceof SpawnerBlockEntity;
			if (chest || spawner) {
				storage += chest ? 1 : 0;
				found += spawner ? 1 : 0;
				sum = sum.add(Vec3.atCenterOf(entity.getBlockPos()));
			} else if (more.on()) {
				// Things only players put there; each of them is worth a few chests.
				String sign = entity instanceof BedBlockEntity ? "Bett" : entity instanceof EnchantingTableBlockEntity ? "Zaubertisch" : entity instanceof BeaconBlockEntity ? "Leuchtfeuer"
						: entity instanceof AbstractFurnaceBlockEntity ? "Ofen" : entity instanceof BrewingStandBlockEntity ? "Braustand" : null;
				if (sign != null) {
					other++;
					signs.add(sign);
					sum = sum.add(Vec3.atCenterOf(entity.getBlockPos()));
				}
			}
		}
		long key = chunk.getPos().toLong();
		int points = storage + other * 2;
		if (points < amount.asInt() && found == 0) {
			bases.remove(key);
			return;
		}
		Base base = new Base(sum.scale(1.0 / (storage + found + other)), storage, found, points, String.join(", ", signs));
		bases.put(key, base);
		boolean fresh = reported.add(key);
		if (fresh && save.on()) {
			Finds.write(name(), text(base), base.center);
		}
		if (fresh && message.on()) {
			SoundFx.play("hit.pling", 0.5F, 0.9F);
			Toasts.success("Base Finder", text(base) + " bei " + Math.round(base.center.x) + " " + Math.round(base.center.y) + " " + Math.round(base.center.z));
		}
	}

	private static String text(Base base) {
		return (base.spawners > 0 ? base.spawners + " Spawner, " : "") + base.count + " Kisten" + (base.signs.isEmpty() ? "" : ", " + base.signs);
	}

	/** For the test. */
	public int count() {
		return bases.size();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		for (Base base : bases.values()) {
			int tint = base.spawners > 0 ? ThemeManager.ERROR : Colors.mix(color.argb(), 0xFFFFC857, Mth.clamp(base.points / 60F, 0, 1));
			double away = canvas.distance(base.center.x, base.center.y, base.center.z);
			canvas.beam(base.center.x, base.center.y, base.center.z, (float) Math.max(0.5, away * 0.01), 80, Colors.fade(tint, 0.5F), AnimationManager.time() * 0.3F);
			canvas.ground(Shape.RUNE, base.center.x, base.center.y - 0.4, base.center.z, 2.4F, 0, tint, 1, 0, 0, AnimationManager.time() * 0.5F);
			canvas.label(base.center.add(0, 1.5, 0), text(base), Math.round(away) + " m", tint);
		}
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		if (pointer.on()) {
			bases.values().stream().min(Comparator.comparingDouble(base -> base.center.distanceToSqr(client.player.position()))).ifPresent(base -> Marks.pointer(canvas, client, width, height, base.center,
					"Basis " + Math.round(base.center.distanceTo(client.player.position())) + " m", color.argb(), 0));
		}
	}
}
