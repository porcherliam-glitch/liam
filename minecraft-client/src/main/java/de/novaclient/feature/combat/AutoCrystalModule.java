package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Explosions;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Places end crystals next to an opponent and blows them up. */
public final class AutoCrystalModule extends TargetingModule {
	private final NumberSetting range = number("range", "Reichweite", 4.5, 3, 6, 0.1);
	private final NumberSetting targetRange = number("target_range", "Gegner suchen bis", 9, 4, 12, 0.5);
	private final NumberSetting minDamage = number("min_damage", "Mindest-Schaden", 5, 1, 20, 0.5);
	private final NumberSetting maxSelf = number("max_self", "Höchster Schaden an dir", 12, 1, 20, 0.5);
	private final NumberSetting placeDelay = number("place_delay", "Pause beim Setzen (Ticks)", 1, 0, 10, 1);
	private final NumberSetting breakDelay = number("break_delay", "Pause beim Zerstören (Ticks)", 1, 0, 10, 1);
	private int placeWait;
	private int breakWait;

	public AutoCrystalModule() {
		super("auto_crystal", "AutoCrystal", Category.COMBAT, "Setzt Endkristalle neben Gegner und sprengt sie.");
	}

	@Override
	public void onTick(Minecraft client) {
		placeWait--;
		breakWait--;
		if (client.screen != null || client.player.isUsingItem()) {
			return;
		}
		LivingEntity target = Targets.nearest(client, targetRange.get(), true, this::isTarget);
		if (target == null) {
			return;
		}
		if (breakWait <= 0 && blowUp(client, target)) {
			breakWait = breakDelay.asInt();
			return;
		}
		if (placeWait <= 0 && place(client, target)) {
			placeWait = placeDelay.asInt();
		}
	}

	private boolean isWorthIt(Minecraft client, LivingEntity target, Vec3 center) {
		double self = Explosions.damage(client.player, center, Explosions.CRYSTAL);
		return Explosions.damage(target, center, Explosions.CRYSTAL) >= minDamage.get() && self <= maxSelf.get() && self < client.player.getHealth() + client.player.getAbsorptionAmount() - 0.5;
	}

	private boolean blowUp(Minecraft client, LivingEntity target) {
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof EndCrystal crystal && crystal.isAlive() && Targets.reachDistance(client.player, crystal) <= range.get()
					&& isWorthIt(client, target, crystal.position())) {
				client.gameMode.attack(client.player, crystal);
				client.player.swing(InteractionHand.MAIN_HAND);
				return true;
			}
		}
		return false;
	}

	private boolean place(Minecraft client, LivingEntity target) {
		boolean offhand = client.player.getOffhandItem().is(Items.END_CRYSTAL);
		int slot = Hotbar.find(client, stack -> stack.is(Items.END_CRYSTAL));
		if (!offhand && slot < 0) {
			return false;
		}
		BlockPos best = null;
		double bestDamage = 0;
		BlockPos center = target.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -3, -4), center.offset(4, 2, 4))) {
			if (!canPlace(client, pos) || client.player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > range.get()) {
				continue;
			}
			Vec3 crystal = Vec3.atBottomCenterOf(pos.above());
			double damage = Explosions.damage(target, crystal, Explosions.CRYSTAL);
			if (damage > bestDamage && isWorthIt(client, target, crystal)) {
				best = pos.immutable();
				bestDamage = damage;
			}
		}
		if (best == null) {
			return false;
		}
		if (offhand) {
			Vec3 point = Vec3.atCenterOf(best).add(0, 0.5, 0);
			client.gameMode.useItemOn(client.player, InteractionHand.OFF_HAND, new BlockHitResult(point, Direction.UP, best, false));
			client.player.swing(InteractionHand.OFF_HAND);
		} else {
			Hotbar.useOn(client, best, Direction.UP, slot);
		}
		return true;
	}

	/** Crystals stand on obsidian or bedrock and need two free blocks. */
	public static boolean canPlace(Minecraft client, BlockPos pos) {
		BlockState state = client.level.getBlockState(pos);
		if (!state.is(Blocks.OBSIDIAN) && !state.is(Blocks.BEDROCK)) {
			return false;
		}
		BlockPos above = pos.above();
		return client.level.isEmptyBlock(above) && client.level.getEntities(null, new AABB(above).expandTowards(0, 1, 0)).stream().noneMatch(Entity::isAlive);
	}
}
