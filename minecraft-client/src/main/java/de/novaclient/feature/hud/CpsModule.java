package de.novaclient.feature.hud;

import de.novaclient.ui.render.Icon;
import net.minecraft.client.Minecraft;

public final class CpsModule extends TextHudModule {
	private final ClickCounter left = new ClickCounter();
	private final ClickCounter right = new ClickCounter();

	public CpsModule() {
		super("cps", "CPS", "Klicks pro Sekunde, links und rechts.", Icon.MOUSE, 0.008, 0.151, false);
	}

	/** Called by the mouse mixin for every button press while playing. */
	public void onMousePress(int button) {
		if (button == 0) {
			left.click(System.currentTimeMillis());
		} else if (button == 1) {
			right.click(System.currentTimeMillis());
		}
	}

	public int leftCps() {
		return left.count(System.currentTimeMillis());
	}

	public int rightCps() {
		return right.count(System.currentTimeMillis());
	}

	@Override
	protected String text(Minecraft client) {
		return leftCps() + " | " + rightCps() + " CPS";
	}
}
