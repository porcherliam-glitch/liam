package de.novaclient.feature.hud;

import java.util.Locale;

import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

public final class CoordinatesModule extends TextHudModule {
	private final BoolSetting direction = bool("direction", "Himmelsrichtung", true);

	private final BoolSetting decimals = bool("decimals", "Mit Nachkommastelle", false);
	private final BoolSetting nether = bool("nether", "Auch die Nether-Koordinaten", false);
	private final BoolSetting biome = bool("biome", "Biom zeigen", false);

	public CoordinatesModule() {
		super("coordinates", "Koordinaten", "Deine Position und Blickrichtung, auf Wunsch mit Kompass.", 0.5, 0.065, true, "Kompass");
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return form() == 2 ? 230 : super.width(client, preview);
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return form() == 2 ? 46 : super.height(client, preview);
	}

	/** A strip that turns with you, with the position below. */
	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		if (form() != 2) {
			super.draw(canvas, client, width, height, preview);
			return;
		}
		plate(canvas, 0, 0, width, height, 11);
		float yaw = client.player == null ? 0 : client.gameRenderer.getMainCamera().yRot();
		String[] names = {"S", "SW", "W", "NW", "N", "NO", "O", "SO"};
		float perDegree = (width - 20) / 150;
		for (int degrees = 0; degrees < 360; degrees += 15) {
			float away = Mth.wrapDegrees(degrees - yaw);
			float fade = 1 - Math.abs(away) / 75;
			if (fade <= 0) {
				continue;
			}
			float x = width / 2 + away * perDegree;
			if (degrees % 45 == 0) {
				boolean main = degrees % 90 == 0;
				canvas.textMiddle(main ? UiFont.SEMIBOLD : UiFont.MEDIUM, main ? 13 : 9.5F, names[degrees / 45], x, 14, Colors.fade(degrees == 180 ? ThemeManager.ERROR : main ? ThemeManager.TEXT : ThemeManager.MUTED, fade));
			} else {
				canvas.rect(x - 0.5F, 10.5F, 1, 7, 0.5F, Colors.fade(0xFFFFFFFF, 0.35F * fade));
			}
		}
		canvas.gradientY(width / 2 - 1, 22, 2, 5, 1, ThemeManager.accent(0), ThemeManager.accent(1));
		canvas.shadow(width / 2 - 2, 22, 4, 4, 2, 5, Colors.fade(ThemeManager.accent(0), 0.7F));
		canvas.textMiddle(UiFont.SEMIBOLD, 11, text(client), width / 2, 35, ThemeManager.TEXT);
	}

	@Override
	protected String text(Minecraft client) {
		if (client.player == null) {
			return "0  64  0";
		}
		BlockPos pos = client.player.blockPosition();
		String text = decimals.on() ? String.format(Locale.ROOT, "%.1f  %.1f  %.1f", client.player.getX(), client.player.getY(), client.player.getZ())
				: pos.getX() + "  " + pos.getY() + "  " + pos.getZ();
		if (nether.on() && client.level.dimension() != Level.END) {
			boolean below = client.level.dimension() == Level.NETHER;
			double factor = below ? 8 : 1 / 8.0;
			text += (below ? "   Oberwelt " : "   Nether ") + (int) Math.floor(client.player.getX() * factor) + " " + (int) Math.floor(client.player.getZ() * factor);
		}
		if (biome.on()) {
			text += "   " + client.level.getBiome(pos).unwrapKey().map(key -> I18n.get("biome.minecraft." + key.identifier().getPath())).orElse("");
		}
		if (!direction.on() || form() == 2) {
			return text;
		}
		return text + switch (client.player.getDirection()) {
			case NORTH -> "   N";
			case SOUTH -> "   S";
			case WEST -> "   W";
			case EAST -> "   O";
			default -> "";
		};
	}
}
