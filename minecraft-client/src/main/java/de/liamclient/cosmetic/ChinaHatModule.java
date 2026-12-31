package de.liamclient.cosmetic;

import de.liamclient.gui.Theme;
import de.liamclient.module.Category;
import de.liamclient.module.Module;
import de.liamclient.module.WorldOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

public final class ChinaHatModule extends Module implements WorldOverlay {
	private static final int SEGMENTS = 32;

	public ChinaHatModule() {
		super("china_hat", "China Hat", Category.COSMETIC, "Ein Kegelhut über deinem Kopf (in der Außenansicht).");
	}

	@Override
	public void renderWorld(Minecraft client, float partialTick) {
		if (!client.gameRenderer.getMainCamera().isDetached()) {
			return;
		}
		Vec3 head = client.player.getPosition(partialTick).add(0, client.player.getBbHeight() + 0.02, 0);
		Vec3 tip = head.add(0, 0.3, 0);
		int color = Theme.accent();
		Vec3 previous = head.add(0.55, 0, 0);
		for (int i = 1; i <= SEGMENTS; i++) {
			double angle = 2 * Math.PI * i / SEGMENTS;
			Vec3 point = head.add(Math.cos(angle) * 0.55, 0, Math.sin(angle) * 0.55);
			Gizmos.line(previous, point, color, 2.5F);
			Gizmos.line(point, tip, Theme.fade(color, 0.6F), 1.5F);
			previous = point;
		}
	}
}
