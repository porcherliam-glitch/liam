package de.novaclient.test;

import java.util.UUID;

import com.mojang.authlib.GameProfile;
import de.novaclient.Modules;
import de.novaclient.feature.bot.ItemBuyerModule;
import de.novaclient.module.Module;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** The second half of the modules: more fighting, finding things and everything that works by itself. */
@SuppressWarnings("UnstableApiUsage")
class MoreModulesTest extends ModulesTest {
	MoreModulesTest(ClientSmokeTest test, ClientGameTestContext context, TestSingleplayerContext world) {
		super(test, context, world);
	}

	// ------------------------------------------------------------------ fighting

	void tricks() {
		fresh();
		husk(1.9, 2.6, 20);
		look(0, 10);
		set(Modules.SILENT_AIM, "angle", 60.0);
		on(Modules.SILENT_AIM);
		input.holdKey(options -> options.keyAttack);
		context.waitTicks(2);
		input.releaseKey(options -> options.keyAttack);
		context.waitTicks(3);
		check(huskHealth() < 20 && client(c -> c.player.getYRot() == 0), "silent aim hits next to the crosshair without moving the view");

		fresh();
		armor();
		command("give @p minecraft:respawn_anchor 16");
		command("give @p minecraft:glowstone 32");
		command("give @p minecraft:diamond_sword");
		husk(0.5, 4.5, 80);
		on(Modules.AUTO_ANCHOR);
		context.waitTicks(40);
		off(Modules.AUTO_ANCHOR);
		check(huskHealth() < 70 && health() > 4, "auto anchor hurts the opponent (" + huskHealth() + " of 80, you " + health() + ")");
		repairGround();

		fresh();
		command("setblock 0 -60 3 minecraft:respawn_anchor[charges=1]");
		command("give @p minecraft:cobblestone 8");
		look(0, 28);
		context.waitTicks(8);
		on(Modules.SAFE_ANCHOR);
		context.waitTicks(6);
		check(block(0, -60, 2).is(Blocks.COBBLESTONE), "safe anchor puts a block in between");
		repairGround();

		fresh();
		armor();
		command("effect give @p minecraft:resistance 60 3 true");
		command("fill -1 -61 2 1 -61 4 minecraft:obsidian");
		command("give @p minecraft:end_crystal 32");
		look(0, 32);
		context.waitTicks(8);
		on(Modules.ANTI_KNOCKBACK);
		on(Modules.CRYSTAL_MACRO);
		input.holdKey(options -> options.keyUse);
		context.waitTicks(25);
		input.releaseKey(options -> options.keyUse);
		check(client(c -> c.player.getInventory().countItem(Items.END_CRYSTAL) < 30), "crystal macro places and hits ("
				+ context.computeOnClient(c -> c.player.getInventory().countItem(Items.END_CRYSTAL)) + " of 32 left)");
		repairGround();

		fresh();
		armor();
		command("effect give @p minecraft:resistance 60 3 true");
		command("give @p minecraft:obsidian 8");
		command("give @p minecraft:end_crystal 8");
		look(0, 35);
		context.waitTicks(8);
		on(Modules.AUTO_HIT_CRYSTAL);
		context.waitTicks(15);
		check(client(c -> c.player.getInventory().countItem(Items.END_CRYSTAL) == 7 && c.player.getInventory().countItem(Items.OBSIDIAN) == 7
				&& !Modules.AUTO_HIT_CRYSTAL.isEnabled()) && server(level -> count(level, net.minecraft.world.entity.boss.enderdragon.EndCrystal.class)) == 0,
				"auto hit crystal: obsidian, crystal, hit");
		repairGround();

		fresh();
		command("item replace entity @p hotbar.0 with minecraft:obsidian 5");
		command("item replace entity @p hotbar.3 with minecraft:end_crystal 5");
		look(0, 40);
		context.waitTicks(5);
		on(Modules.OBSIDIAN_OPTIMIZER);
		input.holdKey(options -> options.keyUse);
		context.waitTick();
		input.releaseKey(options -> options.keyUse);
		context.waitTicks(4);
		check(client(c -> c.player.getInventory().getSelectedSlot() == 3), "obsidian optimizer takes the crystals");
		repairGround();

		fresh();
		command("give @p minecraft:rail 4");
		command("give @p minecraft:tnt_minecart");
		command("give @p minecraft:bow");
		look(0, 40);
		context.waitTicks(5);
		on(Modules.AUTO_CART);
		context.waitTicks(8);
		check(server(level -> count(level, MinecartTNT.class)) == 1 && client(c -> c.player.getMainHandItem().is(Items.BOW)), "auto cart: rail, cart, bow");
		repairGround();

		fresh();
		command("item replace entity @p inventory.3 with minecraft:tnt_minecart");
		context.waitTicks(4);
		on(Modules.CART_REFILL);
		context.waitTicks(5);
		check(client(c -> c.player.getInventory().getItem(7).is(Items.TNT_MINECART)), "cart refill fills the hotbar");

		fresh();
		command("fill -1 -60 -1 1 -58 1 minecraft:dirt hollow");
		command("fill 0 -60 0 0 -59 0 minecraft:air");
		command("give @p minecraft:iron_pickaxe");
		context.waitTicks(5);
		set(Modules.ANTI_TRAP, "enemy", false);
		on(Modules.ANTI_TRAP);
		context.waitTicks(45);
		check(block(0, -59, 1).isAir() || block(0, -59, -1).isAir() || block(1, -59, 0).isAir() || block(-1, -59, 0).isAir(), "anti trap digs out of a cage");
		command("fill -1 -60 -1 1 -58 1 minecraft:air");

		fresh();
		command("setblock 0 -60 0 minecraft:cobweb");
		command("give @p minecraft:water_bucket");
		context.waitTicks(5);
		on(Modules.ANTI_WEB);
		context.waitTicks(45);
		check(!block(0, -60, 0).is(Blocks.COBWEB) && client(c -> c.player.getInventory().countItem(Items.WATER_BUCKET) == 1), "anti web washes the cobweb away");
		off(Modules.ANTI_WEB);
		command("fill -6 -60 -6 6 -58 6 minecraft:air");

		fresh();
		husk(0.5, 2.8, 200);
		set(Modules.BACKTRACK, "delay", 400.0);
		on(Modules.BACKTRACK);
		context.runOnClient(c -> c.gameMode.attack(c.player, husk(c)));
		context.waitTicks(2);
		command("tp @e[type=minecraft:husk] 3.5 -60 2.8");
		context.waitTicks(3);
		boolean late = client(c -> husk(c).getX() < 1);
		shot("fx-backtrack");
		for (int i = 0; i < 60 && client(c -> husk(c).getX() < 3); i++) {
			context.waitTick();
		}
		check(late && client(c -> husk(c).getX() > 3), "backtrack shows the opponent later");

		fresh();
		set(Modules.FAKE_LAG, "delay", 1000.0);
		on(Modules.FAKE_LAG);
		input.holdKey(options -> options.keyUp);
		context.waitTicks(6);
		input.releaseKey(options -> options.keyUp);
		int held = context.computeOnClient(c -> Modules.FAKE_LAG.waiting());
		off(Modules.FAKE_LAG);
		context.waitTicks(3);
		double gap = context.computeOnClient(c -> c.player.getZ()) - serverPosition().z;
		check(held > 2 && Math.abs(gap) < 0.3, "fake lag holds " + held + " movements back and sends them later");

		fresh();
		husk(0.5, -1.8, 20);
		on(Modules.CUSTOM_ROTATIONS);
		on(Modules.AURA);
		context.waitTicks(25);
		check(huskHealth() < 20 && client(c -> c.player.getYRot() == 0), "custom rotations turn only for the server");

		fresh();
		command("give @p minecraft:mace");
		command("item replace entity @p armor.chest with minecraft:elytra");
		command("item replace entity @p inventory.3 with minecraft:diamond_chestplate");
		husk(0.5, 0.5, 500);
		set(Modules.ELYTRA_HELPER, "rockets", false);
		on(Modules.ELYTRA_HELPER);
		on(Modules.ELYTRA_MACE);
		look(0, 88);
		command("tp @p 0.5 -25 0.5 0 88");
		context.waitTicks(70);
		check(huskHealth() < 470, "elytra mace dives and hits (" + huskHealth() + " of 500)");

		fresh();
		command("give @p minecraft:mace");
		float normal = hitDamage();
		on(Modules.MACE_EXPLOIT);
		float deep = hitDamage();
		check(deep > normal * 2, "mace exploit with " + context.computeOnClient(c -> c.player.getMainHandItem().toString()) + ": " + normal + " damage without, " + deep + " with");

		fresh();
		command("item replace entity @p hotbar.5 with minecraft:iron_spear[minecraft:enchantments={\"minecraft:lunge\":3}]");
		context.waitTicks(25);
		on(Modules.LUNGE_SWAP);
		context.waitTicks(45);
		check(client(c -> c.player.getZ() > 1.5 && c.player.getInventory().getSelectedSlot() == 0), "lunge swap dashes ahead (to " + context.computeOnClient(c -> c.player.getZ()) + ")");

		fresh();
		command("item replace entity @p hotbar.4 with minecraft:fishing_rod");
		context.waitTicks(5);
		on(Modules.ROD_SWAP);
		context.waitTicks(5);
		boolean thrown = server(level -> count(level, FishingHook.class)) == 1;
		context.waitTicks(8);
		check(thrown && client(c -> c.player.getInventory().getSelectedSlot() == 0), "rod swap throws and takes the sword again");

		fresh();
		double away = push();
		on(Modules.KB_DISPLACEMENT);
		double towards = push();
		check(away > 0.1 && towards < -0.1, String.format("kb displacement: opponent flies %.1f without, %.1f with", away, towards));

		fresh();
		husk(0.5, 2.8, 20);
		on(Modules.HIT_SELECT);
		boolean first = client(c -> Modules.HIT_SELECT.blocks(husk(c)));
		context.runOnClient(c -> c.gameMode.attack(c.player, husk(c)));
		context.waitTicks(3);
		check(!first && client(c -> Modules.HIT_SELECT.blocks(husk(c))), "hit select holds back useless hits");

		fresh();
		check(client(c -> Modules.IGNORE_NPCS.ignores(new RemotePlayer(c.level, new GameProfile(UUID.randomUUID(), "Shop")))), "ignore npcs knows figures of the server");

		on(Modules.SPIN_BOT);
		context.waitTicks(4);
		float yawA = serverYaw();
		context.waitTicks(3);
		check(serverYaw() != yawA && client(c -> c.player.getYRot() == 0), "spin bot turns only for others");

		fresh();
		command("item replace entity @p hotbar.0 with minecraft:totem_of_undying");
		command("item replace entity @p hotbar.3 with minecraft:diamond_sword");
		on(Modules.TOTEM_HIT);
		float damage = hitDamage();
		context.waitTicks(6);
		check(damage > 3 && client(c -> c.player.getInventory().getSelectedSlot() == 0), "totem hit strikes with the sword (" + damage + " damage)");

		fresh();
		command("item replace entity @p inventory.0 with minecraft:totem_of_undying");
		command("item replace entity @p inventory.1 with minecraft:totem_of_undying");
		on(Modules.INVENTORY_TOTEM);
		context.waitTicks(4);
		context.runOnClient(c -> c.setScreen(new InventoryScreen(c.player)));
		context.waitTicks(12);
		check(client(c -> c.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) && c.player.getInventory().getItem(8).is(Items.TOTEM_OF_UNDYING)), "inventory totem fills both places");
		context.setScreen(() -> null);

		fresh();
		command("give @p minecraft:trident");
		on(Modules.TRIDENT_ASSIST);
		look(0, -5);
		context.waitTicks(4);
		input.holdKey(options -> options.keyUse);
		context.waitTicks(18);
		input.releaseKey(options -> options.keyUse);
		check(server(level -> count(level, ThrownTrident.class)) == 1, "trident assist throws by itself");

		fresh();
		command("item replace entity @p hotbar.0 with minecraft:diamond_sword");
		command("item replace entity @p hotbar.1 with minecraft:golden_apple 8");
		context.waitTicks(4);
		context.runOnClient(c -> Modules.AUTO_HOTBAR.remember());
		command("clear @p");
		command("item replace entity @p inventory.2 with minecraft:diamond_sword");
		command("item replace entity @p hotbar.6 with minecraft:golden_apple 8");
		context.waitTicks(4);
		on(Modules.AUTO_HOTBAR);
		context.waitTicks(15);
		check(client(c -> c.player.getInventory().getItem(0).is(Items.DIAMOND_SWORD) && c.player.getInventory().getItem(1).is(Items.GOLDEN_APPLE)), "auto hotbar sorts everything back");

		fresh();
		command("effect give @p minecraft:resistance 60 4 true");
		command("give @p minecraft:ender_pearl 4");
		husk(0.5, 22.5, 20);
		on(Modules.AGGRO_PEARL);
		context.waitTicks(50);
		check(client(c -> c.player.getZ() > 17), "aggro pearl lands at the opponent (" + context.computeOnClient(c -> c.player.getZ()) + " of 22.5)");
		fresh();
	}

	void moves() {
		fresh();
		command("effect give @p minecraft:resistance 60 4 true");
		command("give @p minecraft:ender_pearl 4");
		command("give @p minecraft:wind_charge 4");
		context.waitTicks(4);
		on(Modules.PEARL_CATCH);
		double best = -60;
		for (int i = 0; i < 40; i++) {
			context.waitTick();
			best = Math.max(best, y());
		}
		check(client(c -> c.player.getInventory().countItem(Items.ENDER_PEARL) == 3 && c.player.getInventory().countItem(Items.WIND_CHARGE) == 3) && best > -56,
				"pearl catch goes up (to " + best + ")");

		fresh();
		command("fill 1 -60 0 1 -10 0 minecraft:stone");
		command("give @p minecraft:stone 32");
		context.waitTicks(4);
		on(Modules.CLUTCH);
		command("tp @p 0.5 -14 0.5 0 0");
		context.waitTicks(30);
		check(y() > -45 && health() > 8, "clutch catches the fall (height " + y() + ", health " + health() + ")");
		off(Modules.CLUTCH);
		command("fill 0 -60 0 1 -10 0 minecraft:air");

		fresh();
		command("item replace entity @p armor.chest with minecraft:elytra");
		set(Modules.ELYTRA_HELPER, "rockets", false);
		on(Modules.ELYTRA_HELPER);
		command("tp @p 0.5 -20 0.5 0 0");
		context.waitFor(c -> c.player.isFallFlying());
		on(Modules.ELYTRA_MOTION);
		context.waitTicks(3);
		double height = y();
		input.holdKey(options -> options.keyUp);
		context.waitTicks(25);
		input.releaseKey(options -> options.keyUp);
		check(Math.abs(y() - height) < 1 && client(c -> c.player.getZ() > 15), "elytra motion keeps the height (" + height + " -> " + y() + ")");

		fresh();
		command("give @p minecraft:trident[minecraft:enchantments={\"minecraft:riptide\":3}]");
		look(0, -40);
		context.waitTicks(4);
		on(Modules.TRIDENT_BOOST);
		input.holdKey(options -> options.keyUse);
		context.waitTicks(14);
		input.releaseKey(options -> options.keyUse);
		check(risesWithin(15, 4), "trident boost works without water");
		context.waitTicks(30);

		fresh();
		command("give @p minecraft:wind_charge 4");
		look(0, 90);
		context.waitTicks(4);
		on(Modules.PERFECT_WIND);
		input.holdKey(options -> options.keyUse);
		context.waitTick();
		input.releaseKey(options -> options.keyUse);
		check(risesWithin(25, 3), "perfect wind charge jumps high");
		context.waitTicks(30);
		fresh();
	}

	// ------------------------------------------------------------------ finding

	void finding() {
		fresh();
		command("setblock -3 -60 9 minecraft:ancient_debris");
		command("setblock -1 -60 9 minecraft:spawner");
		command("setblock 1 -60 9 minecraft:amethyst_cluster");
		command("setblock 3 -60 9 minecraft:respawn_anchor");
		command("fill 5 -60 8 7 -60 9 minecraft:torch");
		for (Module module : new Module[] {Modules.NETHERITE_FINDER, Modules.SPAWNER_FINDER, Modules.AMETHYST_FINDER, Modules.ANCHOR_HUNTER, Modules.SUS_CHUNKS}) {
			on(module);
		}
		context.waitTicks(45);
		shot("fx-finder-blocks");
		check(client(c -> Modules.NETHERITE_FINDER.count() == 1 && Modules.SPAWNER_FINDER.count() == 1 && Modules.AMETHYST_FINDER.count() == 1 && Modules.ANCHOR_HUNTER.count() == 1),
				"the block finders find their blocks");
		check(client(c -> Modules.SUS_CHUNKS.count() >= 1), "sus chunk finder notices placed blocks");
		works(Modules.NETHERITE_FINDER, Modules.SPAWNER_FINDER, Modules.AMETHYST_FINDER, Modules.ANCHOR_HUNTER, Modules.SUS_CHUNKS);
		command("fill -3 -60 8 7 -60 9 minecraft:air");

		fresh();
		on(Modules.MOTION_SCANNER);
		command("setblock 2 -60 18 minecraft:piston");
		context.waitTicks(4);
		shot("fx-finder-motion");
		check(client(c -> Modules.MOTION_SCANNER.count() == 1), "motion scanner notices a change far away");
		works(Modules.MOTION_SCANNER);
		command("setblock 2 -60 18 minecraft:air");

		fresh();
		text(Modules.BASE_ALERT, "base", "0 -60 8");
		on(Modules.PLAYER_SCANNER);
		on(Modules.DEEP_PLAYERS);
		on(Modules.BASE_ALERT);
		stranger(0.5, 7.5);
		context.waitTicks(4);
		shot("fx-finder-players");
		check(client(c -> Modules.PLAYER_SCANNER.count() == 1 && Modules.DEEP_PLAYERS.count() == 1 && Modules.BASE_ALERT.count() == 1), "player scanner, deep player finder and base alert notice a stranger");
		works(Modules.DEEP_PLAYERS);
		strangerLeaves();

		fresh();
		command("summon minecraft:wandering_trader 2.5 -60 7.5 {NoAI:1b,Silent:1b}");
		command("setblock -2 -59 9 minecraft:stone");
		command("summon minecraft:item_frame -2 -59 8 {Facing:2b,Item:{id:\"minecraft:elytra\",count:1}}");
		command("summon minecraft:item 0.5 -60 4.5 {PickupDelay:32767,Item:{id:\"minecraft:netherite_ingot\",count:3}}");
		command("summon minecraft:item -1.5 -60 4.5 {PickupDelay:32767,Item:{id:\"minecraft:dirt\",count:12}}");
		command("summon minecraft:item 2.0 -60 4.5 {PickupDelay:32767,Item:{id:\"minecraft:diamond\",count:5}}");
		on(Modules.TRADER_FINDER);
		on(Modules.ELYTRA_FINDER);
		on(Modules.LOOT_ESP);
		look(0, 12);
		context.waitTicks(10);
		shot("fx-finder-things");
		check(client(c -> Modules.TRADER_FINDER.shown() == 1 && Modules.ELYTRA_FINDER.shown() == 1 && Modules.LOOT_ESP.shown() == 3), "trader, elytra and loot are found");
		works(Modules.TRADER_FINDER, Modules.ELYTRA_FINDER, Modules.LOOT_ESP);
		command("setblock -2 -59 9 minecraft:air");

		fresh();
		command("fill 6 -60 6 9 -58 9 minecraft:stone");
		command("fill -9 -61 4 -5 -61 12 minecraft:water");
		on(Modules.REGION_MAP);
		on(Modules.STAFF_LIST);
		UUID id = UUID.randomUUID();
		context.runOnClient(c -> {
			PlayerInfo info = new PlayerInfo(new GameProfile(id, "Waechter"), false);
			info.setTabListDisplayName(Component.literal("[ADMIN] Waechter"));
			players(c).put(id, info);
		});
		context.waitTicks(25);
		shot("fx-finder-map");
		works(Modules.REGION_MAP, Modules.STAFF_LIST);
		context.runOnClient(c -> players(c).remove(id));
		command("fill 6 -60 6 9 -58 9 minecraft:air");
		command("fill -9 -61 4 -5 -61 12 minecraft:grass_block");
		fresh();
	}

	// ------------------------------------------------------------------ bots

	void bots() {
		fresh();
		command("give @p minecraft:iron_sword");
		command("effect give @p minecraft:resistance 60 1 true");
		command("summon minecraft:husk 4.5 -60 8.5 {Silent:1b,PersistenceRequired:1b}");
		context.waitFor(c -> husk(c) != null);
		on(Modules.SWORD_PVP);
		for (int i = 0; i < 300 && client(c -> husk(c) != null); i++) {
			context.waitTick();
		}
		check(client(c -> husk(c) == null), "pvp bot walks to the opponent and wins");
		off(Modules.SWORD_PVP);

		fresh();
		command("setblock 0 -59 2 minecraft:dirt");
		context.waitTicks(5);
		on(Modules.AUTO_MINE);
		context.waitTicks(40);
		check(block(0, -59, 2).isAir(), "auto mine digs without a mouse button");

		fresh();
		command("item replace entity @p hotbar.0 with minecraft:diamond_shovel[minecraft:enchantments={\"minecraft:efficiency\":5}]");
		set(Modules.AREA_MINER, "width", 5.0);
		set(Modules.AREA_MINER, "length", 8.0);
		set(Modules.AREA_MINER, "depth", 1.0);
		context.waitTicks(4);
		on(Modules.AREA_MINER);
		context.waitTicks(10);
		shot("fx-bot-area");
		for (int i = 0; i < 300 && client(c -> Modules.AREA_MINER.isEnabled()); i++) {
			context.waitTick();
		}
		int left = server(level -> {
			int solid = 0;
			for (BlockPos pos : BlockPos.betweenClosed(-2, -61, 1, 2, -61, 8)) {
				solid += level.getBlockState(pos).isAir() ? 0 : 1;
			}
			return solid;
		});
		check(left == 0 && client(c -> !Modules.AREA_MINER.isEnabled()), "area miner empties 5 x 8 blocks (" + left + " left)");
		command("fill -3 -61 0 3 -61 9 minecraft:grass_block");

		fresh();
		command("fill -4 -60 4 4 -54 14 minecraft:stone");
		command("setblock 1 -57 11 minecraft:diamond_ore");
		command("item replace entity @p hotbar.0 with minecraft:netherite_pickaxe[minecraft:enchantments={\"minecraft:efficiency\":5}]");
		command("give @p minecraft:cobblestone 32");
		context.waitTicks(10);
		on(Modules.ORE_MINER);
		for (int i = 0; i < 400 && server(level -> level.getBlockState(new BlockPos(1, -57, 11)).is(Blocks.DIAMOND_ORE) ? 1 : 0) == 1; i++) {
			context.waitTick();
		}
		check(block(1, -57, 11).isAir(), "ore miner digs to the ore");
		command("fill -4 -60 4 4 -54 14 minecraft:air");

		fresh();
		command("fill 3 -60 6 3 -56 6 minecraft:oak_log");
		command("setblock 3 -61 6 minecraft:dirt");
		command("item replace entity @p hotbar.0 with minecraft:diamond_axe[minecraft:enchantments={\"minecraft:efficiency\":5}]");
		command("item replace entity @p hotbar.1 with minecraft:oak_sapling 4");
		context.waitTicks(4);
		on(Modules.TREE_FARMER);
		for (int i = 0; i < 250 && !(block(3, -60, 6).is(BlockTags.SAPLINGS) && block(3, -56, 6).isAir()); i++) {
			context.waitTick();
		}
		check(block(3, -60, 6).is(BlockTags.SAPLINGS) && block(3, -57, 6).isAir(), "tree farmer cuts the tree and plants a new one");
		command("fill 3 -60 6 3 -56 6 minecraft:air");

		fresh();
		command("give @p minecraft:cobblestone 64");
		set(Modules.AUTO_BUILDER, "shape", "Ring");
		set(Modules.AUTO_BUILDER, "size", 6.0);
		context.waitTicks(4);
		on(Modules.AUTO_BUILDER);
		context.waitTicks(4);
		shot("fx-bot-builder");
		for (int i = 0; i < 300 && client(c -> Modules.AUTO_BUILDER.isEnabled()); i++) {
			context.waitTick();
		}
		check(client(c -> !Modules.AUTO_BUILDER.isEnabled()) && stones(-5, 5, -5, 5) >= 12, "auto builder finishes a ring (" + stones(-5, 5, -5, 5) + " blocks)");
		command("fill -6 -60 -6 6 -58 6 minecraft:air");

		fresh();
		command("give @p minecraft:cobblestone 32");
		look(0, 45);
		context.waitTicks(4);
		on(Modules.BUILD_RECORDER);
		place(0, -61, 3, Direction.UP);
		place(0, -60, 3, Direction.UP);
		place(0, -59, 3, Direction.EAST);
		off(Modules.BUILD_RECORDER);
		int known = context.computeOnClient(c -> Modules.BUILD_RECORDER.recorded().size());
		command("tp @p 6.5 -60 0.5 0 45");
		context.waitTicks(5);
		on(Modules.PRINTER);
		for (int i = 0; i < 40 && client(c -> Modules.PRINTER.isEnabled()); i++) {
			context.waitTick();
		}
		check(known == 3 && stones(5, 8, 0, 5) == 3, "printer builds the recorded blocks again (" + known + " recorded, " + stones(5, 8, 0, 5) + " built)");
		command("fill -1 -60 0 9 -56 6 minecraft:air");

		fresh();
		command("item replace entity @p armor.chest with minecraft:elytra");
		command("give @p minecraft:firework_rocket 64");
		text(Modules.ELYTRA_PILOT, "goal", "300 0");
		set(Modules.ELYTRA_PILOT, "height", 90.0);
		command("tp @p 0.5 40 0.5 0 0");
		context.waitTicks(3);
		on(Modules.ELYTRA_PILOT);
		context.waitTicks(170);
		check(client(c -> c.player.getX() > 60 && c.player.getY() > 30 && c.player.isFallFlying()), "elytra pilot flies to the goal (x " + context.computeOnClient(c -> c.player.getX()) + ", height " + y() + ")");
		off(Modules.ELYTRA_PILOT);
		context.runOnClient(c -> c.player.setDeltaMovement(Vec3.ZERO));
		fresh();
		context.waitTicks(20);
	}

	void chores() {
		fresh();
		command("summon minecraft:villager 0.5 -60 2.5 {NoAI:1b,Silent:1b,VillagerData:{profession:\"minecraft:farmer\",level:2,type:\"minecraft:plains\"},Offers:{Recipes:["
				+ "{buy:{id:\"minecraft:emerald\",count:1},sell:{id:\"minecraft:bread\",count:2},maxUses:12,uses:0,rewardExp:0b,xp:0,priceMultiplier:0.0f}]}}");
		command("give @p minecraft:emerald 5");
		context.waitTicks(10);
		set(Modules.VILLAGER_TRADER, "choice", "Angebot nach Nummer");
		on(Modules.VILLAGER_TRADER);
		context.waitTicks(70);
		check(items(Items.BREAD) == 10 && items(Items.EMERALD) == 0, "villager trader trades everything (" + items(Items.BREAD) + " bread)");
		context.runOnClient(c -> c.player.closeContainer());

		check(ItemBuyerModule.parse("$1.5m") == 1_500_000 && ItemBuyerModule.parse("Preis: 10,000$") == 10_000 && ItemBuyerModule.parse("12.5k") == 12_500 && ItemBuyerModule.parse("frei") < 0,
				"prices are read correctly");
		fresh();
		command("setblock 0 -59 2 minecraft:chest{Items:[{Slot:2b,id:\"minecraft:diamond\",count:1,components:{\"minecraft:lore\":[\"Preis: $900k\"]}},"
				+ "{Slot:5b,id:\"minecraft:diamond\",count:1,components:{\"minecraft:lore\":[\"Preis: $4k\"]}}]}");
		text(Modules.ITEM_BUYER, "item", "diamond");
		text(Modules.ITEM_BUYER, "price", "5k");
		open();
		on(Modules.ITEM_BUYER);
		context.waitTicks(4);
		check(client(c -> c.player.containerMenu.getCarried().is(Items.DIAMOND) && c.player.containerMenu.getSlot(2).hasItem()), "item buyer clicks only on the cheap offer");
		closeChest();

		command("setblock 0 -59 2 minecraft:chest{Items:[{Slot:0b,id:\"minecraft:dirt\",count:5},{Slot:1b,id:\"minecraft:diamond\",count:3},{Slot:9b,id:\"minecraft:bone\",count:9}]}");
		fresh();
		open();
		on(Modules.AUTO_SNATCH);
		context.waitTicks(4);
		check(items(Items.DIAMOND) == 3 && items(Items.DIRT) == 0, "auto snatch takes only the good things");
		off(Modules.AUTO_SNATCH);
		text(Modules.ORDER_DROPPER, "items", "diamond");
		on(Modules.ORDER_DROPPER);
		context.waitTicks(6);
		check(items(Items.DIAMOND) == 0, "order dropper puts the items in");
		off(Modules.ORDER_DROPPER);
		on(Modules.BONE_DROPPER);
		context.waitTicks(6);
		check(server(level -> count(level, net.minecraft.world.entity.item.ItemEntity.class)) == 1, "bone dropper throws bones out of the chest");
		off(Modules.BONE_DROPPER);
		closeChest();

		fresh();
		command("give @p minecraft:bone 64");
		text(Modules.AUTO_SELL, "items", "bone");
		command("setblock 0 -59 2 minecraft:chest");
		open();
		on(Modules.AUTO_SELL);
		context.waitTicks(8);
		check(items(Items.BONE) == 0 && client(c -> c.screen == null), "auto sell fills the window and closes it");
		closeChest();

		fresh();
		command("recipe give @p minecraft:iron_block");
		command("give @p minecraft:iron_ingot 27");
		command("setblock 0 -59 2 minecraft:crafting_table");
		set(Modules.AUTO_CRAFTING, "product", "Eisenblock");
		open();
		on(Modules.AUTO_CRAFTING);
		context.waitTicks(30);
		check(items(Items.IRON_BLOCK) == 3, "auto crafting makes three blocks (" + items(Items.IRON_BLOCK) + ")");
		off(Modules.AUTO_CRAFTING);
		closeChest();

		fresh();
		command("setblock 0 -61 3 minecraft:water");
		command("give @p minecraft:bucket");
		context.waitTicks(5);
		on(Modules.AUTO_DRAIN);
		context.waitTicks(8);
		check(block(0, -61, 3).getFluidState().isEmpty() && items(Items.WATER_BUCKET) == 1, "auto drain takes the water away");
		command("setblock 0 -61 3 minecraft:grass_block");

		fresh();
		command("give @p minecraft:wind_charge 4");
		set(Modules.CLICK_ACTION, "action", "Windkugel");
		on(Modules.CLICK_ACTION);
		look(0, -60);
		context.waitTicks(4);
		input.pressMouse(2);
		context.waitTicks(4);
		check(items(Items.WIND_CHARGE) == 3, "click action throws with the middle mouse button");

		fresh();
		context.runOnClient(c -> c.level.setBlock(new BlockPos(1, -60, 2), Blocks.STONE.defaultBlockState(), 3));
		context.waitTicks(3);
		boolean ghost = client(c -> c.level.getBlockState(new BlockPos(1, -60, 2)).is(Blocks.STONE));
		on(Modules.ANTI_GHOST);
		context.waitTicks(6);
		check(ghost && client(c -> c.level.getBlockState(new BlockPos(1, -60, 2)).isAir()), "anti ghost removes blocks that are not there");

		fresh();
		command("summon minecraft:armor_stand 0.5 -60 2.0");
		husk(0.5, 2.9, 20);
		look(0, 5);
		context.waitTicks(4);
		boolean before = client(c -> c.hitResult instanceof EntityHitResult hit && !(hit.getEntity() instanceof Husk));
		on(Modules.IGNORE_ENTITY);
		context.waitTicks(3);
		check(before && client(c -> c.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Husk), "ignore entity looks through the armor stand");

		fresh();
		on(Modules.RELOG);
		context.waitTicks(3);
		check(client(c -> c.level != null && !Modules.RELOG.isEnabled()), "relog does nothing in a world of your own");

		command("setblock 1 -60 3 minecraft:spawner");
		command("item replace entity @p hotbar.0 with minecraft:netherite_pickaxe[minecraft:enchantments={\"minecraft:efficiency\":5}]");
		set(Modules.SPAWNER_PROTECT, "after", "Nichts");
		context.waitTicks(5);
		on(Modules.SPAWNER_PROTECT);
		context.waitTicks(5);
		boolean calm = block(1, -60, 3).is(Blocks.SPAWNER);
		stranger(0.5, 9.5);
		context.waitTicks(40);
		check(calm && block(1, -60, 3).isAir(), "spawner protect takes the spawner down when a stranger comes");
		strangerLeaves();

		fresh();
		command("setblock 1 -60 2 minecraft:red_bed[part=foot,facing=south]");
		context.waitTicks(5);
		on(Modules.BED_BREAKER);
		context.waitTicks(20);
		check(block(1, -60, 2).isAir(), "bedwars breaker breaks the bed");

		fresh();
		set(Modules.AUTO_TPA, "only_friends", false);
		on(Modules.AUTO_TPA);
		context.runOnClient(c -> Modules.AUTO_TPA.onMessage("Alex has requested to teleport to you. /tpaccept"));
		check(client(c -> Modules.AUTO_TPA.isAnswering()), "auto tpa answers requests");
		context.waitTicks(15);

		text(Modules.AUTO_PROMO, "message", "/time set noon");
		on(Modules.AUTO_PROMO);
		context.waitTicks(25);
		works(Modules.AUTO_PROMO);

		fresh();
		set(Modules.FAKE_FRIENDS, "hearts", true);
		on(Modules.FAKE_FRIENDS);
		command("tp @p 0.5 -60 8.5 180 5");
		context.waitTicks(40);
		shot("fx-friends");
		check(client(c -> c.level.players().size() == 3 && c.level.players().stream().allMatch(player -> player.distanceTo(c.player) < 6)), "fake friends follow you");
		off(Modules.FAKE_FRIENDS);
		check(client(c -> c.level.players().size() == 1), "fake friends go away");
		on(Modules.FAKE_FPS);
		check(client(c -> Modules.FAKE_FPS.change(60) == 180), "fake fps multiplies");
		text(Modules.NAME_CHANGER, "name", "Held");
		on(Modules.NAME_CHANGER);
		check(client(c -> Modules.NAME_CHANGER.change(Component.literal("Hallo " + c.getUser().getName())).getString().equals("Hallo Held")), "name changer shows another name");
		fresh();
	}

	/** Music, lyrics, bass and the small games. Needs a sound device, see the variable ALSOFT_DRIVERS. */
	void sound() {
		fresh();
		java.nio.file.Path music = context.computeOnClient(c -> de.novaclient.fx.MusicPlayer.folder());
		try (var song = de.novaclient.NovaClient.class.getResourceAsStream("/assets/novaclient/sounds/kill.ogg")) {
			java.nio.file.Files.createDirectories(music);
			java.nio.file.Files.copy(song, music.resolve("Testlied.ogg"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			java.nio.file.Files.writeString(music.resolve("Testlied.lrc"), "[00:00.00] Nova leuchtet in der Nacht\n[01:00.00] Ende");
		} catch (java.io.IOException exception) {
			throw new AssertionError(exception);
		}
		boolean device = client(c -> c.getSoundManager().getAvailableSounds().size() > 100 && !c.getSoundManager().getDebugString().startsWith("Sounds: 0/0"));
		on(Modules.BASS_BOOSTER);
		on(Modules.ISLAND);
		on(Modules.WORLD_LYRICS);
		look(0, -10);
		for (de.novaclient.fx.MusicPlayer.Included included : de.novaclient.fx.MusicPlayer.Included.values()) {
			set(Modules.MUSIC, "song", included.title());
			on(Modules.MUSIC);
			context.waitTicks(30);
			check(client(c -> de.novaclient.fx.MusicPlayer.isPlaying() && de.novaclient.fx.MusicPlayer.title().equals(included.title())), "the song \"" + included.title() + "\" plays");
		}
		off(Modules.MUSIC);
		set(Modules.MUSIC, "song", "Alle nacheinander");
		set(Modules.MUSIC, "source", "Nur deine eigenen");
		on(Modules.MUSIC);
		context.waitTicks(14);
		shot("fx-music");
		check(client(c -> de.novaclient.fx.MusicPlayer.title().equals("Testlied") && de.novaclient.fx.MusicPlayer.line().equals("Nova leuchtet in der Nacht")), "the music player shows title and text");
		de.novaclient.NovaClient.LOGGER.info("sound device: {} ({})", device, context.computeOnClient(c -> c.getSoundManager().getDebugString()));
		if (device) {
			context.runOnClient(c -> de.novaclient.fx.SoundFx.play("kill", 1, 1));
			context.waitTicks(20);
			check(client(c -> de.novaclient.fx.Bass.isReady()), "the bass booster has an equalizer");
		}
		works(Modules.MUSIC, Modules.WORLD_LYRICS, Modules.ISLAND, Modules.BASS_BOOSTER);
		fresh();

		com.google.gson.JsonObject hello = new com.google.gson.JsonObject();
		hello.addProperty("v", 1);
		byte[] message = de.novaclient.feature.misc.DiscordModule.message(0, hello);
		check(message.length == 15 && message[4] == 7 && message[8] == '{', "messages for discord have the right form");
		text(Modules.DISCORD, "application", "123456789012345678");
		on(Modules.DISCORD);
		context.waitTicks(10);
		works(Modules.DISCORD);
		fresh();

		on(Modules.MINI_GAMES);
		context.waitTicks(3);
		int count = context.computeOnClient(c -> ((de.novaclient.ui.games.GamesScreen) c.screen).count());
		for (int i = 0; i < count; i++) {
			int index = i;
			context.runOnClient(c -> ((de.novaclient.ui.games.GamesScreen) c.screen).choose(index));
			context.waitTicks(2);
			context.runOnClient(c -> ((de.novaclient.ui.games.GamesScreen) c.screen).pressAll());
			context.waitTicks(i == 3 ? 24 : 6);
			shot("fx-game-" + i);
		}
		check(count == 10, "ten small games run");
		context.setScreen(() -> null);
	}

	// ------------------------------------------------------------------ helpers

	/** How far an opponent flies away from you after a hit. */
	private double push() {
		command("summon minecraft:husk 0.5 -60 2.8 {Silent:1b,PersistenceRequired:1b}");
		context.waitFor(c -> husk(c) != null);
		command("effect give @e[type=minecraft:husk] minecraft:slowness 10 10 true");
		context.waitTicks(12);
		look(0, 10);
		double before = huskZ();
		context.runOnClient(c -> c.gameMode.attack(c.player, husk(c)));
		context.waitTicks(6);
		double way = huskZ() - before;
		command("kill @e[type=!player]");
		context.waitTicks(3);
		return way;
	}

	private double huskZ() {
		return test.host().computeOnServer(server -> {
			for (Entity entity : server.overworld().getAllEntities()) {
				if (entity instanceof Husk husk) {
					return husk.getZ();
				}
			}
			return 0.0;
		});
	}

	private Vec3 serverPosition() {
		return test.host().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().position());
	}

	private float serverYaw() {
		return test.host().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getYRot());
	}

	/** Another player, who only exists on this side. */
	private void stranger(double x, double z) {
		context.runOnClient(c -> {
			RemotePlayer player = new RemotePlayer(c.level, new GameProfile(UUID.nameUUIDFromBytes("fremder".getBytes()), "Fremder"));
			player.setId(5000);
			player.setPos(x, -60, z);
			c.level.addEntity(player);
		});
	}

	private void strangerLeaves() {
		context.runOnClient(c -> c.level.removeEntity(5000, Entity.RemovalReason.DISCARDED));
	}

	protected void text(Module module, String id, String value) {
		context.runOnClient(c -> ((de.novaclient.setting.TextSetting) module.settings().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow()).set(value));
	}

	private void open() {
		look(0, 0);
		context.waitTicks(6);
		input.holdKey(options -> options.keyUse);
		context.waitTick();
		input.releaseKey(options -> options.keyUse);
		context.waitTicks(6);
	}

	private void closeChest() {
		context.runOnClient(c -> c.player.closeContainer());
		command("setblock 0 -59 2 minecraft:air");
		context.waitTicks(3);
	}

	protected int items(Item item) {
		return context.computeOnClient(c -> c.player.getInventory().countItem(item));
	}

	private void place(int x, int y, int z, Direction side) {
		context.runOnClient(c -> c.gameMode.useItemOn(c.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(new BlockPos(x, y, z)).relative(side, 0.5), side, new BlockPos(x, y, z), false)));
		context.waitTicks(3);
	}

	private int stones(int x0, int x1, int z0, int z1) {
		return server((ServerLevel level) -> {
			int count = 0;
			for (BlockPos pos : BlockPos.betweenClosed(x0, -60, z0, x1, -57, z1)) {
				count += level.getBlockState(pos).is(Blocks.COBBLESTONE) ? 1 : 0;
			}
			return count;
		});
	}
}
