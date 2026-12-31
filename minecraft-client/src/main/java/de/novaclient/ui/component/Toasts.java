package de.novaclient.ui.component;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.config.ClientSettings;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** Short messages in the lower right corner. */
public final class Toasts {
	private static final long LIFETIME_MILLIS = 2600;
	private static final List<Toast> TOASTS = new ArrayList<>();

	private static final class Toast {
		private final String title;
		private final String text;
		private final Icon icon;
		private final int color;
		private final long until = System.currentTimeMillis() + LIFETIME_MILLIS;
		private final Anim visible = new Anim(0);
		private final Anim place = new Anim(-1);

		private Toast(String title, String text, Icon icon, int color) {
			this.title = title;
			this.text = text;
			this.icon = icon;
			this.color = color;
		}
	}

	private Toasts() {
	}

	public static void success(String title, String text) {
		add(new Toast(title, text, Icon.CHECK, ThemeManager.SUCCESS));
	}

	public static void error(String title, String text) {
		add(new Toast(title, text, Icon.WARNING, ThemeManager.ERROR));
	}

	/** A module was switched with its key. */
	public static void module(String name, boolean on) {
		if (ClientSettings.INSTANCE.notifications()) {
			TOASTS.removeIf(toast -> toast.title.equals(name));
			add(new Toast(name, on ? "Eingeschaltet" : "Ausgeschaltet", on ? Icon.CHECK : Icon.CLOSE,
					on ? ThemeManager.SUCCESS : ThemeManager.ERROR));
		}
	}

	private static void add(Toast toast) {
		TOASTS.add(toast);
		if (TOASTS.size() > 3) {
			TOASTS.removeFirst();
		}
	}

	public static void render(Canvas canvas, float screenWidth, float screenHeight) {
		long now = System.currentTimeMillis();
		TOASTS.removeIf(toast -> now > toast.until && toast.visible.get() <= 0.01F);
		for (int i = TOASTS.size() - 1, slot = 0; i >= 0; i--) {
			Toast toast = TOASTS.get(i);
			float visible = toast.visible.to(now < toast.until, Anim.NORMAL);
			float target = slot * 48;
			if (toast.place.get() < 0) {
				toast.place.set(target);
			}
			float offset = toast.place.glide(target, Anim.NORMAL);
			if (now < toast.until) {
				slot++;
			}
			float width = Math.max(170, 54 + Math.max(UiFont.SEMIBOLD.width(toast.title, 11.5F), UiFont.MEDIUM.width(toast.text, 10)));
			width = Math.min(width, 330);
			float x = screenWidth - width - 14 + (1 - Anim.easeOut(visible)) * 40;
			float y = screenHeight - 56 - offset;
			canvas.save();
			canvas.opacity(visible);
			canvas.shadow(x, y + 6, width, 42, 11, 18, 0x80000000);
			canvas.rect(x, y, width, 42, 11, Colors.fade(ThemeManager.raised(), 0.96F));
			canvas.outline(x, y, width, 42, 11, canvas.hairline(), ThemeManager.LINE_STRONG);
			canvas.rect(x + 9, y + 9, 24, 24, 8, Colors.fade(toast.color, 0.16F));
			canvas.icon(toast.icon, x + 21, y + 21, 14, toast.color);
			canvas.textCentered(UiFont.SEMIBOLD, 11.5F, UiFont.SEMIBOLD.fit(toast.title, 11.5F, width - 54), x + 42, y + 15, ThemeManager.TEXT);
			canvas.textCentered(UiFont.MEDIUM, 10, UiFont.MEDIUM.fit(toast.text, 10, width - 54), x + 42, y + 28.5F, ThemeManager.MUTED);
			canvas.restore();
		}
	}

}
