package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import de.novaclient.Modules;
import de.novaclient.fx.HeldItems;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemModelResolver.class)
abstract class ItemModelResolverMixin {
	@ModifyExpressionValue(method = "appendItemLayers",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
	private Object nova$ownLook(Object model, @Local(argsOnly = true) ItemStackRenderState state, @Local(argsOnly = true) ItemStack stack,
			@Local(argsOnly = true) ItemDisplayContext context, @Local(argsOnly = true) ItemOwner owner) {
		if (!(model instanceof Identifier original)) {
			return model;
		}
		if (HeldItems.isHand(context)) {
			((HeldItems.Holder) state).nova$hold(Modules.SWORDS.modelFor(stack, original, owner), stack.has(DataComponents.WEAPON));
			return Modules.TOTEM.model(stack, original);
		}
		return Modules.SWORDS.icon(stack, Modules.TOTEM.model(stack, original));
	}
}
