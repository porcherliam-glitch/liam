package de.novaclient.util;

import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;

/** How much an explosion hurts. */
public final class Explosions {
	public static final double CRYSTAL = 6;
	public static final double ANCHOR = 5;

	private Explosions() {
	}

	/** Damage of an explosion with armor, enchantments and effects, as the game calculates it. */
	public static double damage(LivingEntity entity, Vec3 center, double power) {
		double reach = power * 2;
		double distance = Math.sqrt(entity.distanceToSqr(center)) / reach;
		if (distance > 1) {
			return 0;
		}
		double impact = (1 - distance) * ServerExplosion.getSeenPercent(center, entity);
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
