package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Aim;
import de.novaclient.util.Ballistics;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class AutoBowModule extends TargetingModule {
	private final boolean trident;
	private final NumberSetting ticks;
	private final BoolSetting crossbow = bool("crossbow", "Auch Armbrust von selbst fertig laden", true);
	private final BoolSetting aim = bool("aim", "Auf Gegner zielen", false);
	private final NumberSetting range = number("range", "Reichweite beim Zielen", 40, 10, 80, 5);
	private final NumberSetting speed = number("speed", "Kamera-Tempo", 60, 5, 100, 5);
	private final BoolSetting patient = bool("patient", "Erst loslassen, wenn das Ziel getroffen wird", true);

	public AutoBowModule(boolean trident) {
		super(trident ? "trident_assist" : "auto_bow", trident ? "Trident Assist" : "Auto Bow", Category.COMBAT,
				trident ? "Wirft den Dreizack, sobald er bereit ist, und zielt auf Wunsch." : "Schießt den Bogen ab, sobald er gespannt ist, und zielt auf Wunsch.");
		this.trident = trident;
		range.showIf(aim::on);
		speed.showIf(aim::on);
		patient.showIf(aim::on);
		crossbow.showIf(() -> !trident);
		ticks = number("ticks", trident ? "Ausholen (Ticks)" : "Spannen (Ticks)", trident ? 10 : 20, trident ? 10 : 3, 25, 1);
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (!trident && crossbow.on() && player.isUsingItem() && player.getUseItem().getItem() instanceof CrossbowItem) {
			if (player.getTicksUsingItem() > CrossbowItem.getChargeDuration(player.getUseItem(), player)) {
				client.gameMode.releaseUsingItem(player);
			}
			return;
		}
		if (!player.isUsingItem() || !(trident ? player.getUseItem().is(Items.TRIDENT) : player.getUseItem().getItem() instanceof BowItem)) {
			return;
		}
		LivingEntity target = aim.on() ? pick(client, range.get(), false) : null;
		if (target != null) {
			aim(player, target);
		}
		if (player.getTicksUsingItem() >= ticks.asInt() && (target == null || !patient.on() || Aim.error() < 2.5F)) {
			client.gameMode.releaseUsingItem(player);
		}
	}

	/** Leads the target and holds higher the further it is away. */
	private void aim(LocalPlayer player, LivingEntity target) {
		double power = trident ? 2.5 : 3.0 * Math.max(0.2, BowItem.getPowerForTime(ticks.asInt()));
		Aim.at(Aim.FIGHT, partialTick -> {
			Vec3 at = target.getPosition(partialTick).add(0, target.getBbHeight() * 0.7, 0);
			return Ballistics.lead(player.getEyePosition(partialTick), at, Targets.movement(target), power, 0.05);
		}, speed.asFloat());
	}
}
