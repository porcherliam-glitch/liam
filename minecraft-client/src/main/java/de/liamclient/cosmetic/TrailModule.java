package de.liamclient.cosmetic;

import java.util.ArrayDeque;
import java.util.Iterator;

import de.liamclient.gui.Theme;
import de.liamclient.module.Category;
import de.liamclient.module.Module;
import de.liamclient.module.WorldOverlay;
import de.liamclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

public final class TrailModule extends Module implements WorldOverlay {
	private final NumberSetting length = number("length", "Länge (Ticks)", 25, 10, 80, 5);
	private final ArrayDeque<Vec3> points = new ArrayDeque<>();

	public TrailModule() {
		super("trail", "Player Trail", Category.COSMETIC, "Eine leuchtende Spur hinter dir.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		points.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		points.addLast(client.player.position().add(0, 0.1, 0));
		while (points.size() > length.asInt()) {
			points.removeFirst();
		}
	}

	@Override
	public void renderWorld(Minecraft client, float partialTick) {
		Iterator<Vec3> iterator = points.iterator();
		if (!iterator.hasNext()) {
			return;
		}
		Vec3 previous = iterator.next();
		int index = 1;
		while (iterator.hasNext()) {
			Vec3 point = iterator.next();
			// Skip teleports.
			if (point.distanceToSqr(previous) < 16 && point.distanceToSqr(previous) > 1.0E-4) {
				Gizmos.line(previous, point, Theme.fade(Theme.accent(), (float) index / points.size()), 4.0F);
			}
			previous = point;
			index++;
		}
	}
}
