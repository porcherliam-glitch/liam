package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

/** Dashes forward with a spear and takes the old weapon again. */
public final class LungeSwapModule extends OneShotModule {
	private final BoolSetting aim = bool("aim", "Auf den nächsten Gegner zielen (Kamera bleibt)", false);
	private final NumberSetting range = number("range", "Reichweite beim Zielen", 12, 3, 24, 1);
	private final BoolSetting jump = bool("jump", "Vorher springen (weiter)", false);
	private final BoolSetting returns = bool("returns", "Danach altes Item in die Hand", true);
	private final NumberSetting hold = number("hold", "Speer danach halten (Ticks)", 2, 1, 20, 1);
	private int back;
	private boolean thrust;

	public LungeSwapModule() {
		super("lunge_swap", "Lunge Swap", Category.COMBAT, "Eigene Taste: springt mit dem Speer nach vorne und wechselt zurück.");
		range.showIf(aim::on);
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		if (step == 0) {
			int slot = Hotbar.find(client, stack -> stack.is(ItemTags.SPEARS));
			if (slot < 0) {
				return fail("Kein Speer in der Hotbar");
			}
			thrust = false;
			back = client.player.getInventory().getSelectedSlot();
			Hotbar.select(client, slot);
			return true;
		}
		if (step < 60 && client.player.cannotAttackWithItem(client.player.getMainHandItem(), 0)) {
			// The spear must be fully charged first.
			return true;
		}
		if (!thrust && jump.on() && client.player.onGround()) {
			client.player.jumpFromGround();
			pause(2);
			return true;
		}
		if (!thrust) {
			thrust = true;
			var weapon = client.player.getMainHandItem().get(DataComponents.PIERCING_WEAPON);
			LivingEntity target = aim.on() ? Targets.nearest(client, range.get(), false, entity -> Targets.matches(entity, true, true, false)) : null;
			if (target != null) {
				float[] rotation = Rotations.to(client.player, target.getBoundingBox().getCenter());
				Rotations.send(client.player, rotation[0], rotation[1]);
			}
			if (weapon != null) {
				client.gameMode.piercingAttack(weapon);
				client.player.swing(InteractionHand.MAIN_HAND);
			}
			pause(hold.asInt());
			return true;
		}
		if (returns.on()) {
			Hotbar.select(client, back);
		}
		return false;
	}
}
