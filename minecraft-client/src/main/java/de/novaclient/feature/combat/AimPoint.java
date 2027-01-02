package de.novaclient.feature.combat;

import de.novaclient.util.Aim;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Where on a body to aim. */
public final class AimPoint {
	public static final String[] NAMES = {"Körper", "Kopf", "Nächster Punkt", "Beine"};

	private AimPoint() {
	}

	/** Moves along with the opponent between two ticks. */
	public static Aim.Point of(LivingEntity target, int kind, double lead) {
		return partialTick -> {
			// Other players have no speed of their own here, only places one after the other.
			Vec3 feet = target.getPosition(partialTick).add((target.getX() - target.xo) * lead, 0, (target.getZ() - target.zo) * lead);
			float height = target.getBbHeight();
			return switch (kind) {
				case 1 -> feet.add(0, target.getEyeHeight(), 0);
				case 2 -> {
					Vec3 eyes = Minecraft.getInstance().player.getEyePosition(partialTick);
					double half = target.getBbWidth() / 2 * 0.7;
					yield new Vec3(Mth.clamp(eyes.x, feet.x - half, feet.x + half), Mth.clamp(eyes.y, feet.y + height * 0.12, feet.y + height * 0.9),
							Mth.clamp(eyes.z, feet.z - half, feet.z + half));
				}
				case 3 -> feet.add(0, height * 0.22, 0);
				default -> feet.add(0, height * 0.58, 0);
			};
		};
	}
}
