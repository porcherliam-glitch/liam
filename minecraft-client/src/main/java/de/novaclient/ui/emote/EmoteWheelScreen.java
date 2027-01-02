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
	private final Anim pointer = new Anim(0);
	private final Anim pointing = new Anim(0);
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
		float ring = (INNER + OUTER) / 2 + 18;
		// The disk everything lies on, brighter towards the mouse
		canvas.shadow(centerX - OUTER, centerY - OUTER, OUTER * 2, OUTER * 2, OUTER, 34, 0x90000000);
		canvas.circle(centerX, centerY, OUTER, 0xD80D0D15);
		canvas.spot(centerX - OUTER, centerY - OUTER, OUTER * 2, OUTER * 2, OUTER, 0, (float) ui.mouseX(), (float) ui.mouseY(), 130, Colors.fade(ThemeManager.primary(), 0.30F));
		canvas.arc(centerX, centerY, OUTER, 1.6F, 0, 1, Colors.fade(ThemeManager.primary(), 0.85F), Colors.fade(ThemeManager.secondary(), 0.85F));
		canvas.arc(centerX, centerY, INNER + 12, 1, 0, 1, 0x28FFFFFF, 0x10FFFFFF);
		if (over >= 0) {
			// The pointer runs the shorter way around
			float wanted = (float) over / count;
			float away = ((wanted - pointer.get()) % 1 + 1.5F) % 1 - 0.5F;
			pointer.glide(pointer.get() + away, 14);
		}
		float seen = pointing.to(over >= 0, Anim.NORMAL);
		if (seen > 0.01F) {
			canvas.arc(centerX, centerY, INNER + 12, 3.5F, pointer.get() - 0.030F, 0.060F, Colors.fade(ThemeManager.primary(), seen), Colors.fade(ThemeManager.secondary(), seen));
		}
		for (int i = 0; i < count; i++) {
			float hover = hovers[i].to(i == over, Anim.FAST);
			// The buttons come out of the middle one after the other
			float late = Anim.easeOut(Math.clamp(opening.get() * 2 - i * 0.04F, 0, 1));
			double angle = i * Math.PI * 2 / count;
			float out = ring * (0.72F + 0.28F * late) + 3 * hover;
			float x = centerX + (float) Math.sin(angle) * out;
			float y = centerY - (float) Math.cos(angle) * out;
			float size = 19.5F + 4.5F * hover;
			if (hover > 0.01F) {
				canvas.shadow(x - size, y - size, size * 2, size * 2, size, 14, Colors.fade(ThemeManager.primary(), 0.65F * hover));
			}
			canvas.gradientDiagonal(x - size, y - size, size * 2, size * 2, size, Colors.mix(0xFF1B1B29, ThemeManager.primary(), hover), Colors.mix(0xFF14141E, ThemeManager.secondary(), hover));
			canvas.outline(x - size, y - size, size * 2, size * 2, size, canvas.hairline(), Colors.mix(0x30FFFFFF, 0xB0FFFFFF, hover));
			canvas.icon(EmoteModule.ALL[i][1], x, y, 16 + 4 * hover, Colors.mix(0xFFB4B6C8, 0xFFFFFFFF, hover));
		}
		canvas.circle(centerX, centerY, INNER - 2, 0xFF12121B);
		canvas.outline(centerX - INNER + 2, centerY - INNER + 2, INNER * 2 - 4, INNER * 2 - 4, INNER - 2, canvas.hairline(), 0x26FFFFFF);
		String icon = over < 0 ? "smile" : EmoteModule.ALL[over][1];
		canvas.iconGradient(icon, centerX, centerY - 22, 34, ThemeManager.primary(), ThemeManager.secondary());
		canvas.textMiddle(UiFont.SEMIBOLD, 14, over < 0 ? "Emotes" : EmoteModule.ALL[over][0], centerX, centerY + 12, 0xFFFFFFFF);
		canvas.textMiddle(UiFont.MEDIUM, 9, over < 0 ? "Zeige auf eines" : "Klick zum Abspielen", centerX, centerY + 29, ThemeManager.MUTED);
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
