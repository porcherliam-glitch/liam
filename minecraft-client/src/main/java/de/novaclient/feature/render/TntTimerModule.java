package de.novaclient.feature.render;

import java.util.Locale;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.phys.Vec3;

public final class TntTimerModule extends Module implements WorldEffect {
	private final BoolSetting circle = bool("circle", "Reichweite zeigen", true);

	public TntTimerModule() {
		super("tnt_timer", "TNT Timer", Category.RENDER, "Zeigt, wann gezündetes TNT explodiert und wie weit es reicht.");
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof PrimedTnt tnt)) {
				continue;
			}
			float seconds = Math.max(0, tnt.getFuse() - partialTick) / 20;
			int color = Colors.mix(ThemeManager.ERROR, ThemeManager.SUCCESS, Mth.clamp(seconds / 4, 0, 1));
			Vec3 at = tnt.getPosition(partialTick);
			canvas.throughWalls(true);
			canvas.label(at.add(0, 1.55, 0), String.format(Locale.ROOT, "%.1f s", seconds), null, color);
			canvas.throughWalls(false);
			if (circle.on()) {
				float pulse = 1 - seconds * 2 % 1;
				canvas.ground(Shape.RING, at.x, at.y + 0.04, at.z, 8 / 0.9F, 0, Colors.fade(color, 0.55F), 1, 0.9F, 0.008F, 0);
				canvas.ground(Shape.SHOCKWAVE, at.x, at.y + 0.04, at.z, 8 / 0.9F, 0, Colors.fade(color, 0.5F * (1 - pulse)), 1, 0.9F * pulse, 0, 0);
			}
		}
	}
}
