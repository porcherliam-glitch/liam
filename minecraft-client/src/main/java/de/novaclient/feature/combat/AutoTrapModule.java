package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

/** Puts cobwebs or a cage of obsidian around an opponent. */
public final class AutoTrapModule extends TargetingModule {
	private final NumberSetting range = number("range", "Reichweite", 4, 2, 5, 0.5);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 1, 0, 10, 1);
	private final boolean webs;
	private int wait;

	/** @param webs cobwebs instead of a cage */
	public AutoTrapModule(boolean webs) {
		super(webs ? "auto_web" : "auto_trap", webs ? "AutoWeb" : "AutoTrap", Category.COMBAT,
				webs ? "Setzt Gegner in Spinnweben." : "Baut einen Käfig aus Obsidian um Gegner.");
		this.webs = webs;
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0 || client.screen != null) {
			return;
		}
		LivingEntity target = Targets.nearest(client, range.get(), false, this::isTarget);
		if (target == null) {
			return;
		}
		BlockPos feet = target.blockPosition();
		boolean placed;
		if (webs) {
			placed = Hotbar.place(client, feet, Hotbar.find(client, stack -> stack.is(Items.COBWEB)));
		} else {
			int slot = Hotbar.find(client, stack -> stack.is(Items.OBSIDIAN) || stack.is(Items.CRYING_OBSIDIAN));
			placed = false;
			for (int height = 0; height < 2 && !placed; height++) {
				for (Direction direction : Direction.Plane.HORIZONTAL) {
					if (Hotbar.place(client, feet.above(height).relative(direction), slot)) {
						placed = true;
						break;
					}
				}
			}
			placed = placed || Hotbar.place(client, feet.above(2), slot);
		}
		if (placed) {
			wait = delay.asInt() + 1;
		}
	}
}
