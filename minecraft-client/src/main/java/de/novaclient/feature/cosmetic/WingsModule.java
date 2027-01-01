package de.novaclient.feature.cosmetic;

import de.novaclient.fx.Body;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class WingsModule extends Module implements WorldEffect {
	private final ModeSetting type = mode("type", "Art", "Engel", "Drache", "Energie", "Energie-Drache");
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 180, 5);
	private final NumberSetting speed = number("speed", "Flügelschlag (%)", 100, 20, 300, 10);
	private final ThemedColor color = themedColor();
	private final Anim flying = new Anim(0);
	private final Matrix4f wing = new Matrix4f();
	private float beat;

	public WingsModule() {
		super("wings", "Flügel", Category.COSMETICS, "Engels-, Drachen- oder Energieflügel auf deinem Rücken (Außenansicht).");
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!Body.isVisible(client)) {
			return;
		}
		LocalPlayer player = client.player;
		float inAir = flying.to(!player.onGround(), 5);
		beat += AnimationManager.delta() * (2.2F + 7 * inAir) * speed.asFloat() / 100;
		// Calm breathing on the ground, strong strokes in the air
		float stroke = Mth.sin(beat) * (0.13F + 0.38F * inAir);
		float open = 0.55F - 0.25F * inAir + stroke;
		float lift = 0.10F * inAir + 0.05F * Mth.sin(beat - 0.9F) * (1 + 2 * inAir);
		boolean dragon = type.index() == 1 || type.index() == 3;
		boolean glowing = type.index() >= 2;
		float scale = (dragon ? 0.78F : 0.86F) * size.asFloat() / 100;
		float light = Body.light(client, player.getEyePosition(partialTick));
		float time = AnimationManager.time();
		int tint = color.argb();
		Matrix4f torso = Body.torso(canvas, player, partialTick);
		for (int side = -1; side <= 1; side += 2) {
			// The model spreads towards +x and is seen from +z, which is behind the player after this turn.
			wing.set(torso).translate(side * 0.07F, dragon ? 1.12F : 1.05F, -0.155F).rotateY(Mth.PI).rotateY(side * open).rotateZ(-side * lift).scale(scale);
			Model3d model = dragon ? side < 0 ? Model3d.DRAGON_WING : Model3d.DRAGON_WING_RIGHT : side < 0 ? Model3d.FEATHER_WING : Model3d.FEATHER_WING_RIGHT;
			canvas.draw(model, wing, tint, time, light, glowing);
		}
		canvas.endModel();
	}
}
