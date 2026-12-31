package de.novaclient.ui.component;

import java.util.function.Consumer;
import java.util.function.Predicate;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.input.InputManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** One line of editable text with selection, copy and paste. */
public class TextField extends Component implements InputManager.Receiver {
	private final float size;
	private final int maxLength;
	private String text = "";
	private String placeholder = "";
	private int cursor;
	private int anchor;
	private float scroll;
	private float blinkStart;
	private boolean centered;
	private Predicate<String> filter = value -> true;
	private Consumer<String> onChange = value -> {
	};
	private Consumer<String> onSubmit = value -> {
	};
	private Runnable onLeave = () -> {
	};
	private UiContext context;
	private final Anim focus = new Anim(0);

	public TextField(float size, int maxLength) {
		this.size = size;
		this.maxLength = maxLength;
	}

	public TextField placeholder(String value) {
		placeholder = value;
		return this;
	}

	public TextField centered() {
		centered = true;
		return this;
	}

	/** Only accepts text that matches while typing. */
	public TextField filter(Predicate<String> value) {
		filter = value;
		return this;
	}

	public TextField onChange(Consumer<String> value) {
		onChange = value;
		return this;
	}

	/** Called for the enter key. */
	public TextField onSubmit(Consumer<String> value) {
		onSubmit = value;
		return this;
	}

	/** Called when the field loses the keyboard. */
	public TextField onLeave(Runnable value) {
		onLeave = value;
		return this;
	}

	public String text() {
		return text;
	}

	/** Replaces the text without calling the listener. */
	public void setText(String value) {
		text = value;
		cursor = Math.min(cursor, text.length());
		anchor = cursor;
	}

	public boolean isFocused() {
		return context != null && context.input().isFocused(this);
	}

	public void focus(UiContext ui, boolean selectAll) {
		context = ui;
		ui.input().focus(this);
		cursor = text.length();
		anchor = selectAll ? 0 : cursor;
		blinkStart = AnimationManager.time();
	}

	/** Without a frame, for the search bar that brings its own. */
	protected void renderFrame(Canvas canvas, float focused, boolean hovered) {
		canvas.rect(x, y, width, height, Math.min(8, height / 3), hovered ? ThemeManager.SURFACE_HOVER : ThemeManager.SURFACE);
		canvas.outline(x, y, width, height, Math.min(8, height / 3), canvas.hairline(),
				Colors.mix(ThemeManager.LINE, ThemeManager.primary(), focused));
	}

	protected float paddingLeft() {
		return 8;
	}

	protected float paddingRight() {
		return 8;
	}

	@Override
	public void render(UiContext ui) {
		context = ui;
		Canvas canvas = ui.canvas();
		boolean hovered = ui.isOver(this);
		boolean focused = isFocused();
		if (hovered) {
			ui.cursor(CursorTypes.IBEAM);
		}
		renderFrame(canvas, focus.to(focused, Anim.FAST), hovered);
		float left = x + paddingLeft();
		float space = width - paddingLeft() - paddingRight();
		float total = UiFont.MEDIUM.width(text, size);
		float cursorX = widthTo(cursor);
		// Keep the cursor visible in long texts.
		scroll = Math.max(0, Math.min(scroll, Math.max(0, total + 2 - space)));
		if (cursorX - scroll > space - 1) {
			scroll = cursorX - space + 1;
		} else if (cursorX < scroll) {
			scroll = cursorX;
		}
		float start = textStart();
		float centerY = y + height / 2;
		canvas.pushClip(left - 1, y, space + 2, height);
		if (focused && cursor != anchor) {
			float from = widthTo(Math.min(cursor, anchor));
			float to = widthTo(Math.max(cursor, anchor));
			canvas.rect(start + from, centerY - size * 0.68F, to - from, size * 1.36F, 2, Colors.fade(ThemeManager.primary(), 0.4F));
		}
		if (text.isEmpty()) {
			String hint = UiFont.MEDIUM.fit(placeholder, size, space);
			float hintX = centered ? left + (space - UiFont.MEDIUM.width(hint, size)) / 2 : left;
			canvas.textCentered(UiFont.MEDIUM, size, hint, hintX, centerY, ThemeManager.FAINT);
		} else {
			canvas.textCentered(UiFont.MEDIUM, size, text, start, centerY, ThemeManager.TEXT);
		}
		if (focused && (AnimationManager.time() - blinkStart) % 1.1F < 0.6F) {
			canvas.rect(start + cursorX, centerY - size * 0.62F, 1.2F, size * 1.24F, 0, ThemeManager.primary());
		}
		canvas.popClip();
	}

	private float textStart() {
		float left = x + paddingLeft();
		float space = width - paddingLeft() - paddingRight();
		float total = UiFont.MEDIUM.width(text, size);
		return centered && total < space ? left + (space - total) / 2 : left - scroll;
	}

	private float widthTo(int index) {
		return UiFont.MEDIUM.width(text.substring(0, index), size);
	}

	private int indexAt(double mouseX) {
		double wanted = mouseX - textStart();
		int best = 0;
		for (int i = 1; i <= text.length(); i++) {
			if (Math.abs(widthTo(i) - wanted) < Math.abs(widthTo(best) - wanted)) {
				best = i;
			}
		}
		return best;
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		focus(ui, false);
		cursor = indexAt(mouseX);
		anchor = cursor;
		ui.capture(this);
		return true;
	}

	@Override
	public void mouseDragged(UiContext ui, double mouseX, double mouseY) {
		cursor = indexAt(mouseX);
	}

	@Override
	public void focusLost() {
		onLeave.run();
	}

	@Override
	public void receiveText(String typed) {
		insert(typed);
	}

	private void insert(String typed) {
		int from = Math.min(cursor, anchor);
		int to = Math.max(cursor, anchor);
		String clean = typed.replaceAll("[\\p{Cntrl}]", "");
		int free = maxLength - text.length() + to - from;
		clean = clean.substring(0, Math.min(clean.length(), Math.max(0, free)));
		String result = text.substring(0, from) + clean + text.substring(to);
		if (!filter.test(result)) {
			return;
		}
		text = result;
		cursor = from + clean.length();
		anchor = cursor;
		blinkStart = AnimationManager.time();
		onChange.accept(text);
	}

	@Override
	public boolean receiveKey(KeyEvent event) {
		blinkStart = AnimationManager.time();
		Minecraft client = Minecraft.getInstance();
		if (event.isSelectAll()) {
			anchor = 0;
			cursor = text.length();
			return true;
		}
		if (event.isCopy() || event.isCut()) {
			if (cursor != anchor) {
				client.keyboardHandler.setClipboard(text.substring(Math.min(cursor, anchor), Math.max(cursor, anchor)));
				if (event.isCut()) {
					insert("");
				}
			}
			return true;
		}
		if (event.isPaste()) {
			insert(client.keyboardHandler.getClipboard());
			return true;
		}
		switch (event.key()) {
			case GLFW.GLFW_KEY_BACKSPACE -> {
				if (cursor == anchor) {
					anchor = event.hasControlDownWithQuirk() ? wordStart() : Math.max(0, cursor - 1);
				}
				insert("");
			}
			case GLFW.GLFW_KEY_DELETE -> {
				if (cursor == anchor) {
					anchor = Math.min(text.length(), cursor + 1);
				}
				insert("");
			}
			case GLFW.GLFW_KEY_LEFT -> moveTo(cursor != anchor && !event.hasShiftDown() ? Math.min(cursor, anchor)
					: event.hasControlDownWithQuirk() ? wordStart() : cursor - 1, event.hasShiftDown());
			case GLFW.GLFW_KEY_RIGHT -> moveTo(cursor != anchor && !event.hasShiftDown() ? Math.max(cursor, anchor) : cursor + 1,
					event.hasShiftDown());
			case GLFW.GLFW_KEY_HOME -> moveTo(0, event.hasShiftDown());
			case GLFW.GLFW_KEY_END -> moveTo(text.length(), event.hasShiftDown());
			case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> onSubmit.accept(text);
			case GLFW.GLFW_KEY_ESCAPE -> context.input().release(this);
			default -> {
				return false;
			}
		}
		return true;
	}

	private int wordStart() {
		int index = cursor;
		while (index > 0 && text.charAt(index - 1) == ' ') {
			index--;
		}
		while (index > 0 && text.charAt(index - 1) != ' ') {
			index--;
		}
		return index;
	}

	private void moveTo(int position, boolean keepAnchor) {
		cursor = Math.max(0, Math.min(text.length(), position));
		if (!keepAnchor) {
			anchor = cursor;
		}
	}
}
