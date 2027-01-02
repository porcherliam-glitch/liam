package de.novaclient.feature.hud;

import java.util.Arrays;

import com.mojang.blaze3d.platform.NativeImage;
import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

/** A small map of the surface around you, round or square. */
public final class RegionMapModule extends HudModule {
	private static final int PIXELS = 128;
	private final ModeSetting form = mode("form", "Form", "Rund", "Eckig");
	private final BoolSetting turns = bool("turns", "Dreht sich mit dir", true);
	private final NumberSetting zoom = number("zoom", "Blöcke pro Bildpunkt", 1, 1, 4, 1);
	private final BoolSetting players = bool("players", "Spieler zeigen", true);
	private final BoolSetting monsters = bool("monsters", "Monster zeigen", true);
	private final BoolSetting animals = bool("animals", "Tiere zeigen", false);
	private final BoolSetting waypoints = bool("waypoints", "Wegpunkte und Todespunkt zeigen", true);
	private final BoolSetting place = bool("place", "Koordinaten darunter", true);
	private final int[] heights = new int[PIXELS + 1];
	private DynamicTexture texture;
	private Identifier id;
	private int row;
	private int centerX;
	private int centerZ;
	private int shownX;
	private int shownZ;
	private int shownStep = 1;

	public RegionMapModule() {
		super("region_map", "Region Map", "Kleine Karte der Umgebung mit Spielern, Monstern, Wegpunkten und Himmelsrichtung.", 0.13, 0.01, false);
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return 142;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return place.on() ? 164 : 142;
	}

	@Override
	public void onTick(Minecraft client) {
		if (texture == null) {
			id = NovaClient.id("region_map");
			texture = new DynamicTexture(() -> "NOVA map", new NativeImage(PIXELS, PIXELS, true));
			client.getTextureManager().register(id, texture);
		}
		int step = zoom.asInt();
		if (row == 0) {
			centerX = Math.floorDiv(client.player.getBlockX(), step) * step;
			centerZ = Math.floorDiv(client.player.getBlockZ(), step) * step;
			Arrays.fill(heights, Integer.MIN_VALUE);
		}
		// A few rows per tick, so that nothing stutters
		long end = System.nanoTime() + 600_000;
		for (int i = 0; i < 24 && row < PIXELS && (i == 0 || System.nanoTime() < end); i++, row++) {
			drawRow(client, step);
		}
		if (row >= PIXELS) {
			row = 0;
			texture.upload();
			shownX = centerX;
			shownZ = centerZ;
			shownStep = step;
		}
	}

	private void drawRow(Minecraft client, int step) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int z = centerZ + (row - PIXELS / 2) * step;
		int west = Integer.MIN_VALUE;
		for (int column = 0; column < PIXELS; column++) {
			double fromMiddle = Math.hypot(column - PIXELS / 2 + 0.5, row - PIXELS / 2 + 0.5);
			int color = 0xFF10121C;
			int x = centerX + (column - PIXELS / 2) * step;
			if (client.level.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
				int y = client.level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
				BlockState state = client.level.getBlockState(pos.set(x, y, z));
				boolean water = !state.getFluidState().isEmpty();
				MapColor map = state.getMapColor(client.level, pos);
				// Light falls from the upper left, like on a real relief map.
				int north = heights[column] == Integer.MIN_VALUE ? y : heights[column];
				int left = west == Integer.MIN_VALUE ? y : west;
				float light = Mth.clamp(1 + (y - north) * 0.09F + (y - left) * 0.09F, 0.55F, 1.4F);
				if (water) {
					int floor = client.level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
					light = Mth.clamp(1.05F - (y - floor) * 0.035F, 0.5F, 1.05F);
				}
				color = map == MapColor.NONE ? 0xFF10121C : shade(map.col, light);
				heights[column] = y;
				west = y;
			} else {
				heights[column] = Integer.MIN_VALUE;
				west = Integer.MIN_VALUE;
			}
			if (form.index() == 0) {
				float inside = (float) Mth.clamp(PIXELS / 2.0 - 1 - fromMiddle, 0, 1);
				color = (int) (inside * 255) << 24 | color & 0xFFFFFF;
			}
			texture.getPixels().setPixel(column, row, color);
		}
	}

	private static int shade(int color, float light) {
		int red = Math.min(255, Math.round((color >> 16 & 255) * light));
		int green = Math.min(255, Math.round((color >> 8 & 255) * light));
		int blue = Math.min(255, Math.round((color & 255) * light));
		return 0xFF000000 | red << 16 | green << 8 | blue;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		boolean round = form.index() == 0;
		float middle = 71;
		plate(canvas, 0, 0, 142, 142, round ? 71 : 14);
		if (texture == null || client.player == null) {
			canvas.textMiddle(UiFont.MEDIUM, 11, "Karte", middle, middle, ThemeManager.MUTED);
			return;
		}
		float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 own = client.player.getPosition(partialTick);
		float yaw = client.player.getViewYRot(partialTick);
		// Square maps must stay straight, their corners would stick out.
		float turned = turns.on() && round ? (float) -Math.toRadians(yaw + 180) : 0;
		float shiftX = (float) ((own.x - shownX) / shownStep);
		float shiftZ = (float) ((own.z - shownZ) / shownStep);
		canvas.image(id, 7, 7, 128, 128, turned);
		if (round) {
			canvas.arc(middle, middle, 65.5F, 2.4F, 0, 1, Colors.fade(ThemeManager.accent(0), 0.95F), Colors.fade(ThemeManager.accent(1), 0.95F));
		} else {
			canvas.outlineGradient(6, 6, 130, 130, 9, 2, ThemeManager.accent(0), ThemeManager.accent(1));
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			boolean wanted = entity instanceof Player ? players.on() && entity != client.player : Targets.matches(entity, false, monsters.on(), animals.on());
			if (wanted) {
				Vec3 at = entity.getPosition(partialTick);
				boolean friend = entity instanceof Player player && Targets.isFriend(player);
				int color = entity instanceof Player ? friend ? ThemeManager.SUCCESS : ThemeManager.ERROR : Targets.matches(entity, false, true, false) ? ThemeManager.WARNING : 0xFFB9BDD0;
				dot(canvas, (float) ((at.x - shownX) / shownStep), (float) ((at.z - shownZ) / shownStep), turned, round, entity instanceof AbstractClientPlayer player ? player : null, color, false);
			}
		}
		if (waypoints.on()) {
			Modules.WAYPOINTS.forMap(client, (x, z, color) -> dot(canvas, (float) ((x - shownX) / shownStep), (float) ((z - shownZ) / shownStep), turned, round, null, color, true));
		}
		float[] at = turn(shiftX, shiftZ, turned);
		float angle = turned == 0 ? (float) Math.toRadians(yaw + 180) : 0;
		canvas.shadow(middle + at[0] - 4, middle + at[1] - 4, 8, 8, 4, 6, 0xC0000000);
		canvas.arrow(middle + at[0], middle + at[1], 7, angle, 0xFFFFFFFF);
		// North is always red.
		float northX = (float) Math.sin(turned) * 58;
		float northY = -(float) Math.cos(turned) * 58;
		canvas.circle(middle + northX, middle + northY, 6, 0xE010121C);
		canvas.textMiddle(UiFont.SEMIBOLD, 9, "N", middle + northX, middle + northY, ThemeManager.ERROR);
		if (place.on()) {
			String text = client.player.getBlockX() + "  " + client.player.getBlockY() + "  " + client.player.getBlockZ();
			float half = UiFont.SEMIBOLD.width(text, 10.5F) / 2 + 9;
			plate(canvas, middle - half, 146, half * 2, 18, 9);
			canvas.textMiddle(UiFont.SEMIBOLD, 10.5F, text, middle, 155, ThemeManager.TEXT);
		}
	}

	private static float[] turn(float x, float y, float angle) {
		float sin = Mth.sin(angle);
		float cos = Mth.cos(angle);
		return new float[] {x * cos - y * sin, x * sin + y * cos};
	}

	/** @param edge stays at the edge of the map when it is further away */
	private void dot(Canvas canvas, float x, float z, float turned, boolean round, AbstractClientPlayer player, int color, boolean edge) {
		float[] at = turn(x, z, turned);
		float far = round ? (float) Math.hypot(at[0], at[1]) : Math.max(Math.abs(at[0]), Math.abs(at[1]));
		if (far > 60) {
			if (!edge) {
				return;
			}
			at[0] *= 60 / far;
			at[1] *= 60 / far;
		}
		float px = 71 + at[0];
		float py = 71 + at[1];
		if (player != null) {
			canvas.rect(px - 4.5F, py - 4.5F, 9, 9, 2, color);
			canvas.face(player.getSkin(), px - 3.5F, py - 3.5F, 7);
			return;
		}
		canvas.circle(px, py, 3.3F, 0xC0000000);
		canvas.shadow(px - 2, py - 2, 4, 4, 2, 4, Colors.fade(color, 0.7F));
		canvas.circle(px, py, 2.3F, color);
		if (edge) {
			canvas.outline(px - 4.2F, py - 4.2F, 8.4F, 8.4F, 4.2F, 1, color);
		}
	}
}
