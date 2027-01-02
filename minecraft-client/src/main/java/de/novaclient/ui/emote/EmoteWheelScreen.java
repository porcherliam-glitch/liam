package de.novaclient.ui.emote;

import java.util.stream.Stream;

import de.novaclient.feature.cosmetic.EmoteModule;
import de.novaclient.fx.SoundFx;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.NovaScreen;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** Twenty emotes around the mouse. A click plays one, Escape or a click in the middle closes the wheel. */
public final class EmoteWheelScreen extends NovaScreen {
	private static final float INNER = 74;
	private static final float OUTER = 190;
	private final EmoteModule module;
	private final Anim[] hovers = Stream.generate(() -> new Anim(0)).limit(EmoteModule.ALL.length).toArray(Anim[]::new);
	private int over = -1;
	private int before = -1;
	private float centerX;
	private float centerY;

	public EmoteWheelScreen(EmoteModule module) {
		super("Emotes");
		this.module = module;
	}

	@Override
	protected void layout(float screenWidth, float screenHeight) {
		centerX = screenWidth / 2;
		centerY = screenHeight / 2;
	}

	private int at(double x, double y) {
		double dx = x - centerX;
		double dy = y - centerY;
		if (Math.sqrt(dx * dx + dy * dy) < INNER * 0.55) {
			return -1;
		}
		// Straight up is the first one, then clockwise
		double turn = (Math.atan2(dx, -dy) / (Math.PI * 2) + 1 + 0.5 / EmoteModule.ALL.length) % 1;
		return (int) (turn * EmoteModule.ALL.length);
	}

	@Override
	protected void draw(float screenWidth, float screenHeight) {
		Canvas canvas = ui.canvas();
		float open = Anim.easeOut(opening.get());
		canvas.save();
		canvas.opacity(opening.get());
		canvas.rect(0, 0, screenWidth, screenHeight, 0, 0x66000008);
		canvas.scale(0.86F + 0.14F * open, centerX, centerY);
		over = at(ui.mouseX(), ui.mouseY());
		if (over != before) {
			before = over;
			if (over >= 0) {
				SoundFx.menuTick();
			}
		}
		if (over >= 0) {
			ui.hand();
		}
		int count = EmoteModule.ALL.length;
		float middle = (INNER + OUTER) / 2;
		float thick = OUTER - INNER;
		canvas.arc(centerX, centerY, OUTER + 6, 2, 0, 1, Colors.fade(ThemeManager.primary(), 0.7F), Colors.fade(ThemeManager.secondary(), 0.7F));
		canvas.arc(centerX, centerY, INNER - 6, 1.5F, 0, 1, Colors.fade(ThemeManager.primary(), 0.5F), Colors.fade(ThemeManager.secondary(), 0.5F));
		for (int i = 0; i < count; i++) {
			float hover = hovers[i].to(i == over, Anim.FAST);
			float from = (i - 0.5F) / count + 0.0016F;
			float sweep = 1F / count - 0.0032F;
			float out = middle + 7 * hover;
			int top = Colors.mix(0xE0141420, ThemeManager.primary(), 0.85F * hover);
			int bottom = Colors.mix(0xE01A1A28, ThemeManager.secondary(), 0.85F * hover);
			canvas.arc(centerX, centerY, out, thick, from, sweep, top, bottom);
			double angle = i * Math.PI * 2 / count;
			float x = centerX + (float) Math.sin(angle) * (out + 20);
			float y = centerY - (float) Math.cos(angle) * (out + 20);
			canvas.icon(EmoteModule.ALL[i][1], x, y, 17 + 4 * hover, Colors.mix(ThemeManager.MUTED, 0xFFFFFFFF, 0.35F + 0.65F * hover));
			float tx = centerX + (float) Math.sin(angle) * (out - 24);
			float ty = centerY - (float) Math.cos(angle) * (out - 24);
			canvas.textMiddle(UiFont.MEDIUM, 7.5F, EmoteModule.ALL[i][0], tx, ty, Colors.mix(ThemeManager.MUTED, 0xFFFFFFFF, hover));
		}
		canvas.circle(centerX, centerY, INNER - 12, 0xF00E0E16);
		String title = over < 0 ? "Emotes" : EmoteModule.ALL[over][0];
		canvas.textMiddle(UiFont.SEMIBOLD, 14, title, centerX, centerY - 6, 0xFFFFFFFF);
		canvas.textMiddle(UiFont.MEDIUM, 9, over < 0 ? "Wähle eins aus" : "Klick zum Abspielen", centerX, centerY + 11, ThemeManager.MUTED);
		canvas.restore();
	}

	@Override
	protected boolean pressed(double mouseX, double mouseY, int button, boolean doubleClick) {
		int chosen = at(mouseX, mouseY);
		if (chosen >= 0 && button == 0) {
			SoundFx.menu("click");
			module.play(EmoteModule.ALL[chosen][0]);
		}
		onClose();
		return true;
	}

	@Override
	public void removed() {
		super.removed();
		module.cancel();
	}
}
