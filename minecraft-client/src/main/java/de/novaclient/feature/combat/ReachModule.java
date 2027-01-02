package de.novaclient.feature.combat;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.phys.Vec3;

/** The mixin of the player adds the distance. */
public final class ReachModule extends Module implements WorldEffect {
	private final NumberSetting attack = number("attack", "Angriff weiter um", 0.5, 0, 3, 0.1);
	private final NumberSetting blocks = number("blocks", "Blöcke weiter um", 0.5, 0, 3, 0.1);

	private final BoolSetting weapon = bool("weapon", "Angriff nur mit Waffe", false);
	private final BoolSetting moving = bool("moving", "Angriff nur beim Sprinten", false);

	private final BoolSetting ring = bool("ring", "Deine Reichweite als Kreis am Boden zeigen", false);
	private final ThemedColor color = themedColor();

	public ReachModule() {
		super("reach", "Reach", Category.COMBAT, "Du triffst Gegner und Blöcke aus größerer Entfernung.");
	}

	public double attack() {
		LocalPlayer player = Minecraft.getInstance().player;
		boolean allowed = isEnabled() && player != null && (!weapon.on() || player.getMainHandItem().has(DataComponents.WEAPON)) && (!moving.on() || player.isSprinting());
		return allowed ? attack.get() : 0;
	}

	public double blocks() {
		return isEnabled() ? blocks.get() : 0;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!ring.on()) {
			return;
		}
		Vec3 feet = client.player.getPosition(partialTick);
		double reach = client.player.entityInteractionRange();
		// Bright as soon as somebody stands inside
		boolean inside = Targets.nearest(client, reach, true, entity -> Targets.matches(entity, true, true, false)) != null;
		canvas.ground(Shape.RING, feet.x, feet.y + 0.03, feet.z, (float) (reach / 0.95), 0, Colors.fade(color.argb(), inside ? 1 : 0.45F), 1, 0.95F, inside ? 0.014F : 0.008F, 0);
	}
}
