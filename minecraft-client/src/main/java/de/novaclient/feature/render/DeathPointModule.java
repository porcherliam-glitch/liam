package de.novaclient.feature.render;

import de.novaclient.fx.Model3d;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Shows where you died, so you can find your things. */
public final class DeathPointModule extends Module implements WorldEffect {
	private final ColorSetting color = color("color", "Farbe", 0xFFFF4444, false);
	private final BoolSetting beam = bool("beam", "Lichtstrahl", true);
	private final BoolSetting ghost = bool("ghost", "Kleiner Geist", true);
	private final BoolSetting rune = bool("rune", "Kreis am Boden", true);
	private final BoolSetting timer = bool("timer", "Zeit, bis deine Items verschwinden (5 Minuten)", true);
	private final BoolSetting arrow = bool("arrow", "Linie dorthin", false);
	private final BoolSetting message = bool("message", "Koordinaten in den Chat schreiben (nur für dich)", true);
	private final Matrix4f place = new Matrix4f();
	private Vec3 point;
	private long died;
	private boolean warned;
	private boolean told;
	private ResourceKey<Level> dimension;

	public DeathPointModule() {
		super("death_point", "Todespunkt", Category.RENDER, "Markiert, wo du gestorben bist, und zählt, wie lange deine Items noch liegen.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.player.isDeadOrDying()) {
			if (message.on() && !told) {
				told = true;
				Vec3 at = client.player.position();
				client.gui.getChat().addMessage(Component.literal("Gestorben bei " + Mth.floor(at.x) + " " + Mth.floor(at.y) + " " + Mth.floor(at.z)));
			}
			point = client.player.position();
			died = System.currentTimeMillis();
			warned = false;
			dimension = client.level.dimension();
		} else if (client.player.isAlive() && told) {
			told = false;
		} else if (point != null && client.level.dimension() == dimension && client.player.position().distanceTo(point) < 2) {
			point = null;
			Toasts.success(name(), "Du bist wieder bei deinen Sachen");
		}
		if (point != null && timer.on() && !warned && left() < 60 && left() > 0) {
			warned = true;
			Toasts.error(name(), "Noch eine Minute, dann sind deine Items weg");
		}
	}

	/** Seconds until things on the ground vanish. */
	private long left() {
		return 300 - (System.currentTimeMillis() - died) / 1000;
	}

	/** For the test. */
	public boolean hasPoint() {
		return point != null;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (point == null || client.level.dimension() != dimension || client.player.isDeadOrDying()) {
			return;
		}
		float time = AnimationManager.time();
		int tint = color.argb();
		double away = canvas.distance(point.x, point.y, point.z);
		canvas.throughWalls(true);
		if (beam.on()) {
			canvas.beam(point.x, point.y, point.z, (float) Math.max(0.4, away * 0.01), 120, Colors.fade(tint, 0.65F), time * 0.3F);
		}
		String rest = !timer.on() ? "" : left() > 0 ? "  ·  Items noch " + left() / 60 + ":" + String.format("%02d", left() % 60) : "  ·  Items sind weg";
		canvas.label(point.add(0, 2.5, 0), "Hier bist du gestorben", Math.round(client.player.position().distanceTo(point)) + " m" + rest, left() < 60 && timer.on() ? Colors.mix(tint, 0xFFFFC857, 0.5F + 0.5F * Mth.sin(time * 6)) : tint);
		if (arrow.on() && away > 6) {
			canvas.tracer(point.add(0, 1, 0), 2, Colors.fade(tint, 0.7F));
		}
		canvas.throughWalls(false);
		if (rune.on()) {
			canvas.ground(Shape.RUNE, point.x, point.y + 0.04, point.z, 1.5F, 0, tint, 1, 0, 0, time * 0.5F);
		}
		float pulse = time * 0.6F % 1;
		canvas.ground(Shape.SHOCKWAVE, point.x, point.y + 0.05, point.z, 2.6F, 0, Colors.fade(tint, 1 - pulse), 1, pulse * 0.9F, 0, 0);
		if (!ghost.on()) {
			return;
		}
		// A little ghost waits there.
		double y = point.y + 1.1 + 0.08 * Mth.sin(time * 2);
		canvas.faceCamera(canvas.place(place, point.x, y, point.z), point.x, point.z).scale(0.42F);
		canvas.draw(Model3d.GHOST, place, tint, time, 1, false);
	}
}
