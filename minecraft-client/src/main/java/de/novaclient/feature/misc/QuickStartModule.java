package de.novaclient.feature.misc;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.ui.clickgui.WelcomeScreen;
import net.minecraft.client.Minecraft;

/** Opens the three questions of the first start again. */
public final class QuickStartModule extends Module {
	public QuickStartModule() {
		super("quick_start", "Schnellstart", Category.MISC, "Öffnet noch einmal die drei Fragen vom ersten Start: dreizehn Looks mit Bild und Live-Vorschau, Spielart und Leistung.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		setEnabled(false);
		if (client.player != null) {
			client.setScreen(new WelcomeScreen());
		}
	}
}
