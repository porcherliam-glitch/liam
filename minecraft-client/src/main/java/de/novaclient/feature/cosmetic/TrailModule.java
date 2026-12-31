package de.novaclient.feature.cosmetic;

import java.util.ArrayDeque;
import java.util.Iterator;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.module.WorldOverlay;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

public final class TrailModule extends Module implements WorldOverlay {
	private final NumberSetting length = number("length", "Länge (Ticks)", 25, 10, 80, 5);
	private final NumberSetting thickness = number("thickness", "Dicke", 4, 1, 10, 1);
	private final ThemedColor color = themedColor();
	private final ArrayDeque<Vec3> points = new ArrayDeque<>();

	public TrailModule() {
		super("trail", "Player Trail", Category.COSMETICS, "Eine leuchtende Spur hinter dir.");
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
				Gizmos.line(previous, point, Colors.fade(color.argb(), (float) index / points.size()), thickness.asFloat());
			}
			previous = point;
			index++;
		}
	}
}
