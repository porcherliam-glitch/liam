package de.novaclient.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {
	@Accessor("rightClickDelay")
	int nova$rightClickDelay();

	@Accessor("rightClickDelay")
	void nova$setRightClickDelay(int ticks);
}
