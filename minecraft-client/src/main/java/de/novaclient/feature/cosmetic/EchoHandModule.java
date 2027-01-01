package de.novaclient.feature.cosmetic;

import de.novaclient.fx.Silhouettes;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.theme.ThemeManager;

/** The hand leaves pictures of itself behind. */
public final class EchoHandModule extends Module {
	private final NumberSetting length = number("length", "Dauer (%)", 100, 30, 300, 10);
	private final NumberSetting strength = number("strength", "Stärke (%)", 80, 10, 150, 10);
	private final ThemedColor color = themedColor();

	public EchoHandModule() {
		super("echo_hand", "EchoHand", Category.COSMETICS, "Deine Hand zieht leuchtende Nachbilder hinter sich her.");
	}

	public void draw() {
		Silhouettes.echo(color.argb(), ThemeManager.secondary(), length.asFloat() / 100, strength.asFloat() / 100);
	}
}
