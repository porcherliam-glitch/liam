package de.novaclient.feature.hud;

import java.util.Locale;

import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.render.Icon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public final class CoordinatesModule extends TextHudModule {
	private final BoolSetting direction = bool("direction", "Himmelsrichtung", true);

	private final BoolSetting decimals = bool("decimals", "Mit Nachkommastelle", false);
	private final BoolSetting nether = bool("nether", "Auch die Nether-Koordinaten", false);
	private final BoolSetting biome = bool("biome", "Biom zeigen", false);

	public CoordinatesModule() {
		super("coordinates", "Koordinaten", "Deine Position und Blickrichtung.", Icon.PIN, 0.5, 0.065, true);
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
		if (!direction.on()) {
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
