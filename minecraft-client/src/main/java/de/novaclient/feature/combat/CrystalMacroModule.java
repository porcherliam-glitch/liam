package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Places and hits crystals where you look, as long as you hold the right mouse button. */
public final class CrystalMacroModule extends Module {
	private final NumberSetting placeDelay = number("place_delay", "Pause beim Setzen (Ticks)", 1, 0, 10, 1);
	private final NumberSetting hitDelay = number("hit_delay", "Pause beim Schlagen (Ticks)", 1, 0, 10, 1);
	private int placeWait;
	private int hitWait;

	public CrystalMacroModule() {
		super("crystal_macro", "Crystal Macro", Category.COMBAT, "Rechtsklick halten: setzt und zündet Kristalle im Wechsel (Crystal Tap, CrystalXIM).");
	}

	@Override
	public void onTick(Minecraft client) {
		placeWait--;
		hitWait--;
		if (client.screen != null || !client.options.keyUse.isDown() || !client.player.getMainHandItem().is(Items.END_CRYSTAL)) {
			return;
		}
		if (client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof EndCrystal) {
			if (hitWait <= 0) {
				client.gameMode.attack(client.player, hit.getEntity());
				client.player.swing(InteractionHand.MAIN_HAND);
				hitWait = hitDelay.asInt() + 1;
			}
		} else if (placeWait <= 0 && client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
				&& AutoCrystalModule.canPlace(client, hit.getBlockPos())) {
			client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
			client.player.swing(InteractionHand.MAIN_HAND);
			placeWait = placeDelay.asInt() + 1;
		}
	}
}
