package de.novaclient.ui.setting;

import de.novaclient.setting.ColorSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.TextField;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** Shows a color; a click opens the picker below: area, color strip, opacity strip and hex code. */
public final class ColorRow extends SettingRow {
	private static final float CLOSED = 40;
	private static final float AREA = 92;
	private static final float STRIP = 10;
	private static final float DOTS = 22;
	private static final int[] PALETTE = {0xFFFFFFFF, 0xFFFF4D5E, 0xFFFF8A3D, 0xFFFFC857, 0xFF6BE36B, 0xFF2BE0B0, 0xFF3DC8FF, 0xFF5B7BFF, 0xFF8B5CF6, 0xFFE05CFF, 0xFFFF6FB0};

	private enum Part { AREA, HUE, ALPHA, DOTS }

	private final ColorSetting setting;
	private final TextField hex;
	private final Anim open = new Anim(0);
	private boolean opened;
	private Part dragged;
	// Kept separately: gray has no hue, the strip must not jump.
	private float hue;
	private float saturation;
	private float value;
	private int known;

	ColorRow(ColorSetting setting) {
		super(setting.name());
		this.setting = setting;
		this.hex = new TextField(10.5F, 9).centered().filter(text -> text.matches("#?[0-9a-fA-F]*"));
		hex.onLeave(this::readHex).onSubmit(text -> {
			readHex();
			hex.setText(Colors.toHex(setting.argb(), setting.transparency()));
		});
		readColor();
	}

	private void readColor() {
		known = setting.argb();
		float[] hsv = Colors.toHsv(known);
		if (hsv[1] > 0.001F && hsv[2] > 0.001F) {
			hue = hsv[0];
		}
		saturation = hsv[1];
		value = hsv[2];
	}

	private void readHex() {
		Integer color = Colors.parseHex(hex.text());
		if (color != null && color != setting.argb()) {
			setting.set(color);
			changed();
		}
	}

	private float pickerHeight() {
		return AREA + 10 + STRIP + (setting.transparency() ? 8 + STRIP : 0) + DOTS + 14;
	}

	@Override
	public float preferredHeight() {
		return CLOSED + Anim.easeOut(open.get()) * pickerHeight();
	}

	@Override
	public boolean isUnfolding() {
		return opened && open.get() < 1;
	}

	@Override
	protected float labelY() {
		return y + CLOSED / 2;
	}

	@Override
	protected float labelWidth() {
		return width - 2 * PADDING - 104;
	}

	@Override
	protected boolean isModified() {
		return setting.isModified();
	}

	@Override
	protected void reset() {
		setting.reset();
	}

	@Override
	protected void renderControl(UiContext ui) {
		Canvas canvas = ui.canvas();
		open.to(opened, Anim.NORMAL);
		if (setting.argb() != known) {
			readColor();
		}
		float right = x + width - PADDING;
		float middle = y + CLOSED / 2;
		if (!hex.isFocused()) {
			hex.setText(Colors.toHex(setting.argb(), setting.transparency()));
		}
		hex.setBounds(right - 100, middle - 10, 68, 20);
		hex.render(ui);
		boolean over = ui.isOver(right - 28, middle - 10, 28, 20);
		if (over) {
			ui.hand();
		}
		checker(canvas, right - 28, middle - 10, 28, 20);
		canvas.rect(right - 28, middle - 10, 28, 20, 6, setting.argb());
		canvas.outline(right - 28, middle - 10, 28, 20, 6, canvas.hairline(), over || opened ? 0x90FFFFFF : 0x30FFFFFF);
		if (open.get() <= 0.01F) {
			return;
		}

		canvas.save();
		canvas.opacity(open.get());
		canvas.pushClip(x, y, width, height);
		float left = x + PADDING;
		float areaWidth = width - 2 * PADDING;
		float top = y + CLOSED;
		int pure = Colors.fromHsv(hue, 1, 1, 1);
		canvas.gradientX(left, top, areaWidth, AREA, 8, 0xFFFFFFFF, pure);
		canvas.gradientY(left, top, areaWidth, AREA, 8, 0x00000000, 0xFF000000);
		canvas.outline(left, top, areaWidth, AREA, 8, canvas.hairline(), 0x20FFFFFF);
		marker(canvas, left + saturation * areaWidth, top + (1 - value) * AREA, 0xFF000000 | setting.argb());

		float strip = top + AREA + 10;
		for (int i = 0; i < 6; i++) {
			canvas.corners(i == 0 ? Canvas.TOP_LEFT | Canvas.BOTTOM_LEFT : i == 5 ? Canvas.TOP_RIGHT | Canvas.BOTTOM_RIGHT : 0);
			canvas.gradientX(left + areaWidth * i / 6, strip, areaWidth / 6 + 0.5F, STRIP, STRIP / 2,
					Colors.fromHsv(i / 6F, 1, 1, 1), Colors.fromHsv((i + 1) / 6F, 1, 1, 1));
		}
		canvas.corners(Canvas.ALL);
		marker(canvas, left + hue * areaWidth, strip + STRIP / 2, pure);
		if (setting.transparency()) {
			float alphaY = strip + STRIP + 8;
			checker(canvas, left, alphaY, areaWidth, STRIP);
			int solid = 0xFF000000 | setting.argb();
			canvas.gradientX(left, alphaY, areaWidth, STRIP, STRIP / 2, solid & 0xFFFFFF, solid);
			marker(canvas, left + (setting.argb() >>> 24) / 255F * areaWidth, alphaY + STRIP / 2, solid);
		}
		// The two colors of the theme first, then the usual ones
		float dots = dotsY();
		for (int i = 0; i < PALETTE.length + 2; i++) {
			float dotX = left + 7 + i * (areaWidth - 14) / (PALETTE.length + 1);
			int dot = dot(i);
			boolean overDot = Math.abs(ui.mouseX() - dotX) < 8 && Math.abs(ui.mouseY() - dots) < 9;
			if (overDot) {
				ui.hand();
				ui.tooltip(i == 0 ? "Erste Farbe vom Theme" : i == 1 ? "Zweite Farbe vom Theme" : Colors.toHex(dot, false));
			}
			boolean same = (setting.argb() & 0xFFFFFF) == (dot & 0xFFFFFF);
			canvas.circle(dotX, dots, overDot ? 7.5F : 6.3F, same ? 0xFFFFFFFF : 0x38FFFFFF);
			canvas.circle(dotX, dots, overDot ? 6.3F : same ? 4.6F : 5.4F, dot);
		}
		canvas.popClip();
		canvas.restore();
	}

	private float dotsY() {
		return y + CLOSED + AREA + 10 + STRIP + (setting.transparency() ? 8 + STRIP : 0) + 15;
	}

	private static int dot(int index) {
		return index == 0 ? ThemeManager.primary() : index == 1 ? ThemeManager.secondary() : PALETTE[index - 2];
	}

	private static void marker(Canvas canvas, float centerX, float centerY, int color) {
		canvas.shadow(centerX - 5, centerY - 5, 10, 10, 5, 5, 0x90000000);
		canvas.circle(centerX, centerY, 6, 0xFFFFFFFF);
		canvas.circle(centerX, centerY, 4.2F, color);
	}

	private void checker(Canvas canvas, float left, float top, float checkerWidth, float checkerHeight) {
		if (setting.transparency()) {
			canvas.rect(left, top, checkerWidth, checkerHeight, Math.min(6, checkerHeight / 2), 0xFF4A4D5C);
		}
	}

	private Part partAt(double mouseY) {
		double relative = mouseY - y - CLOSED;
		if (relative < 0) {
			return null;
		}
		if (relative <= AREA + 4) {
			return Part.AREA;
		}
		if (mouseY > dotsY() - 10) {
			return Part.DOTS;
		}
		return relative <= AREA + 10 + STRIP + 4 || !setting.transparency() ? Part.HUE : Part.ALPHA;
	}

	@Override
	protected boolean pressControl(UiContext ui, double mouseX, double mouseY, int button) {
		if (button == 1 && mouseY < y + CLOSED) {
			// Right click copies, with shift it pastes
			Minecraft client = Minecraft.getInstance();
			if (client.hasShiftDown()) {
				Integer color = Colors.parseHex(client.keyboardHandler.getClipboard().trim());
				if (color != null) {
					setting.set(color);
					changed();
				}
			} else {
				client.keyboardHandler.setClipboard(Colors.toHex(setting.argb(), setting.transparency()));
				Toasts.success("Farbe kopiert", "Umschalt + Rechtsklick fügt sie woanders ein");
			}
			return true;
		}
		if (hex.mousePressed(ui, mouseX, mouseY, button)) {
			hex.focus(ui, true);
			// Everything is selected now; a trembling hand must not change that.
			ui.capture(null);
			return true;
		}
		dragged = opened ? partAt(mouseY) : null;
		if (dragged != null) {
			ui.capture(this);
			mouseDragged(ui, mouseX, mouseY);
		} else {
			activate(ui);
		}
		return true;
	}

	@Override
	public void mouseDragged(UiContext ui, double mouseX, double mouseY) {
		float across = clamp((mouseX - x - PADDING) / (width - 2 * PADDING));
		float alpha = (setting.argb() >>> 24) / 255F;
		switch (dragged) {
			case AREA -> {
				saturation = across;
				value = 1 - clamp((mouseY - y - CLOSED) / AREA);
			}
			case HUE -> hue = Math.min(across, 0.9999F);
			case ALPHA -> alpha = across;
			case DOTS -> {
				int index = Math.round(clamp((mouseX - x - PADDING - 7) / (width - 2 * PADDING - 14)) * (PALETTE.length + 1));
				setting.set(dot(index) & 0xFFFFFF | setting.argb() & 0xFF000000);
				readColor();
				return;
			}
		}
		setting.set(Colors.fromHsv(hue, saturation, value, alpha));
		known = setting.argb();
	}

	private static float clamp(double number) {
		return (float) Math.max(0, Math.min(1, number));
	}

	@Override
	public void mouseReleased(UiContext ui, double mouseX, double mouseY) {
		dragged = null;
		changed();
	}

	@Override
	public void activate(UiContext ui) {
		opened = !opened;
	}

	@Override
	public boolean adjust(UiContext ui, int direction) {
		hue = (hue + direction / 48F + 1) % 1;
		setting.set(Colors.fromHsv(hue, saturation, value, (setting.argb() >>> 24) / 255F));
		known = setting.argb();
		changed();
		return true;
	}

	/** A point in the color area (used by the in-game test). */
	public float[] areaPoint(float acrossShare, float downShare) {
		return new float[] {x + PADDING + acrossShare * (width - 2 * PADDING), y + CLOSED + downShare * AREA};
	}

	public float[] swatchCenter() {
		return new float[] {x + width - PADDING - 14, y + CLOSED / 2};
	}
}
