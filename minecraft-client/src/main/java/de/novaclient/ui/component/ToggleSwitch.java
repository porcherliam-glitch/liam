package de.novaclient.ui.component;

import java.util.function.BooleanSupplier;

import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;

/** An on/off switch. */
public final class ToggleSwitch extends Component {
	public static final float WIDTH = 32;
	public static final float HEIGHT = 18;

	private final BooleanSupplier state;
	private final Runnable toggle;
	private final Anim on;
	private final Anim hover = new Anim(0);

	public ToggleSwitch(BooleanSupplier state, Runnable toggle) {
		this.state = state;
		this.toggle = toggle;
		this.on = new Anim(state.getAsBoolean() ? 1 : 0);
	}

	/** Places the switch by its right edge and vertical middle. */
	public void place(float right, float centerY) {
		setBounds(right - WIDTH, centerY - HEIGHT / 2, WIDTH, HEIGHT);
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		float progress = on.to(state.getAsBoolean(), Anim.NORMAL);
		boolean over = ui.isOver(this);
		float glow = hover.to(over, Anim.FAST);
		if (over) {
			ui.hand();
		}
		int off = Colors.mix(0xFF2A2D3E, 0xFF363A4E, glow);
		if (progress > 0) {
			canvas.shadow(x + 2, y + 2, WIDTH - 4, HEIGHT - 4, 8, 7, Colors.fade(ThemeManager.primary(), 0.45F * progress));
		}
		canvas.gradientX(x, y, WIDTH, HEIGHT, HEIGHT / 2, Colors.mix(off, ThemeManager.accent(0), progress),
				Colors.mix(off, ThemeManager.accent(0.5F), progress));
		canvas.outline(x, y, WIDTH, HEIGHT, HEIGHT / 2, canvas.hairline(), Colors.mix(0x1CFFFFFF, 0x40FFFFFF, progress));
		// The knob gets a little longer while it moves.
		float stretch = (0.5F - Math.abs(progress - 0.5F)) * 5;
		float knob = HEIGHT - 6;
		float knobX = x + 3 + progress * (WIDTH - HEIGHT) - stretch / 2;
		canvas.shadow(knobX, y + 4, knob + stretch, knob, knob / 2, 4, 0x60000000);
		canvas.rect(knobX, y + 3, knob + stretch, knob, knob / 2, Colors.mix(0xFFC3C6D6, ThemeManager.onAccent(), progress));
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		// Slightly larger than it looks, so it is easy to hit.
		if (mouseX < x - 5 || mouseX > x + width + 5 || mouseY < y - 5 || mouseY > y + height + 5) {
			return false;
		}
		toggle.run();
		return true;
	}
}
