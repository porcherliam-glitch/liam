package de.novaclient.module;

import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Glow;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiScale;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/**
 * A module that draws a box on the screen. The position is stored as a fraction of the free
 * space (0 = left/top edge, 1 = right/bottom edge), so it keeps its place in any window size.
 */
public abstract class HudModule extends Module {
	public static final double MIN_SCALE = 0.5;
	public static final double MAX_SCALE = 2.5;

	private final double defaultX;
	private final double defaultY;
	private double relativeX;
	private double relativeY;
	private final NumberSetting scale = number("scale", "Größe", 1, MIN_SCALE, MAX_SCALE, 0.05);
	private final BoolSetting plate = bool("plate", "Hintergrund", true);
	private final ModeSetting plateStyle = mode("plate_style", "Art", "Dunkel", "Glas", "Farbverlauf", "Nordlicht", "Durchsichtig");
	private final NumberSetting opacity = number("opacity", "Deckkraft (%)", 78, 5, 100, 1);
	private final NumberSetting corners = number("corners", "Rundung der Ecken (%)", 100, 0, 250, 10);
	private final ModeSetting border = mode("border", "Rand", "Fein", "Farbig", "Leuchtend", "Lauflicht", "Ohne");
	private final BoolSetting shadow = bool("shadow", "Schatten darunter", true);

	protected HudModule(String id, String name, String description, double defaultX, double defaultY, boolean on) {
		super(id, name, Category.HUD, description);
		this.defaultX = defaultX;
		this.defaultY = defaultY;
		setRelativePosition(defaultX, defaultY);
		defaults(on, NO_KEY);
		plateStyle.showIf(plate::on);
		opacity.showIf(plate::on);
		corners.showIf(plate::on);
		border.showIf(plate::on);
		shadow.showIf(plate::on);
		heading("Inhalt");
	}

	/**
	 * Size at 100 %, 0 to hide the box. With {@code preview} true (the editor) it must never be 0.
	 */
	public abstract float width(Minecraft client, boolean preview);

	public abstract float height(Minecraft client, boolean preview);

	/** Draws the box with its top left corner at 0, 0. */
	public abstract void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview);

	/** The usual dark plate behind a display. */
	protected final void plate(Canvas canvas, float x, float y, float width, float height, float radius) {
		if (!plate.on()) {
			return;
		}
		float round = Math.min(radius * corners.asFloat() / 100, Math.min(width, height) / 2);
		float strength = opacity.asFloat() / 100;
		if (shadow.on() && plateStyle.index() != 4) {
			canvas.shadow(x + 2, y + 4, width - 4, height - 3, round, 10, Colors.fade(0xFF000000, 0.42F * strength));
		}
		switch (plateStyle.index()) {
			case 1 -> {
				canvas.rect(x, y, width, height, round, Colors.fade(0xFF262838, strength * 0.5F));
				canvas.gradientY(x, y, width, height * 0.5F, round, 0x30FFFFFF, 0x04FFFFFF);
				canvas.spot(x, y, width, height, round, 0, x, y, Math.max(50, height * 1.6F), 0x24FFFFFF);
			}
			case 3 -> {
				canvas.rect(x, y, width, height, round, Colors.fade(ThemeManager.background(), strength));
				Glow.aurora(canvas, x, y, width, height, round, 2.2F * strength);
			}
			case 4 -> {
			}
			case 2 -> canvas.gradientX(x, y, width, height, round, Colors.fade(Colors.mix(ThemeManager.background(), ThemeManager.accent(0), 0.42F), strength),
					Colors.fade(Colors.mix(ThemeManager.background(), ThemeManager.accent(1), 0.16F), strength));
			default -> {
				canvas.rect(x, y, width, height, round, Colors.fade(ThemeManager.background(), strength));
				canvas.gradientY(x, y, width, height, round, Colors.fade(0xFFFFFFFF, 0.055F * strength), 0x00FFFFFF);
			}
		}
		switch (border.index()) {
			case 0 -> canvas.outlineGradient(x, y, width, height, round, canvas.hairline(), plateStyle.index() == 1 ? 0x60FFFFFF : 0x34FFFFFF, plateStyle.index() == 1 ? 0x20FFFFFF : 0x10FFFFFF);
			case 1 -> canvas.outlineGradient(x, y, width, height, round, canvas.hairline() * 2, Colors.fade(ThemeManager.accent(0), 0.9F), Colors.fade(ThemeManager.accent(1), 0.7F));
			case 2 -> {
				float beat = AnimationManager.enabled() ? 0.5F + 0.5F * (float) Math.sin(AnimationManager.time() * 2.2F) : 1;
				canvas.shadow(x, y, width, height, round, 10, Colors.fade(ThemeManager.accent(0), 0.36F + 0.22F * beat));
				canvas.outlineGradient(x, y, width, height, round, canvas.hairline() * 2, ThemeManager.accent(0), ThemeManager.accent(1));
			}
			case 3 -> {
				canvas.outline(x, y, width, height, round, canvas.hairline(), 0x20FFFFFF);
				float reach = Math.max(26, Math.min(width, height) * 1.3F);
				float turn = AnimationManager.time() * 0.22F;
				for (int i = 0; i < 2; i++) {
					float[] at = Glow.onEdge(x, y, width, height, turn + i * 0.5F);
					canvas.spot(x, y, width, height, round, 1.4F, at[0], at[1], reach, Colors.mix(ThemeManager.accent(i), 0xFFFFFFFF, 0.35F));
				}
			}
			default -> {
			}
		}
	}

	/** The usual small tile with an icon in front of a display. */
	protected static void tile(Canvas canvas, String icon, float x, float y, float size, int color) {
		canvas.rect(x, y, size, size, size * 0.32F, Colors.fade(color, 0.18F));
		canvas.outline(x, y, size, size, size * 0.32F, canvas.hairline(), Colors.fade(color, 0.38F));
		canvas.icon(icon, x + size / 2, y + size / 2, size * 0.62F, Colors.mix(color, 0xFFFFFFFF, 0.28F));
	}

	/** From red over yellow to green. */
	protected static int health(float share) {
		return share > 0.5F ? Colors.mix(ThemeManager.WARNING, ThemeManager.SUCCESS, Math.min(1, share * 2 - 1)) : Colors.mix(ThemeManager.ERROR, ThemeManager.WARNING, Math.max(0, share * 2));
	}

	// Placement, in real pixels

	public final float pixelsPerUnit() {
		return UiScale.hud() * scale.asFloat();
	}

	public final float x(float screenWidth, float boxWidth) {
		return (float) (relativeX * Math.max(0, screenWidth - boxWidth));
	}

	public final float y(float screenHeight, float boxHeight) {
		return (float) (relativeY * Math.max(0, screenHeight - boxHeight));
	}

	public final void moveTo(float x, float y, float screenWidth, float screenHeight, float boxWidth, float boxHeight) {
		float freeX = screenWidth - boxWidth;
		float freeY = screenHeight - boxHeight;
		setRelativePosition(freeX > 0 ? x / freeX : 0, freeY > 0 ? y / freeY : 0);
	}

	public final double relativeX() {
		return relativeX;
	}

	public final double relativeY() {
		return relativeY;
	}

	public final void setRelativePosition(double x, double y) {
		relativeX = clamp(x);
		relativeY = clamp(y);
	}

	/** False for wide frames around the crosshair that may lie over other displays. */
	public boolean takesRoom() {
		return true;
	}

	/** True as long as nobody has moved it. */
	public final boolean isAtHome() {
		return Math.abs(relativeX - defaultX) < 1.0E-6 && Math.abs(relativeY - defaultY) < 1.0E-6;
	}

	public final NumberSetting scale() {
		return scale;
	}

	/** Position and size back to default. */
	public final void resetLayout() {
		setRelativePosition(defaultX, defaultY);
		scale.reset();
	}

	@Override
	public final void restoreDefaults() {
		super.restoreDefaults();
		resetLayout();
	}

	private static double clamp(double value) {
		return Double.isNaN(value) ? 0 : Math.max(0, Math.min(1, value));
	}
}
