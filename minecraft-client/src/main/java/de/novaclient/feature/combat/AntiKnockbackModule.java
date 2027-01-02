package de.novaclient.feature.combat;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Takes less or no knockback. The packet mixin asks this module. */
public final class AntiKnockbackModule extends Module {
	private final ModeSetting what = mode("what", "Wogegen", "Treffer und Explosionen", "Nur Treffer", "Nur Explosionen");
	private final NumberSetting horizontal = number("horizontal", "Seitlich (%)", 0, 0, 100, 5);
	private final NumberSetting vertical = number("vertical", "Nach oben (%)", 0, 0, 100, 5);
	private final NumberSetting chance = number("chance", "Wie oft (%)", 100, 10, 100, 5);

	private final ModeSetting where = mode("where", "Wo", "Überall", "Nur am Boden", "Nur in der Luft");
	private final BoolSetting rods = bool("rods", "Angeln ziehen dich nicht", true);
	private final BoolSetting push = bool("push", "Mobs und Spieler schieben dich nicht", false);
	private final BoolSetting currents = bool("currents", "Strömendes Wasser schiebt dich nicht", false);
	private final BoolSetting fight = bool("fight", "Nur im Kampf", false);
	private final BoolSetting own = bool("own", "Eigene Windkugeln weiter erlauben", true);
	private int thrown = -100;

	public AntiKnockbackModule() {
		super("anti_knockback", "AntiKnockback", Category.COMBAT, "Treffer und Explosionen stoßen dich nicht mehr weg.");
	}

	@Override
	public void alwaysTick(Minecraft client) {
		if (client.player != null && client.player.getCooldowns().isOnCooldown(new ItemStack(Items.WIND_CHARGE))) {
			thrown = client.player.tickCount;
		}
	}

	/**
	 * @param before    movement of the player before the hit
	 * @param explosion true for the push of an explosion
	 */
	public Vec3 change(Vec3 knockback, Vec3 before, boolean explosion) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (!isEnabled() || player != null && where.index() > 0 && player.onGround() != (where.index() == 1) || what.index() == (explosion ? 1 : 2) || fight.on() && Combat.target() == null
				|| explosion && own.on() && player != null && player.tickCount - thrown < 20 || ThreadLocalRandom.current().nextInt(100) >= chance.asInt()) {
			return knockback;
		}
		double sideways = horizontal.get() / 100;
		double upwards = vertical.get() / 100;
		return new Vec3(Mth.lerp(sideways, before.x, knockback.x), Mth.lerp(upwards, before.y, knockback.y), Mth.lerp(sideways, before.z, knockback.z));
	}

	public boolean ignoresRods() {
		return isEnabled() && rods.on();
	}

	public boolean ignoresPushing() {
		return isEnabled() && push.on();
	}

	public boolean ignoresCurrents() {
		return isEnabled() && currents.on();
	}
}
