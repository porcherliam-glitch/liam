package de.novaclient.ui.component;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.Modules;
import de.novaclient.config.ClientSettings;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.ModuleIcons;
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
		/** Name of another icon, or null. */
		private String picture;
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

	/** Something that is neither good nor bad. */
	public static void info(String title, String text) {
		add(new Toast(title, text, Icon.INFO, ThemeManager.primary()));
	}

	/** A module was switched with its key. */
	public static void module(String name, boolean on) {
		if (ClientSettings.INSTANCE.notifications()) {
			TOASTS.removeIf(toast -> toast.title.equals(name));
			Toast toast = new Toast(name, on ? "Eingeschaltet" : "Ausgeschaltet", on ? Icon.CHECK : Icon.CLOSE, on ? ThemeManager.SUCCESS : ThemeManager.ERROR);
			toast.picture = Modules.all().stream().filter(module -> module.name().equals(name)).findFirst().map(ModuleIcons::of).orElse(null);
			add(toast);
		}
	}

	private static void add(Toast toast) {
		TOASTS.add(toast);
		if (TOASTS.size() > 4) {
			TOASTS.removeFirst();
		}
	}

	public static void render(Canvas canvas, float screenWidth, float screenHeight) {
		long now = System.currentTimeMillis();
		TOASTS.removeIf(toast -> now > toast.until && toast.visible.get() <= 0.01F);
		for (int i = TOASTS.size() - 1, slot = 0; i >= 0; i--) {
			Toast toast = TOASTS.get(i);
			float visible = toast.visible.to(now < toast.until, Anim.NORMAL);
			float target = slot * 54;
			if (toast.place.get() < 0) {
				toast.place.set(target);
			}
			float offset = toast.place.glide(target, Anim.NORMAL);
			if (now < toast.until) {
				slot++;
			}
			float width = Math.max(190, 66 + Math.max(UiFont.SEMIBOLD.width(toast.title, 12), UiFont.MEDIUM.width(toast.text, 10.5F)));
			width = Math.min(width, 350);
			float eased = Anim.easeOut(visible);
			float x = screenWidth - width - 16 + (1 - eased) * 60;
			float y = screenHeight - 62 - offset;
			float left = Math.max(0, Math.min(1, (toast.until - now) / (float) LIFETIME_MILLIS));
			canvas.save();
			canvas.opacity(visible);
			canvas.scale(0.94F + 0.06F * eased, x + width, y + 23);
			canvas.shadow(x + 2, y + 8, width - 4, 42, 13, 20, 0x90000000);
			canvas.rect(x, y, width, 46, 13, Colors.fade(ThemeManager.background(), 0.94F));
			canvas.spot(x, y, width, 46, 13, 0, x + 22, y + 23, 110, Colors.fade(toast.color, 0.30F));
			canvas.outlineGradient(x, y, width, 46, 13, canvas.hairline(), Colors.fade(toast.color, 0.75F), 0x20FFFFFF);
			// The ring empties while the message stays.
			canvas.arc(x + 24, y + 23, 15, 2, 0, 1, 0x1EFFFFFF, 0x1EFFFFFF);
			canvas.arc(x + 24, y + 23, 15, 2, 0, left, toast.color, Colors.mix(toast.color, 0xFFFFFFFF, 0.3F));
			float pop = 1 + 0.5F * visible * (1 - visible) * 4 * (now < toast.until ? 1 : 0);
			if (toast.picture != null) {
				canvas.icon(toast.picture, x + 24, y + 23, 15 * pop, Colors.mix(toast.color, 0xFFFFFFFF, 0.25F));
			} else {
				canvas.icon(toast.icon, x + 24, y + 23, 15 * pop, Colors.mix(toast.color, 0xFFFFFFFF, 0.25F));
			}
			canvas.textCentered(UiFont.SEMIBOLD, 12, UiFont.SEMIBOLD.fit(toast.title, 12, width - 66), x + 50, y + 16.5F, ThemeManager.TEXT);
			canvas.textCentered(UiFont.MEDIUM, 10.5F, UiFont.MEDIUM.fit(toast.text, 10.5F, width - 66), x + 50, y + 30.5F, 0xFFA9ACBF);
			canvas.restore();
		}
	}
}
