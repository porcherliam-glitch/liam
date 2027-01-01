package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Explosions;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Places respawn anchors next to an opponent, charges them and sets them off. Not in the Nether. */
public final class AutoAnchorModule extends TargetingModule {
	private final NumberSetting range = number("range", "Reichweite", 4.5, 3, 5, 0.1);
	private final NumberSetting minDamage = number("min_damage", "Mindest-Schaden", 5, 1, 20, 0.5);
	private final NumberSetting maxSelf = number("max_self", "Höchster Schaden an dir", 12, 1, 20, 0.5);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 1, 0, 10, 1);
	private int wait;

	public AutoAnchorModule() {
		super("auto_anchor", "AutoAnchor", Category.COMBAT, "Setzt Seelenanker neben Gegner, lädt und zündet sie.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0 || client.screen != null || client.player.isUsingItem() || client.level.dimension() == Level.NETHER) {
			return;
		}
		LivingEntity target = Targets.nearest(client, range.get() + 3, true, this::isTarget);
		int glowstone = Hotbar.find(client, stack -> stack.is(Items.GLOWSTONE));
		if (target == null || glowstone < 0) {
			return;
		}
		BlockPos center = target.blockPosition();
		BlockPos best = null;
		double bestDamage = minDamage.get();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 2, 2))) {
			Vec3 middle = Vec3.atCenterOf(pos);
			BlockState state = client.level.getBlockState(pos);
			boolean anchor = state.is(Blocks.RESPAWN_ANCHOR);
			if (client.player.getEyePosition().distanceTo(middle) > range.get() || !anchor && (!state.canBeReplaced() || !isFree(client, pos))) {
				continue;
			}
			// An anchor that already stands there comes first.
			double damage = Explosions.damage(target, middle, Explosions.ANCHOR) + (anchor ? 100 : 0);
			double self = Explosions.damage(client.player, middle, Explosions.ANCHOR);
			if (damage > bestDamage && self <= maxSelf.get() && self < client.player.getHealth() + client.player.getAbsorptionAmount() - 0.5) {
				best = pos.immutable();
				bestDamage = damage;
			}
		}
		if (best == null) {
			return;
		}
		wait = delay.asInt() + 1;
		BlockState state = client.level.getBlockState(best);
		if (!state.is(Blocks.RESPAWN_ANCHOR)) {
			Hotbar.place(client, best, Hotbar.find(client, stack -> stack.is(Items.RESPAWN_ANCHOR)));
		} else if (state.getValue(RespawnAnchorBlock.CHARGE) == 0) {
			Hotbar.useOn(client, best, Direction.UP, glowstone);
		} else {
			int other = Hotbar.find(client, stack -> !stack.is(Items.GLOWSTONE) && !(stack.getItem() instanceof BlockItem));
			Hotbar.useOn(client, best, Direction.UP, other >= 0 ? other : client.player.getInventory().getSelectedSlot());
		}
	}

	private static boolean isFree(Minecraft client, BlockPos pos) {
		return client.level.getEntities(null, new AABB(pos)).stream().noneMatch(Entity::isAlive);
	}
}
