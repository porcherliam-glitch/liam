package de.liamclient.module;

import net.minecraft.client.Minecraft;

/** A feature that can be switched on and off in the menu. */
public abstract class Module {
	private final String id;
	private final String name;
	private boolean enabled;

	protected Module(String id, String name, boolean enabledByDefault) {
		this.id = id;
		this.name = name;
		this.enabled = enabledByDefault;
	}

	public String id() {
		return id;
	}

	public String name() {
		return name;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean value) {
		if (enabled == value) {
			return;
		}
		enabled = value;
		if (!value) {
			onDisable(Minecraft.getInstance());
		}
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	/** Called at the start of every client tick, also while disabled. */
	public void tick(Minecraft client) {
	}

	protected void onDisable(Minecraft client) {
	}
}
