package de.novaclient.mixin;

import java.util.List;

import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ToastManager.class)
public interface ToastManagerAccessor {
	@Accessor("visibleToasts")
	List<?> nova$visible();
}
