package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.WorldOverlay;
import de.novaclient.setting.ColorSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shows where you died, so you can find your things. */
public final class DeathPointModule extends Module implements WorldOverlay {
	private final ColorSetting color = color("color", "Farbe", 0xFFFF4444, false);
	private Vec3 point;
	private ResourceKey<Level> dimension;

	public DeathPointModule() {
		super("death_point", "Todespunkt", Category.RENDER, "Markiert, wo du gestorben bist.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.player.isDeadOrDying()) {
			point = client.player.position();
			dimension = client.level.dimension();
		} else if (point != null && client.level.dimension() == dimension && client.player.position().distanceTo(point) < 2) {
			point = null;
		}
	}

	@Override
	public void renderWorld(Minecraft client, float partialTick) {
		if (point == null || client.level.dimension() != dimension || client.player.isDeadOrDying()) {
			return;
		}
		Gizmos.cuboid(new AABB(point.x - 0.3, point.y, point.z - 0.3, point.x + 0.3, point.y + 1.8, point.z + 0.3),
				GizmoStyle.stroke(color.argb(), 2.5F)).setAlwaysOnTop();
		Gizmos.line(point.add(0, 1.8, 0), point.add(0, 40, 0), color.argb(), 3.0F).setAlwaysOnTop();
		String label = "Gestorben (" + Math.round(client.player.position().distanceTo(point)) + " m)";
		Gizmos.billboardText(label, point.add(0, 2.4, 0), TextGizmo.Style.forColorAndCentered(color.argb()).withScale(0.6F)).setAlwaysOnTop();
	}
}
