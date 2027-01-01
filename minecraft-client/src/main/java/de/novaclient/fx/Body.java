package de.novaclient.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Where the parts of your own character are, for everything that is worn. */
public final class Body {
	private Body() {
	}

	/** True if the character can be seen and stands upright, so that worn things fit. */
	public static boolean isVisible(Minecraft client) {
		LocalPlayer player = client.player;
		return client.gameRenderer.getMainCamera().isDetached() && !player.isInvisible() && !player.isSpectator()
				&& (player.getPose() == Pose.STANDING || player.getPose() == Pose.CROUCHING);
	}

	/** Coordinates at the feet: x to the left, y up, z forwards. */
	public static Matrix4f torso(WorldCanvas canvas, LocalPlayer player, float partialTick) {
		Vec3 feet = player.getPosition(partialTick);
		float yaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
		Matrix4f model = canvas.model(feet.x, feet.y, feet.z).rotateY((float) Math.toRadians(-yaw)).scale(player.getScale());
		if (player.isCrouching()) {
			// The upper body leans forwards.
			model.translate(0, 0.60F, 0).rotateX(0.5F).translate(0, -0.72F, 0);
		}
		return model;
	}

	/** Coordinates at the neck that follow the head; the top of the head is at y = 0.47. */
	public static Matrix4f head(WorldCanvas canvas, LocalPlayer player, float partialTick) {
		Vec3 feet = player.getPosition(partialTick);
		float yaw = Mth.rotLerp(partialTick, player.yHeadRotO, player.yHeadRot);
		float pitch = player.getXRot(partialTick);
		float neck = player.isCrouching() ? 1.035F : 1.406F;
		return canvas.model(feet.x, feet.y + neck * player.getScale(), feet.z).rotateY((float) Math.toRadians(-yaw))
				.rotateX((float) Math.toRadians(pitch)).scale(player.getScale());
	}

	/** How bright things without light of their own are at a place, from about 0.25 to 1. */
	public static float light(Minecraft client, Vec3 place) {
		BlockPos pos = BlockPos.containing(place);
		float sky = Math.max(0, client.level.getBrightness(LightLayer.SKY, pos) - client.level.getSkyDarken()) / 15F;
		float block = client.level.getBrightness(LightLayer.BLOCK, pos) / 15F;
		return 0.25F + 0.75F * Math.max(sky, block);
	}
}
