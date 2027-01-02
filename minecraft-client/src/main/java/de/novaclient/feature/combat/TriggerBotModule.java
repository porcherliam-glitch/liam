package de.novaclient.feature.combat;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

public final class TriggerBotModule extends TargetingModule {
	private final NumberSetting charge = number("charge", "Zuschlagen bei Ladung (%)", 100, 20, 100, 5);
	private final NumberSetting reaction = number("reaction", "Reaktionszeit (Ticks)", 1, 0, 10, 1);
	private final NumberSetting chance = number("chance", "Trefferquote (%)", 100, 30, 100, 5);
	private final BoolSetting criticals = bool("criticals", "Im Sprung auf kritischen Treffer warten", true);
	private final BoolSetting onlyWeapon = bool("only_weapon", "Nur mit Waffe", false);
	private final BoolSetting onlyClick = bool("only_click", "Nur solange du Linksklick hältst", false);
	private final BoolSetting shields = bool("shields", "Nicht in erhobene Schilde schlagen (außer mit Axt)", true);
	private final BoolSetting sprint = bool("sprint", "Nur beim Sprinten (mehr Rückstoß)", false);
	private final NumberSetting heavy = number("heavy", "Ladung bei Axt und Streitkolben (%)", 100, 20, 100, 5);
	private final NumberSetting random = number("random", "Zufällig später (bis Ticks)", 0, 0, 6, 1);
	private final BoolSetting vulnerable = bool("vulnerable", "Warten, bis der Gegner wieder verwundbar ist", false);
	private Entity seen;
	private int extra;
	private int since;

	public TriggerBotModule() {
		super("trigger_bot", "TriggerBot", Category.COMBAT, "Schlägt zu, sobald dein Fadenkreuz auf einem Gegner ist.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		Entity now = client.screen == null && !player.isUsingItem() && client.hitResult instanceof EntityHitResult hit && isTarget(hit.getEntity()) ? hit.getEntity() : null;
		since = now != null && now == seen ? since + 1 : 0;
		seen = now;
		if (since == 0) {
			extra = random.asInt() > 0 ? ThreadLocalRandom.current().nextInt(random.asInt() + 1) : 0;
		}
		if (now == null || since < reaction.asInt() + extra || vulnerable.on() && now instanceof LivingEntity living && living.hurtTime > 1 || onlyWeapon.on() && !player.getMainHandItem().has(DataComponents.WEAPON)
				|| onlyClick.on() && !client.options.keyAttack.isDown() || sprint.on() && !player.isSprinting()
				|| shields.on() && now instanceof Player enemy && enemy.isBlocking() && !player.getMainHandItem().is(ItemTags.AXES)) {
			return;
		}
		boolean rising = criticals.on() && !player.onGround() && player.getDeltaMovement().y > -0.02 && !player.isInWater() && !player.onClimbable() && !player.getAbilities().flying;
		if (rising || player.getAttackStrengthScale(0.5F) * 100 < (player.getMainHandItem().is(ItemTags.AXES) || player.getMainHandItem().is(Items.MACE) ? heavy : charge).get()) {
			return;
		}
		if (ThreadLocalRandom.current().nextInt(100) >= chance.asInt()) {
			since = -3;
			return;
		}
		Targets.attack(client, now);
	}
}
