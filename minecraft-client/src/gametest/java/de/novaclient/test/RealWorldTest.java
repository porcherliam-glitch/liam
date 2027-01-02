package de.novaclient.test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.feature.bot.BotModule;
import de.novaclient.feature.bot.PvpBotModule;
import de.novaclient.module.Module;
import de.novaclient.util.Aim;
import de.novaclient.util.CostMeter;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** In a normal world with hills, trees, caves and creatures that fight back. */
@SuppressWarnings("UnstableApiUsage")
class RealWorldTest extends MoreModulesTest {
	RealWorldTest(ClientSmokeTest test, ClientGameTestContext context, TestSingleplayerContext world) {
		super(test, context, world);
	}

	protected BlockPos start;
	private int stuck;

	@Override
	protected void shot(String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1280, 720));
		NovaClient.LOGGER.info("picture {}", name);
	}


	/** Everything off, healthy, on the ground at a place of the landscape. */
	protected void at(int x, int z) {
		fresh();
		command("gamerule spawn_mobs false");
		command("gamerule mob_griefing false");
		context.waitTicks(4);
		command("spreadplayers " + x + " " + z + " 0 1 false @p");
		for (int i = 0; i < 200 && !client(c -> c.player.onGround() && Math.abs(c.player.getX() - x) < 4); i++) {
			context.waitTick();
		}
		context.waitTicks(10);
		start = context.computeOnClient(c -> c.player.blockPosition());
		if (start.getY() < 50) {
			throw new AssertionError("No ground at " + x + " " + z);
		}
	}

	private int ground(int x, int z) {
		return server(level -> {
			level.getChunk(x >> 4, z >> 4);
			return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		});
	}

	/** Waits until the condition is true and returns the ticks it took, or -1. */
	private int until(int limit, Predicate<Minecraft> condition) {
		for (int i = 0; i < limit; i++) {
			if (client(condition)) {
				return i;
			}
			if (i % 100 == 99) {
				NovaClient.LOGGER.info("state after {}: {}", i + 1, context.computeOnClient(RealWorldTest::state));
			}
			context.waitTick();
		}
		NovaClient.LOGGER.info("state at the end: {}", context.computeOnClient(RealWorldTest::state));
		shot("fx-stuck-" + ++stuck);
		return -1;
	}

	private static String state(Minecraft client) {
		StringBuilder text = new StringBuilder(client.player.blockPosition().toShortString()).append(" health ").append(client.player.getHealth());
		for (BotModule bot : Modules.bots()) {
			if (bot.isEnabled()) {
				text.append(", ").append(bot.name()).append(": ").append(bot.status()).append(" [").append(bot.navigation()).append(']');
			}
		}
		return text.toString();
	}

	/** Long ways through the landscape. */
	void walking() {
		smoothness();
		int[][] goals = {{60, 10}, {20, 70}, {-50, 30}};
		for (int[] goal : goals) {
			at(0, 0);
			text(Modules.TRAVEL, "goal", goal[0] + " " + goal[1]);
			double distance = Math.hypot(goal[0] - start.getX(), goal[1] - start.getZ());
			on(Modules.TRAVEL);
			context.waitTicks(30);
			if (goal == goals[0]) {
				shot("fx-real-walk");
			}
			int ticks = until(900, c -> !Modules.TRAVEL.isEnabled());
			double missing = context.computeOnClient(c -> Math.hypot(goal[0] + 0.5 - c.player.getX(), goal[1] + 0.5 - c.player.getZ()));
			check(ticks >= 0 && missing < 4, String.format("auto walker reaches %d %d (%.0f blocks in %.1f s, %.1f left, health %.0f)", goal[0], goal[1], distance, (ticks + 30) / 20.0, missing,
					health()));
		}
	}

	/** The view turns in every picture, evenly and without jumps. */
	private void smoothness() {
		at(0, 0);
		String result = context.computeOnClient(c -> {
			StringBuilder text = new StringBuilder();
			for (int rate : new int[] {30, 60, 144, 300}) {
				c.player.setYRot(0);
				c.player.setXRot(0);
				Vec3 eyes = c.player.getEyePosition();
				Vec3 place = eyes.add(20, 5, 0);
				Aim.at(Aim.FIGHT, place, 50);
				float last = 0;
				float most = 0;
				boolean back = false;
				int pictures = 0;
				while (Aim.error() > 1 && pictures < rate * 3 || pictures == 0) {
					Aim.frame(c, 1, 1F / rate);
					float yaw = c.player.getYRot();
					back |= yaw > last + 0.001F;
					most = Math.max(most, (last - yaw) * rate);
					last = yaw;
					pictures++;
				}
				text.append(String.format("%d fps: %.2f s, fastest %.0f degrees/s%s; ", rate, pictures / (float) rate, most, back ? ", swings back!" : ""));
			}
			Aim.stop();
			return text.toString();
		});
		NovaClient.LOGGER.info("aim: {}", result);
		check(!result.contains("back"), "the view turns evenly: " + result);
	}

	/** Circling around an opponent that moves and fights. */
	void strafing() {
		at(0, 0);
		clearing(14);
		zombie(6, 6, 300);
		command("effect give @p minecraft:resistance 600 4 true");
		on(Modules.TARGET_STRAFE);
		circle("target strafe without any key", 2.6);
		on(Modules.AURA);
		float before = zombieHealth();
		circle("target strafe together with aura", 2.6);
		float after = zombieHealth();
		check(after < before - 8, "aura hits while circling (" + before + " -> " + after + ")");
		shot("fx-real-strafe");
		off(Modules.AURA);
		set(Modules.TARGET_STRAFE, "distance", 4.5);
		circle("target strafe with a larger distance", 4.5);
		set(Modules.TARGET_STRAFE, "speed", "Eigenes Tempo");
		circle("target strafe with its own speed", 4.5);

		at(0, 0);
		command("effect give @p minecraft:resistance 600 4 true");
		zombie(5, 5, 300);
		on(Modules.TARGET_STRAFE);
		circle("target strafe between trees and hills", 2.6);
	}

	private void circle(String what, double wanted) {
		context.waitTicks(50);
		double[] sum = new double[3];
		double[] last = {Double.NaN};
		for (int i = 0; i < 120; i++) {
			context.waitTick();
			double[] now = context.computeOnClient(c -> {
				LivingEntity zombie = zombie(c);
				if (zombie == null) {
					return null;
				}
				double x = c.player.getX() - zombie.getX();
				double z = c.player.getZ() - zombie.getZ();
				return new double[] {Math.toDegrees(Math.atan2(z, x)), Math.hypot(x, z), Aim.angleTo(c.player, zombie.getBoundingBox().getCenter())};
			});
			if (now == null) {
				break;
			}
			if (!Double.isNaN(last[0])) {
				sum[0] += Math.abs(Mth.wrapDegrees(now[0] - last[0]));
			}
			last[0] = now[0];
			sum[1] += now[1] / 120;
			sum[2] += now[2] / 120;
		}
		check(sum[0] > 300 && Math.abs(sum[1] - wanted) < 1.3 && sum[2] < 30, String.format("%s: %.0f degrees around in 6 s, %.1f blocks away on average, looks %.0f degrees past it", what, sum[0],
				sum[1], sum[2]));
	}

	/** Flat ground with grass, without trees. */
	protected void clearing(int radius) {
		BlockPos at = start;
		command("fill " + (at.getX() - radius) + " " + (at.getY() - 3) + " " + (at.getZ() - radius) + " " + (at.getX() + radius) + " " + (at.getY() - 1) + " " + (at.getZ() + radius) + " minecraft:grass_block");
		for (int y = 0; y < 24; y += 8) {
			command("fill " + (at.getX() - radius) + " " + (at.getY() + y) + " " + (at.getZ() - radius) + " " + (at.getX() + radius) + " " + (at.getY() + y + 7) + " " + (at.getZ() + radius) + " minecraft:air");
		}
		context.waitTicks(10);
	}

	/** An opponent that attacks, next to the start. */
	protected void zombie(int dx, int dz, int health) {
		int x = start.getX() + dx;
		int z = start.getZ() + dz;
		command("summon minecraft:husk " + (x + 0.5) + " " + ground(x, z) + " " + (z + 0.5) + " {Silent:1b,PersistenceRequired:1b,Health:" + health
				+ "f,attributes:[{id:\"minecraft:max_health\",base:" + health + "},{id:\"minecraft:follow_range\",base:60}]}");
		context.waitTicks(4);
	}

	private static LivingEntity zombie(Minecraft client) {
		return husk(client);
	}

	private float zombieHealth() {
		return huskHealth();
	}

	protected int zombies() {
		return server(level -> count(level, Husk.class));
	}

	protected void equip(String sword) {
		armor();
		command("item replace entity @p hotbar.0 with " + sword);
		command("item replace entity @p hotbar.1 with minecraft:netherite_axe");
		command("item replace entity @p hotbar.2 with minecraft:golden_apple 16");
		context.waitTicks(5);
	}

	/** Every fighting style against three opponents that fight back, in the landscape. */
	void fighting(boolean second) {
		Map<PvpBotModule, String[]> styles = new LinkedHashMap<>();
		styles.put(Modules.SWORD_PVP, new String[0]);
		styles.put(Modules.SMP_PVP, new String[] {"weapon.offhand with minecraft:shield", "hotbar.3 with minecraft:ender_pearl 16"});
		styles.put(Modules.UHC_PVP, new String[] {"hotbar.3 with minecraft:bow", "hotbar.4 with minecraft:fishing_rod", "inventory.0 with minecraft:arrow 64"});
		styles.put(Modules.MACE_PVP, new String[] {"hotbar.3 with minecraft:mace", "hotbar.4 with minecraft:wind_charge 64"});
		styles.put(Modules.CRYSTAL_PVP, new String[] {"hotbar.3 with minecraft:end_crystal 64", "hotbar.4 with minecraft:obsidian 64", "inventory.0 with minecraft:totem_of_undying", "inventory.1 with minecraft:totem_of_undying"});
		for (Map.Entry<PvpBotModule, String[]> style : styles.entrySet()) {
			PvpBotModule bot = style.getKey();
			if ((bot == Modules.MACE_PVP || bot == Modules.CRYSTAL_PVP) != second) {
				continue;
			}
			at(0, 0);
			if (bot == Modules.MACE_PVP) {
				// Jumping high needs open sky.
				clearing(18);
			}
			equip("minecraft:netherite_sword[minecraft:enchantments={\"minecraft:sharpness\":3}]");
			for (String item : style.getValue()) {
				command("item replace entity @p " + item);
			}
			int health = bot == Modules.CRYSTAL_PVP || bot == Modules.MACE_PVP ? 60 : 20;
			zombie(14, 3, health);
			zombie(-9, 12, health);
			zombie(2, -16, health);
			set(bot, "range", 64.0);
			context.waitTicks(10);
			on(bot);
			context.waitTicks(60);
			shot("fx-real-" + bot.id());
			boolean special = false;
			int ticks = 60;
			while (ticks < 900 && zombies() > 0 && health() > 0) {
				String status = context.computeOnClient(c -> bot.status());
				special |= status.contains("Kristall") || status.contains("oben") || status.contains("Schießt");
				if (ticks % 100 == 0) {
					NovaClient.LOGGER.info("state after {}: {}, {} left", ticks, context.computeOnClient(RealWorldTest::state), zombies());
				}
				context.waitTick();
				ticks++;
			}
			int left = zombies();
			check(left == 0 && health() > 0, String.format("%s defeats three opponents (%d left, %.1f s, health %.0f)", bot.name(), left, ticks / 20.0, health()));
			if (bot == Modules.CRYSTAL_PVP || bot == Modules.MACE_PVP || bot == Modules.UHC_PVP) {
				check(special, bot.name() + " uses its special weapon");
			}
			off(bot);
		}
	}

	/** Trees, ores and holes in the landscape. */
	void working() {
		at(0, 0);
		command("gamerule block_drops true");
		command("item replace entity @p hotbar.0 with minecraft:diamond_axe[minecraft:enchantments={\"minecraft:efficiency\":3}]");
		command("item replace entity @p hotbar.1 with minecraft:dirt 64");
		set(Modules.TREE_FARMER, "radius", 4.0);
		context.waitTicks(5);
		on(Modules.TREE_FARMER);
		context.waitTicks(60);
		shot("fx-real-tree");
		until(900, c -> logs(c) >= 14);
		int wood = context.computeOnClient(RealWorldTest::logs);
		check(wood >= 12, "tree farmer collects real trees (" + wood + " logs)");

		at(-38, 18);
		command("item replace entity @p hotbar.0 with minecraft:netherite_pickaxe[minecraft:enchantments={\"minecraft:efficiency\":5}]");
		command("item replace entity @p hotbar.1 with minecraft:netherite_shovel[minecraft:enchantments={\"minecraft:efficiency\":5}]");
		command("item replace entity @p hotbar.2 with minecraft:cobblestone 64");
		BlockPos ore = start.offset(9, -12, 6);
		command("fill " + ore.getX() + " " + ore.getY() + " " + ore.getZ() + " " + (ore.getX() + 1) + " " + (ore.getY() + 1) + " " + (ore.getZ() + 1) + " minecraft:diamond_ore");
		set(Modules.ORE_MINER, "radius", 2.0);
		context.waitTicks(10);
		on(Modules.ORE_MINER);
		until(1300, c -> c.player.getInventory().countItem(Items.DIAMOND) >= 8);
		int diamonds = items(Items.DIAMOND);
		shot("fx-real-ore");
		check(diamonds >= 7, "ore miner brings the whole vein from 12 blocks below (" + diamonds + " diamonds, health " + health() + ")");

		at(-20, 12);
		command("item replace entity @p hotbar.0 with minecraft:netherite_shovel[minecraft:enchantments={\"minecraft:efficiency\":5}]");
		command("item replace entity @p hotbar.1 with minecraft:netherite_pickaxe[minecraft:enchantments={\"minecraft:efficiency\":5}]");
		command("item replace entity @p hotbar.2 with minecraft:cobblestone 64");
		set(Modules.AREA_MINER, "width", 5.0);
		set(Modules.AREA_MINER, "length", 5.0);
		set(Modules.AREA_MINER, "depth", 3.0);
		context.waitTicks(5);
		on(Modules.AREA_MINER);
		context.waitTicks(50);
		shot("fx-real-area");
		int ticks = until(1200, c -> !Modules.AREA_MINER.isEnabled());
		int left = server(level -> {
			int solid = 0;
			for (BlockPos pos : BlockPos.betweenClosed(start.offset(-2, -3, 1), start.offset(2, 1, 5))) {
				solid += level.getBlockState(pos).isAir() ? 0 : 1;
			}
			return solid;
		});
		check(ticks >= 0 && left == 0, "area miner empties 5 x 5 x 5 blocks of a hill (" + left + " left, " + (ticks + 50) / 20 + " s)");
	}

	private static int logs(Minecraft client) {
		int logs = 0;
		for (int slot = 0; slot < 36; slot++) {
			ItemStack stack = client.player.getInventory().getItem(slot);
			logs += stack.is(ItemTags.LOGS) ? stack.getCount() : 0;
		}
		return logs;
	}

	/** Farms, houses, villagers, tunnels and flying. */
	void crafting() {
		at(0, 0);
		clearing(12);
		String field = (start.getX() + 3) + " " + (start.getY() - 1) + " " + (start.getZ() + 2) + " " + (start.getX() + 11) + " " + (start.getY() - 1) + " " + (start.getZ() + 10);
		command("fill " + field + " minecraft:farmland[moisture=7]");
		command("fill " + field.replace(" " + (start.getY() - 1) + " ", " " + start.getY() + " ") + " minecraft:wheat[age=7]");
		command("setblock " + (start.getX() + 7) + " " + start.getY() + " " + (start.getZ() + 6) + " minecraft:air");
		command("setblock " + (start.getX() + 7) + " " + (start.getY() - 1) + " " + (start.getZ() + 6) + " minecraft:water");
		command("gamerule block_drops true");
		command("gamerule random_tick_speed 0");
		command("item replace entity @p hotbar.1 with minecraft:wheat_seeds 64");
		context.waitTicks(10);
		on(Modules.AUTO_FARM);
		context.waitTicks(100);
		shot("fx-real-farm");
		BlockPos home = start;
		Function<ServerLevel, Integer> young = level -> {
			int count = 0;
			for (BlockPos pos : BlockPos.betweenClosed(home.offset(3, 0, 2), home.offset(11, 0, 10))) {
				BlockState state = level.getBlockState(pos);
				count += state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state) ? 1 : 0;
			}
			return count;
		};
		for (int i = 0; i < 30 && server(young) < 78; i++) {
			context.waitTicks(20);
		}
		until(200, c -> c.player.getInventory().countItem(Items.WHEAT) >= 60);
		check(server(young) >= 76 && items(Items.WHEAT) >= 55, "auto farm walks through the field (" + server(young) + " of 80 planted again, " + items(Items.WHEAT) + " wheat)");

		at(0, 0);
		command("item replace entity @p hotbar.0 with minecraft:cobblestone 64");
		command("item replace entity @p hotbar.1 with minecraft:cobblestone 64");
		command("item replace entity @p hotbar.2 with minecraft:cobblestone 64");
		command("item replace entity @p hotbar.3 with minecraft:cobblestone 64");
		set(Modules.AUTO_BUILDER, "shape", "Haus");
		clearing(12);
		on(Modules.AUTO_BUILDER);
		context.waitTicks(100);
		shot("fx-real-house");
		int ticks = until(900, c -> !Modules.AUTO_BUILDER.isEnabled());
		int stones = server(level -> {
			int count = 0;
			for (BlockPos pos : BlockPos.betweenClosed(start.offset(-8, 0, -8), start.offset(8, 6, 8))) {
				count += level.getBlockState(pos).is(Blocks.COBBLESTONE) ? 1 : 0;
			}
			return count;
		});
		check(ticks >= 0 && stones >= 80, "auto builder builds a house by itself (" + stones + " blocks in " + (ticks + 100) / 20 + " s)");
		shot("fx-real-house-done");

		at(-40, 20);
		int vx = start.getX() + 12;
		int vz = start.getZ() + 5;
		command("summon minecraft:villager " + vx + " " + ground(vx, vz) + " " + vz + " {Silent:1b,VillagerData:{profession:\"minecraft:farmer\",level:2,type:\"minecraft:plains\"},Offers:{Recipes:["
				+ "{buy:{id:\"minecraft:emerald\",count:1},sell:{id:\"minecraft:bread\",count:2},maxUses:12,uses:0,rewardExp:0b,xp:0,priceMultiplier:0.0f}]}}");
		command("give @p minecraft:emerald 5");
		text(Modules.VILLAGER_TRADER, "item", "bread");
		context.waitTicks(10);
		on(Modules.VILLAGER_TRADER);
		until(500, c -> c.player.getInventory().countItem(Items.BREAD) >= 10);
		check(items(Items.BREAD) >= 10, "villager trader walks to the villager and trades (" + items(Items.BREAD) + " bread)");
		off(Modules.VILLAGER_TRADER);
		context.runOnClient(c -> c.player.closeContainer());

		at(0, 0);
		command("item replace entity @p armor.chest with minecraft:elytra");
		command("give @p minecraft:firework_rocket 64");
		text(Modules.ELYTRA_PILOT, "goal", "260 40");
		set(Modules.ELYTRA_PILOT, "height", 130.0);
		context.waitTicks(5);
		on(Modules.ELYTRA_PILOT);
		context.waitTicks(140);
		shot("fx-real-pilot");
		ticks = until(1100, c -> !Modules.ELYTRA_PILOT.isEnabled());
		double missing = context.computeOnClient(c -> Math.hypot(260 - c.player.getX(), 40 - c.player.getZ()));
		check(ticks >= 0 && missing < 50 && health() > 10, String.format("elytra pilot takes off, flies 260 blocks and lands (%.0f blocks left, health %.0f)", missing, health()));
	}

	/** Processor time of every module. */
	void costs() {
		List<String> report = new ArrayList<>();
		int count = context.computeOnClient(c -> Modules.all().size());
		for (int i = 0; i < count; i++) {
			int index = i;
			String name = context.computeOnClient(c -> Modules.all().get(index).id());
			if (name.equals("mini_games") || name.equals("quick_start") || name.equals("timer") || name.equals("relog")) {
				continue;
			}
			context.runOnClient(c -> Modules.all().get(index).setEnabled(true));
			context.waitTicks(6);
			context.runOnClient(c -> CostMeter.reset());
			context.waitTicks(14);
			report.add(context.computeOnClient(c -> {
				Module module = Modules.all().get(index);
				CostMeter.Cost cost = CostMeter.costs().get(module);
				module.restoreDefaults();
				return cost == null ? "" : String.format("%7.3f %7.3f %7.3f %7.3f %s", Math.max(cost.worstTick(), cost.worstFrame()), cost.worstTick(), cost.tick(), cost.worstFrame(), module.id());
			}));
		}
		report.sort(Comparator.reverseOrder());
		NovaClient.LOGGER.info("cost: worst, worst tick, tick, worst frame");
		report.stream().filter(line -> !line.isEmpty()).limit(45).forEach(line -> NovaClient.LOGGER.info("cost: {}", line));
	}

	// ------------------------------------------------------------------ pictures for the guide

	private void picture(String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1920, 1080));
		NovaClient.LOGGER.info("picture {}", name);
	}

	private void enemy() {
		command("kill @e[type=minecraft:husk]");
		command("execute at @p run summon minecraft:husk ^ ^ ^3.4 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
		command("gamerule send_command_feedback false");
		command("execute as @e[type=minecraft:husk] at @s facing entity @p feet run tp @s ~ ~ ~ ~ 0");
		context.waitTicks(6);
	}

	private void strike() {
		context.runOnClient(c -> {
			c.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
			for (net.minecraft.world.entity.Entity entity : c.level.entitiesForRendering()) {
				if (entity instanceof Husk husk && husk.distanceTo(c.player) < 8) {
					de.novaclient.fx.Combat.onAttack(c, husk);
				}
			}
		});
	}

	/** The looks in a landscape, large enough for the guide and the quick start. */
	void gallery() {
		context.runOnClient(c -> {
			c.options.renderDistance().set(7);
			c.options.fov().set(75);
		});
		at(0, 0);
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
		command("effect clear @p");
		context.waitTicks(200);
		// A clearing with a view
		command("execute at @p run fill ~-9 ~ ~-14 ~9 ~12 ~8 minecraft:air");
		command("execute at @p run fill ~-9 ~-1 ~-14 ~9 ~-1 ~8 minecraft:grass_block");
		command("gamerule send_command_feedback false");
		command("gamerule mob_drops false");
		command("kill @e[type=minecraft:item]");
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(40);
		context.runOnClient(c -> c.gui.getChat().clearMessages(false));
		look(200, 6);
		enemy();
		picture("gallery-plain");
		for (String look : Modules.LOOK_PACK.names()) {
			command(look.equals("Engel") ? "time set noon" : look.equals("Frost") || look.equals("Schatten") || look.equals("Galaxie") ? "time set 13200" : "time set 12300");
			set(Modules.LOOK_PACK, "pack", look);
			on(Modules.LOOK_PACK);
			set(Modules.SLASH_FX, "length", 300.0);
			set(Modules.SLASH_FX, "critical", false);
			context.waitTicks(50);
			look(200, 6);
			enemy();
			context.runOnClient(c -> c.player.setDeltaMovement(0, 0, 0));
			strike();
			context.waitTicks(4);
			picture("gallery-" + look + "-hit");
			context.waitTicks(30);
			command("kill @e[type=minecraft:husk]");
			context.runOnClient(c -> c.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			look(200, 10);
			context.waitTicks(20);
			picture("gallery-" + look + "-back");
			context.runOnClient(c -> c.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			context.waitTicks(4);
		}
		off(Modules.LOOK_PACK);
	}
}
