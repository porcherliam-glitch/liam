package de.novaclient.test;

import de.novaclient.Modules;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** What was repaired or added in the big overhaul, one category after the other: -PnovaTest=polish-combat and so on. */
@SuppressWarnings("UnstableApiUsage")
final class PolishTest extends MoreModulesTest {
	PolishTest(ClientSmokeTest test, ClientGameTestContext context, TestSingleplayerContext world) {
		super(test, context, world);
	}

	void run(String part) {
		if (part.equals("polish") || part.contains("combat")) {
			combat();
		}
	}

	private void combat() {
		fresh();
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
		husk(0.5, 3.0, 100);
		look(0, 10);
		set(Modules.CRITICALS, "type", "Kleiner Sprung");
		on(Modules.CRITICALS);
		context.waitTicks(20);
		context.runOnClient(c -> c.gameMode.attack(c.player, husk(c)));
		boolean waits = huskHealth() == 100;
		context.waitTicks(14);
		// 8 damage and half of it again; the husk has two points of armor
		check(waits && huskHealth() < 90, "the small jump makes the hit critical (" + huskHealth() + " of 100 left)");

		fresh();
		command("item replace entity @p armor.chest with minecraft:iron_chestplate");
		command("fill 0 -60 0 0 -60 0 minecraft:air");
		command("give @p minecraft:dirt 2304");
		command("item replace entity @p inventory.5 with minecraft:diamond_chestplate");
		context.waitTicks(6);
		on(Modules.AUTO_ARMOR);
		context.waitTicks(12);
		check(client(c -> c.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE) && c.player.containerMenu.getCarried().isEmpty()),
				"auto armor changes the chestplate although the inventory is full");

		fresh();
		command("item replace entity @p hotbar.1 with minecraft:obsidian 64");
		husk(0.5, 3.5, 100);
		set(Modules.AUTO_TRAP, "per_tick", 4.0);
		on(Modules.AUTO_TRAP);
		context.waitTicks(20);
		check(block(0, -58, 3).is(Blocks.OBSIDIAN) && block(0, -60, 4).is(Blocks.OBSIDIAN) && block(1, -59, 3).is(Blocks.OBSIDIAN), "auto trap also builds the roof");
		shot("polish-trap");
		off(Modules.AUTO_TRAP);
		command("fill -4 -60 -2 4 -56 8 minecraft:air");
		repairGround();

		fresh();
		command("item replace entity @p hotbar.0 with minecraft:iron_sword");
		command("item replace entity @p hotbar.1 with minecraft:iron_axe[minecraft:enchantments={\"minecraft:smite\":5}]");
		command("item replace entity @p hotbar.2 with minecraft:diamond_sword");
		husk(0.5, 2.8, 100);
		look(0, 15);
		set(Modules.AUTO_WEAPON, "when", "Sobald du einen Gegner ansiehst");
		on(Modules.AUTO_WEAPON);
		context.waitTicks(6);
		check(client(c -> c.player.getInventory().getSelectedSlot() == 1), "auto weapon knows that smite is best against the undead");

		fresh();
		check(client(c -> de.novaclient.util.ServerClock.tps() > 3), "the speed of the server is measured (" + context.computeOnClient(c -> de.novaclient.util.ServerClock.tps()) + ")");
		fresh();
	}
}
