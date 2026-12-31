package de.novaclient.module;

import net.minecraft.client.Minecraft;

/** A module that draws into the world. Called every frame while enabled, using {@code Gizmos}. */
public interface WorldOverlay {
	void renderWorld(Minecraft client, float partialTick);
}
