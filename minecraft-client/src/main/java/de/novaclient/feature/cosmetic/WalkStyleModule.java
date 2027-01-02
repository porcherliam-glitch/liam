package de.novaclient.feature.cosmetic;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;

public final class WalkStyleModule extends Module {
	private final ModeSetting style = mode("style", "Gang", "Ninja", "Zombie", "Cool", "Marschieren", "Schleichen", "Hüpfen", "Anime-Sprint", "Roboter", "Betrunken", "Pinguin", "Moonwalk", "Gorilla", "Model auf dem Laufsteg");
	private final NumberSetting strength = number("strength", "Stärke (%)", 100, 30, 150, 5);
	private final BoolSetting sprint = bool("sprint", "Nur beim Sprinten", false);

	public WalkStyleModule() {
		super("walk_style", "Walk Style", Category.COSMETICS, "Deine Figur läuft in 13 Stilen: Ninja, Anime-Sprint, Moonwalk, Pinguin, Roboter und mehr.");
	}

	/** Called after the game has posed the model. */
	public void pose(PlayerModel model, AvatarRenderState state) {
		float speed = Math.min(1, state.walkAnimationSpeed * 1.4F) * strength.asFloat() / 100;
		LocalPlayer player = Minecraft.getInstance().player;
		if (!isEnabled() || speed < 0.02F || sprint.on() && player != null && !player.isSprinting()) {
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
			case 6 -> {
				// Arms straight back, the body low and the legs a blur
				EmoteModule.turn(model.rightArm, speed, 1.15F + 0.06F * Mth.sin(step * 2), 0, 0.10F);
				EmoteModule.turn(model.leftArm, speed, 1.15F - 0.06F * Mth.sin(step * 2), 0, -0.10F);
				model.rightLeg.xRot = 1.35F * Mth.sin(step * 1.5F) * speed;
				model.leftLeg.xRot = -1.35F * Mth.sin(step * 1.5F) * speed;
				model.root().xRot += 0.62F * speed;
				model.root().y += 2.6F * speed;
				EmoteModule.turn(model.head, speed, -0.45F, 0, 0);
			}
			case 7 -> {
				float hard = Math.signum(Mth.sin(step));
				model.rightLeg.xRot = 0.55F * hard * speed;
				model.leftLeg.xRot = -0.55F * hard * speed;
				EmoteModule.turn(model.rightArm, speed, -0.75F - 0.75F * hard, 0, 0.05F);
				EmoteModule.turn(model.leftArm, speed, -0.75F + 0.75F * hard, 0, -0.05F);
				EmoteModule.turn(model.head, speed, 0, 0.22F * hard, 0);
			}
			case 8 -> {
				model.root().zRot += 0.24F * Mth.sin(step * 0.45F) * speed;
				model.root().yRot += 0.30F * Mth.sin(step * 0.3F) * speed;
				EmoteModule.turn(model.rightArm, speed, -0.35F + 0.5F * Mth.sin(step * 0.6F), 0, 0.55F);
				EmoteModule.turn(model.leftArm, speed, -0.35F - 0.5F * Mth.sin(step * 0.5F), 0, -0.55F);
				EmoteModule.turn(model.head, speed, 0.2F, 0.3F * Mth.sin(step * 0.35F), 0.25F * Mth.sin(step * 0.45F));
			}
			case 9 -> {
				model.rightLeg.xRot *= 0.35F;
				model.leftLeg.xRot *= 0.35F;
				model.root().zRot += 0.26F * Mth.sin(step) * speed;
				EmoteModule.turn(model.rightArm, speed, 0, 0, 0.50F + 0.12F * Mth.sin(step * 2));
				EmoteModule.turn(model.leftArm, speed, 0, 0, -0.50F - 0.12F * Mth.sin(step * 2));
			}
			case 10 -> {
				// One foot slides flat, the other stands on its toes
				float slide = Mth.sin(-step * 0.8F);
				model.rightLeg.xRot = 0.55F * slide * speed;
				model.leftLeg.xRot = -0.55F * slide * speed;
				model.root().xRot -= 0.14F * speed;
				EmoteModule.turn(model.rightArm, speed, -0.35F * slide, 0, 0.14F);
				EmoteModule.turn(model.leftArm, speed, 0.35F * slide, 0, -0.14F);
				EmoteModule.turn(model.head, speed, 0.28F, 0, 0);
			}
			case 11 -> {
				model.root().xRot += 0.85F * speed;
				model.root().y += 5.5F * speed;
				model.rightLeg.xRot = (-0.85F + 0.45F * Mth.sin(step)) * speed;
				model.leftLeg.xRot = (-0.85F - 0.45F * Mth.sin(step)) * speed;
				EmoteModule.turn(model.rightArm, speed, -0.85F - 0.6F * Mth.sin(step), 0, 0.20F);
				EmoteModule.turn(model.leftArm, speed, -0.85F + 0.6F * Mth.sin(step), 0, -0.20F);
				EmoteModule.turn(model.head, speed, -0.75F, 0, 0);
			}
			case 12 -> {
				model.root().zRot += 0.07F * Mth.sin(step) * speed;
				model.root().x += 0.9F * Mth.sin(step) * speed;
				model.rightLeg.zRot = -0.10F * speed;
				model.leftLeg.zRot = 0.10F * speed;
				EmoteModule.turn(model.rightArm, speed, 0, 0.35F, 0.75F);
				EmoteModule.turn(model.leftArm, speed, -0.55F * Mth.sin(step), 0, -0.12F);
				EmoteModule.turn(model.head, speed, -0.08F, 0.10F * Mth.sin(step), 0);
			}
			default -> {
				model.root().y -= Math.abs(Mth.sin(step)) * 4 * speed;
				EmoteModule.turn(model.rightArm, speed, -0.4F, 0, 0.6F + 0.4F * Math.abs(Mth.sin(step)));
				EmoteModule.turn(model.leftArm, speed, -0.4F, 0, -0.6F - 0.4F * Math.abs(Mth.sin(step)));
			}
		}
	}
}
