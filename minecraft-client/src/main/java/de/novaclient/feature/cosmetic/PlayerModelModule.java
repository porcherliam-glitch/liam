package de.novaclient.feature.cosmetic;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;

/** Another shape for your figure, only on your screen. */
public final class PlayerModelModule extends Module {
	private final boolean korblox;
	private final ModeSetting shape;
	private final BoolSetting head;
	private final BoolSetting leg;

	/** @param korblox no head and a bony leg */
	public PlayerModelModule(boolean korblox) {
		super(korblox ? "korblox" : "player_model", korblox ? "Headless Korblox" : "Player Model", Category.COSMETICS,
				korblox ? "Ohne Kopf und mit Knochenbein wie das berühmte Outfit." : "Großer Kopf, Mini, Riese, flach wie Papier oder muskulös.");
		this.korblox = korblox;
		shape = korblox ? null : mode("shape", "Form", "Großer Kopf", "Mini", "Riese", "Papier", "Muskeln");
		head = korblox ? bool("head", "Ohne Kopf", true) : null;
		leg = korblox ? bool("leg", "Knochenbein", true) : null;
	}

	/** Called after the game has posed the model. */
	public void pose(PlayerModel model) {
		if (!isEnabled()) {
			return;
		}
		if (korblox) {
			model.head.visible = !head.on();
			if (leg.on()) {
				scale(model.rightLeg, 0.34F, 1, 0.34F);
				model.rightPants.visible = false;
			}
			return;
		}
		switch (shape.index()) {
			case 0 -> scale(model.head, 1.75F, 1.75F, 1.75F);
			case 1 -> {
				whole(model, 0.5F, 0.5F, 0.5F);
				scale(model.head, 1.5F, 1.5F, 1.5F);
			}
			case 2 -> whole(model, 1.5F, 1.5F, 1.5F);
			case 3 -> whole(model, 1, 1, 0.12F);
			default -> {
				scale(model.rightArm, 1.5F, 1, 1.5F);
				scale(model.leftArm, 1.5F, 1, 1.5F);
				scale(model.body, 1.2F, 1, 1.35F);
				scale(model.head, 0.85F, 0.85F, 0.85F);
				model.rightArm.x -= 1.5F;
				model.leftArm.x += 1.5F;
			}
		}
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
