package de.novaclient.module;

import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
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
	private final ModeSetting plateStyle = mode("plate_style", "Art", "Dunkel", "Glas", "Farbverlauf");
	private final NumberSetting opacity = number("opacity", "Deckkraft (%)", 78, 5, 100, 1);
	private final NumberSetting corners = number("corners", "Rundung der Ecken (%)", 100, 0, 250, 10);
	private final ModeSetting border = mode("border", "Rand", "Fein", "Farbig", "Leuchtend", "Ohne");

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
		switch (plateStyle.index()) {
			case 1 -> {
				canvas.rect(x, y, width, height, round, Colors.fade(0xFF20222E, strength * 0.55F));
				canvas.gradientY(x, y, width, height * 0.5F, round, 0x2EFFFFFF, 0x04FFFFFF);
			}
			case 2 -> canvas.gradientX(x, y, width, height, round, Colors.fade(Colors.mix(ThemeManager.background(), ThemeManager.accent(0), 0.42F), strength),
					Colors.fade(Colors.mix(ThemeManager.background(), ThemeManager.accent(1), 0.16F), strength));
			default -> canvas.rect(x, y, width, height, round, Colors.fade(ThemeManager.background(), strength));
		}
		switch (border.index()) {
			case 0 -> canvas.outline(x, y, width, height, round, canvas.hairline(), plateStyle.index() == 1 ? 0x38FFFFFF : ThemeManager.LINE);
			case 1 -> canvas.outline(x, y, width, height, round, canvas.hairline() * 2, Colors.fade(ThemeManager.accent(0), 0.75F));
			case 2 -> {
				canvas.shadow(x, y, width, height, round, 9, Colors.fade(ThemeManager.accent(0), 0.5F));
				canvas.outline(x, y, width, height, round, canvas.hairline() * 2, Colors.fade(ThemeManager.accent(0), 0.9F));
			}
			default -> {
			}
		}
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
