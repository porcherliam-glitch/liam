package de.novaclient.fx;

import java.util.List;

import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Signs that several modules share, so that they look the same everywhere. */
public final class Marks {
	private Marks() {
	}

	/** A place where somebody stood or will stand: corners of a box, a soft body of light and a ring on the ground. */
	public static void figure(WorldCanvas canvas, Entity body, Vec3 at, int color, float strength) {
		if (strength <= 0.01F) {
			return;
		}
		float wide = body.getBbWidth();
		float high = body.getBbHeight();
		float time = AnimationManager.time();
		int tint = Colors.fade(color, strength);
		AABB box = body.getDimensions(body.getPose()).makeBoundingBox(at);
		canvas.box(box, Colors.fade(color, strength * 0.8F), 0.07F, 0);
		corners(canvas, box, tint, 0.26F);
		canvas.billboard(Shape.GLOW, at.x, at.y + high / 2, at.z, high * 0.62F, 0, Colors.fade(color, 0.22F * strength), 1, 0, 0, 0);
		canvas.ground(Shape.RING, at.x, at.y + 0.03, at.z, wide * 1.25F, 0, tint, 1, 0.84F + 0.05F * Mth.sin(time * 3), 0.05F, 0);
		canvas.ground(Shape.GLOW, at.x, at.y + 0.025, at.z, wide * 1.5F, 0, Colors.fade(color, 0.35F * strength), 1, 0, 0, 0);
	}

	/** Only the corners of a box. @param share how much of every edge is drawn */
	public static void corners(WorldCanvas canvas, AABB box, int color, float share) {
		double[] x = {box.minX, box.maxX};
		double[] y = {box.minY, box.maxY};
		double[] z = {box.minZ, box.maxZ};
		for (int i = 0; i < 8; i++) {
			Vec3 from = new Vec3(x[i & 1], y[i >> 1 & 1], z[i >> 2 & 1]);
			for (int axis = 0; axis < 3; axis++) {
				int j = i ^ 1 << axis;
				Vec3 to = from.lerp(new Vec3(x[j & 1], y[j >> 1 & 1], z[j >> 2 & 1]), share);
				canvas.ribbon(from, to, 0.024F, 0.024F, color, Colors.fade(color, 0.6F), 0.6F);
			}
		}
	}

	/** A way with light that runs along it. @param lift height above the points */
	public static void path(WorldCanvas canvas, List<Vec3> points, double lift, float width, int color, float strength) {
		if (points.size() < 2 || strength <= 0.01F) {
			return;
		}
		float run = AnimationManager.time() * 0.9F % 1 * points.size();
		for (int i = 1; i < points.size(); i++) {
			float near = Math.max(0, 1 - Math.abs(i - run) / 2.5F);
			int tint = Colors.fade(Colors.mix(color, 0xFFFFFFFF, 0.6F * near), strength * (0.55F + 0.45F * near));
			canvas.ribbon(points.get(i - 1).add(0, lift, 0), points.get(i).add(0, lift, 0), width * (1 + near), width * (1 + near), tint, tint, 0.9F);
		}
	}

	/** Light, a wave on the ground and sparks where somebody arrives. */
	public static void arrival(Vec3 at, int color, float scale) {
		int light = Colors.mix(color, 0xFFFFFFFF, 0.55F);
		double floor = Particles.ground(at.x, at.y + 0.5, at.z);
		new Particles.Kind(Shape.SPARK).size(0.13F * scale, 0.5F).life(24).gravity(0.012F).drag(0.9F).tail(3).bounce(floor, 0.4F).color(light, color).ring(at.x, at.y + 0.15, at.z, 22, 0.3, 0.22 * scale, 0.10);
		new Particles.Kind(Shape.GLOW).size(1.3F * scale, 0).life(8).color(light, color).add(at.x, at.y + 0.9, at.z, 0, 0, 0);
	}

	/** Part of a ring around the crosshair and a short text, for everything that fills up or runs out. */
	public static void gauge(Canvas canvas, float width, float height, float share, String icon, String text, int color) {
		float x = width / 2;
		float y = height / 2 + 46;
		float wide = UiFont.SEMIBOLD.width(text, 9) + 30;
		canvas.rect(x - wide / 2, y - 9, wide, 18, 6, 0xC00B0C14);
		canvas.outline(x - wide / 2, y - 9, wide, 18, 6, canvas.hairline(), Colors.fade(color, 0.7F));
		canvas.icon(icon, x - wide / 2 + 11, y, 10, color);
		canvas.textCentered(UiFont.SEMIBOLD, 9, text, x - wide / 2 + 20, y, 0xFFFFFFFF);
		canvas.arc(x, height / 2, 24, 2.2F, 0.30F, 0.40F, 0x30FFFFFF, 0x30FFFFFF);
		if (share > 0.01F) {
			canvas.arc(x, height / 2, 24, 2.2F, 0.30F, 0.40F * Math.min(1, share), color, Colors.mix(color, 0xFFFFFFFF, 0.35F));
		}
	}

	/** An arrow around the crosshair that shows the way to a place that is not in the picture. */
	public static void pointer(Canvas canvas, Minecraft client, float width, float height, Vec3 to, String text, int color, int row) {
		Camera camera = client.gameRenderer.getMainCamera();
		Vec3 way = to.subtract(camera.position());
		float turn = (float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(way.z, way.x)) - 90 - camera.yRot());
		double up = Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())) + camera.xRot();
		if (Math.abs(turn) < 28 && Math.abs(up) < 22) {
			return; // It can be seen anyway
		}
		double angle = Math.toRadians(turn);
		float radius = 92 + row * 20;
		float x = width / 2 + (float) Math.sin(angle) * radius;
		float y = height / 2 - (float) Math.cos(angle) * radius * 0.72F;
		canvas.circle(x, y, 9, 0xC80B0C14);
		canvas.arrow(x, y, 9, (float) angle, color);
		float wide = UiFont.SEMIBOLD.width(text, 8.5F) + 10;
		canvas.rect(x - wide / 2, y + 12, wide, 13, 4, 0xB80B0C14);
		canvas.textMiddle(UiFont.SEMIBOLD, 8.5F, text, x, y + 18.5F, 0xFFFFFFFF);
	}
}
