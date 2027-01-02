package de.novaclient.ui.component;

import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.util.Mth;

/** Light effects that many parts of the menu share. */
public final class Glow {
	private Glow() {
	}

	/** Edge and surface light up where the mouse is, also on neighbors. */
	public static void mouse(UiContext ui, float x, float y, float width, float height, float radius) {
		Canvas canvas = ui.canvas();
		float mouseX = (float) ui.mouseX();
		float mouseY = (float) ui.mouseY();
		canvas.spot(x, y, width, height, radius, 1.2F, mouseX, mouseY, 120, Colors.fade(Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.35F), 0.85F));
		canvas.spot(x, y, width, height, radius, 0, mouseX, mouseY, 150, 0x0EFFFFFF);
	}

	/** A place on the edge of a rectangle. @param turn 0 to 1 is once around */
	public static float[] onEdge(float x, float y, float width, float height, float turn) {
		float length = 2 * (width + height);
		float at = Mth.positiveModulo(turn, 1) * length;
		if (at < width) {
			return new float[] {x + at, y};
		}
		at -= width;
		if (at < height) {
			return new float[] {x + width, y + at};
		}
		at -= height;
		if (at < width) {
			return new float[] {x + width - at, y + height};
		}
		return new float[] {x, y + height - (at - width)};
	}

	/** Slow northern lights inside a rounded area. */
	public static void aurora(Canvas canvas, float x, float y, float width, float height, float radius, float strength) {
		float time = AnimationManager.enabled() ? AnimationManager.time() * 0.16F : 1;
		float reach = Math.max(width, height) * 0.62F;
		canvas.spot(x, y, width, height, radius, 0, x + width * (0.18F + 0.14F * (float) Math.sin(time * 1.3F)), y + height * (0.05F + 0.12F * (float) Math.cos(time)), reach,
				Colors.fade(ThemeManager.accent(0), 0.20F * strength));
		canvas.spot(x, y, width, height, radius, 0, x + width * (0.86F + 0.12F * (float) Math.cos(time * 0.9F)), y + height * (0.95F + 0.10F * (float) Math.sin(time * 1.1F)), reach,
				Colors.fade(ThemeManager.accent(1), 0.16F * strength));
		canvas.spot(x, y, width, height, radius, 0, x + width * (0.60F + 0.25F * (float) Math.sin(time * 0.7F + 2)), y + height * (0.30F + 0.2F * (float) Math.cos(time * 0.8F + 1)), reach * 0.7F,
				Colors.fade(Colors.mix(ThemeManager.accent(0), ThemeManager.accent(1), 0.5F), 0.08F * strength));
	}
}
