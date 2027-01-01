package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

public final class CrosshairModule extends Module {
	private final ModeSetting style = mode("style", "Form", "Kreuz", "T-Form", "Punkt", "Kreis", "Kreuz und Kreis", "Ecken");
	private final NumberSetting length = number("length", "Länge", 8, 1, 40, 1);
	private final NumberSetting gap = number("gap", "Abstand", 4, 0, 30, 1);
	private final NumberSetting thickness = number("thickness", "Dicke", 2, 1, 10, 1);
	private final BoolSetting dot = bool("dot", "Punkt in der Mitte", false);
	private final BoolSetting outline = bool("outline", "Dunkler Rand", true);
	private final NumberSetting opacity = number("opacity", "Deckkraft (%)", 100, 10, 100, 5);
	private final BoolSetting moving = bool("moving", "Öffnet sich beim Laufen und Schlagen", false);
	private final BoolSetting enemy = bool("enemy", "Andere Farbe auf Gegnern", true);
	private final ColorSetting enemyColor = color("enemy_color", "Farbe auf Gegnern", 0xFFFF4D64, false);
	private final BoolSetting outside = bool("outside", "Auch in der Außenansicht", false);
	private final ThemedColor themed = themedColor();
	private float spread;
	private float heat;

	public CrosshairModule() {
		super("crosshair", "CustomCrosshair", Category.RENDER, "Ersetzt das normale Fadenkreuz.");
		enemyColor.showIf(enemy::on);
	}

	public void draw(GuiGraphics graphics, Minecraft client) {
		if (!client.options.getCameraType().isFirstPerson() && !outside.on()) {
			return;
		}
		float smooth = 1 - (float) Math.exp(-AnimationManager.delta() * 16);
		double speed = client.player.getDeltaMovement().horizontalDistance() * 40;
		float wanted = moving.on() ? (float) Math.min(10, speed) + (1 - client.player.getAttackStrengthScale(0)) * 6 : 0;
		spread += (wanted - spread) * smooth;
		boolean aimed = enemy.on() && client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity;
		heat += ((aimed ? 1 : 0) - heat) * smooth;
		int color = Colors.fade(Colors.mix(themed.argb(), enemyColor.argb(), heat), opacity.asFloat() / 100);
		int dark = outline.on() ? Colors.fade(0xFF000000, 0.65F * opacity.asFloat() / 100) : 0;

		// Real pixels instead of the large ones of the menus
		float scale = 1F / client.getWindow().getGuiScale();
		graphics.pose().pushMatrix();
		graphics.pose().translate(graphics.guiWidth() / 2F, graphics.guiHeight() / 2F);
		graphics.pose().scale(scale, scale);
		int t = thickness.asInt();
		int from = -t / 2;
		int g = gap.asInt() + Math.round(spread);
		int l = length.asInt();
		boolean cross = style.index() == 0 || style.index() == 1 || style.index() == 4;
		if (cross) {
			bar(graphics, -g - l, from, l, t, color, dark);
			bar(graphics, g + from + t, from, l, t, color, dark);
			bar(graphics, from, g + from + t, t, l, color, dark);
			if (style.index() != 1) {
				bar(graphics, from, -g - l, t, l, color, dark);
			}
		}
		if (style.index() >= 3 && style.index() <= 4) {
			ring(graphics, style.index() == 4 ? g + l / 2F : g + l, t, color, dark);
		}
		if (style.index() == 5) {
			int edge = g + l / 2 + 2;
			int arm = Math.max(2, l / 2);
			for (int sx = -1; sx <= 1; sx += 2) {
				for (int sy = -1; sy <= 1; sy += 2) {
					int x = sx < 0 ? -edge : edge - arm;
					int y = sy < 0 ? -edge : edge - t;
					bar(graphics, x, y, arm, t, color, 0);
					bar(graphics, sx < 0 ? -edge : edge - t, sy < 0 ? -edge : edge - arm, t, arm, color, 0);
				}
			}
		}
		if (dot.on() || style.index() == 2) {
			int size = style.index() == 2 ? Math.max(2, l / 2) : t;
			bar(graphics, -size / 2, -size / 2, size, size, color, dark);
		}
		graphics.pose().popMatrix();
	}

	private static void bar(GuiGraphics graphics, int x, int y, int width, int height, int color, int dark) {
		if (dark != 0) {
			graphics.fill(x - 1, y - 1, x + width + 1, y, dark);
			graphics.fill(x - 1, y + height, x + width + 1, y + height + 1, dark);
			graphics.fill(x - 1, y, x, y + height, dark);
			graphics.fill(x + width, y, x + width + 1, y + height, dark);
		}
		graphics.fill(x, y, x + width, y + height, color);
	}

	/** A circle of short bars. */
	private static void ring(GuiGraphics graphics, float radius, int thickness, int color, int dark) {
		int parts = Math.max(20, Math.round(radius * 5));
		float length = (float) (2 * Math.PI * radius / parts) + 0.8F;
		for (int i = 0; i < parts; i++) {
			graphics.pose().pushMatrix();
			graphics.pose().rotate((float) (2 * Math.PI * i / parts));
			graphics.pose().translate(radius, -length / 2);
			graphics.pose().scale(1, length);
			if (dark != 0) {
				graphics.fill(-1, 0, 0, 1, dark);
				graphics.fill(thickness, 0, thickness + 1, 1, dark);
			}
			graphics.fill(0, 0, thickness, 1, color);
			graphics.pose().popMatrix();
		}
	}
}
