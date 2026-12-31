package de.liamclient.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class CoordinatesModule extends TextHudModule {
	public CoordinatesModule() {
		super("coordinates", "Koordinaten", "Deine Position und Blickrichtung.", 0.5, 0.09);
	}

	@Override
	protected String text(Minecraft client) {
		if (client.player == null) {
			return "0, 64, 0 (N)";
		}
		BlockPos pos = client.player.blockPosition();
		String direction = switch (client.player.getDirection()) {
			case NORTH -> "N";
			case SOUTH -> "S";
			case WEST -> "W";
			case EAST -> "O";
			default -> "";
		};
		return pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + " (" + direction + ")";
	}
}
