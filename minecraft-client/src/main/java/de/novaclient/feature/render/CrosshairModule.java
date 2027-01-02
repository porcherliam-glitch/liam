package de.novaclient.feature.render;

import com.mojang.blaze3d.platform.Window;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

/** An own crosshair: many forms, light, a ring for the attack and a mark for every hit. */
public final class CrosshairModule extends Module {
	private final ModeSetting style = mode("style", "Form", "Kreuz", "T-Form", "Punkt", "Kreis", "Kreuz und Kreis", "Ecken", "Schräges Kreuz", "Pfeile", "Raute", "Klammern", "Dreiteiliger Kreis");
	private final NumberSetting length = number("length", "Länge", 8, 1, 40, 1);
	private final NumberSetting gap = number("gap", "Abstand", 4, 0, 30, 1);
	private final NumberSetting thickness = number("thickness", "Dicke", 2, 1, 10, 0.5);
	private final BoolSetting dot = bool("dot", "Punkt in der Mitte", false);
	private final BoolSetting outline = bool("outline", "Dunkler Rand", true);
	private final BoolSetting round = bool("round", "Runde Enden", true);
	private final NumberSetting glow = number("glow", "Leuchten (%)", 35, 0, 150, 5);
	private final NumberSetting opacity = number("opacity", "Deckkraft (%)", 100, 10, 100, 5);
	private final BoolSetting turning = bool("turning", "Dreht sich langsam", false);
	private final BoolSetting moving = bool("moving", "Öffnet sich beim Laufen und Schlagen", false);
	private final BoolSetting charge = bool("charge", "Ring, bis der Schlag geladen ist", true);
	private final BoolSetting hitMark = bool("hit_mark", "Zeichen bei Treffern", true);
	private final BoolSetting enemy = bool("enemy", "Andere Farbe auf Gegnern", true);
	private final ColorSetting enemyColor = color("enemy_color", "Farbe auf Gegnern", 0xFFFF4D64, false);
	private final BoolSetting outside = bool("outside", "Auch in der Außenansicht", false);
	private final ThemedColor themed = themedColor();
	private final Canvas canvas = new Canvas();
	private final Anim ready = new Anim(1);
	private float spread;
	private float heat;
	private float mark;
	private boolean strong;

	public CrosshairModule() {
		super("crosshair", "CustomCrosshair", Category.RENDER, "Ersetzt das normale Fadenkreuz: elf Formen, Leuchten, Ladering und Treffer-Zeichen.");
		enemyColor.showIf(enemy::on);
	}

	/** Called for every hit of yours. */
	public void onHit(boolean critical) {
		mark = 1;
		strong = critical;
	}

	public void draw(GuiGraphics graphics, Minecraft client) {
		if (!client.options.getCameraType().isFirstPerson() && !outside.on()) {
			return;
		}
		float delta = AnimationManager.delta();
		float smooth = 1 - (float) Math.exp(-delta * 16);
		double speed = client.player.getDeltaMovement().horizontalDistance() * 40;
		float loaded = client.player.getAttackStrengthScale(client.getDeltaTracker().getGameTimeDeltaPartialTick(false));
		float wanted = moving.on() ? (float) Math.min(10, speed) + (1 - loaded) * 6 : 0;
		spread += (wanted - spread) * smooth;
		boolean aimed = enemy.on() && client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity;
		heat += ((aimed ? 1 : 0) - heat) * smooth;
		mark = Math.max(0, mark - delta * 3.6F);
		int color = Colors.fade(Colors.mix(themed.argb(), enemyColor.argb(), heat), opacity.asFloat() / 100);

		// Real pixels instead of the large ones of the menus; on very large screens twice as many
		Window window = client.getWindow();
		canvas.begin(graphics, Math.max(1, Math.round(window.getHeight() / 1080F)));
		canvas.translate(window.getWidth() / 2F / canvas.pixelsPerUnit(), window.getHeight() / 2F / canvas.pixelsPerUnit());
		float t = thickness.asFloat();
		float g = gap.asFloat() + spread + t / 2;
		float l = length.asFloat();
		float turn = turning.on() ? AnimationManager.time() * 0.8F : 0;
		int shape = style.index();
		for (int pass = glow.get() > 0 ? 0 : 1; pass < 3; pass++) {
			if (pass == 1 && !outline.on()) {
				continue;
			}
			// Light, dark edge, color
			float wide = pass == 1 ? t + 2 : t;
			float blur = pass == 0 ? 6 : 0;
			int paint = pass == 0 ? Colors.fade(color, glow.asFloat() / 100) : pass == 1 ? Colors.fade(0xFF000000, 0.62F * opacity.asFloat() / 100) : color;
			if (shape == 0 || shape == 1 || shape == 4 || shape == 6) {
				float start = turn + (shape == 6 ? Mth.PI / 4 : 0);
				for (int arm = 0; arm < 4; arm++) {
					if (shape == 1 && arm == 0) {
						continue;
					}
					float angle = start + arm * Mth.HALF_PI;
					stroke(angle, g, g + l, wide, blur, paint);
				}
			}
			if (shape == 3 || shape == 4) {
				float radius = shape == 4 ? g + l / 2 : g + l;
				ring(radius, wide, blur, 0, 1, paint);
			}
			if (shape == 10) {
				for (int part = 0; part < 3; part++) {
					ring(g + l, wide, blur, turn / Mth.TWO_PI + part / 3F + 0.04F, 0.25F, paint);
				}
			}
			if (shape == 5 || shape == 9) {
				float edge = g + l * 0.6F + 2;
				float arm = Math.max(3, l * (shape == 9 ? 0.35F : 0.55F));
				for (int sx = -1; sx <= 1; sx += 2) {
					for (int sy = -1; sy <= 1; sy += 2) {
						line(sx * edge, sy * edge, sx * (edge - arm), sy * edge, wide, blur, paint);
						line(sx * edge, sy * edge, sx * edge, sy * (edge - arm), wide, blur, paint);
					}
					if (shape == 9) {
						line(sx * edge, -edge, sx * edge, edge, wide, blur, paint);
					}
				}
			}
			if (shape == 7) {
				for (int arm = 0; arm < 4; arm++) {
					float angle = turn + arm * Mth.HALF_PI;
					float tip = g;
					float back = g + l * 0.75F;
					float side = l * 0.5F / Math.max(1, back);
					line(Mth.sin(angle) * tip, -Mth.cos(angle) * tip, Mth.sin(angle - side) * back, -Mth.cos(angle - side) * back, wide, blur, paint);
					line(Mth.sin(angle) * tip, -Mth.cos(angle) * tip, Mth.sin(angle + side) * back, -Mth.cos(angle + side) * back, wide, blur, paint);
				}
			}
			if (shape == 8) {
				float far = g + l * 0.6F;
				for (int side = 0; side < 4; side++) {
					float a = turn + side * Mth.HALF_PI;
					float b = a + Mth.HALF_PI;
					line(Mth.sin(a) * far, -Mth.cos(a) * far, Mth.sin(b) * far, -Mth.cos(b) * far, wide, blur, paint);
				}
			}
			if (dot.on() || shape == 2) {
				float size = shape == 2 ? Math.max(1.5F, l / 4) : Math.max(1, t * 0.6F);
				if (pass == 0) {
					canvas.shadow(-size, -size, size * 2, size * 2, size, 6, paint);
				} else {
					canvas.circle(0, 0, size + (pass == 1 ? 1 : 0), paint);
				}
			}
		}
		if (charge.on()) {
			float shown = ready.to(loaded >= 1 ? 0 : 1, Anim.NORMAL);
			if (shown > 0.01F) {
				float radius = Math.max(14, g + l + 7);
				canvas.arc(0, 0, radius, 2.4F, 0, 1, Colors.fade(0xFF000000, 0.30F * shown), Colors.fade(0xFF000000, 0.30F * shown));
				canvas.arc(0, 0, radius, 2.4F, 0, loaded, Colors.fade(color, shown), Colors.fade(Colors.mix(color, 0xFFFFFFFF, 0.5F), shown));
			}
		}
		if (hitMark.on() && mark > 0) {
			float out = 1 - (1 - mark) * (1 - mark);
			float near = 6 + (1 - out) * 7;
			int paint = Colors.fade(strong ? 0xFFFFC857 : 0xFFFFFFFF, Math.min(1, mark * 1.6F));
			for (int i = 0; i < 4; i++) {
				float angle = Mth.PI / 4 + i * Mth.HALF_PI;
				stroke(angle, near, near + 6 + (strong ? 3 : 0), 4, 5, Colors.fade(paint, 0.5F));
				stroke(angle, near, near + 6 + (strong ? 3 : 0), 2, 0, paint);
			}
		}
		canvas.end();
	}

	/** @param angle 0 points up, clockwise */
	private void stroke(float angle, float from, float to, float wide, float blur, int color) {
		float sin = Mth.sin(angle);
		float cos = Mth.cos(angle);
		line(sin * from, -cos * from, sin * to, -cos * to, wide, blur, color);
	}

	private void line(float fromX, float fromY, float toX, float toY, float wide, float blur, int color) {
		if (!round.on() && blur == 0 && (Math.abs(fromX - toX) < 0.01F || Math.abs(fromY - toY) < 0.01F)) {
			// Straight lines with square ends lie exactly on the pixels.
			float left = Math.min(fromX, toX) - (Math.abs(fromX - toX) < 0.01F ? wide / 2 : 0);
			float top = Math.min(fromY, toY) - (Math.abs(fromY - toY) < 0.01F ? wide / 2 : 0);
			canvas.rect(left, top, Math.max(wide, Math.abs(fromX - toX)), Math.max(wide, Math.abs(fromY - toY)), 0, color);
			return;
		}
		canvas.line(fromX, fromY, toX, toY, wide, blur, color);
	}

	private void ring(float radius, float wide, float blur, float from, float share, int color) {
		if (blur > 0) {
			canvas.arc(0, 0, radius + wide * 1.5F, wide * 3, from, share, Colors.fade(color, 0.35F), Colors.fade(color, 0.35F));
		} else {
			canvas.arc(0, 0, radius + wide / 2, wide, from, share, color, color);
		}
	}
}
