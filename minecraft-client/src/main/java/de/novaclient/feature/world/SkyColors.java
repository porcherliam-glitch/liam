package de.novaclient.feature.world;

import de.novaclient.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.dimension.DimensionType;
import org.joml.Vector3f;

/** What the sky looks like right now, with or without a sky of our own. */
public final class SkyColors {
	private SkyColors() {
	}

	private static <T> T now(EnvironmentAttribute<T> attribute) {
		Minecraft client = Minecraft.getInstance();
		return client.gameRenderer.getMainCamera().attributeProbe().getValue(attribute, client.getDeltaTracker().getGameTimeDeltaPartialTick(false));
	}

	public static int horizon() {
		return Modules.SKY.isEnabled() ? Modules.SKY.fogColor() : now(EnvironmentAttributes.FOG_COLOR);
	}

	public static int top() {
		return Modules.SKY.isEnabled() ? Modules.SKY.top() : now(EnvironmentAttributes.SKY_COLOR);
	}

	/** Direction to the brightest place, or null. */
	public static Vector3f sun() {
		Minecraft client = Minecraft.getInstance();
		if (Modules.SKY.isEnabled()) {
			return Modules.SKY.sun();
		}
		if (client.level.dimensionType().skybox() != DimensionType.Skybox.OVERWORLD || client.level.getRainLevel(1) > 0.5F) {
			return null;
		}
		float angle = now(EnvironmentAttributes.SUN_ANGLE) * Mth.DEG_TO_RAD;
		return new Vector3f(-Mth.sin(angle), Mth.cos(angle), 0);
	}

	public static int sunColor() {
		return Modules.SKY.isEnabled() ? Modules.SKY.sunColor() : 0xFFFFE2B0;
	}
}
