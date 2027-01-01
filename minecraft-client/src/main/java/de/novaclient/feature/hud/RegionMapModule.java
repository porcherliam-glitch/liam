package de.novaclient.feature.hud;

import com.mojang.blaze3d.platform.NativeImage;
import de.novaclient.NovaClient;
import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/** A small map of the surface around you. */
public final class RegionMapModule extends HudModule {
	private static final int PIXELS = 128;

	private final NumberSetting zoom = number("zoom", "Blöcke pro Bildpunkt", 1, 1, 4, 1);
	private final BoolSetting players = bool("players", "Spieler zeigen", true);
	private DynamicTexture texture;
	private Identifier id;
	private int row;
	private int centerX;
	private int centerZ;
	private int shownX;
	private int shownZ;

	public RegionMapModule() {
		super("region_map", "Region Map", "Kleine Karte der Umgebung mit Spielern und Himmelsrichtung.", 0.13, 0.01, false);
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return 140;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return 156;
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
		}
		// A few rows per tick, so that nothing stutters
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		long end = System.nanoTime() + 500_000;
		for (int i = 0; i < 16 && row < PIXELS && (i == 0 || System.nanoTime() < end); i++, row++) {
			int z = centerZ + (row - PIXELS / 2) * step;
			for (int column = 0; column < PIXELS; column++) {
				int x = centerX + (column - PIXELS / 2) * step;
				int color = 0xFF0E0F18;
				if (client.level.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
					int y = client.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
					int north = client.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z - step) - 1;
					var map = client.level.getBlockState(pos.set(x, y, z)).getMapColor(client.level, pos);
					var brightness = y > north ? MapColor.Brightness.HIGH
							: y < north ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
					color = map == MapColor.NONE ? 0xFF0E0F18 : map.calculateARGBColor(brightness) | 0xFF000000;
				}
				texture.getPixels().setPixel(column, row, color);
			}
		}
		if (row >= PIXELS) {
			row = 0;
			texture.upload();
			shownX = centerX;
			shownZ = centerZ;
		}
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		plate(canvas, 0, 0, width, height, 11);
		if (texture == null || client.player == null) {
			canvas.textMiddle(UiFont.MEDIUM, 11, "Karte", width / 2, height / 2, ThemeManager.MUTED);
			return;
		}
		canvas.image(id, 6, 6, 128, 128);
		canvas.outline(6, 6, 128, 128, 3, canvas.hairline() * 2, Colors.fade(ThemeManager.accent(0), 0.7F));
		double step = zoom.get();
		if (players.on()) {
			for (Player player : client.level.players()) {
				double x = (player.getX() - shownX) / step;
				double z = (player.getZ() - shownZ) / step;
				if (player != client.player && Math.abs(x) < 62 && Math.abs(z) < 62) {
					canvas.circle((float) (70 + x), (float) (70 + z), 3.4F, 0xC0000000);
					canvas.circle((float) (70 + x), (float) (70 + z), 2.4F, Targets.isFriend(player) ? ThemeManager.SUCCESS : ThemeManager.ERROR);
				}
			}
		}
		float x = (float) ((client.player.getX() - shownX) / step);
		float z = (float) ((client.player.getZ() - shownZ) / step);
		canvas.arrow(70 + x, 70 + z, 7, (float) Math.toRadians(client.player.getYRot() + 180), 0xFFFFFFFF);
		canvas.textMiddle(UiFont.SEMIBOLD, 10.5F, client.player.getBlockX() + "  " + client.player.getBlockZ(), width / 2, 145, ThemeManager.TEXT);
	}
}
