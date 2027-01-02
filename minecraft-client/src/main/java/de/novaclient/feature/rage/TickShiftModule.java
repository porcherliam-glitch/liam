package de.novaclient.feature.rage;

import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import net.minecraft.client.Minecraft;

/** Saves time while you stand and spends it as a burst of speed. */
public final class TickShiftModule extends Module {
	private final NumberSetting boost = number("boost", "Wie viel schneller", 2.5, 1.2, 5, 0.1);
	private final NumberSetting store = number("store", "Höchstens sparen (Ticks)", 40, 5, 120, 5);
	private final NumberSetting gain = number("gain", "Sparen pro Tick (%)", 100, 20, 200, 10);
	private final BoolSetting fight = bool("fight", "Nur im Kampf ausgeben", false);
	private final BoolSetting show = bool("show", "Meldung, wenn voll", false);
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
		spending = moving && saved > 0 && (!fight.on() || Combat.target() != null);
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
}
