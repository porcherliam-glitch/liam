package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.module.WorldOverlay;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

public final class JumpCirclesModule extends Module implements WorldOverlay {
	private static final int LIFETIME = 16;

	private static final class Circle {
		private final Vec3 center;
		private int age;

		private Circle(Vec3 center) {
			this.center = center;
		}
	}

	private final ThemedColor color = themedColor();
	private final NumberSetting size = number("size", "Größe", 1.5, 0.5, 4, 0.1);
	private final List<Circle> circles = new ArrayList<>();
	private boolean wasOnGround = true;

	public JumpCirclesModule() {
		super("jump_circles", "Jump Circles", Category.COSMETICS, "Ringe am Boden, wenn du springst.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		circles.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		circles.removeIf(circle -> ++circle.age > LIFETIME);
		boolean onGround = client.player.onGround();
		if (wasOnGround && !onGround && client.player.getDeltaMovement().y > 0) {
			circles.add(new Circle(new Vec3(client.player.getX(), client.player.yo + 0.05, client.player.getZ())));
		}
		wasOnGround = onGround;
	}

	@Override
	public void renderWorld(Minecraft client, float partialTick) {
		for (Circle circle : circles) {
			float progress = (circle.age + partialTick) / (LIFETIME + 1);
			Gizmos.circle(circle.center, (0.2F + progress * 0.8F) * size.asFloat(), GizmoStyle.stroke(Colors.fade(color.argb(), 1 - progress), 3.0F));
		}
	}
}
