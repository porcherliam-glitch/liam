package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.WorldOverlay;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Targets;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

public final class TracersModule extends Module implements WorldOverlay {
	private final BoolSetting monsters = bool("monsters", "Auch Monster", false);
	private final NumberSetting thickness = number("thickness", "Dicke", 1.5, 0.5, 5, 0.5);
	private final ColorSetting playerColor = color("player_color", "Farbe Spieler", 0xFFFF3355, true);
	private final ColorSetting friendColor = color("friend_color", "Farbe Freunde", 0xFF55FF55, true);
	private final ColorSetting monsterColor = color("monster_color", "Farbe Monster", 0xFFFF8833, true);

	public TracersModule() {
		super("tracers", "Tracers", Category.RENDER, "Linien vom Fadenkreuz zu anderen Spielern.");
	}

	@Override
	public void renderWorld(Minecraft client, float partialTick) {
		Camera camera = client.gameRenderer.getMainCamera();
		Vector3fc forward = camera.forwardVector();
		Vec3 start = camera.position().add(forward.x(), forward.y(), forward.z());
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof Player player && Targets.isFriend(player)) {
				line(start, entity, partialTick, friendColor.argb());
			} else if (Targets.matches(entity, true, monsters.on(), false)) {
				line(start, entity, partialTick, (entity instanceof Player ? playerColor : monsterColor).argb());
			}
		}
	}

	private void line(Vec3 start, Entity entity, float partialTick, int color) {
		Vec3 end = entity.getPosition(partialTick).add(0, entity.getBbHeight() / 2, 0);
		Gizmos.line(start, end, color, thickness.asFloat()).setAlwaysOnTop();
	}
}
