package de.novaclient.feature.render;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class TracersModule extends Module implements WorldEffect {
	private final BoolSetting monsters = bool("monsters", "Auch Monster", false);
	private final BoolSetting animals = bool("animals", "Auch Tiere", false);
	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 128, 8, 256, 8);
	private final BoolSetting fade = bool("fade", "Weit entfernte blasser", true);
	private final BoolSetting body = bool("body", "Leuchtpunkt am Ziel", true);
	private final NumberSetting thickness = number("thickness", "Dicke", 1.5, 0.5, 5, 0.5);
	private final ColorSetting playerColor = color("player_color", "Farbe Spieler", 0xFFFF3355, true);
	private final ColorSetting friendColor = color("friend_color", "Farbe Freunde", 0xFF55FF55, true);
	private final ColorSetting monsterColor = color("monster_color", "Farbe Monster", 0xFFFF8833, true);

	public TracersModule() {
		super("tracers", "Tracers", Category.RENDER, "Leuchtende Linien vom Fadenkreuz zu anderen Spielern.");
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof Player player && Targets.isFriend(player)) {
				line(canvas, entity, partialTick, friendColor.argb());
			} else if (Targets.matches(entity, true, monsters.on(), animals.on())) {
				line(canvas, entity, partialTick, (entity instanceof Player ? playerColor : monsterColor).argb());
			}
		}
	}

	private void line(WorldCanvas canvas, Entity entity, float partialTick, int color) {
		Vec3 end = entity.getPosition(partialTick).add(0, entity.getBbHeight() / 2, 0);
		double away = canvas.distance(end.x, end.y, end.z);
		if (away > range.get()) {
			return;
		}
		color = fade.on() ? Colors.fade(color, (float) (1 - 0.75 * away / range.get())) : color;
		canvas.tracer(end, thickness.asFloat(), color);
		if (body.on()) {
			float size = (float) Math.max(0.10, canvas.distance(end.x, end.y, end.z) * 0.010);
			canvas.glow(end.x, end.y, end.z, size * 3, Colors.fade(color, 0.6F));
			canvas.billboard(Shape.SOLID, end.x, end.y, end.z, size * 0.45F, (float) Math.PI / 4, 0xFFFFFFFF, 0.3F, 0, 0, 0);
		}
	}
}
