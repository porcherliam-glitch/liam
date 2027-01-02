package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.RangeSetting;
import de.novaclient.util.Explosions;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class CrystalMacroModule extends Module {
	private final RangeSetting placeDelay = range("place_delay", "Pause beim Setzen (Ticks)", 1, 1, 0, 10, 1);
	private final RangeSetting hitDelay = range("hit_delay", "Pause beim Schlagen (Ticks)", 1, 1, 0, 10, 1);
	private final ModeSetting when = mode("when", "Wann", "Rechtsklick halten", "Immer mit Kristall in der Hand");
	private final BoolSetting obsidian = bool("obsidian", "Auf normalem Boden zuerst Obsidian setzen", false);
	private final NumberSetting maxSelf = number("max_self", "Höchster Schaden an dir", 20, 1, 36, 1);
	private final BoolSetting totem = bool("totem", "Aufhören, wenn du sonst stirbst", true);
	private int placeWait;
	private int hitWait;

	public CrystalMacroModule() {
		super("crystal_macro", "Crystal Macro", Category.COMBAT, "Setzt und zündet Kristalle im Wechsel, solange du Rechtsklick hältst (Crystal Tap, CrystalXIM).");
	}

	@Override
	public void onTick(Minecraft client) {
		placeWait--;
		hitWait--;
		boolean other = !client.player.getMainHandItem().is(Items.END_CRYSTAL) && client.player.getOffhandItem().is(Items.END_CRYSTAL);
		InteractionHand hand = other ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		if (client.screen != null || when.index() == 0 && !client.options.keyUse.isDown() || !client.player.getItemInHand(hand).is(Items.END_CRYSTAL)) {
			return;
		}
		if (client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof EndCrystal crystal) {
			if (hitWait <= 0 && !isDeadly(client, crystal.position())) {
				client.gameMode.attack(client.player, crystal);
				client.player.swing(InteractionHand.MAIN_HAND);
				hitWait = hitDelay.randomInt() + 1;
			}
		} else if (placeWait <= 0 && client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
			if (AutoCrystalModule.canPlace(client, hit.getBlockPos())) {
				if (isDeadly(client, Vec3.atBottomCenterOf(hit.getBlockPos().above()))) {
					return;
				}
				client.gameMode.useItemOn(client.player, hand, hit);
				client.player.swing(hand);
				placeWait = placeDelay.randomInt() + 1;
			} else if (obsidian.on() && hit.getDirection() == Direction.UP && !client.level.getBlockState(hit.getBlockPos()).is(Blocks.OBSIDIAN)) {
				int slot = Hotbar.find(client, stack -> stack.is(Items.OBSIDIAN));
				if (slot >= 0) {
					Hotbar.with(client, slot, () -> client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit));
					client.player.swing(InteractionHand.MAIN_HAND);
					placeWait = placeDelay.randomInt() + 1;
				}
			}
		}
	}

	private boolean isDeadly(Minecraft client, Vec3 place) {
		if (Explosions.damage(client.player, place, Explosions.CRYSTAL) > maxSelf.get()) {
			return true;
		}
		return totem.on() && Hotbar.count(client, Items.TOTEM_OF_UNDYING) == 0 && !client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
				&& Explosions.damage(client.player, place, Explosions.CRYSTAL) >= client.player.getHealth() + client.player.getAbsorptionAmount();
	}
}
