package de.novaclient.module;

import de.novaclient.ui.component.Toasts;
import net.minecraft.client.Minecraft;

/** A module that does one thing when its key is pressed and switches itself off again. */
public abstract class OneShotModule extends Module {
	private int step;
	private int wait;

	protected OneShotModule(String id, String name, Category category, String description) {
		super(id, name, category, description);
	}

	@Override
	public final boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		step = 0;
		wait = 0;
	}

	@Override
	public final void onTick(Minecraft client) {
		if (--wait > 0) {
			return;
		}
		if (!step(client, step++)) {
			setEnabled(false);
		}
	}

	/** Waits before the next step. */
	protected final void pause(int ticks) {
		wait = ticks;
	}

	/** Tells why it does not work and ends. */
	protected final boolean fail(String why) {
		Toasts.error(name(), why);
		return false;
	}

	/** @return false when finished */
	protected abstract boolean step(Minecraft client, int step);
}
