package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class AutoClickerModule extends Module {
	private final NumberSetting cps = number("cps", "Klicks pro Sekunde", 10, 1, 20, 1);
	private final ModeSetting button = mode("button", "Maustaste", "Links", "Rechts", "Beide");
	private double leftBudget;
	private double rightBudget;

	public AutoClickerModule() {
		super("auto_clicker", "AutoClicker", Category.COMBAT, "Klickt schnell, solange du die Maustaste hältst.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		leftBudget = click(client.options.keyAttack, !button.is("Rechts"), leftBudget);
		rightBudget = click(client.options.keyUse, !button.is("Links"), rightBudget);
	}

	private double click(KeyMapping mapping, boolean active, double budget) {
		if (!active || !mapping.isDown()) {
			return 0;
		}
		budget += cps.get() / 20.0;
		while (budget >= 1) {
			KeyMapping.click(KeyBindingHelper.getBoundKeyOf(mapping));
			budget--;
		}
		return budget;
	}
}
