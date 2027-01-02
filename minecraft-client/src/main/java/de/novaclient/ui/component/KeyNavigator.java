package de.novaclient.ui.component;

import java.util.List;

import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** Moves a visible selection through a list of controls with the arrow keys. */
public final class KeyNavigator {
	private KeyTarget selected;

	public void clear() {
		selected = null;
	}

	public boolean isActive() {
		return selected != null;
	}

	/** Returns true if the key was used. The scroller follows the selection. */
	public boolean keyPressed(UiContext ui, KeyEvent event, List<? extends KeyTarget> targets, Scroller scroller, float contentTop) {
		if (targets.isEmpty()) {
			return false;
		}
		int index = targets.indexOf(selected);
		switch (event.key()) {
			case GLFW.GLFW_KEY_DOWN -> index = Math.min(targets.size() - 1, index + 1);
			case GLFW.GLFW_KEY_UP -> index = Math.max(0, index - 1);
			case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT -> {
				if (index < 0) {
					return false;
				}
				int direction = event.isRight() ? 1 : -1;
				if (targets.get(index).adjust(ui, direction)) {
					return true;
				}
				index = Math.max(0, Math.min(targets.size() - 1, index + direction));
			}
			case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
				if (index < 0) {
					return false;
				}
				targets.get(index).activate(ui);
				return true;
			}
			default -> {
				return false;
			}
		}
		selected = targets.get(index);
		Component area = selected.area();
		scroller.reveal(area.y() - contentTop - 8, area.y() + area.height() - contentTop + 8);
		return true;
	}

	public void render(UiContext ui) {
		if (selected != null) {
			ring(ui.canvas(), selected.area());
		}
	}

	/** The frame that marks the keyboard selection. */
	public static void ring(Canvas canvas, Component area) {
		canvas.outline(area.x() - 1.5F, area.y() - 1.5F, area.width() + 3, area.height() + 3, 12, 1.5F,
				Colors.mix(ThemeManager.primary(), 0xFFFFFFFF, 0.25F));
	}
}
