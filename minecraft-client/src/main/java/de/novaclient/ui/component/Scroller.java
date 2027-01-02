package de.novaclient.ui.component;

import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;

/** Smooth scrolling with a thin bar at the right edge. The bounds are the visible area. */
public final class Scroller extends Component {
	private static final float STEP = 56;

	private final Anim position = new Anim(0);
	private final Anim bar = new Anim(0);
	private float target;
	private float content;
	private double grab;
	private boolean dragging;

	/** Call once per frame before drawing the content; returns how far it is scrolled. */
	public float update(float contentHeight) {
		content = contentHeight;
		target = Math.max(0, Math.min(maximum(), target));
		return position.glide(target, Anim.NORMAL);
	}

	/** How far the content is scrolled right now. */
	public float offset() {
		return position.get();
	}

	private float maximum() {
		return Math.max(0, content - height);
	}

	public void toTop() {
		target = 0;
		position.set(0);
	}

	/** Scrolls so far that this part of the content can be seen. */
	public void reveal(float top, float bottom) {
		if (top < target) {
			target = top;
		} else if (bottom > target + height) {
			target = bottom - height;
		}
	}

	public void scrollBy(float amount) {
		target = Math.max(0, Math.min(maximum(), target + amount));
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		scrollBy((float) -amount * STEP);
		return true;
	}

	@Override
	public void render(UiContext ui) {
		if (maximum() <= 0.5F) {
			return;
		}
		boolean near = dragging || ui.isOver(x + width - 10, y, 12, height);
		float strength = bar.to(near, Anim.FAST);
		float thickness = 3 + 2 * strength;
		ui.canvas().rect(x + width - thickness, barTop(), thickness, barHeight(), thickness / 2,
				Colors.mix(0x26FFFFFF, ThemeManager.primary(), strength * 0.8F));
	}

	private float barHeight() {
		return Math.max(28, height * height / content);
	}

	private float barTop() {
		return y + position.get() / maximum() * (height - barHeight());
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (maximum() <= 0.5F || mouseX < x + width - 9 || mouseX > x + width + 3 || mouseY < y || mouseY > y + height) {
			return false;
		}
		boolean onBar = mouseY >= barTop() && mouseY <= barTop() + barHeight();
		grab = onBar ? mouseY - barTop() : barHeight() / 2;
		dragging = true;
		ui.capture(this);
		mouseDragged(ui, mouseX, mouseY);
		return true;
	}

	@Override
	public void mouseDragged(UiContext ui, double mouseX, double mouseY) {
		target = (float) ((mouseY - grab - y) / (height - barHeight())) * maximum();
		target = Math.max(0, Math.min(maximum(), target));
		position.set(target);
	}

	@Override
	public void mouseReleased(UiContext ui, double mouseX, double mouseY) {
		dragging = false;
	}
}
