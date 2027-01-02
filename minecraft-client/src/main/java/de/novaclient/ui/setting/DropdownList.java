package de.novaclient.ui.setting;

import java.util.List;
import java.util.Locale;

import de.novaclient.NovaClient;
import de.novaclient.fx.SoundFx;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.clickgui.Preview;
import de.novaclient.ui.component.Glow;
import de.novaclient.ui.component.Overlay;
import de.novaclient.ui.component.Scroller;
import de.novaclient.ui.component.TextField;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** The opened list of a dropdown menu, with a search field for long lists. */
public final class DropdownList extends Overlay {
	private static final float ROW = 25;
	private static final int MAX_ROWS = 7;

	private final ModeSetting setting;
	private final float boxX;
	private final float boxY;
	private final float boxWidth;
	private final float boxHeight;
	private final TextField search;
	private final Scroller scroller = new Scroller();
	private int highlighted;
	private boolean closed;
	/** What was chosen before the list was opened. */
	private final String before;
	private boolean trying;
	private double lastX = Double.NaN;
	private double lastY;

	DropdownList(ModeSetting setting, float boxX, float boxY, float boxWidth, float boxHeight) {
		this.setting = setting;
		float longest = 0;
		for (String option : setting.options()) {
			longest = Math.max(longest, UiFont.MEDIUM.width(option, 11));
		}
		this.boxWidth = Math.max(boxWidth, longest + 42);
		this.boxX = boxX + boxWidth - this.boxWidth;
		this.boxY = boxY;
		this.boxHeight = boxHeight;
		this.highlighted = setting.index();
		this.before = setting.get();
		this.search = setting.options().size() >= MAX_ROWS - 1 ? new TextField(10.5F, 24).placeholder("Suchen …") : null;
		if (search != null) {
			search.onChange(text -> highlighted = 0).onSubmit(text -> choose(highlighted, null));
		}
	}

	boolean closed() {
		return closed;
	}

	private List<String> options() {
		if (search == null || search.text().isEmpty()) {
			return setting.options();
		}
		String needle = search.text().toLowerCase(Locale.ROOT);
		return setting.options().stream().filter(option -> option.toLowerCase(Locale.ROOT).contains(needle)).toList();
	}

	@Override
	public void close(UiContext ui) {
		closed = true;
		if (trying) {
			// Only looked at, not chosen
			trying = false;
			setting.set(before);
		}
		super.close(ui);
	}

	private void choose(int index, UiContext ui) {
		List<String> options = options();
		if (index >= 0 && index < options.size()) {
			trying = false;
			setting.set(options.get(index));
			SoundFx.menu("select");
			NovaClient.config().changed();
			close(ui);
		}
	}

	/** While the preview is open, the world shows every choice as soon as the mouse is on it. */
	private void tryOut(List<String> options) {
		if (Preview.isOn() && !closed && highlighted >= 0 && highlighted < options.size() && !setting.get().equals(options.get(highlighted))) {
			trying = true;
			setting.set(options.get(highlighted));
		}
	}

	private float searchHeight() {
		return search == null ? 0 : 32;
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		float fade = fade();
		List<String> options = options();
		float listHeight = Math.min(Math.max(1, options.size()), MAX_ROWS) * ROW;
		float total = listHeight + 10 + searchHeight();
		// Opens upwards when there is no room below.
		boolean upwards = boxY + boxHeight + 5 + total > ui.screen().screenHeight() - 8;
		float top = upwards ? boxY - 5 - total : boxY + boxHeight + 5;
		setBounds(boxX, top, boxWidth, total);
		if (search != null && ui.input().focused() == null && !closed) {
			search.focus(ui, false);
		}

		canvas.save();
		canvas.opacity(fade);
		canvas.translate(0, (1 - Anim.easeOut(fade)) * (upwards ? 6 : -6));
		canvas.shadow(x, y + 8, width, height, 10, 22, 0xA0000000);
		canvas.rect(x, y, width, height, 10, ThemeManager.panel());
		Glow.aurora(canvas, x, y, width, height, 10, 0.7F);
		canvas.outlineGradient(x, y, width, height, 10, canvas.hairline(), Colors.fade(ThemeManager.accent(0), 0.6F), ThemeManager.LINE_STRONG);
		if (search != null) {
			search.setBounds(x + 5, y + 5, width - 10, 25);
			search.render(ui);
		}
		float listTop = y + 5 + searchHeight();
		scroller.setBounds(x + 5, listTop, width - 8, listHeight);
		float offset = scroller.update(options.size() * ROW);
		canvas.pushClip(x, listTop, width, listHeight);
		boolean mouse = ui.limitMouse(x, listTop, width, listHeight);
		boolean moved = ui.mouseX() != lastX || ui.mouseY() != lastY;
		boolean first = Double.isNaN(lastX);
		lastX = ui.mouseX();
		lastY = ui.mouseY();
		for (int i = 0; i < options.size(); i++) {
			String option = options.get(i);
			float rowY = listTop + i * ROW - offset;
			boolean over = ui.isOver(x + 5, rowY, width - 10, ROW);
			if (over) {
				ui.hand();
				if (moved && !first) {
					highlighted = i;
					tryOut(options);
				}
			}
			boolean chosen = option.equals(before);
			if (i == highlighted) {
				canvas.rect(x + 5, rowY + 1, width - 10, ROW - 2, 7, ThemeManager.SURFACE_HOVER);
			}
			if (chosen) {
				canvas.gradientX(x + 5, rowY + 1, width - 10, ROW - 2, 7, Colors.fade(ThemeManager.accent(0), 0.26F), Colors.fade(ThemeManager.accent(1), 0.08F));
				canvas.icon(Icon.CHECK, x + width - 16, rowY + ROW / 2, 11, ThemeManager.primary());
			}
			canvas.textCentered(UiFont.MEDIUM, 11, UiFont.MEDIUM.fit(option, 11, width - 38), x + 13, rowY + ROW / 2,
					chosen || over ? ThemeManager.TEXT : ThemeManager.MUTED);
		}
		if (options.isEmpty()) {
			canvas.textCentered(UiFont.MEDIUM, 10.5F, "Nichts gefunden", x + 13, listTop + ROW / 2, ThemeManager.FAINT);
		}
		ui.restoreMouse(mouse);
		canvas.popClip();
		scroller.render(ui);
		canvas.restore();
	}

	/** Middle of an option (used by the in-game test). */
	public float[] optionCenter(int index) {
		return new float[] {x + width / 2, y + 5 + searchHeight() + index * ROW + ROW / 2};
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		if (search != null && search.mousePressed(ui, mouseX, mouseY, button) || scroller.mousePressed(ui, mouseX, mouseY, button)) {
			return true;
		}
		float listTop = y + 5 + searchHeight();
		if (mouseY >= listTop) {
			choose((int) ((mouseY - listTop + scroller.offset()) / ROW), ui);
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
		return scroller.mouseScrolled(mouseX, mouseY, amount);
	}

	@Override
	public boolean keyPressed(UiContext ui, KeyEvent event) {
		int size = options().size();
		switch (event.key()) {
			case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_UP -> {
				if (size > 0) {
					highlighted = Math.floorMod(highlighted + (event.isDown() ? 1 : -1), size);
					scroller.reveal(highlighted * ROW, (highlighted + 1) * ROW);
					tryOut(options());
				}
			}
			case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> choose(highlighted, ui);
			default -> {
				return false;
			}
		}
		return true;
	}
}
