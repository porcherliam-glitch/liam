package de.novaclient.feature.hud;

import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

public final class CpsModule extends TextHudModule {
	private final BoolSetting bars = bool("bars", "Balken für beide Tasten", true);
	private final BoolSetting record = bool("record", "Besten Wert zeigen", false);
	private final Anim leftBar = new Anim(0);
	private final Anim rightBar = new Anim(0);
	private int best;
	private final ClickCounter left = new ClickCounter();
	private final ClickCounter right = new ClickCounter();

	public CpsModule() {
		super("cps", "CPS", "Klicks pro Sekunde, links und rechts, mit Anzeige und Rekord.", 0.008, 0.151, false);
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
		best = Math.max(best, Math.max(leftCps(), rightCps()));
		return leftCps() + " | " + rightCps() + " CPS" + (record.on() ? "   Rekord " + best : "");
	}

	@Override
	protected float extraWidth() {
		return bars.on() ? 44 : 0;
	}

	@Override
	protected void drawExtra(Canvas canvas, Minecraft client, float x, float width, float height) {
		float middle = height / 2;
		for (int i = 0; i < 2; i++) {
			float share = (i == 0 ? leftBar : rightBar).glide(Math.min(1, (i == 0 ? leftCps() : rightCps()) / 16F), Anim.NORMAL);
			float y = middle - 5 + i * 6.5F;
			canvas.rect(x, y, width - 10, 3.5F, 1.75F, 0x24FFFFFF);
			if (share > 0.02F) {
				canvas.gradientX(x, y, Math.max(3.5F, (width - 10) * share), 3.5F, 1.75F, ThemeManager.accent(0), ThemeManager.accent(1));
			}
		}
	}
}
