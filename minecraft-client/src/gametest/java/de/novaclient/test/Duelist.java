package de.novaclient.test;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** A player played by the server: sprints, circles, jumps for critical hits, blocks with a shield and hits back. */
final class Duelist extends FakePlayer {
	private final boolean shield;
	private Vec3 push;
	private int side = 1;
	private int turn;
	private int raise;
	private int lowered;
	int hits;

	Duelist(ServerLevel level, java.util.UUID id, String name, boolean shield) {
		super(level, new GameProfile(id, name));
		this.shield = shield;
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			setItemSlot(slot, new ItemStack(switch (slot) {
				case HEAD -> Items.DIAMOND_HELMET;
				case CHEST -> Items.DIAMOND_CHESTPLATE;
				case LEGS -> Items.DIAMOND_LEGGINGS;
				default -> Items.DIAMOND_BOOTS;
			}));
		}
		setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
		if (shield) {
			setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
		}
	}

	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		return false;
	}

	@Override
	public boolean isClientAuthoritative() {
		return false;
	}

	@Override
	public void knockback(double strength, double x, double z) {
		Vec3 before = getDeltaMovement();
		super.knockback(strength, x, z);
		// The game sends this to the client of a real player; here it has to be done by hand.
		push = getDeltaMovement();
		setDeltaMovement(before);
	}

	@Override
	public void tick() {
		// Normally done in the part of the tick that made-up players leave out
		if (invulnerableTime > 0) {
			invulnerableTime--;
		}
		if (push != null) {
			setDeltaMovement(push);
			push = null;
		}
		ServerPlayer enemy = level().getServer().getPlayerList().getPlayers().stream().filter(player -> player.isAlive() && player.level() == level()).findFirst().orElse(null);
		if (enemy != null && isAlive()) {
			think(enemy);
		}
		doTick();
	}

	private void think(ServerPlayer enemy) {
		Vec3 way = enemy.getEyePosition().subtract(getEyePosition());
		double flat = way.horizontalDistance();
		setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
		setYHeadRot(getYRot());
		setXRot((float) -Math.toDegrees(Math.atan2(way.y, flat)));
		if (--turn <= 0) {
			turn = 8 + getRandom().nextInt(18);
			side = getRandom().nextBoolean() ? 1 : -1;
		}
		boolean blocking = isUsingItem();
		zza = flat > 2.5 ? 1 : flat < 1.5 ? -0.6F : 0.3F;
		xxa = flat < 5 ? side * 0.9F : 0;
		setSprinting(!blocking && zza > 0.5F);
		setJumping(onGround() && (horizontalCollision || flat < 4 && getRandom().nextInt(14) == 0) || isInWater());
		// The shield goes up for a while and down for the own hit.
		if (shield && !getCooldowns().isOnCooldown(getOffhandItem())) {
			if (blocking && --raise <= 0) {
				stopUsingItem();
				lowered = 14;
			} else if (!blocking && --lowered <= 0 && flat < 5) {
				startUsingItem(InteractionHand.OFF_HAND);
				raise = 16 + getRandom().nextInt(12);
			}
		}
		if (!isUsingItem() && getAttackStrengthScale(0.5F) > 0.95F && Math.sqrt(distanceToSqr(enemy)) < 3.2 && hasLineOfSight(enemy) && getRandom().nextInt(3) == 0) {
			float before = enemy.getHealth() + enemy.getAbsorptionAmount();
			attack(enemy);
			swing(InteractionHand.MAIN_HAND, true);
			resetAttackStrengthTicker();
			if (enemy.getHealth() + enemy.getAbsorptionAmount() < before) {
				hits++;
			}
		}
	}

	/** Appears on the server and in the list of players. */
	void join(double x, double y, double z) {
		setPos(x, y, z);
		setHealth(getMaxHealth());
		getFoodData().setFoodLevel(20);
		level().getServer().getPlayerList().broadcastAll(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(java.util.List.of(this)));
		((ServerLevel) level()).addNewPlayer(this);
	}

	void copyArmor(ServerPlayer other) {
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			setItemSlot(slot, other.getItemBySlot(slot).copy());
		}
	}

	void leave() {
		((ServerLevel) level()).removePlayerImmediately(this, RemovalReason.DISCARDED);
		level().getServer().getPlayerList().broadcastAll(new net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket(java.util.List.of(getUUID())));
	}

	float far(ServerPlayer player) {
		return Mth.sqrt((float) distanceToSqr(player));
	}
}
