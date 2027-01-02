package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Aim;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class AutoShieldModule extends TargetingModule {
	private final NumberSetting range = number("range", "Ab Entfernung", 4, 2, 8, 0.5);
	private final BoolSetting onlySwinging = bool("only_swinging", "Nur wenn der Gegner zuschlägt", false);
	private final BoolSetting arrows = bool("arrows", "Gegen Pfeile, Dreizacke und Feuerbälle", true);
	private final BoolSetting creepers = bool("creepers", "Gegen Creeper, die gleich explodieren", true);
	private final BoolSetting axes = bool("axes", "Nicht gegen Äxte (sie brechen den Schild)", false);
	private final NumberSetting hold = number("hold", "Danach oben halten (Ticks)", 6, 1, 40, 1);
	private final BoolSetting face = bool("face", "Zur Gefahr drehen", true);
	private boolean holding;
	private int release;

	public AutoShieldModule() {
		super("auto_shield", "Auto Shield", Category.COMBAT, "Hebt den Schild, wenn ein Gegner nah ist.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		stop(client);
	}

	private void stop(Minecraft client) {
		if (holding) {
			client.options.keyUse.setDown(false);
			holding = false;
		}
	}

	/** Something that will hit you within the next ticks. */
	private Entity danger(Minecraft client) {
		for (Entity entity : client.level.getEntities(client.player, client.player.getBoundingBox().inflate(24))) {
			if (creepers.on() && entity instanceof Creeper creeper && creeper.getSwelling(1) > 0.35F && creeper.distanceTo(client.player) < 7) {
				return entity;
			}
			if (arrows.on() && entity instanceof Projectile projectile && projectile.getOwner() != client.player && entity.getDeltaMovement().length() > 0.35) {
				Vec3 way = entity.getDeltaMovement().scale(12);
				if (client.player.getBoundingBox().inflate(0.6).clip(entity.position(), entity.position().add(way)).isPresent()) {
					return entity;
				}
			}
		}
		return null;
	}

	@Override
	public void onTick(Minecraft client) {
		boolean shield = client.player.getOffhandItem().is(Items.SHIELD) || client.player.getMainHandItem().is(Items.SHIELD);
		LivingEntity target = shield && client.screen == null ? pick(client, range.get(), false) : null;
		if (target != null && axes.on() && target.getMainHandItem().is(ItemTags.AXES)) {
			target = null;
		}
		Entity flying = shield && client.screen == null ? danger(client) : null;
		if (face.on() && flying != null) {
			Aim.at(Aim.FIGHT, flying.getBoundingBox().getCenter(), 90);
		}
		boolean danger = (flying != null || target != null) && !client.player.getCooldowns().isOnCooldown(new ItemStack(Items.SHIELD)) && !client.options.keyAttack.isDown()
				&& (flying != null || !onlySwinging.on() || target.swinging);
		if (danger) {
			release = hold.asInt();
			holding = true;
			client.options.keyUse.setDown(true);
		} else if (holding && --release <= 0) {
			stop(client);
		}
	}
}
