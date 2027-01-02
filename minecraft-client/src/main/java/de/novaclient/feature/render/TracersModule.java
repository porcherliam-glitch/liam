package de.novaclient.feature.render;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class TracersModule extends Module implements WorldEffect {
	private final BoolSetting monsters = bool("monsters", "Auch Monster", false);
	private final BoolSetting animals = bool("animals", "Auch Tiere", false);
	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 128, 8, 256, 8);
	private final ModeSetting from = mode("from", "Linien beginnen", "Am Fadenkreuz", "Unten am Bildschirm", "An deinen Füßen");
	private final ModeSetting to = mode("to", "Linien enden", "Am Körper", "An den Füßen", "Am Kopf");
	private final ModeSetting paint = mode("paint", "Farbe nach", "Art", "Entfernung", "Leben");
	private final BoolSetting upright = bool("upright", "Strich durch den ganzen Körper", false);
	private final BoolSetting fade = bool("fade", "Weit entfernte blasser", true);
	private final BoolSetting body = bool("body", "Leuchtpunkt am Ziel", true);
	private final NumberSetting thickness = number("thickness", "Dicke", 1.5, 0.5, 5, 0.5);
	private final ColorSetting playerColor = color("player_color", "Farbe Spieler", 0xFFFF3355, true);
	private final ColorSetting friendColor = color("friend_color", "Farbe Freunde", 0xFF55FF55, true);
	private final ColorSetting monsterColor = color("monster_color", "Farbe Monster", 0xFFFF8833, true);

	public TracersModule() {
		super("tracers", "Tracers", Category.RENDER, "Leuchtende Linien zu anderen Spielern, auf Wunsch nach Leben oder Entfernung gefärbt.");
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
		Vec3 feet = entity.getPosition(partialTick);
		Vec3 end = feet.add(0, entity.getBbHeight() * (to.index() == 0 ? 0.5 : to.index() == 1 ? 0.02 : 0.92), 0);
		if (paint.index() == 1) {
			float near = Mth.clamp((float) canvas.distance(end.x, end.y, end.z) / 48, 0, 1);
			color = near < 0.5F ? Colors.mix(0xFFFF3B4E, 0xFFFFC857, near * 2) : Colors.mix(0xFFFFC857, 0xFF57D9FF, near * 2 - 1);
		} else if (paint.index() == 2 && entity instanceof LivingEntity living) {
			color = Colors.mix(0xFFFF2828, 0xFF4DFF88, Mth.clamp(living.getHealth() / Math.max(1, living.getMaxHealth()), 0, 1));
		}
		double away = canvas.distance(end.x, end.y, end.z);
		if (away > range.get()) {
			return;
		}
		color = fade.on() ? Colors.fade(color, (float) (1 - 0.75 * away / range.get())) : color;
		if (from.index() == 2) {
			Vec3 own = Minecraft.getInstance().player.getPosition(partialTick).add(0, 0.05, 0);
			float start = Math.max(0.012F, canvas.pixels(own, thickness.asFloat()));
			float last = canvas.pixels(end, thickness.asFloat());
			canvas.ribbon(own, end, start * 3, last * 3, 0, Colors.fade(color, 0.3F), 1);
			canvas.ribbon(own, end, start, last, Colors.fade(color, 0.3F), color, 0.6F);
		} else {
			canvas.tracer(end, thickness.asFloat(), color, from.index() == 1 ? 0.62F : 0);
		}
		if (upright.on()) {
			float wide = canvas.pixels(feet, thickness.asFloat());
			canvas.ribbon(feet, feet.add(0, entity.getBbHeight(), 0), wide, wide, color, Colors.mix(color, 0xFFFFFFFF, 0.4F), 0.6F);
		}
		if (body.on()) {
			float size = (float) Math.max(0.10, canvas.distance(end.x, end.y, end.z) * 0.010);
			canvas.glow(end.x, end.y, end.z, size * 3, Colors.fade(color, 0.6F));
			canvas.billboard(Shape.SOLID, end.x, end.y, end.z, size * 0.45F, (float) Math.PI / 4, 0xFFFFFFFF, 0.3F, 0, 0, 0);
		}
	}
}
