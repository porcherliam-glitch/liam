package de.novaclient.test;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.module.Module;
import de.novaclient.setting.ActionSetting;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.Setting;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;

/** Uses the modules for fighting, moving and working in the world and looks at what really happens there. */
@SuppressWarnings("UnstableApiUsage")
class ModulesTest {
	protected final ClientSmokeTest test;
	protected final ClientGameTestContext context;
	protected final TestSingleplayerContext world;
	protected final TestInput input;

	ModulesTest(ClientSmokeTest test, ClientGameTestContext context, TestSingleplayerContext world) {
		this.test = test;
		this.context = context;
		this.world = world;
		this.input = context.getInput();
	}

	// ------------------------------------------------------------------ fighting

	void fighting() {
		fresh();
		husk(2.5, 4.5, 20);
		on(Modules.AIM_LOCK);
		context.waitTicks(25);
		check(client(c -> Math.abs(c.player.getYRot() + 26.6F) < 4), "aim lock looks at the opponent (" + context.computeOnClient(c -> c.player.getYRot()) + ")");

		fresh();
		double pushed = pushed();
		on(Modules.ANTI_KNOCKBACK);
		double held = pushed();
		check(pushed > 1 && held < 0.05, String.format("anti knockback: %.2f blocks without, %.2f with", pushed, held));

		fresh();
		command("give @p minecraft:bow");
		command("give @p minecraft:arrow 16");
		context.waitTicks(5);
		on(Modules.AUTO_BOW);
		look(0, -5);
		input.holdKey(options -> options.keyUse);
		context.waitTicks(32);
		input.releaseKey(options -> options.keyUse);
		check(server(level -> count(level, AbstractArrow.class)) > 0, "auto bow lets go by itself");

		fresh();
		command("item replace entity @p weapon.offhand with minecraft:shield");
		husk(0.5, 3.5, 20);
		on(Modules.AUTO_SHIELD);
		context.waitTicks(10);
		check(client(c -> c.player.isUsingItem()), "auto shield lifts the shield");
		off(Modules.AUTO_SHIELD);
		context.waitTicks(4);
		check(client(c -> !c.player.isUsingItem()), "auto shield lowers it again");

		fresh();
		for (String part : new String[] {"head minecraft:netherite_helmet", "chest minecraft:netherite_chestplate", "legs minecraft:netherite_leggings", "feet minecraft:netherite_boots"}) {
			command("item replace entity @p armor." + part.replace(" ", " with ") + "[minecraft:enchantments={\"minecraft:protection\":4}]");
		}
		command("fill -3 -61 1 3 -61 7 minecraft:obsidian");
		command("give @p minecraft:end_crystal 16");
		husk(0.5, 4.5, 60);
		on(Modules.AUTO_CRYSTAL);
		context.waitTicks(30);
		off(Modules.AUTO_CRYSTAL);
		check(health() > 5, "auto crystal spares yourself (health " + health() + ")");
		check(huskHealth() < 50, "auto crystal hurts the opponent (health " + huskHealth() + " of 60)");
		command("fill -3 -61 1 3 -61 7 minecraft:grass_block");

		fresh();
		command("effect give @p minecraft:resistance 60 4 true");
		command("setblock 0 -59 2 minecraft:respawn_anchor");
		command("give @p minecraft:diamond_sword");
		command("give @p minecraft:glowstone 4");
		set(Modules.ANCHOR_MACRO, "explode", false);
		context.waitTicks(8);
		on(Modules.ANCHOR_MACRO);
		context.waitTicks(10);
		check(server(level -> level.getBlockState(new BlockPos(0, -59, 2)).getValue(RespawnAnchorBlock.CHARGE)) == 1, "anchor macro loads the anchor once");
		set(Modules.ANCHOR_MACRO, "explode", true);
		context.waitTicks(12);
		check(server(level -> level.getBlockState(new BlockPos(0, -59, 2)).isAir() ? 1 : 0) == 1, "anchor macro sets it off");
		repairGround();

		fresh();
		command("item replace entity @p hotbar.2 with minecraft:golden_apple 4");
		command("damage @p 12 minecraft:generic");
		context.waitTicks(5);
		on(Modules.AUTO_GAP);
		context.waitTicks(50);
		check(client(c -> c.player.getInventory().countItem(Items.GOLDEN_APPLE) == 3 && c.player.getAbsorptionAmount() > 0), "auto gap eats one apple");
		check(client(c -> c.player.getInventory().getSelectedSlot() == 0 && !c.options.keyUse.isDown()), "auto gap gives the hand back");

		fresh();
		command("item replace entity @p hotbar.3 with minecraft:splash_potion[minecraft:potion_contents={potion:\"minecraft:strong_healing\"}]");
		command("item replace entity @p inventory.4 with minecraft:splash_potion[minecraft:potion_contents={potion:\"minecraft:strong_healing\"}]");
		command("damage @p 14 minecraft:generic");
		context.waitTicks(5);
		float weak = health();
		on(Modules.AUTO_POT);
		context.waitTicks(30);
		check(health() > weak + 3, "auto pot heals (" + weak + " -> " + health() + ")");

		fresh();
		husk(0.5, 3.5, 20);
		command("give @p minecraft:cobweb 4");
		context.waitTicks(5);
		on(Modules.AUTO_WEB);
		context.waitTicks(10);
		check(block(0, -60, 3).is(Blocks.COBWEB), "auto web puts a cobweb on the opponent");
		fresh();
		command("setblock 0 -60 3 minecraft:air");
		husk(0.5, 3.5, 20);
		command("give @p minecraft:obsidian 32");
		set(Modules.AUTO_TRAP, "delay", 0.0);
		context.waitTicks(5);
		on(Modules.AUTO_TRAP);
		context.waitTicks(25);
		check(block(1, -60, 3).is(Blocks.OBSIDIAN) && block(0, -60, 2).is(Blocks.OBSIDIAN), "auto trap builds a cage");
		command("fill -2 -60 1 3 -56 6 minecraft:air");

		fresh();
		command("give @p minecraft:iron_sword");
		float normal = hitDamage();
		on(Modules.CRITICALS);
		float critical = hitDamage();
		check(critical > normal * 1.3F, "criticals: " + normal + " damage without, " + critical + " with");

		fresh();
		set(Modules.JUMP_RESET, "hits", false);
		on(Modules.JUMP_RESET);
		context.waitTicks(3);
		command("damage @p 1 minecraft:generic");
		check(risesWithin(8, 0.2), "jump reset jumps with the hit");

		fresh();
		husk(0.5, 4.35, 20);
		look(0, 5);
		context.waitTicks(5);
		boolean before = client(c -> c.hitResult instanceof EntityHitResult);
		set(Modules.REACH, "attack", 1.5);
		on(Modules.REACH);
		context.waitTicks(3);
		check(!before && client(c -> c.hitResult instanceof EntityHitResult), "reach touches an opponent further away");

		fresh();
		command("item replace entity @p hotbar.0 with minecraft:iron_sword");
		command("item replace entity @p hotbar.4 with minecraft:mace");
		husk(0.5, 0.5, 200);
		on(Modules.MACE_SWAP);
		command("tp @p 0.5 -45 0.5 0 90");
		context.waitTicks(30);
		check(huskHealth() < 180, "mace hits hard from above (health " + huskHealth() + " of 200)");
		context.waitTicks(8);
		check(client(c -> c.player.getInventory().getSelectedSlot() == 0), "mace gives the sword back");

		fresh();
		command("item replace entity @p inventory.0 with minecraft:totem_of_undying");
		on(Modules.HOVER_TOTEM);
		context.waitTicks(5);
		context.runOnClient(c -> c.setScreen(new InventoryScreen(c.player)));
		context.waitTicks(3);
		double[] spot = context.computeOnClient(c -> {
			Slot slot = c.player.inventoryMenu.getSlot(9);
			double scale = c.getWindow().getGuiScale();
			return new double[] {(c.screen.width / 2 - 88 + slot.x + 8) * scale, (c.screen.height / 2 - 83 + slot.y + 8) * scale};
		});
		input.setCursorPos(spot[0], spot[1]);
		context.waitTicks(10);
		check(client(c -> c.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)), "hover totem puts the totem into the other hand");
		context.setScreen(() -> null);

		fresh();
		command("effect give @p minecraft:resistance 60 4 true");
		command("summon minecraft:end_crystal 0.5 -60 3.5");
		context.waitFor(c -> crystal(c) != null);
		on(Modules.CRYSTAL_OPTIMIZER);
		context.runOnClient(c -> c.gameMode.attack(c.player, crystal(c)));
		context.waitTick();
		check(client(c -> crystal(c) == null), "crystal optimizer removes a hit crystal at once");
		context.waitTicks(5);
		repairGround();

		fresh();
		command("item replace entity @p armor.chest with minecraft:diamond_chestplate[minecraft:damage=300,minecraft:enchantments={\"minecraft:mending\":1}]");
		command("give @p minecraft:experience_bottle 32");
		context.waitTicks(5);
		on(Modules.AUTO_XP);
		context.waitTicks(60);
		check(client(c -> c.player.getInventory().countItem(Items.EXPERIENCE_BOTTLE) < 25
				&& c.player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() < 300), "auto xp repairs the armor");
		fresh();
	}

	/** Pushes the player as a hit does and measures how far it goes. */
	private double pushed() {
		test.home();
		test.host().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setDeltaMovement(1.2, 0.4, 0);
			player.hurtMarked = true;
		});
		context.waitTicks(25);
		return context.computeOnClient(c -> Math.abs(c.player.getX() - 0.5));
	}

	protected float hitDamage() {
		husk(0.5, 2.8, 100);
		context.waitTicks(25);
		context.runOnClient(c -> c.gameMode.attack(c.player, husk(c)));
		context.waitTicks(5);
		float damage = 100 - huskHealth();
		command("kill @e[type=!player]");
		context.waitTicks(3);
		return damage;
	}

	// ------------------------------------------------------------------ moving

	void moving() {
		fresh();
		command("fill -3 -61 1 3 -61 9 minecraft:water");
		on(Modules.JESUS);
		command("tp @p 0.5 -59.5 2.5 0 0");
		context.waitTicks(15);
		input.holdKey(options -> options.keyUp);
		context.waitTicks(15);
		input.releaseKey(options -> options.keyUp);
		check(client(c -> c.player.getY() > -60.2 && c.player.getZ() > 4), "jesus walks on water (height " + y() + ")");
		command("fill -3 -61 1 3 -61 9 minecraft:grass_block");

		fresh();
		command("summon minecraft:oak_boat 0.5 -60 2.5");
		context.waitTicks(5);
		command("ride @p mount @e[type=minecraft:oak_boat,limit=1]");
		context.waitTicks(5);
		on(Modules.BOAT_FLY);
		input.holdKey(options -> options.keyJump);
		context.waitTicks(20);
		input.releaseKey(options -> options.keyJump);
		check(client(c -> c.player.getVehicle() != null && c.player.getY() > -57), "boat fly rises (height " + y() + ")");
		off(Modules.BOAT_FLY);
		command("ride @p dismount");

		fresh();
		double slow = ride();
		on(Modules.ENTITY_SPEED);
		double quick = ride();
		check(quick > slow * 1.5, String.format("entity speed: %.1f blocks without, %.1f with", slow, quick));

		fresh();
		int usual = context.computeOnClient(c -> new DeltaTracker.Timer(20, 0, millis -> millis).advanceTime(1000, true));
		set(Modules.TIMER, "factor", 2.0);
		on(Modules.TIMER);
		int faster = context.computeOnClient(c -> new DeltaTracker.Timer(20, 0, millis -> millis).advanceTime(1000, true));
		check(usual == 20 && faster == 40, "timer: " + usual + " ticks per second without, " + faster + " with");

		fresh();
		command("tp @p 0.5 -50 0.5 0 0");
		context.waitTicks(2);
		on(Modules.AIR_STUCK);
		double height = y();
		context.waitTicks(20);
		check(Math.abs(y() - height) < 0.01, "air stuck stays in the air");
		off(Modules.AIR_STUCK);
		context.waitTicks(20);

		fresh();
		on(Modules.NULL_MOVE);
		input.holdKey(options -> options.keyLeft);
		context.waitTicks(4);
		input.holdKey(options -> options.keyRight);
		context.waitTicks(3);
		check(client(c -> c.player.input.getMoveVector().x < -0.5F), "null move: the key pressed last wins");
		input.releaseKey(options -> options.keyRight);
		context.waitTicks(3);
		check(client(c -> c.player.input.getMoveVector().x > 0.5F), "null move: back to the first key");
		input.releaseKey(options -> options.keyLeft);

		fresh();
		command("item replace entity @p hotbar.3 with minecraft:water_bucket");
		on(Modules.AUTO_MLG);
		command("tp @p 0.5 -35 0.5 0 0");
		context.waitTicks(70);
		check(health() == 20, "auto mlg survives a long fall (health " + health() + ")");
		check(client(c -> c.player.getInventory().countItem(Items.WATER_BUCKET) == 1), "auto mlg takes the water back");
		command("fill -4 -60 -4 4 -59 4 minecraft:air");

		fresh();
		husk(0.5, 3.5, 200);
		look(0, 0);
		on(Modules.TARGET_STRAFE);
		context.runOnClient(c -> c.gameMode.attack(c.player, husk(c)));
		input.holdKey(options -> options.keyUp);
		context.waitTicks(25);
		double angle = context.computeOnClient(c -> Math.toDegrees(Math.atan2(c.player.getX() - 0.5, 3.5 - c.player.getZ())));
		double away = context.computeOnClient(c -> Math.hypot(c.player.getX() - 0.5, 3.5 - c.player.getZ()));
		input.releaseKey(options -> options.keyUp);
		check(Math.abs(angle) > 40 && away < 4, String.format("target strafe circles around (%.0f degrees, %.1f blocks away)", angle, away));

		fresh();
		command("item replace entity @p armor.chest with minecraft:elytra");
		command("give @p minecraft:firework_rocket 16");
		on(Modules.ELYTRA_HELPER);
		command("tp @p 0.5 20 0.5 0 0");
		context.waitTicks(25);
		check(client(c -> c.player.isFallFlying()), "elytra helper starts to glide");
		context.waitTicks(40);
		check(client(c -> c.player.getInventory().countItem(Items.FIREWORK_ROCKET) < 16), "elytra helper uses rockets");
		off(Modules.ELYTRA_HELPER);

		fresh();
		command("item replace entity @p armor.chest with minecraft:diamond_chestplate");
		command("item replace entity @p inventory.7 with minecraft:elytra");
		context.waitTicks(5);
		on(Modules.ELYTRA_SWAP);
		context.waitTicks(8);
		check(client(c -> c.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA) && c.player.getInventory().countItem(Items.DIAMOND_CHESTPLATE) == 1),
				"elytra swap puts the elytra on");
		on(Modules.ELYTRA_SWAP);
		context.waitTicks(8);
		check(client(c -> c.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE) && !Modules.ELYTRA_SWAP.isEnabled()), "elytra swap changes back");

		fresh();
		command("give @p minecraft:wind_charge 4");
		context.waitTicks(4);
		on(Modules.WIND_HOP);
		check(risesWithin(25, 3), "wind charge hop jumps high");
		context.waitTicks(30);
		fresh();
	}

	/** Blocks a horse runs within a second. */
	private double ride() {
		test.home();
		command("summon minecraft:horse 0.5 -60 1.5 {Tame:1b,NoAI:0b,Silent:1b,equipment:{saddle:{id:\"minecraft:saddle\"}},attributes:[{id:\"minecraft:movement_speed\",base:0.2}]}");
		context.waitTicks(4);
		command("ride @p mount @e[type=minecraft:horse,limit=1]");
		context.waitTicks(6);
		look(0, 0);
		double from = context.computeOnClient(c -> c.player.getZ());
		input.holdKey(options -> options.keyUp);
		context.waitTicks(20);
		input.releaseKey(options -> options.keyUp);
		double way = context.computeOnClient(c -> c.player.getZ()) - from;
		command("ride @p dismount");
		command("kill @e[type=!player]");
		context.waitTicks(3);
		return way;
	}

	// ------------------------------------------------------------------ working

	void working() {
		fresh();
		command("fill -1 -61 1 1 -61 3 minecraft:farmland[moisture=7]");
		command("fill -1 -60 1 1 -60 3 minecraft:wheat[age=7]");
		command("give @p minecraft:wheat_seeds 16");
		context.waitTicks(5);
		on(Modules.AUTO_FARM);
		context.waitTicks(70);
		int planted = server(level -> {
			int young = 0;
			for (BlockPos pos : BlockPos.betweenClosed(-1, -60, 1, 1, -60, 3)) {
				BlockState state = level.getBlockState(pos);
				young += state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state) ? 1 : 0;
			}
			return young;
		});
		check(planted >= 8, "auto farm harvests and plants again (" + planted + " of 9)");
		command("fill -1 -60 1 1 -60 3 minecraft:air");
		command("fill -1 -61 1 1 -61 3 minecraft:grass_block");

		fresh();
		command("fill -2 -61 2 2 -61 7 minecraft:water");
		command("give @p minecraft:fishing_rod");
		context.waitTicks(5);
		look(0, 25);
		context.runOnClient(c -> c.gameMode.useItem(c.player, net.minecraft.world.InteractionHand.MAIN_HAND));
		context.waitTicks(20);
		on(Modules.AUTO_FISH);
		int first = context.computeOnClient(c -> c.player.fishing == null ? 0 : c.player.fishing.getId());
		bite();
		context.waitTicks(8);
		check(first != 0 && client(c -> c.player.fishing == null), "auto fish pulls the line in");
		context.waitTicks(25);
		check(client(c -> c.player.fishing != null && c.player.fishing.getId() != first), "auto fish throws it out again");
		command("fill -2 -61 2 2 -61 7 minecraft:grass_block");

		fresh();
		command("fill -2 -60 2 2 -59 4 minecraft:dirt");
		set(Modules.NUKER, "filter", "Alles");
		command("item replace entity @p hotbar.0 with minecraft:diamond_shovel[minecraft:enchantments={\"minecraft:efficiency\":5}]");
		context.waitTicks(10);
		on(Modules.NUKER);
		context.waitTicks(6);
		shot("fx-nuker");
		context.waitTicks(60);
		int left = server(level -> {
			int count = 0;
			for (BlockPos pos : BlockPos.betweenClosed(-2, -60, 2, 2, -59, 4)) {
				count += level.getBlockState(pos).isAir() ? 0 : 1;
			}
			return count;
		});
		check(left < 15, "nuker clears the area (" + left + " of 30 blocks left)");
		check(block(0, -61, 0).is(Blocks.GRASS_BLOCK), "nuker keeps the floor");
		command("fill -2 -60 2 2 -59 4 minecraft:air");

		fresh();
		command("fill -3 -61 2 3 -56 12 minecraft:stone");
		command("item replace entity @p hotbar.0 with minecraft:netherite_pickaxe[minecraft:enchantments={\"minecraft:efficiency\":5}]");
		context.waitTicks(10);
		on(Modules.AUTO_TUNNEL);
		context.waitTicks(90);
		check(client(c -> c.player.getZ() > 5), "auto tunnel digs ahead (" + context.computeOnClient(c -> c.player.getZ()) + ")");
		command("setblock 0 -60 15 minecraft:lava");
		command("fill -3 -61 13 3 -56 16 minecraft:stone");
		command("setblock 0 -60 13 minecraft:lava");
		context.waitTicks(100);
		check(client(c -> !Modules.AUTO_TUNNEL.isEnabled() && c.player.getZ() < 12.5), "auto tunnel stops before lava");
		command("fill -3 -61 2 3 -61 16 minecraft:grass_block");
		command("fill -3 -60 2 3 -56 16 minecraft:air");

		fresh();
		command("item replace entity @p inventory.3 with minecraft:cobblestone 32");
		command("item replace entity @p inventory.4 with minecraft:diamond 5");
		command("item replace entity @p inventory.5 with minecraft:wooden_sword");
		command("item replace entity @p hotbar.5 with minecraft:cobblestone 7");
		look(0, -40);
		context.waitTicks(5);
		on(Modules.INV_CLEANER);
		context.waitTicks(20);
		check(client(c -> c.player.getInventory().countItem(Items.COBBLESTONE) == 7 && c.player.getInventory().countItem(Items.WOODEN_SWORD) == 0
				&& c.player.getInventory().countItem(Items.DIAMOND) == 5), "inv cleaner throws away only junk");

		fresh();
		command("item replace entity @p hotbar.1 with minecraft:cobblestone 3");
		command("item replace entity @p inventory.8 with minecraft:cobblestone 64");
		context.waitTicks(5);
		on(Modules.REFILL);
		context.waitTicks(10);
		check(client(c -> c.player.getInventory().getItem(1).getCount() == 64), "refill fills the stack");

		fresh();
		command("give @p minecraft:stone 8");
		look(0, -25);
		context.waitTicks(5);
		on(Modules.AIR_PLACE);
		context.waitTicks(3);
		shot("fx-air-place");
		input.holdKey(options -> options.keyUse);
		context.waitTicks(3);
		input.releaseKey(options -> options.keyUse);
		context.waitTicks(8);
		int stones = server(level -> {
			int count = 0;
			for (BlockPos pos : BlockPos.betweenClosed(-1, -60, 1, 1, -55, 4)) {
				count += level.getBlockState(pos).is(Blocks.STONE) ? 1 : 0;
			}
			return count;
		});
		check(stones == 1, "air place puts one block into the air (" + stones + ", " + context.computeOnClient(c -> c.hitResult.getType() + " " + c.player.getMainHandItem()) + ")");
		command("fill -1 -60 1 1 -55 4 minecraft:air");

		fresh();
		on(Modules.COMMAND_MACRO);
		context.waitTicks(4);
		check(client(c -> !Modules.COMMAND_MACRO.isEnabled()), "home macro runs once");

		fresh();
		int slow = digTicks();
		on(Modules.SPEED_MINE);
		int quick = digTicks();
		check(quick < slow, "speed mine: " + slow + " ticks without, " + quick + " with");
		command("setblock 0 -59 2 minecraft:air");

		// Only for the eye or the settings
		fresh();
		on(Modules.FAKE_PLAYER);
		context.waitTicks(3);
		check(client(c -> c.level.players().stream().anyMatch(RemotePlayer.class::isInstance)), "fake player stands there");
		off(Modules.FAKE_PLAYER);
		context.waitTicks(3);
		check(client(c -> c.level.players().size() == 1), "fake player is gone again");

		boolean shadows = client(c -> c.options.entityShadows().get());
		ParticleStatus particles = context.computeOnClient(c -> c.options.particles().get());
		on(Modules.PERFORMANCE);
		context.waitTicks(2);
		check(client(c -> !c.options.entityShadows().get() && c.options.particles().get() == ParticleStatus.MINIMAL), "performance switches details off");
		off(Modules.PERFORMANCE);
		check(client(c -> c.options.entityShadows().get() == shadows && c.options.particles().get() == particles), "performance puts them back");

		on(Modules.NAME_PROTECT);
		check(client(c -> {
			String name = c.getUser().getName();
			Component hidden = Modules.NAME_PROTECT.change(Component.literal("Hallo ").append(Component.literal(name).withColor(0xFF0000)).append("!"));
			return hidden.getString().equals("Hallo Du!");
		}), "name protect hides the name");
		off(Modules.NAME_PROTECT);

		float wide = context.computeOnClient(c -> c.gameRenderer.getProjectionMatrix(70).m00());
		set(Modules.STRETCHED_RES, "preset", "Eigene Breite");
		on(Modules.STRETCHED_RES);
		// The picture changes softly
		context.waitTicks(30);
		float stretched = context.computeOnClient(c -> c.gameRenderer.getProjectionMatrix(70).m00());
		check(Math.abs(stretched / wide - 1.3F) < 0.01F, "stretched res makes the picture wider");
		off(Modules.STRETCHED_RES);
		on(Modules.CUSTOM_FOV);
		context.waitTicks(30);
		check(client(c -> Math.abs(Modules.CUSTOM_FOV.world(80, 70) - 100) < 1 && Modules.CUSTOM_FOV.hand(70) == 70), "custom fov");
		off(Modules.CUSTOM_FOV);
		on(Modules.SMOOTH_CAMERA);
		context.waitTicks(2);
		check(client(c -> {
			double[] now = Modules.SMOOTH_CAMERA.soften(c, 100, 0);
			return now[0] > 0 && now[0] < 90;
		}), "smooth camera on");
		off(Modules.SMOOTH_CAMERA);
		context.waitTicks(2);
		check(client(c -> {
			Modules.SMOOTH_CAMERA.soften(c, 0, 0);
			return Modules.SMOOTH_CAMERA.soften(c, 100, 0)[0] == 100;
		}), "smooth camera off");
		fresh();
	}

	private int digTicks() {
		test.home();
		command("setblock 0 -59 2 minecraft:dirt");
		context.waitTicks(10);
		input.holdKey(options -> options.keyAttack);
		int ticks = 0;
		while (ticks < 60 && !client(c -> c.level.getBlockState(new BlockPos(0, -59, 2)).isAir())) {
			context.waitTick();
			ticks++;
		}
		input.releaseKey(options -> options.keyAttack);
		context.waitTicks(8);
		return server(level -> level.getBlockState(new BlockPos(0, -59, 2)).isAir() ? 1 : 0) == 1 ? ticks : 999;
	}

	/** Lets a fish bite now instead of waiting for half a minute. */
	private void bite() {
		test.host().runOnServer(server -> {
			try {
				Field field = FishingHook.class.getDeclaredField("DATA_BITING");
				field.setAccessible(true);
				@SuppressWarnings("unchecked")
				EntityDataAccessor<Boolean> biting = (EntityDataAccessor<Boolean>) field.get(null);
				for (Entity entity : server.overworld().getAllEntities()) {
					if (entity instanceof FishingHook hook) {
						hook.getEntityData().set(biting, true);
					}
				}
			} catch (ReflectiveOperationException exception) {
				throw new AssertionError(exception);
			}
		});
	}

	// ------------------------------------------------------------------ marks in the world

	void marks() {
		fresh();
		command("setblock -3 -58 9 minecraft:diamond_ore");
		command("setblock -2 -58 9 minecraft:deepslate_diamond_ore");
		command("fill 3 -60 7 5 -60 9 minecraft:barrel");
		command("setblock 1 -60 9 minecraft:ender_chest");
		command("setblock -1 -60 9 minecraft:chest");
		command("setblock 2 -60 11 minecraft:spawner");
		// A hole made of obsidian
		command("fill -6 -61 6 -4 -60 8 minecraft:obsidian");
		command("setblock -5 -60 7 minecraft:air");
		command("summon minecraft:husk 0.5 -60 7.5 {NoAI:1b,Silent:1b}");
		look(0, 6);
		context.waitTicks(10);
		on(Modules.BLOCK_ESP);
		on(Modules.STORAGE_ESP);
		on(Modules.BASE_FINDER);
		on(Modules.HOLE_ESP);
		set(Modules.TRACERS, "monsters", true);
		on(Modules.TRACERS);
		context.waitTicks(50);
		shot("fx-marks-all");
		check(client(c -> Modules.BLOCK_ESP.count() == 2), "block esp finds both ores");
		check(client(c -> Modules.STORAGE_ESP.count() >= 12), "storage esp finds chests, barrels and the spawner");
		check(client(c -> Modules.BASE_FINDER.count() >= 1), "base finder notices the chunk");
		check(client(c -> Modules.HOLE_ESP.count() == 1), "holes esp finds the hole");
		works(Modules.BLOCK_ESP, Modules.STORAGE_ESP, Modules.BASE_FINDER, Modules.HOLE_ESP, Modules.TRACERS);
		command("fill -6 -60 6 6 -57 12 minecraft:air");
		command("fill -6 -61 6 -4 -61 8 minecraft:grass_block");

		// Paths of arrows and pearls
		fresh();
		command("summon minecraft:husk 0.5 -60 12.5 {NoAI:1b,Silent:1b}");
		command("give @p minecraft:ender_pearl 4");
		on(Modules.TRAJECTORIES);
		look(-25, -12);
		context.waitTicks(4);
		shot("fx-path-ground");
		look(0, -8);
		context.waitTicks(4);
		shot("fx-path-target");
		works(Modules.TRAJECTORIES);

		// Places
		fresh();
		look(0, 8);
		command("tp @p 0.5 -60 -6.5 0 8");
		context.waitTicks(4);
		command("tp @p 0.5 -60 0.5 0 8");
		context.runOnClient(c -> action(Modules.WAYPOINTS, "clear").run());
		command("tp @p 3.5 -60 9.5 0 8");
		context.waitTicks(5);
		context.runOnClient(c -> action(Modules.WAYPOINTS, "add").run());
		command("tp @p 0.5 -60 0.5 0 8");
		context.waitTicks(5);
		check(client(c -> Modules.WAYPOINTS.count() == 1 && Modules.WAYPOINTS.isEnabled()), "a waypoint is set");
		shot("fx-waypoint");
		context.runOnClient(c -> action(Modules.WAYPOINTS, "remove").run());
		check(client(c -> Modules.WAYPOINTS.count() == 0), "the waypoint is removed");
		works(Modules.WAYPOINTS);

		fresh();
		command("summon minecraft:tnt 0.5 -60 6.5 {fuse:70}");
		look(0, 15);
		on(Modules.TNT_TIMER);
		context.waitTicks(12);
		shot("fx-tnt");
		works(Modules.TNT_TIMER);
		command("kill @e[type=!player]");

		fresh();
		command("fill -6 -56 1 6 -56 12 minecraft:stone");
		command("setblock 4 -60 5 minecraft:torch");
		look(0, 25);
		on(Modules.LIGHT_ESP);
		context.waitTicks(20);
		shot("fx-light");
		works(Modules.LIGHT_ESP);
		command("fill -6 -56 1 6 -56 12 minecraft:air");
		command("setblock 4 -60 5 minecraft:air");

		fresh();
		on(Modules.SOUND_ESP);
		context.waitTick();
		context.runOnClient(c -> {
			SimpleSoundInstance sound = new SimpleSoundInstance(SoundEvents.CREEPER_PRIMED, SoundSource.HOSTILE, 1, 1, c.level.random, 2, -58.5, 6);
			Modules.SOUND_ESP.onPlaySound(sound, c.getSoundManager().getSoundEvent(SoundEvents.CREEPER_PRIMED.location()), 16);
		});
		context.waitTicks(6);
		shot("fx-sound");
		works(Modules.SOUND_ESP);

		// A player that leaves
		fresh();
		command("tp @p 0.5 -60 6.5 180 0");
		context.waitTicks(4);
		on(Modules.FAKE_PLAYER);
		context.waitTicks(3);
		test.home();
		on(Modules.LOGOUT_SPOTS);
		on(Modules.NEARBY);
		on(Modules.ARROWS);
		UUID copy = context.computeOnClient(c -> c.level.players().stream().filter(RemotePlayer.class::isInstance).findFirst().orElseThrow().getUUID());
		context.runOnClient(c -> players(c).put(copy, new PlayerInfo(c.level.players().stream().filter(RemotePlayer.class::isInstance).findFirst().orElseThrow().getGameProfile(), false)));
		context.waitTicks(3);
		context.runOnClient(c -> players(c).remove(copy));
		context.waitTicks(3);
		command("tp @p 0.5 -60 0.5 20 4");
		context.waitTicks(5);
		shot("fx-logout");
		off(Modules.FAKE_PLAYER);
		works(Modules.LOGOUT_SPOTS, Modules.NEARBY, Modules.ARROWS);

		// Where you died
		fresh();
		command("tp @p 0.5 -60 6.5 180 0");
		context.waitTicks(5);
		on(Modules.DEATH_POINT);
		on(Modules.AUTO_RESPAWN);
		command("kill @p");
		context.waitTicks(40);
		command("tp @p 0.5 -60 0.5 0 4");
		context.waitTicks(5);
		check(client(c -> Modules.DEATH_POINT.hasPoint()), "the place of death is remembered");
		shot("fx-death");
		works(Modules.DEATH_POINT);

		fresh();
		command("give @p minecraft:totem_of_undying 1");
		command("give @p minecraft:ender_pearl 12");
		command("give @p minecraft:golden_apple 7");
		on(Modules.SUPPLY);
		on(Modules.CUSTOM_CHAT);
		context.runOnClient(c -> {
			c.gui.getChat().clearMessages(true);
			c.gui.getChat().addMessage(Component.literal("<Alex> Hallo zusammen!"));
			c.gui.getChat().addMessage(Component.literal("<Alex> ").append(c.player.getGameProfile().name()).append(" wo bist du?"));
		});
		context.waitTicks(4);
		shot("fx-chat");
		check(client(c -> Modules.CUSTOM_CHAT.change(Component.literal("Test"), 1).getString().matches("\\d\\d:\\d\\d  Test")), "custom chat shows the time");
		works(Modules.SUPPLY, Modules.CUSTOM_CHAT);

		fresh();
		for (String part : new String[] {"head minecraft:netherite_helmet", "chest minecraft:netherite_chestplate", "legs minecraft:netherite_leggings", "feet minecraft:netherite_boots"}) {
			command("item replace entity @p armor." + part.replace(" ", " with "));
		}
		context.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(5);
		shot("fx-armor-shown");
		on(Modules.HIDE_ARMOR);
		context.waitTicks(3);
		shot("fx-armor-hidden");
		works(Modules.HIDE_ARMOR);
		context.runOnClient(c -> c.options.setCameraType(CameraType.FIRST_PERSON));
		fresh();
	}

	@SuppressWarnings("unchecked")
	protected static Map<UUID, PlayerInfo> players(Minecraft client) {
		try {
			Field field = ClientPacketListener.class.getDeclaredField("playerInfoMap");
			field.setAccessible(true);
			return (Map<UUID, PlayerInfo>) field.get(client.player.connection);
		} catch (ReflectiveOperationException exception) {
			throw new AssertionError(exception);
		}
	}

	// ------------------------------------------------------------------ helpers

	protected void fresh() {
		context.runOnClient(c -> Modules.all().forEach(Module::restoreDefaults));
		command("gamemode survival @p");
		command("kill @e[type=!player]");
		command("clear @p");
		command("effect clear @p");
		command("effect give @p minecraft:instant_health 1 5 true");
		command("effect give @p minecraft:saturation 1 5 true");
		command("xp set @p 0 levels");
		test.home();
		context.runOnClient(c -> {
			c.player.getInventory().setSelectedSlot(0);
			c.player.setYRot(0);
			c.player.setXRot(0);
		});
		context.waitTicks(8);
	}

	/** Strong armor, so that explosions of your own are survived. */
	protected void armor() {
		for (String part : new String[] {"head minecraft:netherite_helmet", "chest minecraft:netherite_chestplate", "legs minecraft:netherite_leggings", "feet minecraft:netherite_boots"}) {
			command("item replace entity @p armor." + part.replace(" ", " with ") + "[minecraft:enchantments={\"minecraft:protection\":4}]");
		}
	}

	protected void repairGround() {
		command("fill -8 -64 -8 8 -64 8 minecraft:bedrock");
		command("fill -8 -63 -8 8 -62 8 minecraft:dirt");
		command("fill -8 -61 -8 8 -61 8 minecraft:grass_block");
		command("fill -8 -60 -8 8 -55 8 minecraft:air");
	}

	protected void husk(double x, double z, int health) {
		command("summon minecraft:husk " + x + " -60 " + z + " {NoAI:1b,Silent:1b,PersistenceRequired:1b,Health:" + health + "f,attributes:[{id:\"minecraft:max_health\",base:"
				+ health + "},{id:\"minecraft:armor\",base:0}]}");
		context.waitFor(c -> husk(c) != null);
		context.waitTicks(4);
	}

	protected static Husk husk(Minecraft client) {
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof Husk husk && husk.isAlive()) {
				return husk;
			}
		}
		return null;
	}

	protected static EndCrystal crystal(Minecraft client) {
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof EndCrystal crystal) {
				return crystal;
			}
		}
		return null;
	}

	protected float huskHealth() {
		return test.host().computeOnServer(server -> {
			for (Entity entity : server.overworld().getAllEntities()) {
				if (entity instanceof Husk husk) {
					return husk.getHealth();
				}
			}
			return 0.0F;
		});
	}

	protected float health() {
		return test.host().computeOnServer(server -> server.getPlayerList().getPlayers().stream().map(LivingEntity::getHealth).findFirst().orElse(0.0F));
	}

	protected int server(Function<net.minecraft.server.level.ServerLevel, Integer> question) {
		return test.host().computeOnServer(server -> question.apply(server.overworld()));
	}

	protected static int count(net.minecraft.server.level.ServerLevel level, Class<?> type) {
		int count = 0;
		for (Entity entity : level.getAllEntities()) {
			count += type.isInstance(entity) ? 1 : 0;
		}
		return count;
	}

	protected BlockState block(int x, int y, int z) {
		return test.host().computeOnServer(server -> server.overworld().getBlockState(new BlockPos(x, y, z)));
	}

	protected double y() {
		return context.computeOnClient(c -> c.player.getY());
	}

	/** True if the player gets this much higher within some ticks. */
	protected boolean risesWithin(int ticks, double blocks) {
		double from = y();
		for (int i = 0; i < ticks; i++) {
			context.waitTick();
			if (y() > from + blocks) {
				return true;
			}
		}
		return false;
	}

	protected void look(float yaw, float pitch) {
		context.runOnClient(c -> {
			c.player.setYRot(yaw);
			c.player.setXRot(pitch);
		});
	}

	protected void on(Module module) {
		context.runOnClient(c -> module.setEnabled(true));
		context.waitTick();
	}

	protected void off(Module module) {
		context.runOnClient(c -> module.setEnabled(false));
		context.waitTick();
	}

	protected void set(Module module, String id, Object value) {
		context.runOnClient(c -> {
			Setting<?> setting = module.settings().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow();
			switch (setting) {
				case BoolSetting bool -> bool.set((Boolean) value);
				case NumberSetting number -> number.set((Double) value);
				case ModeSetting mode -> mode.set((String) value);
				case de.novaclient.setting.TextSetting text -> text.set((String) value);
				default -> throw new AssertionError(id);
			}
		});
	}

	protected static ActionSetting action(Module module, String id) {
		return (ActionSetting) module.settings().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow();
	}

	/** A module that fails while drawing switches itself off. */
	protected void works(Module... modules) {
		for (Module module : modules) {
			check(client(c -> module.isEnabled()), module.name() + " draws without a mistake");
		}
	}

	protected void command(String command) {
		test.command(command);
	}

	protected boolean client(Predicate<Minecraft> condition) {
		return context.computeOnClient(condition::test);
	}

	protected void check(boolean condition, String what) {
		test.check(condition, what);
	}

	protected void shot(String name) {
		// The container has no file names with umlauts.
		context.takeScreenshot(name.replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss"));
		NovaClient.LOGGER.info("picture {}", name);
	}
}
