package de.novaclient.feature.cosmetic;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.module.WorldOverlay;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

public final class ChinaHatModule extends Module implements WorldOverlay {
	private static final int SEGMENTS = 32;

	private final ThemedColor themed = themedColor();
	private final NumberSetting size = number("size", "Breite", 0.55, 0.3, 1, 0.05);

	public ChinaHatModule() {
		super("china_hat", "China Hat", Category.COSMETICS, "Ein Kegelhut über deinem Kopf (in der Außenansicht).");
	}

	@Override
	public void renderWorld(Minecraft client, float partialTick) {
		if (!client.gameRenderer.getMainCamera().isDetached()) {
			return;
		}
		Vec3 head = client.player.getPosition(partialTick).add(0, client.player.getBbHeight() + 0.02, 0);
		Vec3 tip = head.add(0, 0.3, 0);
		int color = themed.argb();
		double radius = size.get();
		Vec3 previous = head.add(radius, 0, 0);
		for (int i = 1; i <= SEGMENTS; i++) {
			double angle = 2 * Math.PI * i / SEGMENTS;
			Vec3 point = head.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
			Gizmos.line(previous, point, color, 2.5F);
			Gizmos.line(point, tip, Colors.fade(color, 0.6F), 1.5F);
			previous = point;
		}
	}
}
