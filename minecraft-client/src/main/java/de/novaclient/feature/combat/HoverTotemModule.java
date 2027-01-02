package de.novaclient.feature.combat;

import de.novaclient.fx.SoundFx;
import de.novaclient.mixin.ContainerScreenAccessor;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class HoverTotemModule extends Module {
	private final ModeSetting what = mode("what", "Welches Item", "Totem", "Schild", "Endkristall", "Goldener Apfel");
	private final BoolSetting hotbar = bool("hotbar", "Auch in die Hotbar legen", false);
	private final NumberSetting slot = number("slot", "Platz in der Hotbar", 9, 1, 9, 1);

	public HoverTotemModule() {
		super("hover_totem", "HoverTotem", Category.COMBAT, "Maus auf ein Totem im Inventar: es wandert in die zweite Hand.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (!(client.screen instanceof AbstractContainerScreen<?> screen)) {
			return;
		}
		Slot hovered = ((ContainerScreenAccessor) screen).nova$hoveredSlot();
		Item wanted = new Item[] {Items.TOTEM_OF_UNDYING, Items.SHIELD, Items.END_CRYSTAL, Items.GOLDEN_APPLE}[what.index()];
		if (hovered == null || !hovered.getItem().is(wanted)) {
			return;
		}
		if (!client.player.getOffhandItem().is(wanted)) {
			Hotbar.click(client, hovered.index, Inventory.SLOT_OFFHAND, ClickType.SWAP);
			SoundFx.menu("select");
		} else if (hotbar.on() && !client.player.getInventory().getItem(slot.asInt() - 1).is(wanted)) {
			Hotbar.click(client, hovered.index, slot.asInt() - 1, ClickType.SWAP);
			SoundFx.menu("select");
		}
	}
}
