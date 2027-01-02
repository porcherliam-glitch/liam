package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

public final class RodSwapModule extends OneShotModule {
	private final NumberSetting hold = number("hold", "Angel halten (Ticks)", 6, 2, 20, 1);
	private final BoolSetting aim = bool("aim", "Von selbst auf den nächsten Gegner zielen", true);
	private final NumberSetting range = number("range", "Reichweite beim Zielen", 12, 4, 25, 1);
	private int back;

	public RodSwapModule() {
		super("rod_swap", "Rod Swap", Category.COMBAT, "Eigene Taste: wirft die Angel und nimmt wieder das Schwert.");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		switch (step) {
			case 0 -> {
				int slot = Hotbar.find(client, stack -> stack.is(Items.FISHING_ROD));
				if (slot < 0) {
					return fail("Keine Angel in der Hotbar");
				}
				back = client.player.getInventory().getSelectedSlot();
				Hotbar.select(client, slot);
				return true;
			}
			case 1 -> {
				LivingEntity target = aim.on() ? Targets.nearest(client, range.get(), false, entity -> Targets.matches(entity, true, true, false)) : null;
				float[] rotation = target == null ? null : Rotations.toThrow(client.player, target.getBoundingBox().getCenter().add(target.getDeltaMovement().multiply(4, 0, 4)), 1.5, 0.03);
				if (rotation != null) {
					Rotations.send(client.player, rotation[0], rotation[1]);
				}
				client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
				client.player.swing(InteractionHand.MAIN_HAND);
				pause(hold.asInt());
				return true;
			}
			default -> {
				Hotbar.select(client, back);
				return false;
			}
		}
	}
}
