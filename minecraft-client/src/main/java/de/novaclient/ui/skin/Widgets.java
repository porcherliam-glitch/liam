package de.novaclient.ui.skin;

import de.novaclient.Modules;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiPipeline;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/** Buttons, sliders, text fields, tabs, scroll bars, item infos and messages. */
final class Widgets {
	/** The last slider, because its knob is drawn separately: x, y, width. */
	private static final float[] TRACK = new float[3];

	private Widgets() {
	}

	static boolean widget(GuiGraphics graphics, String name, int x, int y, int width, int height, float alpha) {
		boolean hot = name.endsWith("_highlighted");
		String kind = hot ? name.substring(0, name.length() - 12) : name;
		switch (kind) {
			case "button", "button_disabled" -> button(graphics, x, y, width, height, hot, !kind.endsWith("_disabled"), alpha);
			case "slider" -> {
				TRACK[0] = x;
				TRACK[1] = y;
				TRACK[2] = width;
				field(graphics, x, y, width, height, hot, alpha);
			}
			case "slider_handle" -> knob(graphics, x, y, width, height, hot, alpha);
			case "text_field" -> field(graphics, x, y, width, height, hot, alpha);
			case "checkbox", "checkbox_selected" -> checkbox(graphics, x, y, width, hot, kind.endsWith("_selected"), alpha);
			case "tab", "tab_selected" -> tab(graphics, x, y, width, height, hot, kind.endsWith("_selected"), Canvas.TOP_LEFT | Canvas.TOP_RIGHT);
			case "scroller" -> {
				Canvas canvas = Skin.begin(graphics);
				float wide = Math.min(4, width - 2);
				canvas.gradientY(x + (width - wide) / 2, y + 1, wide, height - 2, wide / 2, Skin.accent(0), Skin.accent(1));
				canvas.end();
			}
			case "scroller_background" -> {
				Canvas canvas = Skin.begin(graphics);
				canvas.rect(x + width / 2F - 1, y + 2, 2, height - 4, 1, 0x1AFFFFFF);
				canvas.end();
			}
			default -> {
				return false;
			}
		}
		return true;
	}

	static void button(GuiGraphics graphics, int x, int y, int width, int height, boolean hot, boolean enabled, float alpha) {
		float hover = Skin.state(graphics, x, y, width, height, 0, hot && enabled);
		Canvas canvas = Skin.begin(graphics);
		float radius = Skin.radius(height);
		canvas.opacity(enabled ? alpha : alpha * 0.55F);
		canvas.shadow(x + 1, y + 2, width - 2, height - 1, radius, 5, 0x80000000);
		if (hover > 0) {
			canvas.shadow(x + 2, y + 1, width - 4, height - 2, radius, 7, Colors.fade(Skin.accent(0), 0.45F * hover));
		}
		int base = ThemeManager.panel();
		canvas.gradientY(x, y, width, height, radius, Colors.fade(Colors.mix(base, 0xFFFFFFFF, 0.08F), 0.92F), Colors.fade(base, 0.92F));
		if (hover > 0) {
			canvas.gradientX(x, y, width, height, radius, Colors.fade(Skin.accent(0), 0.85F * hover), Colors.fade(Skin.accent(1), 0.8F * hover));
			canvas.gradientY(x, y, width, height / 2F, radius, Colors.fade(0xFFFFFFFF, 0.14F * hover), Colors.fade(0xFFFFFFFF, 0));
		}
		canvas.outlineGradient(x, y, width, height, radius, canvas.hairline(), Colors.mix(0x38FFFFFF, 0xB0FFFFFF, hover), Colors.mix(0x18FFFFFF, 0x50FFFFFF, hover));
		if (enabled) {
			Skin.light(canvas, x, y, width, height, radius, 46, 0.8F);
		}
		canvas.end();
	}

	static void field(GuiGraphics graphics, int x, int y, int width, int height, boolean hot, float alpha) {
		float focus = Skin.state(graphics, x, y, width, height, 1, hot);
		Canvas canvas = Skin.begin(graphics);
		float radius = Skin.radius(height);
		canvas.opacity(alpha);
		if (focus > 0) {
			canvas.shadow(x, y, width, height, radius, 6, Colors.fade(Skin.accent(0), 0.35F * focus));
		}
		canvas.rect(x, y, width, height, radius, Colors.fade(Colors.shift(ThemeManager.background(), -2, -2, -2), 0.9F));
		canvas.outlineGradient(x, y, width, height, radius, canvas.hairline(), Colors.mix(0x2CFFFFFF, Skin.accent(0), focus), Colors.mix(0x1CFFFFFF, Skin.accent(1), focus));
		Skin.light(canvas, x, y, width, height, radius, 46, 0.5F);
		canvas.end();
	}

	private static void knob(GuiGraphics graphics, int x, int y, int width, int height, boolean hot, float alpha) {
		float hover = Skin.state(graphics, Math.round(TRACK[0]), y, Math.round(TRACK[2]), height, 2, hot);
		Canvas canvas = Skin.begin(graphics);
		canvas.opacity(alpha);
		float middle = x + width / 2F;
		float radius = Skin.radius(height) - 1;
		if (TRACK[1] == y && middle - TRACK[0] > 3) {
			canvas.gradientX(TRACK[0] + 1, y + 1, middle - TRACK[0], height - 2, radius, Colors.fade(Skin.accent(0), 0.8F), Colors.fade(Skin.accent(1), 0.55F + 0.3F * hover));
		}
		float wide = 3 + hover;
		canvas.shadow(middle - wide / 2, y + 2, wide, height - 4, wide / 2, 5, Colors.fade(Skin.accent(0), 0.5F + 0.5F * hover));
		canvas.rect(middle - wide / 2, y + 2, wide, height - 4, wide / 2, 0xFFFFFFFF);
		canvas.end();
	}

	private static void checkbox(GuiGraphics graphics, int x, int y, int size, boolean hot, boolean selected, float alpha) {
		float on = Skin.state(graphics, x, y, size, size, 3, selected);
		float hover = Skin.state(graphics, x, y, size, size, 4, hot);
		Canvas canvas = Skin.begin(graphics);
		canvas.opacity(alpha);
		float radius = Skin.radius(size) * 0.8F;
		canvas.rect(x, y, size, size, radius, Colors.fade(ThemeManager.panel(), 0.95F));
		if (on > 0) {
			canvas.shadow(x + 1, y + 1, size - 2, size - 2, radius, 6, Colors.fade(Skin.accent(0), 0.5F * on));
			canvas.gradientDiagonal(x, y, size, size, radius, Colors.fade(Skin.accent(0), on), Colors.fade(Skin.accent(1), on));
			canvas.icon(Icon.CHECK, x + size / 2F, y + size / 2F, size * 0.78F * (0.6F + 0.4F * on), Colors.fade(ThemeManager.onAccent(), on));
		}
		canvas.outline(x, y, size, size, radius, canvas.hairline(), Colors.mix(0x38FFFFFF, 0x90FFFFFF, hover));
		canvas.end();
	}

	private static void tab(GuiGraphics graphics, int x, int y, int width, int height, boolean hot, boolean selected, int corners) {
		float on = Skin.state(graphics, x, y, width, height, 5, selected);
		float hover = Skin.state(graphics, x, y, width, height, 6, hot);
		Canvas canvas = Skin.begin(graphics);
		float radius = Skin.radius(height);
		canvas.corners(corners);
		canvas.rect(x + 1, y + 1, width - 2, height - 1, radius, Colors.fade(ThemeManager.panel(), 0.55F + 0.35F * Math.max(on, hover * 0.6F)));
		if (on > 0) {
			canvas.gradientY(x + 1, y + 1, width - 2, height - 1, radius, Colors.fade(Skin.accent(0), 0.34F * on), Colors.fade(Skin.accent(0), 0.06F * on));
		}
		canvas.outline(x + 1, y + 1, width - 2, height - 1, radius, canvas.hairline(), Colors.mix(0x1AFFFFFF, Colors.fade(Skin.accent(0), 0.7F), on));
		canvas.corners(Canvas.ALL);
		canvas.end();
	}

	static boolean popup(GuiGraphics graphics, int x, int y, int width, int height) {
		Canvas canvas = Skin.begin(graphics);
		Skin.window(canvas, x, y, width, height);
		canvas.end();
		return true;
	}

	static boolean tooltip(GuiGraphics graphics, String name, int x, int y, int width, int height) {
		if (name.equals("frame")) {
			return true;
		}
		if (!name.equals("background")) {
			return false;
		}
		Canvas canvas = Skin.begin(graphics);
		float left = x + 7;
		float top = y + 7;
		float wide = width - 14;
		float high = height - 14;
		float radius = Math.min(Modules.GUI_THEME.corners() * 0.8F, high / 2);
		int rare = Skin.tooltipEdge();
		int first = rare == 0 ? Skin.accent(0) : rare;
		int second = rare == 0 ? Skin.accent(1) : Colors.mix(rare, 0xFF000000, 0.45F);
		canvas.shadow(left, top + 3, wide, high, radius, 9, 0xA0000000);
		canvas.shadow(left + 1, top + 1, wide - 2, high - 2, radius, 7, Colors.fade(first, 0.28F));
		canvas.rect(left, top, wide, high, radius, Colors.fade(ThemeManager.background(), 0.95F));
		canvas.spot(left, top, wide, high, radius, 0, left, top, Math.min(90, wide), Colors.fade(first, 0.24F));
		canvas.outlineGradient(left, top, wide, high, radius, canvas.hairline(), Colors.fade(first, 0.95F), Colors.fade(second, 0.45F));
		canvas.end();
		return true;
	}

	static boolean container(GuiGraphics graphics, String name, int x, int y, int width, int height) {
		if (name.equals("slot_highlight_back") || name.equals("slot_highlight_front")) {
			boolean front = name.endsWith("front");
			Canvas canvas = Skin.begin(graphics);
			float radius = Modules.GUI_THEME.corners() * 0.55F;
			if (front) {
				canvas.outline(x + 3, y + 3, 18, 18, radius, Math.max(0.8F, canvas.hairline()), Colors.mix(Skin.accent(0), 0xFFFFFFFF, 0.35F));
			} else {
				canvas.shadow(x + 4, y + 4, 16, 16, radius, 6, Colors.fade(Skin.accent(0), 0.6F));
				canvas.gradientY(x + 3, y + 3, 18, 18, radius, Colors.fade(Skin.accent(0), 0.5F), Colors.fade(Skin.accent(1), 0.3F));
			}
			canvas.end();
			return true;
		}
		if (name.startsWith("creative_inventory/tab_")) {
			boolean top = name.contains("tab_top");
			tab(graphics, x, top ? y + 2 : y, width, height - 2, false, !name.contains("unselected"),
					top ? Canvas.TOP_LEFT | Canvas.TOP_RIGHT : Canvas.BOTTOM_LEFT | Canvas.BOTTOM_RIGHT);
			return true;
		}
		if (name.endsWith("/scroller") || name.endsWith("/scroller_disabled")) {
			Canvas canvas = Skin.begin(graphics);
			boolean enabled = !name.endsWith("_disabled");
			canvas.gradientY(x + 1, y, width - 2, height, 3, enabled ? Skin.accent(0) : 0x30FFFFFF, enabled ? Skin.accent(1) : 0x20FFFFFF);
			canvas.rect(x + width / 2F - 2, y + height / 2F - 0.5F, 4, 1, 0.5F, 0x90FFFFFF);
			canvas.end();
			return true;
		}
		if (name.startsWith("anvil/text_field")) {
			field(graphics, x, y, width, height, !name.endsWith("_disabled"), 1);
			return true;
		}
		if (name.equals("inventory/effect_background") || name.equals("inventory/effect_background_ambient") || name.equals("inventory/effect_background_large")
				|| name.equals("inventory/effect_background_small")) {
			Canvas canvas = Skin.begin(graphics);
			Skin.window(canvas, x + 1, y + 1, width - 2, height - 2);
			canvas.end();
			return true;
		}
		boolean hot = name.endsWith("_highlighted") || name.endsWith("_selected");
		boolean off = name.endsWith("_disabled");
		if (name.startsWith("enchanting_table/enchantment_slot") || name.startsWith("beacon/button") || name.startsWith("stonecutter/recipe") || name.startsWith("loom/pattern")) {
			button(graphics, x, y, width, height, hot, !off, 1);
			return true;
		}
		// From here on the book with the recipes
		if (name.equals("button") || name.equals("button_highlighted")) {
			button(graphics, x, y, width, height, hot, true, 1);
			Canvas canvas = Skin.begin(graphics);
			canvas.icon("book-open", x + width / 2F, y + height / 2F, 12, 0xFFFFFFFF);
			canvas.end();
			return true;
		}
		if (name.equals("tab") || name.equals("tab_selected")) {
			tab(graphics, x, y, width, height, false, hot, Canvas.TOP_LEFT | Canvas.BOTTOM_LEFT);
			return true;
		}
		if (name.equals("slot")) {
			Canvas canvas = Skin.begin(graphics);
			Skin.slot(canvas, x, y, width, 0);
			canvas.end();
			return true;
		}
		if (name.equals("horse/chest_slots")) {
			return true; // Every slot is drawn anyway
		}
		if (name.startsWith("slot_")) {
			Canvas canvas = Skin.begin(graphics);
			boolean possible = !name.contains("uncraftable");
			canvas.rect(x + 1, y + 1, width - 2, height - 2, 4, possible ? 0x24FFFFFF : 0x30FF4D5E);
			canvas.outline(x + 1, y + 1, width - 2, height - 2, 4, canvas.hairline(), possible ? Colors.fade(Skin.accent(0), 0.6F) : 0x60FF647C);
			canvas.end();
			return true;
		}
		return false;
	}

	/** Pictures that stay, but without the gray they stand on. */
	static boolean repaint(GuiGraphics graphics, Identifier sprite, String name, int u, int v, int x, int y, int width, int height, int fullWidth, int fullHeight, int color) {
		boolean fills = name.endsWith("/burn_progress") || name.equals("brewing_stand/brew_progress") || name.equals("brewing_stand/bubbles");
		boolean gray = name.endsWith("/lit_progress") || name.endsWith("/error") || name.startsWith("villager/trade_arrow") || name.equals("villager/out_of_stock");
		if (!fills && !gray) {
			return false;
		}
		graphics.blitSprite(UiPipeline.DARK, sprite, fullWidth, fullHeight, u, v, x, y, width, height, fills ? Skin.accent(0) | 0xFF000000 : color);
		return true;
	}

	/** Tabs, frames and titles of the advancements. */
	static boolean advancement(GuiGraphics graphics, String name, int x, int y, int width, int height) {
		if (name.startsWith("tab_")) {
			int corners = name.contains("above") ? Canvas.TOP_LEFT | Canvas.TOP_RIGHT : name.contains("below") ? Canvas.BOTTOM_LEFT | Canvas.BOTTOM_RIGHT
					: name.contains("tab_left") ? Canvas.TOP_LEFT | Canvas.BOTTOM_LEFT : Canvas.TOP_RIGHT | Canvas.BOTTOM_RIGHT;
			tab(graphics, x, y, width, height, false, name.endsWith("_selected"), corners);
			return true;
		}
		boolean done = name.endsWith("_obtained");
		Canvas canvas = Skin.begin(graphics);
		if (name.contains("frame_")) {
			float radius = name.startsWith("goal") ? 11 : name.startsWith("challenge") ? 3 : 6;
			if (done) {
				canvas.shadow(x + 3, y + 3, width - 6, height - 6, radius, 7, Colors.fade(Skin.accent(0), 0.7F));
				canvas.gradientDiagonal(x + 1, y + 1, width - 2, height - 2, radius, Skin.accent(0), Skin.accent(1));
			} else {
				canvas.rect(x + 1, y + 1, width - 2, height - 2, radius, Colors.mix(ThemeManager.panel(), 0xFFFFFFFF, 0.06F));
			}
			canvas.outline(x + 1, y + 1, width - 2, height - 2, radius, 1, done ? 0xA0FFFFFF : 0x38FFFFFF);
			if (name.startsWith("challenge")) {
				canvas.outline(x + 3.5F, y + 3.5F, width - 7, height - 7, 2, canvas.hairline(), done ? 0x80FFFFFF : 0x30FFFFFF);
			}
			canvas.end();
			return true;
		}
		if (name.equals("title_box") || name.equals("box_obtained") || name.equals("box_unobtained")) {
			canvas.rect(x, y, width, height, 6, Colors.fade(ThemeManager.background(), 0.96F));
			if (name.equals("box_obtained")) {
				canvas.gradientX(x, y, width, height, 6, Colors.fade(Skin.accent(0), 0.8F), Colors.fade(Skin.accent(1), 0.6F));
			} else if (name.equals("box_unobtained")) {
				canvas.gradientX(x, y, width, height, 6, 0x28FFFFFF, 0x12FFFFFF);
			}
			canvas.outline(x, y, width, height, 6, canvas.hairline(), 0x38FFFFFF);
			canvas.end();
			return true;
		}
		canvas.end();
		return false;
	}

	static boolean toast(GuiGraphics graphics, String name, int x, int y, int width, int height) {
		if (!name.equals("advancement") && !name.equals("recipe") && !name.equals("system") && !name.equals("tutorial") && !name.equals("now_playing")) {
			return false;
		}
		Canvas canvas = Skin.begin(graphics);
		float radius = Modules.GUI_THEME.corners();
		canvas.shadow(x + 2, y + 4, width - 4, height - 4, radius, 8, 0x80000000);
		canvas.rect(x + 1, y + 1, width - 2, height - 2, radius, Skin.glass(1.06F));
		canvas.spot(x + 1, y + 1, width - 2, height - 2, radius, 0, x + 12, y + height / 2F, 60, Colors.fade(Skin.accent(0), 0.35F));
		canvas.outlineGradient(x + 1, y + 1, width - 2, height - 2, radius, canvas.hairline(), Colors.fade(Skin.accent(0), 0.8F), 0x20FFFFFF);
		canvas.gradientY(x + 1, y + 7, 2, height - 14, 1, Skin.accent(0), Skin.accent(1));
		canvas.end();
		Skin.toastBegins();
		return true;
	}

	/** Backgrounds of whole screens and lists. */
	static boolean background(GuiGraphics graphics, String name, float x, float y, float width, float height) {
		switch (name) {
			case "menu_background.png", "inworld_menu_background.png" -> {
				if (width < graphics.guiWidth() * 0.5F) {
					return true; // The inside of a tab
				}
				boolean world = name.startsWith("inworld");
				Canvas canvas = Skin.begin(graphics);
				canvas.gradientY(x, y, width, height, 0, world ? 0x6006070C : 0x8006070C, world ? 0x9006070C : 0xB806070C);
				canvas.spot(x, y, width, height, 0, 0, x, y, height * 0.9F, Colors.fade(Skin.accent(0), 0.16F));
				canvas.spot(x, y, width, height, 0, 0, x + width, y + height, height * 0.9F, Colors.fade(Skin.accent(1), 0.14F));
				canvas.end();
			}
			case "menu_list_background.png", "inworld_menu_list_background.png" -> {
				Canvas canvas = Skin.begin(graphics);
				canvas.rect(x, y, width, height, 0, 0x50000000);
				canvas.end();
			}
			case "header_separator.png", "inworld_header_separator.png", "footer_separator.png", "inworld_footer_separator.png" -> {
				Canvas canvas = Skin.begin(graphics);
				float line = y + (name.contains("header") ? height - canvas.hairline() : 0);
				int bright = Colors.fade(Skin.accent(0), 0.75F);
				canvas.gradientX(x, line, width / 2, canvas.hairline(), 0, 0x10FFFFFF, bright);
				canvas.gradientX(x + width / 2, line, width / 2, canvas.hairline(), 0, bright, 0x10FFFFFF);
				canvas.end();
			}
			case "tab_header_background.png" -> {
				Canvas canvas = Skin.begin(graphics);
				canvas.rect(x, y, width, height, 0, 0x70000000);
				canvas.end();
			}
			default -> {
				return false;
			}
		}
		return true;
	}
}
