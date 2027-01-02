package de.novaclient.feature.cosmetic;

import de.novaclient.fx.Body;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Another shape for your figure, only on your screen. */
public final class PlayerModelModule extends Module implements WorldEffect {
	private final boolean korblox;
	private final ModeSetting shape;
	private final NumberSetting size;
	private final BoolSetting others;
	private final BoolSetting head;
	private final ModeSetting instead;
	private final BoolSetting leg;
	private final ModeSetting side;
	private final ThemedColor color;
	private final Matrix4f place = new Matrix4f();

	/** @param korblox no head and a bony leg */
	public PlayerModelModule(boolean korblox) {
		super(korblox ? "korblox" : "player_model", korblox ? "Headless Korblox" : "Player Model", Category.COSMETICS,
				korblox ? "Ohne Kopf und mit Knochenbein wie das berühmte Outfit, auf Wunsch mit Flamme statt Kopf." : "Großer Kopf, Mini, Riese, Papier, Muskeln, kopfüber, rund wie ein Ballon und mehr.");
		this.korblox = korblox;
		shape = korblox ? null : mode("shape", "Form", "Großer Kopf", "Mini", "Riese", "Papier", "Muskeln", "Kopfüber", "Lang und dünn", "Rund wie ein Ballon", "Winziger Kopf", "Lange Arme");
		size = korblox ? null : number("size", "Wie stark (%)", 100, 30, 200, 5);
		others = korblox ? null : bool("others", "Auch bei allen anderen Spielern", false);
		head = korblox ? bool("head", "Ohne Kopf", true) : null;
		instead = korblox ? mode("instead", "Statt dem Kopf", "Nichts", "Flamme", "Geist", "Planet", "Kristall") : null;
		leg = korblox ? bool("leg", "Knochenbein", true) : null;
		side = korblox ? mode("side", "Welches Bein", "Rechts", "Links", "Beide") : null;
		color = korblox ? themedColor() : null;
		if (korblox) {
			instead.showIf(head::on);
			side.showIf(leg::on);
		}
	}

	/** True if this shape is also for players other than you. */
	public boolean changesOthers() {
		return !korblox && isEnabled() && others.on();
	}

	/** Called after the game has posed the model. */
	public void pose(PlayerModel model) {
		if (!isEnabled()) {
			return;
		}
		if (korblox) {
			model.head.visible = !head.on();
			if (leg.on()) {
				if (side.index() != 1) {
					scale(model.rightLeg, 0.34F, 1, 0.34F);
					model.rightPants.visible = false;
				}
				if (side.index() != 0) {
					scale(model.leftLeg, 0.34F, 1, 0.34F);
					model.leftPants.visible = false;
				}
			}
			return;
		}
		float s = size.asFloat() / 100;
		switch (shape.index()) {
			case 0 -> scale(model.head, 1 + 0.75F * s, 1 + 0.75F * s, 1 + 0.75F * s);
			case 1 -> {
				float small = Math.max(0.15F, 1 - 0.5F * s);
				whole(model, small, small, small);
				scale(model.head, 1.5F, 1.5F, 1.5F);
			}
			case 2 -> whole(model, 1 + 0.5F * s, 1 + 0.5F * s, 1 + 0.5F * s);
			case 3 -> whole(model, 1, 1, Math.max(0.03F, 0.12F / s));
			case 5 -> {
				// Around the middle of the body, which is 12 units below the neck
				model.root().zRot += Mth.PI;
				model.root().y += 24;
			}
			case 6 -> {
				whole(model, 1 - 0.28F * Math.min(1.5F, s), 1 + 0.35F * s, 1 - 0.28F * Math.min(1.5F, s));
				scale(model.head, 1.2F, 0.85F, 1.2F);
			}
			case 7 -> {
				float breath = 1 + 0.03F * Mth.sin(AnimationManager.time() * 2);
				scale(model.body, (1 + 0.55F * s) * breath, 1, (1 + 1.3F * s) * breath);
				model.rightArm.x -= 2.2F * s;
				model.leftArm.x += 2.2F * s;
				model.rightArm.zRot += 0.35F * s;
				model.leftArm.zRot -= 0.35F * s;
				scale(model.rightLeg, 1.2F, 1, 1.2F);
				scale(model.leftLeg, 1.2F, 1, 1.2F);
			}
			case 8 -> scale(model.head, Math.max(0.2F, 1 - 0.5F * s), Math.max(0.2F, 1 - 0.5F * s), Math.max(0.2F, 1 - 0.5F * s));
			case 9 -> {
				scale(model.rightArm, 0.85F, 1 + 0.7F * s, 0.85F);
				scale(model.leftArm, 0.85F, 1 + 0.7F * s, 0.85F);
			}
			default -> {
				scale(model.rightArm, 1 + 0.5F * s, 1, 1 + 0.5F * s);
				scale(model.leftArm, 1 + 0.5F * s, 1, 1 + 0.5F * s);
				scale(model.body, 1 + 0.2F * s, 1, 1 + 0.35F * s);
				scale(model.head, 0.85F, 0.85F, 0.85F);
				model.rightArm.x -= 1.5F * s;
				model.leftArm.x += 1.5F * s;
			}
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!korblox || !head.on() || instead.index() == 0 || !Body.isVisible(client)) {
			return;
		}
		float time = AnimationManager.time();
		place.set(Body.head(canvas, client.player, partialTick)).translate(0, 0.24F + 0.02F * Mth.sin(time * 2), 0);
		canvas.endModel();
		int tint = color.argb();
		switch (instead.index()) {
			case 1 -> canvas.draw(Model3d.FIRE, place.translate(0, 0.06F, 0).scale(0.27F), tint, time, 1, false);
			case 2 -> canvas.draw(Model3d.GHOST, place.scale(0.30F), tint, time, 1, false);
			case 3 -> {
				canvas.draw(Model3d.PLANET, place.rotateZ(0.3F).scale(0.40F), tint, time, 1, false);
				canvas.draw(Model3d.PLANET_RING, place, tint, time, 1, false);
			}
			default -> canvas.draw(Model3d.CRYSTAL, place.rotateY(time * 1.2F).scale(0.30F), tint, time, 1, false);
		}
		Vec3 eye = client.player.getEyePosition(partialTick);
		canvas.glow(eye.x, eye.y, eye.z, 0.75F, Colors.fade(tint, 0.35F));
	}

	private static void scale(ModelPart part, float x, float y, float z) {
		part.xScale *= x;
		part.yScale *= y;
		part.zScale *= z;
	}

	/** Around the feet, which are 24 units below the neck. */
	private static void whole(PlayerModel model, float x, float y, float z) {
		scale(model.root(), x, y, z);
		model.root().y += 24 * (1 - y);
	}
}
