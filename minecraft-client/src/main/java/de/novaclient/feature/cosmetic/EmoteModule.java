package de.novaclient.feature.cosmetic;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Movements of your figure. Only you see them. */
public final class EmoteModule extends Module {
	private final boolean idle;
	private final ModeSetting emote;
	private final NumberSetting after;
	private final BoolSetting camera;
	private float start;
	private Vec3 place;
	private int still;
	private CameraType before;

	/** @param idle plays by itself when you stand still */
	public EmoteModule(boolean idle) {
		super(idle ? "idle_emote" : "emotes", idle ? "Idle Emote" : "Emotes", Category.COSMETICS,
				idle ? "Deine Figur streckt sich, schaut sich um oder tanzt, wenn du stehen bleibst." : "Winken, tanzen, Dab und mehr. Laufen beendet das Emote.");
		this.idle = idle;
		emote = idle ? mode("emote", "Was", "Umschauen", "Strecken", "Ungeduldig", "Tanzen") : mode("emote", "Emote", "Winken", "Tanzen", "Dab", "T-Pose", "Klatschen", "Jubeln", "Roboter", "Meditieren");
		after = idle ? number("after", "Nach ... Sekunden", 5, 1, 60, 1) : null;
		camera = idle ? null : bool("camera", "Kamera von vorne", true);
	}

	@Override
	public boolean remembersState() {
		return idle;
	}

	@Override
	protected void onEnable(Minecraft client) {
		start = AnimationManager.time();
		place = null;
		still = 0;
		if (!idle && camera.on() && client.options != null) {
			before = client.options.getCameraType();
			client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (before != null) {
			client.options.setCameraType(before);
			before = null;
		}
	}

	@Override
	public void onTick(Minecraft client) {
		Vec3 now = client.player.position();
		boolean moved = place != null && place.distanceToSqr(now) > 1.0E-3 || client.player.swinging || client.player.isUsingItem();
		place = now;
		if (!idle && moved) {
			setEnabled(false);
			return;
		}
		still = moved ? 0 : still + 1;
		if (idle && still == after.asInt() * 20) {
			start = AnimationManager.time();
		}
	}

	/** Called after the game has posed the model. */
	public void pose(PlayerModel model) {
		if (!isEnabled() || idle && still < after.asInt() * 20) {
			return;
		}
		float time = AnimationManager.time() - start;
		float in = Math.min(1, time * 4);
		String name = emote.get();
		switch (name) {
			case "Winken" -> {
				turn(model.rightArm, in, -2.75F, 0, 0.35F + 0.38F * Mth.sin(time * 9));
				turn(model.head, in, 0, 0.1F, 0.10F);
			}
			case "Tanzen" -> {
				float beat = time * 8;
				turn(model.rightArm, in, -1.5F + 0.9F * Mth.sin(beat), 0, 0.35F);
				turn(model.leftArm, in, -1.5F - 0.9F * Mth.sin(beat), 0, -0.35F);
				turn(model.rightLeg, in, 0.35F * Mth.sin(beat), 0, 0.10F);
				turn(model.leftLeg, in, -0.35F * Mth.sin(beat), 0, -0.10F);
				turn(model.head, in, 0.15F * Mth.sin(beat * 2), 0.30F * Mth.sin(beat * 0.5F), 0);
				turn(model.body, in, 0, 0.18F * Mth.sin(beat * 0.5F), 0);
				model.root().y -= Math.abs(Mth.sin(beat)) * 1.6F * in;
				model.root().yRot += Mth.sin(beat * 0.25F) * 0.5F * in;
			}
			case "Dab" -> {
				turn(model.rightArm, in, -1.75F, -0.75F, 0);
				turn(model.leftArm, in, -0.25F, 0.2F, -1.95F);
				turn(model.head, in, 0.55F, 0.55F, 0.1F);
			}
			case "T-Pose" -> {
				turn(model.rightArm, in, 0, 0, 1.57F);
				turn(model.leftArm, in, 0, 0, -1.57F);
				turn(model.head, in, 0, 0, 0);
			}
			case "Klatschen" -> {
				float clap = 0.25F + 0.30F * Math.abs(Mth.sin(time * 9));
				turn(model.rightArm, in, -1.35F, -clap, 0);
				turn(model.leftArm, in, -1.35F, clap, 0);
			}
			case "Jubeln" -> {
				turn(model.rightArm, in, -2.9F, 0, 0.25F + 0.15F * Mth.sin(time * 12));
				turn(model.leftArm, in, -2.9F, 0, -0.25F - 0.15F * Mth.sin(time * 12));
				turn(model.head, in, -0.3F, 0, 0);
				model.root().y -= Math.max(0, Mth.sin(time * 7)) * 3 * in;
			}
			case "Roboter" -> {
				// Stops between the movements
				float step = (float) Math.floor(time * 3);
				turn(model.rightArm, in, step % 2 == 0 ? -1.57F : 0, 0, 0.1F);
				turn(model.leftArm, in, step % 2 == 0 ? 0 : -1.57F, 0, -0.1F);
				turn(model.head, in, 0, (step % 4 - 1.5F) * 0.5F, 0);
				model.root().yRot += (step % 4 < 2 ? 0.25F : -0.25F) * in;
			}
			case "Meditieren" -> {
				turn(model.rightArm, in, -0.75F, -0.15F, 0.35F);
				turn(model.leftArm, in, -0.75F, 0.15F, -0.35F);
				turn(model.rightLeg, in, -1.45F, 0.45F, 0.1F);
				turn(model.leftLeg, in, -1.45F, -0.45F, -0.1F);
				turn(model.head, in, 0.15F, 0, 0);
				model.root().y += (4 - 2.5F * Mth.sin(time * 1.4F)) * in;
				model.root().yRot += time * 0.5F;
			}
			case "Umschauen" -> turn(model.head, in, 0.15F * Mth.sin(time * 0.7F), 0.9F * Mth.sin(time * 0.9F), 0);
			case "Strecken" -> {
				float stretch = (1 - Mth.cos(time * 1.6F)) / 2;
				turn(model.rightArm, in * stretch, -3.0F, 0, 0.25F);
				turn(model.leftArm, in * stretch, -3.0F, 0, -0.25F);
				turn(model.head, in * stretch, -0.45F, 0, 0);
			}
			default -> {
				turn(model.rightLeg, in, -0.25F * Math.max(0, Mth.sin(time * 10)), 0, 0.05F);
				turn(model.rightArm, in, -0.55F, -0.95F, 0);
				turn(model.leftArm, in, -0.55F, 0.95F, 0);
				turn(model.head, in, 0.1F, 0.35F * Mth.sin(time * 1.2F), 0);
			}
		}
	}

	static void turn(ModelPart part, float amount, float x, float y, float z) {
		part.xRot = Mth.lerp(amount, part.xRot, x);
		part.yRot = Mth.lerp(amount, part.yRot, y);
		part.zRot = Mth.lerp(amount, part.zRot, z);
	}
}
