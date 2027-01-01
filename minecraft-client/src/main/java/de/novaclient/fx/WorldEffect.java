package de.novaclient.fx;

import net.minecraft.client.Minecraft;

/** A module that draws glowing shapes into the world. Called every frame while enabled. */
public interface WorldEffect {
	void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick);
}
