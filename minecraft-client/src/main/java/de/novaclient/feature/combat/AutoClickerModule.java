package de.novaclient.feature.combat;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.RangeSetting;
import de.novaclient.util.Aim;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class AutoClickerModule extends Module {
	private final RangeSetting cps = range("cps", "Klicks pro Sekunde", 9, 12, 1, 20, 0.5);
	private final ModeSetting button = mode("button", "Maustaste", "Links", "Rechts", "Beide");
	private final ModeSetting when = mode("when", "Wann", "Solange du hältst", "Immer");
	private final BoolSetting weapon = bool("weapon", "Links nur mit Waffe", false);
	private final BoolSetting blocks = bool("blocks", "Rechts nur mit Blöcken", false);
	private final BoolSetting mining = bool("mining", "Nicht beim Abbauen", true);
	private final BoolSetting target = bool("target", "Links nur, wenn ein Gegner im Fadenkreuz ist", false);
	private final NumberSetting twice = number("twice", "Doppelklicks (%)", 0, 0, 60, 5);
	private final NumberSetting shake = number("shake", "Maus zittert (Grad)", 0, 0, 2, 0.1);
	private double leftBudget;
	private double rightBudget;
	private double rate = 10;
	private int change;

	public AutoClickerModule() {
		super("auto_clicker", "AutoClicker", Category.COMBAT, "Klickt schnell und ungleichmäßig wie eine echte Hand.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		if (--change <= 0) {
			// A hand never clicks at the same pace for long.
			rate = cps.random();
			change = ThreadLocalRandom.current().nextInt(4, 16);
		}
		ItemStack held = client.player.getMainHandItem();
		boolean digs = mining.on() && client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK;
		leftBudget = click(client.options.keyAttack, !button.is("Rechts") && !digs && (!target.on() || client.hitResult instanceof EntityHitResult) && (!weapon.on() || held.has(DataComponents.WEAPON)), leftBudget);
		rightBudget = click(client.options.keyUse, !button.is("Links") && (!blocks.on() || held.getItem() instanceof BlockItem), rightBudget);
	}

	private double click(KeyMapping mapping, boolean active, double budget) {
		if (!active || when.index() == 0 && !mapping.isDown()) {
			return 0;
		}
		budget += rate / 20.0;
		while (budget >= 1) {
			KeyMapping.click(KeyBindingHelper.getBoundKeyOf(mapping));
			budget--;
			if (ThreadLocalRandom.current().nextInt(100) < twice.asInt()) {
				KeyMapping.click(KeyBindingHelper.getBoundKeyOf(mapping));
			}
			if (shake.get() > 0) {
				LocalPlayer player = Minecraft.getInstance().player;
				ThreadLocalRandom random = ThreadLocalRandom.current();
				Aim.at(Aim.WALK, player.getEyePosition().add(Vec3.directionFromRotation(player.getXRot() + (float) random.nextGaussian() * shake.asFloat(),
						player.getYRot() + (float) random.nextGaussian() * shake.asFloat()).scale(10)), 40);
			}
		}
		return budget;
	}
}
