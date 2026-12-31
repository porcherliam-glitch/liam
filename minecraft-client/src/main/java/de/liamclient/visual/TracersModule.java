package de.liamclient.visual;

import de.liamclient.module.Category;
import de.liamclient.module.Module;
import de.liamclient.module.WorldOverlay;
import de.liamclient.setting.BoolSetting;
import de.liamclient.util.Targets;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

public final class TracersModule extends Module implements WorldOverlay {
	private final BoolSetting monsters = bool("monsters", "Auch Monster", false);

	public TracersModule() {
		super("tracers", "Tracers", Category.VISUAL, "Linien vom Fadenkreuz zu anderen Spielern.");
	}

	@Override
	public void renderWorld(Minecraft client, float partialTick) {
		Camera camera = client.gameRenderer.getMainCamera();
		Vector3fc forward = camera.forwardVector();
		Vec3 start = camera.position().add(forward.x(), forward.y(), forward.z());
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof Player player && Targets.isFriend(player)) {
				line(start, entity, partialTick, 0xFF55FF55);
			} else if (Targets.matches(entity, true, monsters.on(), false)) {
				line(start, entity, partialTick, entity instanceof Player ? 0xFFFF3355 : 0xFFFF8833);
			}
		}
	}

	private static void line(Vec3 start, Entity entity, float partialTick, int color) {
		Vec3 end = entity.getPosition(partialTick).add(0, entity.getBbHeight() / 2, 0);
		Gizmos.line(start, end, color, 1.5F).setAlwaysOnTop();
	}
}
