package de.novaclient.util;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** How much an explosion hurts. */
public final class Explosions {
	public static final double CRYSTAL = 6;
	public static final double ANCHOR = 5;

	private Explosions() {
	}

	/** Share of the body that nothing protects, counted like the game does it. */
	private static double seen(LivingEntity entity, AABB box, Vec3 center) {
		double stepX = 1 / ((box.maxX - box.minX) * 2 + 1);
		double stepY = 1 / ((box.maxY - box.minY) * 2 + 1);
		double stepZ = 1 / ((box.maxZ - box.minZ) * 2 + 1);
		double shiftX = (1 - Math.floor(1 / stepX) * stepX) / 2;
		double shiftZ = (1 - Math.floor(1 / stepZ) * stepZ) / 2;
		int free = 0;
		int all = 0;
		for (double x = 0; x <= 1; x += stepX) {
			for (double y = 0; y <= 1; y += stepY) {
				for (double z = 0; z <= 1; z += stepZ) {
					Vec3 point = new Vec3(Mth.lerp(x, box.minX, box.maxX) + shiftX, Mth.lerp(y, box.minY, box.maxY), Mth.lerp(z, box.minZ, box.maxZ) + shiftZ);
					BlockHitResult hit = entity.level().clip(new ClipContext(point, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
					// A block that explodes, such as an anchor, is gone by then and protects nobody.
					free += hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(BlockPos.containing(center)) ? 1 : 0;
					all++;
				}
			}
		}
		return all == 0 ? 0 : (double) free / all;
	}

	/** Damage of an explosion with armor, enchantments and effects, as the game calculates it. */
	public static double damage(LivingEntity entity, Vec3 center, double power) {
		return damage(entity, entity.getBoundingBox(), center, power);
	}

	/** The same for a place where the creature will stand in a moment. */
	public static double damage(LivingEntity entity, AABB box, Vec3 center, double power) {
		double reach = power * 2;
		double distance = new Vec3((box.minX + box.maxX) / 2, box.minY, (box.minZ + box.maxZ) / 2).distanceTo(center) / reach;
		if (distance > 1) {
			return 0;
		}
		double impact = (1 - distance) * seen(entity, box, center);
		double damage = (impact * impact + impact) / 2 * 7 * reach + 1;
		if (entity instanceof Player) {
			damage = switch (entity.level().getDifficulty()) {
				case PEACEFUL -> 0;
				case EASY -> Math.min(damage / 2 + 1, damage);
				case NORMAL -> damage;
				case HARD -> damage * 1.5;
			};
		}
		double armor = entity.getArmorValue();
		double toughness = entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
		damage *= 1 - Mth.clamp(armor - damage / (2 + toughness / 4), armor / 5, 20) / 25;
		MobEffectInstance resistance = entity.getEffect(MobEffects.RESISTANCE);
		if (resistance != null) {
			damage *= Math.max(0, 1 - (resistance.getAmplifier() + 1) * 0.2);
		}
		int protection = 0;
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			if (slot.isArmor()) {
				for (var enchantment : entity.getItemBySlot(slot).getEnchantments().entrySet()) {
					protection += enchantment.getKey().is(Enchantments.PROTECTION) ? enchantment.getIntValue()
							: enchantment.getKey().is(Enchantments.BLAST_PROTECTION) ? enchantment.getIntValue() * 2 : 0;
				}
			}
		}
		return damage * (1 - Math.min(20, protection) / 25.0);
	}
}
