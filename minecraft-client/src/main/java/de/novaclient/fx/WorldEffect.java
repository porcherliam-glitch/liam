package de.novaclient.fx;

import net.minecraft.client.Minecraft;

/** A module that draws glowing shapes into the world. Called every frame while enabled. */
public interface WorldEffect {
	void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick);

	/** True for modules that do something once and are off again while their effect still fades. */
	default boolean drawsWhileOff() {
		return false;
	}
}
