package de.novaclient.test;

import de.novaclient.Modules;
import de.novaclient.feature.rage.CrystalTapModule;
import de.novaclient.util.Aim;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Everything in the category Rage, on a separate server that checks every movement. */
@SuppressWarnings("UnstableApiUsage")
final class RageTest extends MoreModulesTest {
	RageTest(ClientSmokeTest test, ClientGameTestContext context, TestSingleplayerContext world) {
		super(test, context, world);
	}

	/** @param only one of the names, or everything for "rage" */
	void run(String only) {
		chosen = only.startsWith("rage-duels-") ? only.substring(11) : "";
		for (var part : java.util.Map.<String, Runnable>of("aura", this::aura, "strafe", this::strafe, "teleport", this::teleporting, "mace", this::maces, "crystal", this::crystals, "build", this::building,
				"move", this::moving2, "bed", this::beds, "slam", this::slam, "duels", this::duels).entrySet()) {
			if (only.equals("rage") && !part.getKey().equals("duels") || only.contains(part.getKey())) {
				part.getValue().run();
			}
		}
	}

	private void wall(int z, int high) {
		command("fill -6 -60 " + z + " 6 " + (-61 + high) + " " + z + " minecraft:stone");
	}

	private void clean() {
		command("fill -14 -60 -14 14 -40 14 minecraft:air");
		command("fill -14 -60 15 14 -40 34 minecraft:air");
		command("fill -14 -61 -14 14 -61 34 minecraft:grass_block");
		fresh();
	}

	private Vec3 serverPlace() {
		return test.host().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().position());
	}

	private float serverYaw() {
		return test.host().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getYRot());
	}

	/** Distance between where you are and where the server thinks you are. */
	private double apart() {
		Vec3 client = context.computeOnClient(c -> c.player.position());
		return client.distanceTo(serverPlace());
	}

	private float healthNear(double x, double z) {
		return test.host().computeOnServer(server -> {
			for (Entity entity : server.overworld().getAllEntities()) {
				if (entity instanceof Husk husk && Math.hypot(husk.getX() - x, husk.getZ() - z) < 1.2) {
					return husk.getHealth();
				}
			}
			return 0F;
		});
	}

	// ------------------------------------------------------------------ silent aura

	private void aura() {
		clean();
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
		wall(-2, 3);
		husk(0.5, -3.2, 100);
		on(Modules.RAGE_AURA);
		context.waitTicks(40);
		float yaw = context.computeOnClient(c -> c.player.getYRot());
		check(huskHealth() < 70 && yaw == 0, String.format("rage aura hits behind you and through a wall, the camera stays (%.0f of 100 left, camera %.0f degrees)", huskHealth(), yaw));
		shot("fx-rage-aura");
		off(Modules.RAGE_AURA);

		clean();
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
		husk(3.5, 0.5, 100);
		husk(-2.5, 0.5, 100);
		husk(0.5, 3.5, 100);
		set(Modules.RAGE_AURA, "mode", "Alle auf einmal");
		on(Modules.RAGE_AURA);
		context.waitTicks(45);
		check(healthNear(3.5, 0.5) < 95 && healthNear(-2.5, 0.5) < 95 && healthNear(0.5, 3.5) < 95, String.format("rage aura hits everybody at once (%.0f, %.0f and %.0f of 100 left)",
				healthNear(3.5, 0.5), healthNear(-2.5, 0.5), healthNear(0.5, 3.5)));

		clean();
		command("item replace entity @p hotbar.3 with minecraft:netherite_axe");
		husk(0.5, 5.6, 100);
		set(Modules.RAGE_AURA, "range", 6.0);
		on(Modules.RAGE_AURA);
		context.waitTicks(50);
		check(huskHealth() < 90, "rage aura reaches almost six blocks and takes a weapon itself (" + huskHealth() + " of 100 left)");

		clean();
		on(Modules.SPIN_BOT);
		float first = serverYaw();
		context.waitTicks(3);
		float second = serverYaw();
		check(Math.abs(Mth.wrapDegrees(first - second)) > 10 && client(c -> c.player.getYRot() == 0), String.format("anti-aim turns you only for others (%.0f, then %.0f degrees)", first, second));
		set(Modules.SPIN_BOT, "way", "Rückwärts");
		set(Modules.SPIN_BOT, "pitch", "Nach unten");
		context.waitTicks(4);
		check(Math.abs(Mth.wrapDegrees(serverYaw() - 180)) < 2, "anti-aim shows your back (" + serverYaw() + ")");

		clean();
		context.runOnClient(c -> {
			Modules.ANTI_KNOCKBACK.setEnabled(true);
			Modules.HVH_MODE.setEnabled(true);
		});
		context.waitTicks(3);
		boolean together = client(c -> Modules.RAGE_AURA.isEnabled() && Modules.RAGE_STRAFE.isEnabled() && Modules.SPIN_BOT.isEnabled() && Modules.AUTO_TOTEM.isEnabled());
		off(Modules.HVH_MODE);
		check(together && client(c -> !Modules.RAGE_AURA.isEnabled() && !Modules.SPIN_BOT.isEnabled() && Modules.ANTI_KNOCKBACK.isEnabled()), "one key starts the whole fight and ends only what it started");
	}

	// ------------------------------------------------------------------ circling

	private void strafe() {
		for (String mode : new String[] {"Kreis", "Immer hinter den Gegner", "Unberechenbar", "Rein und raus"}) {
			clean();
			command("effect give @p minecraft:resistance 600 4 true");
			command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
			command("summon minecraft:husk 4.5 -60 6.5 {Silent:1b,PersistenceRequired:1b,Health:300f,attributes:[{id:\"minecraft:max_health\",base:300},{id:\"minecraft:follow_range\",base:40}]}");
			context.waitTicks(6);
			set(Modules.RAGE_STRAFE, "mode", mode);
			on(Modules.RAGE_AURA);
			on(Modules.RAGE_STRAFE);
			look(0, 0);
			context.waitTicks(35);
			double around = 0;
			double distance = 0;
			double back = 0;
			double lag = 0;
			double last = Double.NaN;
			for (int i = 0; i < 80; i++) {
				context.waitTick();
				double[] now = context.computeOnClient(c -> {
					LivingEntity enemy = husk(c);
					if (enemy == null) {
						return new double[] {0, 9, 180};
					}
					double x = c.player.getX() - enemy.getX();
					double z = c.player.getZ() - enemy.getZ();
					double yaw = Math.toRadians(enemy.getYHeadRot());
					// 0 is exactly behind the back
					double angle = Math.toDegrees(Math.acos(Mth.clamp((x * Math.sin(yaw) - z * Math.cos(yaw)) / Math.max(0.01, Math.hypot(x, z)), -1, 1)));
					return new double[] {Math.toDegrees(Math.atan2(z, x)), Math.hypot(x, z), angle};
				});
				around += Double.isNaN(last) ? 0 : Math.abs(Mth.wrapDegrees(now[0] - last));
				last = now[0];
				distance += now[1] / 80;
				back += now[2] / 80;
				lag = Math.max(lag, apart());
			}
			if (mode.equals("Kreis")) {
				shot("fx-rage-strafe");
			}
			float left = huskHealth();
			check(around > (mode.equals("Rein und raus") ? 50 : 200) && distance < 5.5 && left < 270 && lag < 3 && client(c -> c.player.getYRot() == 0), String.format(
					"rage strafe \"%s\": %.0f degrees in 4 s, %.1f blocks away, %.0f degrees from behind, %.0f of 300 health left, server at most %.1f blocks behind", mode, around, distance, back, left, lag));
		}
	}

	// ------------------------------------------------------------------ teleporting

	private void teleporting() {
		clean();
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
		husk(0.5, 15.5, 100);
		on(Modules.TP_AURA);
		context.waitTicks(40);
		check(huskHealth() < 80 && apart() < 0.5 && Math.abs(serverPlace().z - 0.5) < 0.5, String.format("tp aura hits 15 blocks away and comes back (%.0f of 100 left, server sees you at %.1f)",
				huskHealth(), serverPlace().z));
		check(health() == 20, "tp aura does not hurt you (" + health() + ")");

		clean();
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
		wall(5, 4);
		husk(0.5, 9.5, 100);
		on(Modules.TP_AURA);
		context.waitTicks(40);
		check(huskHealth() < 80 && apart() < 0.5 && health() == 20, String.format("tp aura goes over a wall (%.0f of 100 left, health %.0f)", huskHealth(), health()));
		off(Modules.TP_AURA);

		clean();
		command("setblock 0 -60 30 minecraft:gold_block");
		context.waitTicks(5);
		context.runOnClient(c -> {
			float[] angles = Aim.angles(c.player.getEyePosition(), new Vec3(0.5, -59.02, 30.3));
			c.player.setYRot(angles[0]);
			c.player.setXRot(angles[1]);
		});
		on(Modules.CLICK_TP);
		context.waitTicks(20);
		double z = context.computeOnClient(c -> c.player.getZ());
		check(z > 27 && apart() < 0.5 && health() == 20, String.format("click tp brings you to the place you look at (z %.1f, server %.1f)", z, serverPlace().z));

		clean();
		on(Modules.BLINK);
		look(0, 0);
		input.holdKey(options -> options.keyUp);
		context.waitTicks(25);
		input.releaseKey(options -> options.keyUp);
		double away = apart();
		off(Modules.BLINK);
		context.waitTicks(20);
		check(away > 3 && apart() < 0.5, String.format("blink: %.1f blocks away from your picture on the server, afterwards %.1f", away, apart()));
	}

	// ------------------------------------------------------------------ mace, bow, webs

	private void maces() {
		clean();
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
		command("item replace entity @p hotbar.4 with minecraft:mace");
		husk(0.5, 3.0, 400);
		on(Modules.MACE_EXPLOIT);
		context.waitTicks(8);
		float once = 400 - huskHealth();
		context.waitTicks(40);
		check(once > 25 && apart() < 0.5 && health() == 20 && client(c -> c.player.getInventory().getSelectedSlot() == 0), String.format(
				"mace aura: one hit does %.0f damage from the ground, %.0f after 2 seconds (health %.0f)", once, 400 - huskHealth(), health()));

		clean();
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
		command("item replace entity @p hotbar.1 with minecraft:netherite_axe");
		command("item replace entity @p hotbar.4 with minecraft:mace");
		husk(0.5, 2.5, 400);
		on(Modules.STUN_SLAM);
		command("tp @p 0.5 -48 0.5 0 0");
		context.waitTicks(40);
		check(huskHealth() < 360 && client(c -> Modules.STUN_SLAM.slams() == 1), String.format("stun slam steers and slams from twelve blocks (%.0f damage)", 400 - huskHealth()));

		clean();
		command("item replace entity @p hotbar.0 with minecraft:bow");
		command("give @p minecraft:arrow 64");
		command("summon minecraft:husk 6.5 -60 14.5 {Silent:1b,PersistenceRequired:1b,Health:100f,attributes:[{id:\"minecraft:max_health\",base:100}]}");
		context.waitTicks(6);
		set(Modules.BOW_RAGE, "when", "Immer mit Bogen in der Hand");
		on(Modules.BOW_RAGE);
		context.waitTicks(60);
		int arrows = server(level -> count(level, AbstractArrow.class));
		check(huskHealth() < 95 && client(c -> c.player.getYRot() == 0), String.format("bow rage shoots in series without moving the camera (%.0f of 100 left, %d arrows in the air)", huskHealth(), arrows));
		off(Modules.BOW_RAGE);

		clean();
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
		husk(0.5, 3.2, 40);
		command("fill 0 -60 1 0 -58 1 minecraft:cobweb");
		command("fill 0 -60 2 0 -60 2 minecraft:short_grass");
		look(0, 20);
		context.waitTicks(4);
		boolean before = client(c -> c.hitResult instanceof EntityHitResult);
		on(Modules.WEB_HIT);
		context.waitTicks(3);
		boolean after = client(c -> c.hitResult instanceof EntityHitResult);
		context.runOnClient(c -> {
			if (c.hitResult instanceof EntityHitResult hit) {
				c.gameMode.attack(c.player, hit.getEntity());
			}
		});
		context.waitTicks(4);
		check(!before && after && huskHealth() < 40, "web hit strikes through cobwebs and grass (" + huskHealth() + " of 40 left)");
		command("setblock 0 -59 2 minecraft:stone");
		command("setblock 0 -60 2 minecraft:stone");
		context.waitTicks(4);
		check(client(c -> !(c.hitResult instanceof EntityHitResult)), "solid blocks still protect");
	}

	// ------------------------------------------------------------------ against a player with a shield

	/** A player made by the test: stands still, holds up a shield and can be hurt. */
	private static final class Opponent extends net.fabricmc.fabric.api.entity.FakePlayer {
		Opponent(net.minecraft.server.level.ServerLevel level) {
			super(level, new com.mojang.authlib.GameProfile(java.util.UUID.fromString("4f6a0c1e-7b1d-4c55-9a51-0d5f3a2b1c11"), "Gegner"));
		}

		@Override
		public boolean isInvulnerableTo(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source) {
			return false;
		}

		@Override
		public boolean canBeSeenAsEnemy() {
			return true;
		}

		@Override
		public void tick() {
			// Only what the shield and the hits need
			if (invulnerableTime > 0) {
				invulnerableTime--;
			}
			if (isUsingItem() && getUseItemRemainingTicks() > 1000) {
				useItemRemaining--;
			}
		}
	}

	private Opponent opponent;

	private void slam() {
		for (boolean shield : new boolean[] {true, false}) {
			clean();
			command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
			command("item replace entity @p hotbar.1 with minecraft:netherite_axe");
			command("item replace entity @p hotbar.4 with minecraft:mace");
			test.host().runOnServer(server -> {
				opponent = new Opponent(server.overworld());
				opponent.setPos(0.5, -60, 2.5);
				opponent.setYRot(180);
				opponent.setYHeadRot(180);
				opponent.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400);
				opponent.setHealth(400);
				if (shield) {
					opponent.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD));
					opponent.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
				}
				server.getPlayerList().broadcastAll(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(java.util.List.of(opponent)));
				server.overworld().addNewPlayer(opponent);
			});
			context.waitTicks(20);
			boolean seen = client(c -> c.level.players().stream().anyMatch(player -> player != c.player && player.isBlocking() == shield));
			check(seen, shield ? "the made-up opponent holds up a shield" : "the made-up opponent has no shield");
			context.runOnClient(c -> Modules.IGNORE_NPCS.setEnabled(false));
			if (shield) {
				context.runOnClient(c -> {
					var enemy = c.level.players().stream().filter(player -> player != c.player).findFirst().orElseThrow();
					de.novaclient.util.Targets.attack(c, enemy);
				});
				context.waitTicks(6);
				float after = test.host().computeOnServer(server -> opponent.getHealth());
				check(after == 400, "the shield stops a normal hit (" + after + " of 400)");
			}
			on(Modules.STUN_SLAM);
			command("tp @p 0.5 -48 0.5 0 0");
			context.waitTicks(40);
			float left = test.host().computeOnServer(server -> opponent.getHealth());
			boolean down = test.host().computeOnServer(server -> opponent.getCooldowns().isOnCooldown(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD)));
			check(left < (shield ? 380 : 360) && down == shield && health() == 20, String.format("stun slam against a player %s: %.0f damage%s", shield ? "with a shield" : "without a shield", 400 - left, down ? ", the shield is broken" : ""));
			off(Modules.STUN_SLAM);
			if (!shield) {
				on(Modules.RAGE_AURA);
				context.waitTicks(40);
				float later = test.host().computeOnServer(server -> opponent.getHealth());
				check(later < left - 15, String.format("rage aura fights against a player (%.0f more damage)", left - later));
				off(Modules.RAGE_AURA);
			}
			test.host().runOnServer(server -> {
				server.overworld().removePlayerImmediately(opponent, Entity.RemovalReason.DISCARDED);
				server.getPlayerList().broadcastAll(new net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket(java.util.List.of(opponent.getUUID())));
			});
			context.waitTicks(10);
		}
		context.runOnClient(c -> Modules.IGNORE_NPCS.restoreDefaults());
	}

	// ------------------------------------------------------------------ duels against somebody who fights back

	private Duelist duelist;

	private void duel(String name, boolean shield, String[] items, java.util.List<de.novaclient.module.Module> modules) {
		int won = 0;
		float dealt = 0;
		StringBuilder story = new StringBuilder();
		for (int round = 0; round < 3; round++) {
			clean();
			command("gamerule natural_health_regeneration false");
			for (String part : new String[] {"head minecraft:diamond_helmet", "chest minecraft:diamond_chestplate", "legs minecraft:diamond_leggings", "feet minecraft:diamond_boots"}) {
				command("item replace entity @p armor." + part.replace(" ", " with "));
			}
			command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
			command("item replace entity @p hotbar.1 with minecraft:netherite_axe");
			command("item replace entity @p hotbar.2 with minecraft:golden_apple 8");
			boolean strong = modules.contains(Modules.CRYSTAL_PVP);
			if (strong) {
				armor();
			}
			for (String item : items) {
				command("item replace entity @p " + item);
			}
			context.runOnClient(c -> Modules.IGNORE_NPCS.setEnabled(false));
			context.waitTicks(4);
			test.host().runOnServer(server -> {
				duelist = new Duelist(server.overworld(), java.util.UUID.fromString("4f6a0c1e-7b1d-4c55-9a51-0d5f3a2b1c12"), "Gegner", shield);
				duelist.join(0.5, -60, 9.5);
				if (strong) {
					duelist.copyArmor(server.getPlayerList().getPlayers().getFirst());
				}
			});
			context.runOnClient(c -> modules.forEach(module -> module.setEnabled(true)));
			int ticks = 0;
			float mine = 20;
			while (ticks < 900) {
				context.waitTick();
				ticks++;
				if (ticks % 5 == 0) {
					mine = health();
					if (mine <= 0 || test.host().computeOnServer(server -> !duelist.isAlive())) {
						break;
					}
				}
			}
			float his = test.host().computeOnServer(server -> duelist.isAlive() ? duelist.getHealth() : 0);
			int hits = test.host().computeOnServer(server -> duelist.hits);
			dealt += 20 - his;
			if (his <= 0 && mine > 0) {
				won++;
			}
			story.append(String.format("%s%s in %.1f s, %.0f health left, hit %d times", round == 0 ? "" : "; ", his <= 0 ? "won" : mine <= 0 ? "LOST (he has " + Math.round(his) + ")" : "no end (he has " + Math.round(his) + ")", ticks / 20.0, mine, hits));
			context.runOnClient(c -> modules.forEach(module -> module.setEnabled(false)));
			test.host().runOnServer(server -> duelist.leave());
			context.waitTicks(4);
			if (client(c -> c.player.isDeadOrDying() || c.screen instanceof net.minecraft.client.gui.screens.DeathScreen)) {
				context.runOnClient(c -> c.player.respawn());
				context.waitTicks(30);
			}
		}
		command("gamerule natural_health_regeneration true");
		boolean still = modules.equals(java.util.List.of(Modules.AURA)) || modules.equals(java.util.List.of(Modules.AURA, Modules.SHIELD_BREAKER));
		check(won >= (still ? 1 : 2) || still && dealt > 36, String.format("(%d of 3, %.0f damage) ", won, dealt) + name + (shield ? " against shield and sword: " : " against a sword: ") + story);
	}

	/** Only some of them: the name of the part ends with their numbers, for example rage-duels-0-4. */
	private String chosen = "";

	private boolean wants(int number) {
		return chosen.isEmpty() || java.util.List.of(chosen.split("-")).contains(String.valueOf(number));
	}

	private void duels() {
		String[] none = {};
		if (wants(0)) duel("Kill Aura", false, none, java.util.List.of(Modules.AURA));
		if (wants(1)) duel("Kill Aura and Target Strafe", false, none, java.util.List.of(Modules.AURA, Modules.TARGET_STRAFE));
		if (wants(2)) duel("Kill Aura and Shield Breaker", true, none, java.util.List.of(Modules.AURA, Modules.SHIELD_BREAKER));
		if (wants(3)) duel("HvH Modus", true, none, java.util.List.of(Modules.HVH_MODE));
		if (wants(4)) duel("Sword PvP", false, none, java.util.List.of(Modules.SWORD_PVP));
		if (wants(5)) duel("Sword PvP", true, none, java.util.List.of(Modules.SWORD_PVP));
		if (wants(6)) duel("SMP PvP", true, new String[] {"weapon.offhand with minecraft:shield", "hotbar.3 with minecraft:ender_pearl 16"}, java.util.List.of(Modules.SMP_PVP));
		if (wants(7)) duel("UHC PvP", false, new String[] {"hotbar.3 with minecraft:bow", "hotbar.4 with minecraft:fishing_rod", "inventory.0 with minecraft:arrow 64"}, java.util.List.of(Modules.UHC_PVP));
		if (wants(8)) duel("Mace PvP", true, new String[] {"hotbar.3 with minecraft:mace", "hotbar.4 with minecraft:wind_charge 64"}, java.util.List.of(Modules.MACE_PVP));
		if (wants(9)) duel("Crystal PvP", false, new String[] {"hotbar.3 with minecraft:end_crystal 64", "hotbar.4 with minecraft:obsidian 64", "inventory.0 with minecraft:totem_of_undying", "inventory.1 with minecraft:totem_of_undying"},
				java.util.List.of(Modules.CRYSTAL_PVP));
		context.runOnClient(c -> Modules.IGNORE_NPCS.restoreDefaults());
		repairGround();
	}

	// ------------------------------------------------------------------ crystals

	private void crystals() {
		for (CrystalTapModule module : new CrystalTapModule[] {Modules.D_TAP, Modules.TRIPLE_TAP}) {
			clean();
			armor();
			command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
			command("item replace entity @p hotbar.1 with minecraft:end_crystal 64");
			command("item replace entity @p hotbar.2 with minecraft:obsidian 64");
			husk(0.5, 4.5, 400);
			context.waitTicks(4);
			context.runOnClient(c -> module.setEnabled(true));
			int ticks = 0;
			while (client(c -> module.isEnabled()) && ticks < 120) {
				context.waitTick();
				ticks++;
			}
			context.waitTicks(4);
			de.novaclient.NovaClient.LOGGER.info("tap: {} obsidian, {} crystals left, screen {}", server(level -> {
				int found = 0;
				for (var pos : net.minecraft.core.BlockPos.betweenClosed(-4, -62, 0, 4, -57, 8)) {
					found += level.getBlockState(pos).is(Blocks.OBSIDIAN) ? 1 : 0;
				}
				return found;
			}), items(net.minecraft.world.item.Items.END_CRYSTAL), context.computeOnClient(c -> String.valueOf(c.screen) + " " + c.level.getDifficulty()));
			float damage = 400 - huskHealth();
			int count = module == Modules.D_TAP ? 2 : 3;
			check(client(c -> module.series() == 1) && damage > count * 15 && health() > 6, String.format("%s: %d crystals in %.1f s, %.0f damage together (health %.0f)", module.name(), count,
					ticks / 20.0, damage, health()));
		}
		repairGround();
	}

	// ------------------------------------------------------------------ obsidian

	private void building() {
		clean();
		command("item replace entity @p hotbar.1 with minecraft:obsidian 64");
		command("tp @p 0.9 -60 0.8 0 0");
		context.waitTicks(4);
		on(Modules.SURROUND);
		context.waitTicks(14);
		check(block(1, -60, 0).is(Blocks.OBSIDIAN) && block(-1, -60, 0).is(Blocks.OBSIDIAN) && block(0, -60, 1).is(Blocks.OBSIDIAN) && block(0, -60, -1).is(Blocks.OBSIDIAN),
				"surround puts obsidian on all four sides");
		shot("fx-rage-surround");
		off(Modules.SURROUND);

		clean();
		command("item replace entity @p hotbar.1 with minecraft:obsidian 64");
		command("fill 1 -62 2 3 -61 4 minecraft:obsidian");
		command("setblock 2 -61 3 minecraft:air");
		husk(0.5, 4.5, 40);
		on(Modules.HOLE_FILLER);
		context.waitTicks(12);
		check(block(2, -61, 3).is(Blocks.OBSIDIAN), "hole filler closes the safe hole next to the opponent");
		off(Modules.HOLE_FILLER);
		repairGround();
	}

	// ------------------------------------------------------------------ moving

	private void moving2() {
		clean();
		look(0, 0);
		on(Modules.LONG_JUMP);
		context.waitTicks(35);
		double far = context.computeOnClient(c -> c.player.getZ());
		check(far > 9 && apart() < 0.5 && health() == 20, String.format("long jump: %.1f blocks (health %.0f)", far - 0.5, health()));

		clean();
		wall(2, 7);
		look(0, 0);
		on(Modules.SPIDER);
		input.holdKey(options -> options.keyUp);
		double high = -99;
		for (int i = 0; i < 50; i++) {
			context.waitTick();
			high = Math.max(high, serverPlace().y);
		}
		input.releaseKey(options -> options.keyUp);
		check(high > -54.5, String.format("spider climbs a wall of seven blocks (height %.1f)", high + 60));

		clean();
		on(Modules.TICK_SHIFT);
		context.waitTicks(30);
		double saved = context.computeOnClient(c -> Modules.TICK_SHIFT.saved());
		input.holdKey(options -> options.keyUp);
		context.waitTicks(4);
		float factor = context.computeOnClient(c -> Modules.TICK_SHIFT.factor());
		input.releaseKey(options -> options.keyUp);
		check(saved > 15 && factor > 1, String.format("tick shift saves %.0f ticks and then runs %.1f times as fast", saved, factor));

		clean();
		command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
		set(Modules.SLOW_SWING, "duration", 30.0);
		on(Modules.SLOW_SWING);
		int pictures = 0;
		for (int style = 0; style < 8; style++) {
			de.novaclient.setting.ModeSetting mode = (de.novaclient.setting.ModeSetting) Modules.SLOW_SWING.settings().stream().filter(s -> s.id().equals("style")).findFirst().orElseThrow();
			int index = style;
			context.runOnClient(c -> {
				mode.set(mode.options().get(index));
				Modules.SLOW_SWING.setEnabled(false);
				Modules.SLOW_SWING.setEnabled(true);
			});
			context.waitTicks(40);
			context.runOnClient(c -> c.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND));
			context.waitTicks(8);
			pictures += client(c -> Modules.SLOW_SWING.isSwinging()) ? 1 : 0;
			shot("fx-swing-" + style);
		}
		check(pictures == 8, "the slow hit animation runs in all eight styles (" + pictures + ")");
	}

	// ------------------------------------------------------------------ beds

	private void beds() {
		clean();
		command("execute in minecraft:the_nether run forceload add 0 0");
		context.waitTicks(40);
		command("execute in minecraft:the_nether run fill -6 99 -6 6 99 10 minecraft:netherrack");
		command("execute in minecraft:the_nether run fill -6 100 -6 6 106 10 minecraft:air");
		command("execute in minecraft:the_nether run tp @p 0.5 100 0.5 0 0");
		context.waitFor(c -> c.level != null && c.player != null && c.level.dimension() == net.minecraft.world.level.Level.NETHER && c.screen == null, 600);
		context.waitTicks(30);
		armor();
		command("item replace entity @p hotbar.1 with minecraft:red_bed");
		command("item replace entity @p hotbar.2 with minecraft:red_bed");
		command("execute in minecraft:the_nether run summon minecraft:husk 0.5 100 4.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Health:200f,attributes:[{id:\"minecraft:max_health\",base:200}]}");
		context.waitTicks(10);
		on(Modules.BED_AURA);
		context.waitTicks(40);
		float left = test.host().computeOnServer(server -> {
			for (Entity entity : server.getLevel(net.minecraft.world.level.Level.NETHER).getAllEntities()) {
				if (entity instanceof Husk husk) {
					return husk.getHealth();
				}
			}
			return 0F;
		});
		check(left < 180 && health() > 4, String.format("bed aura sets off beds in the nether (%.0f of 200 left, health %.0f)", left, health()));
		off(Modules.BED_AURA);
		command("execute in minecraft:overworld run tp @p 0.5 -60 0.5 0 0");
		context.waitFor(c -> c.level != null && c.player != null && c.level.dimension() == net.minecraft.world.level.Level.OVERWORLD && c.screen == null, 600);
		context.waitTicks(20);
	}
}
