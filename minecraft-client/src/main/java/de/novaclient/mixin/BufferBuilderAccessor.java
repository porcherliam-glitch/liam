package de.novaclient.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BufferBuilder.class)
public interface BufferBuilderAccessor {
	@Accessor("vertices")
	int nova$vertices();

	@Accessor("buffer")
	ByteBufferBuilder nova$buffer();
}
