package de.novaclient.module;

import net.minecraft.client.Minecraft;

/** A module without settings. A mixin asks whether it is on. */
public final class SwitchModule extends Module {
	private final boolean rebuild;

	/** @param rebuild draws all chunks again after a change */
	public SwitchModule(String id, String name, Category category, String description, boolean rebuild) {
		super(id, name, category, description);
		this.rebuild = rebuild;
	}

	@Override
	protected void onEnable(Minecraft client) {
		onDisable(client);
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (rebuild && client.level != null) {
			client.levelRenderer.allChanged();
		}
	}
}
