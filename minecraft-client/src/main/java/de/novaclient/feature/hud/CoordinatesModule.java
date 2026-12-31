package de.novaclient.feature.hud;

import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.render.Icon;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class CoordinatesModule extends TextHudModule {
	private final BoolSetting direction = bool("direction", "Himmelsrichtung", true);

	public CoordinatesModule() {
		super("coordinates", "Koordinaten", "Deine Position und Blickrichtung.", Icon.PIN, 0.5, 0.065, true);
	}

	@Override
	protected String text(Minecraft client) {
		if (client.player == null) {
			return "0  64  0";
		}
		BlockPos pos = client.player.blockPosition();
		String text = pos.getX() + "  " + pos.getY() + "  " + pos.getZ();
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
