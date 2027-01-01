package de.novaclient.feature.cosmetic;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;

public final class WalkStyleModule extends Module {
	private final ModeSetting style = mode("style", "Gang", "Ninja", "Zombie", "Cool", "Marschieren", "Schleichen", "Hüpfen");

	public WalkStyleModule() {
		super("walk_style", "Walk Style", Category.COSMETICS, "Deine Figur läuft anders: wie ein Ninja, Zombie, cool oder im Marsch.");
	}

	/** Called after the game has posed the model. */
	public void pose(PlayerModel model, AvatarRenderState state) {
		float speed = Math.min(1, state.walkAnimationSpeed * 1.4F);
		if (!isEnabled() || speed < 0.02F) {
			return;
		}
		float step = state.walkAnimationPos * 0.6662F;
		switch (style.index()) {
			case 0 -> {
				EmoteModule.turn(model.rightArm, speed, 1.35F, 0, 0.18F);
				EmoteModule.turn(model.leftArm, speed, 1.35F, 0, -0.18F);
				model.root().xRot += 0.30F * speed;
			}
			case 1 -> {
				EmoteModule.turn(model.rightArm, speed, -1.5F + 0.08F * Mth.sin(step), 0, 0);
				EmoteModule.turn(model.leftArm, speed, -1.5F - 0.08F * Mth.sin(step), 0, 0);
				model.root().zRot += 0.10F * Mth.sin(step) * speed;
				EmoteModule.turn(model.head, speed, 0.1F, 0, 0.25F);
			}
			case 2 -> {
				EmoteModule.turn(model.rightArm, speed, 0.9F * Mth.sin(step), 0, 0.28F);
				EmoteModule.turn(model.leftArm, speed, 0.15F, 0, -0.10F);
				model.root().zRot += 0.09F * Mth.sin(step) * speed;
				model.root().xRot -= 0.10F * speed;
			}
			case 3 -> {
				model.rightLeg.xRot = -1.3F * Math.max(0, Mth.sin(step)) * speed;
				model.leftLeg.xRot = -1.3F * Math.max(0, -Mth.sin(step)) * speed;
				EmoteModule.turn(model.rightArm, speed, 1.2F * Mth.sin(step), 0, 0);
				EmoteModule.turn(model.leftArm, speed, -1.2F * Mth.sin(step), 0, 0);
			}
			case 4 -> {
				model.root().xRot += 0.35F * speed;
				model.root().y += 2.5F * speed;
				EmoteModule.turn(model.rightArm, speed, -1.1F, -0.3F, 0);
				EmoteModule.turn(model.leftArm, speed, -1.1F, 0.3F, 0);
			}
			default -> {
				model.root().y -= Math.abs(Mth.sin(step)) * 4 * speed;
				EmoteModule.turn(model.rightArm, speed, -0.4F, 0, 0.6F + 0.4F * Math.abs(Mth.sin(step)));
				EmoteModule.turn(model.leftArm, speed, -0.4F, 0, -0.6F - 0.4F * Math.abs(Mth.sin(step)));
			}
		}
	}
}
