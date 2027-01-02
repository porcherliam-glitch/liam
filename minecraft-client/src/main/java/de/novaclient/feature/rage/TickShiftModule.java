package de.novaclient.feature.rage;

import de.novaclient.fx.Combat;
import de.novaclient.fx.Marks;
import de.novaclient.fx.ScreenOverlay;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** Saves time while you stand and spends it as a burst of speed. */
public final class TickShiftModule extends Module implements ScreenOverlay {
	private final NumberSetting boost = number("boost", "Wie viel schneller", 2.5, 1.2, 5, 0.1);
	private final NumberSetting store = number("store", "Höchstens sparen (Ticks)", 40, 5, 120, 5);
	private final NumberSetting gain = number("gain", "Sparen pro Tick (%)", 100, 20, 200, 10);
	private final BoolSetting fight = bool("fight", "Nur im Kampf ausgeben", false);
	private final BoolSetting show = bool("show", "Meldung, wenn voll", false);
	private final BoolSetting gauge = bool("gauge", "Ladung am Fadenkreuz zeigen", true);
	private final BoolSetting key = bool("key", "Erst ausgeben, wenn du sprintest", false);
	private double saved;
	private boolean spending;

	public TickShiftModule() {
		super("tick_shift", "Tick Shift", Category.RAGE, "Stehen lädt auf, Loslaufen gibt einen kurzen Zeit-Schub.");
	}

	@Override
	protected void onEnable(Minecraft client) {
		saved = 0;
	}

	/** For the test. */
	public double saved() {
		return saved;
	}

	@Override
	public void onTick(Minecraft client) {
		boolean moving = client.player.input.getMoveVector().lengthSquared() > 0 || client.player.getDeltaMovement().horizontalDistance() > 0.05;
		spending = moving && saved > 0 && (!fight.on() || Combat.target() != null) && (!key.on() || client.player.isSprinting());
		if (spending) {
			saved = Math.max(0, saved - (boost.get() - 1) / boost.get());
		} else if (!moving && saved < store.get()) {
			saved = Math.min(store.get(), saved + gain.get() / 100);
			if (show.on() && saved >= store.get()) {
				Toasts.success(name(), "Voll aufgeladen");
			}
		}
	}

	/** Read by the mixin of the clock. */
	public float factor() {
		return isEnabled() && spending && Minecraft.getInstance().screen == null ? boost.asFloat() : 1;
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		if (gauge.on() && saved > 1) {
			float share = (float) (saved / store.get());
			Marks.gauge(canvas, width, height, share, "zap", spending ? "Schub" : Math.round(share * 100) + " %", spending ? ThemeManager.WARNING : share >= 0.99F ? ThemeManager.SUCCESS : ThemeManager.primary());
		}
	}
}
