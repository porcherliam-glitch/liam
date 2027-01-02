package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Explosions;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;

public final class AutoTotemModule extends Module {
	private final ModeSetting when = mode("when", "Wann", "Immer", "Unter Leben", "Im Fallen oder unter Leben");
	private final NumberSetting health = number("health", "Unter Leben", 10, 1, 19, 1);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 1, 0, 20, 1);
	private final BoolSetting danger = bool("danger", "Sofort bei Lebensgefahr (Kristall, Creeper, TNT, tiefer Fall)", true);
	private final BoolSetting hotbar = bool("hotbar", "Ersatz in der Hotbar bereithalten", false);
	private final NumberSetting slot = number("slot", "Platz in der Hotbar", 9, 1, 9, 1);
	private final BoolSetting popped = bool("popped", "Nach dem Auslösen anzeigen, wie viele übrig sind", true);
	private final BoolSetting warn = bool("warn", "Warnen, wenn keins mehr da ist", true);
	private int cooldown;
	private boolean warned;
	private boolean had;

	public AutoTotemModule() {
		super("auto_totem", "AutoTotem", Category.COMBAT, "Legt immer ein Totem in die zweite Hand.");
		health.showIf(() -> when.index() > 0);
		danger.showIf(() -> when.index() > 0);
		slot.showIf(hotbar::on);
	}

	@Override
	public void onTick(Minecraft client) {
		boolean holds = client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
		if (had && !holds && client.player.getHealth() <= 2 && client.player.hasEffect(MobEffects.REGENERATION)) {
			// The old one just saved your life: the next one right away.
			cooldown = 0;
			if (popped.on()) {
				int left = Hotbar.count(client, Items.TOTEM_OF_UNDYING);
				Toasts.error(name(), left == 0 ? "Das war dein letztes Totem!" : "Ausgelöst, noch " + left + " übrig");
			}
		}
		had = holds;
		if (--cooldown > 0 || !Hotbar.canSort(client)) {
			return;
		}
		boolean low = client.player.getHealth() + client.player.getAbsorptionAmount() <= health.get();
		boolean safe = !low && !(danger.on() && when.index() > 0 && isInDanger(client));
		if (when.index() == 1 && safe || when.index() == 2 && safe && client.player.fallDistance < 5) {
			return;
		}
		boolean has = client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
		int from = -1;
		for (int i = 0; i < 36; i++) {
			boolean spare = hotbar.on() && i == slot.asInt() - 1;
			if (!(has && spare) && client.player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING) && (from < 0 || from == slot.asInt() - 1)) {
				from = i;
			}
		}
		if (!has && from >= 0) {
			// Swap with the offhand (button 40).
			Hotbar.click(client, Hotbar.menuSlot(from), Inventory.SLOT_OFFHAND, ClickType.SWAP);
			cooldown = delay.asInt() + 1;
			warned = false;
		} else if (has && hotbar.on() && from >= 0 && !client.player.getInventory().getItem(slot.asInt() - 1).is(Items.TOTEM_OF_UNDYING)) {
			Hotbar.swap(client, from, slot.asInt() - 1);
			cooldown = delay.asInt() + 1;
		} else if (!has && warn.on() && !warned) {
			warned = true;
			Toasts.error(name(), "Kein Totem mehr im Inventar");
		}
	}

	/** Would something nearby kill you right now? */
	private static boolean isInDanger(Minecraft client) {
		LocalPlayer player = client.player;
		double life = player.getHealth() + player.getAbsorptionAmount();
		if (!player.isFallFlying() && player.fallDistance - 3 >= life - 1) {
			return true;
		}
		for (Entity entity : client.level.getEntities(player, player.getBoundingBox().inflate(12))) {
			double power = entity instanceof EndCrystal ? Explosions.CRYSTAL : entity instanceof Creeper creeper && creeper.getSwelling(1) > 0.2F ? 3 : entity instanceof PrimedTnt || entity instanceof MinecartTNT ? 4 : 0;
			if (power > 0 && Explosions.damage(player, entity.position(), power) >= life) {
				return true;
			}
		}
		return false;
	}
}
