package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.ElytraSwap;
import net.minecraft.client.Minecraft;

public final class ElytraSwapModule extends OneShotModule {
	public ElytraSwapModule() {
		super("elytra_swap", "Auto Elytra Swap", Category.MOVEMENT, "Eigene Taste: wechselt zwischen Elytra und Brustpanzer.");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		boolean elytra = ElytraSwap.wearsElytra(client);
		if (!ElytraSwap.toggle(client)) {
			return fail(elytra ? "Kein Brustpanzer im Inventar" : "Keine Elytra im Inventar");
		}
		Toasts.success(name(), elytra ? "Brustpanzer angezogen" : "Elytra angezogen");
		return false;
	}
}
