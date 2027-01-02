package de.novaclient.feature.cosmetic;

import de.novaclient.fx.Combat;
import de.novaclient.fx.Silhouettes;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** The hand leaves pictures of itself behind. */
public final class EchoHandModule extends Module {
	private final NumberSetting length = number("length", "Dauer (%)", 100, 30, 300, 10);
	private final NumberSetting strength = number("strength", "Stärke (%)", 80, 10, 150, 10);
	private final ModeSetting paint = mode("paint", "Farben", "Zwei Farben vom Theme", "Regenbogen", "Feuer", "Eis", "Weiß");
	private final ModeSetting when = mode("when", "Wann", "Immer", "Nur beim Zuschlagen", "Nur im Kampf");
	private final ThemedColor color = themedColor();
	private final Anim shown = new Anim(0);

	public EchoHandModule() {
		super("echo_hand", "EchoHand", Category.COSMETICS, "Deine Hand zieht leuchtende Nachbilder hinter sich her, auch als Regenbogen, Feuer oder Eis.");
		color.followsTheme().showIf(() -> paint.index() == 0);
		color.own().showIf(() -> paint.index() == 0);
	}

	public void draw() {
		Minecraft client = Minecraft.getInstance();
		boolean wanted = when.index() == 0 || when.index() == 1 && client.player != null && client.player.swinging || when.index() == 2 && Combat.target() != null;
		float visible = shown.to(wanted, 7);
		if (visible < 0.02F) {
			return;
		}
		float time = AnimationManager.time();
		int first = switch (paint.index()) {
			case 1 -> Colors.fromHsv(time * 0.3F % 1, 0.8F, 1, 1);
			case 2 -> 0xFFFFC04D;
			case 3 -> 0xFFDFF8FF;
			case 4 -> 0xFFFFFFFF;
			default -> color.argb();
		};
		int second = switch (paint.index()) {
			case 1 -> Colors.fromHsv((time * 0.3F + 0.35F) % 1, 0.8F, 1, 1);
			case 2 -> 0xFFFF3D1F;
			case 3 -> 0xFF4AB8FF;
			case 4 -> 0xFFC8CCE0;
			default -> ThemeManager.secondary();
		};
		Silhouettes.echo(first, second, length.asFloat() / 100, strength.asFloat() / 100 * visible);
	}
}
