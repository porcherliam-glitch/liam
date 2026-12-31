package de.novaclient.ui.setting;

import de.novaclient.module.Module;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.input.InputManager;
import de.novaclient.ui.input.KeyState;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** Click, then press the new key. Escape or delete removes it. */
public final class KeyRow extends SettingRow implements InputManager.Receiver {
	private static final float BOX_HEIGHT = 25;

	private final Module module;
	private final Anim hover = new Anim(0);
	private UiContext context;

	public KeyRow(Module module) {
		super(module.worksWhileHeld() ? "Taste (halten)" : "Taste");
		this.module = module;
	}

	private boolean waiting() {
		return context != null && context.input().isFocused(this);
	}

	private String text() {
		return waiting() ? "Taste drücken …" : KeyState.name(module.key());
	}

	private float boxWidth() {
		return Math.max(64, UiFont.SEMIBOLD.width(text(), 10.5F) + 24);
	}

	@Override
	public float preferredHeight() {
		return 42;
	}

	@Override
	protected float labelWidth() {
		return width - 2 * PADDING - boxWidth() - 10;
	}

	@Override
	protected boolean isModified() {
		return module.isKeyModified();
	}

	@Override
	protected void reset() {
		module.resetKey();
	}

	@Override
	protected void renderControl(UiContext ui) {
		context = ui;
		Canvas canvas = ui.canvas();
		float boxWidth = boxWidth();
		float boxX = x + width - PADDING - boxWidth;
		float boxY = y + (height - BOX_HEIGHT) / 2;
		boolean over = ui.isOver(boxX, boxY, boxWidth, BOX_HEIGHT);
		if (over) {
			ui.hand();
			ui.tooltip(waiting() ? "Esc entfernt die Taste" : "Klicken, um eine Taste zu wählen");
		}
		float glow = hover.to(over, Anim.FAST);
		boolean waiting = waiting();
		canvas.rect(boxX, boxY, boxWidth, BOX_HEIGHT, 8, Colors.mix(ThemeManager.SURFACE, ThemeManager.SURFACE_HOVER, glow));
		if (waiting) {
			float pulse = 0.5F + 0.5F * (float) Math.sin(AnimationManager.time() * 6);
			canvas.shadow(boxX + 2, boxY + 2, boxWidth - 4, BOX_HEIGHT - 4, 8, 9, Colors.fade(ThemeManager.primary(), 0.3F * pulse));
			canvas.outline(boxX, boxY, boxWidth, BOX_HEIGHT, 8, canvas.hairline(), ThemeManager.primary());
		} else {
			canvas.outline(boxX, boxY, boxWidth, BOX_HEIGHT, 8, canvas.hairline(), Colors.mix(ThemeManager.LINE, ThemeManager.LINE_STRONG, glow));
		}
		int color = waiting ? Colors.mix(ThemeManager.primary(), 0xFFFFFFFF, 0.35F) : module.key() == Module.NO_KEY ? ThemeManager.MUTED : ThemeManager.TEXT;
		canvas.textMiddle(UiFont.SEMIBOLD, 10.5F, text(), boxX + boxWidth / 2, y + height / 2, color);
	}

	@Override
	protected boolean pressControl(UiContext ui, double mouseX, double mouseY, int button) {
		if (mouseX < x + width - PADDING - boxWidth()) {
			return false;
		}
		activate(ui);
		return true;
	}

	/** Middle of the key box (used by the in-game test). */
	public float[] boxCenter() {
		return new float[] {x + width - PADDING - 20, y + height / 2};
	}

	@Override
	public void activate(UiContext ui) {
		context = ui;
		ui.input().focus(this);
	}

	@Override
	public boolean receiveKey(KeyEvent event) {
		boolean clear = event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GLFW.GLFW_KEY_DELETE || event.key() == GLFW.GLFW_KEY_BACKSPACE;
		module.setKey(clear ? Module.NO_KEY : event.key());
		changed();
		context.input().release(this);
		return true;
	}
}
