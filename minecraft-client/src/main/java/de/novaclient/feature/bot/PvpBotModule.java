package de.novaclient.feature.bot;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.Modules;
import de.novaclient.feature.combat.TargetingModule;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import de.novaclient.util.Walker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

/** Fights by itself: walks to the next opponent, circles around and hits. */
public final class PvpBotModule extends TargetingModule {
	private final ModeSetting style = mode("style", "Art", "Schwert", "Kristall", "Streitkolben", "UHC", "SMP");
	private final NumberSetting range = number("range", "Gegner suchen bis", 24, 6, 48, 2);
	private final BoolSetting jump = bool("jump", "Springen für kritische Treffer", true);
	private final List<Module> helpers = new ArrayList<>();
	private LivingEntity target;
	private int direction = 1;
	private int turn;
	private int helpersFor = -1;

	public PvpBotModule() {
		super("pvp_bot", "PvP Bot", Category.BOTS, "Kämpft von selbst: Sword PvP, Crystal PvP, Mace PvP, UHC PvP oder SMP PvP.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onDisable(Minecraft client) {
		helpers.forEach(module -> module.setEnabled(false));
		helpers.clear();
		helpersFor = -1;
		target = null;
	}

	/** The matching modules run along and go off again with the bot. */
	private void chooseHelpers(Minecraft client) {
		if (helpersFor == style.index()) {
			return;
		}
		onDisable(client);
		helpersFor = style.index();
		List<Module> wanted = switch (style.index()) {
			case 0 -> List.of(Modules.AUTO_GAP, Modules.SHIELD_BREAKER, Modules.JUMP_RESET);
			case 1 -> List.of(Modules.AUTO_CRYSTAL, Modules.AUTO_TOTEM);
			case 2 -> List.of(Modules.MACE_SWAP, Modules.AUTO_TOTEM);
			case 3 -> List.of(Modules.AUTO_GAP, Modules.SHIELD_BREAKER);
			default -> List.of(Modules.AUTO_TOTEM, Modules.AUTO_GAP, Modules.SHIELD_BREAKER);
		};
		for (Module module : wanted) {
			if (!module.isEnabled()) {
				module.setEnabled(true);
				helpers.add(module);
			}
		}
	}

	@Override
	public void onTick(Minecraft client) {
		chooseHelpers(client);
		LocalPlayer player = client.player;
		if (client.screen != null) {
			return;
		}
		if (target == null || !target.isAlive() || target.isRemoved() || player.distanceTo(target) > range.get() + 4) {
			target = Targets.nearest(client, range.get(), true, this::isTarget);
			if (target == null) {
				return;
			}
		}
		if (player.isUsingItem()) {
			// While eating: away from the opponent
			face(player);
			Walker.press(false, true, false, false, false, false, false);
			return;
		}
		if (!player.getMainHandItem().has(DataComponents.WEAPON)) {
			int weapon = Hotbar.find(client, stack -> stack.is(ItemTags.SWORDS));
			weapon = weapon < 0 ? Hotbar.find(client, stack -> stack.is(ItemTags.AXES)) : weapon;
			if (weapon >= 0) {
				Hotbar.select(client, weapon);
			}
		}
		if (style.index() == 2 && player.onGround() && player.distanceTo(target) < 6) {
			int charge = Hotbar.find(client, stack -> stack.is(Items.WIND_CHARGE));
			if (charge >= 0 && --turn < -30) {
				player.jumpFromGround();
				Hotbar.useLooking(client, charge, player.getYRot(), 90);
				turn = 0;
				return;
			}
		}
		double away = Targets.reachDistance(player, target);
		double wanted = style.index() == 1 ? 3.5 : 2.6;
		face(player);
		if (player.horizontalCollision || --turn < -40) {
			direction = -direction;
			turn = player.getRandom().nextInt(20);
		}
		boolean near = away < wanted + 0.6;
		boolean hop = player.onGround() && (player.horizontalCollision || jump.on() && near && style.index() != 1 && player.getAttackStrengthScale(0) > 0.6F);
		Walker.press(away > wanted, away < wanted - 1, near && direction > 0, near && direction < 0, hop || player.isInWater(), false, !near);
		boolean falling = !jump.on() || style.index() == 1 || player.fallDistance > 0 && !player.onGround() || player.isInWater();
		if (away <= 3 && Targets.ready(client) && falling && player.hasLineOfSight(target)) {
			Targets.attack(client, target);
		}
	}

	private void face(LocalPlayer player) {
		float[] rotation = Targets.rotationTo(player, target);
		player.setYRot(player.getYRot() + Mth.wrapDegrees(rotation[0] - player.getYRot()) * 0.6F);
		player.setXRot(player.getXRot() + (rotation[1] - player.getXRot()) * 0.6F);
	}
}
