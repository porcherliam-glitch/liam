package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Explosions;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Charges a respawn anchor and sets it off, both while looking at it. */
public final class AnchorMacroModule extends Module {
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 2, 1, 10, 1);
	private final NumberSetting charges = number("charges", "Ladungen", 1, 1, 4, 1);
	private final BoolSetting explode = bool("explode", "Danach zünden", true);
	private final BoolSetting safe = bool("safe", "Nicht zünden, wenn du selbst stirbst", true);
	private int wait;

	public AnchorMacroModule() {
		super("anchor_macro", "Anchor Macro", Category.COMBAT, "Lädt den Seelenanker vor dir auf und zündet ihn.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0 || client.screen != null || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockState state = client.level.getBlockState(hit.getBlockPos());
		if (!state.is(Blocks.RESPAWN_ANCHOR)) {
			return;
		}
		if (state.getValue(RespawnAnchorBlock.CHARGE) < charges.asInt()) {
			int slot = Hotbar.find(client, stack -> stack.is(Items.GLOWSTONE));
			if (slot >= 0) {
				use(client, hit, slot);
			}
		} else if (explode.on() && client.level.dimension() != Level.NETHER) {
			if (safe.on() && Explosions.damage(client.player, Vec3.atCenterOf(hit.getBlockPos()), Explosions.ANCHOR) >= client.player.getHealth() + client.player.getAbsorptionAmount()) {
				return;
			}
			// Anything but glowstone sets it off.
			int slot = Hotbar.find(client, stack -> !stack.is(Items.GLOWSTONE) && !(stack.getItem() instanceof BlockItem));
			use(client, hit, slot >= 0 ? slot : client.player.getInventory().getSelectedSlot());
		}
	}

	private void use(Minecraft client, BlockHitResult hit, int slot) {
		Hotbar.with(client, slot, () -> {
			client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
			client.player.swing(InteractionHand.MAIN_HAND);
		});
		wait = delay.asInt();
	}
}
