package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class JumpCirclesModule extends Module implements WorldEffect {
	private static final class Circle {
		private final Vec3 center;
		private int age;

		private Circle(Vec3 center) {
			this.center = center;
		}
	}

	private final ModeSetting type = mode("type", "Art", "Magiekreis", "Ring", "Welle");
	private final ThemedColor color = themedColor();
	private final NumberSetting size = number("size", "Größe", 1.5, 0.5, 4, 0.1);
	private final NumberSetting duration = number("duration", "Dauer (Ticks)", 24, 10, 60, 2);
	private final List<Circle> circles = new ArrayList<>();
	private boolean wasOnGround = true;

	public JumpCirclesModule() {
		super("jump_circles", "Jump Circles", Category.COSMETICS, "Leuchtende Kreise am Boden, wenn du springst.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		circles.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		circles.removeIf(circle -> ++circle.age >= duration.asInt());
		boolean onGround = client.player.onGround();
		if (wasOnGround && !onGround && client.player.getDeltaMovement().y > 0) {
			circles.add(new Circle(new Vec3(client.player.getX(), client.player.yo + 0.04, client.player.getZ())));
		}
		wasOnGround = onGround;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		int main = color.argb();
		for (Circle circle : circles) {
			float progress = (circle.age + partialTick) / duration.asFloat();
			float open = 1 - (float) Math.pow(1 - Math.min(1, progress * 1.8F), 3);
			float fade = Mth.clamp((1 - progress) * 2, 0, 1);
			Vec3 at = circle.center;
			switch (type.index()) {
				case 0 -> canvas.ground(Shape.RUNE, at.x, at.y, at.z, size.asFloat() * open, 0, Colors.fade(main, fade), 1, 0, 0, progress * 3 + (float) at.x);
				case 1 -> canvas.ground(Shape.RING, at.x, at.y, at.z, size.asFloat() * 1.15F, 0, Colors.fade(main, fade), 1, 0.15F + 0.68F * open, 0.035F, 0);
				default -> canvas.ground(Shape.SHOCKWAVE, at.x, at.y, at.z, size.asFloat() * 1.1F, 0, Colors.fade(Colors.mix(main, 0xFFFFFFFF, 0.25F), fade), 1,
						0.1F + 0.85F * open, 0, (float) at.z);
			}
		}
	}
}
