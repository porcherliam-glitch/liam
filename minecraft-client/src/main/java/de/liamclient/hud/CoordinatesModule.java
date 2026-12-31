package de.liamclient.hud;

import de.liamclient.module.TextHudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class CoordinatesModule extends TextHudModule {
	public CoordinatesModule() {
		super("coordinates", "Koordinaten", true, 0.01, 0.09);
	}

	@Override
	protected String text(Minecraft client) {
		if (client.player == null) {
			return "XYZ: 0 64 0 (Norden)";
		}
		BlockPos pos = client.player.blockPosition();
		String direction = switch (client.player.getDirection()) {
			case NORTH -> "Norden";
			case SOUTH -> "Süden";
			case WEST -> "Westen";
			case EAST -> "Osten";
			default -> "";
		};
		return "XYZ: " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " (" + direction + ")";
	}
}
