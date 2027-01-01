package de.novaclient.test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;

import de.novaclient.Modules;
import de.novaclient.module.Module;
import de.novaclient.util.Aim;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Fighting and seeing in the landscape, against creatures that move and hit back. */
@SuppressWarnings("UnstableApiUsage")
final class RealCombatTest extends RealWorldTest {
	RealCombatTest(ClientSmokeTest test, ClientGameTestContext context, TestSingleplayerContext world) {
		super(test, context, world);
	}

	// ------------------------------------------------------------------ fighting

	private void still(double dx, double dz, int health) {
		command("summon minecraft:husk " + (start.getX() + 0.5 + dx) + " " + start.getY() + " " + (start.getZ() + 0.5 + dz) + " {NoAI:1b,Silent:1b,PersistenceRequired:1b,Health:" + health
				+ "f,attributes:[{id:\"minecraft:max_health\",base:" + health + "},{id:\"minecraft:armor\",base:0}]}");
		context.waitTicks(4);
	}

	/** Health of the creature nearest to a place next to the start, 0 if none is there. */
	private float healthAt(double dx, double dz) {
		return world.getServer().computeOnServer(server -> {
			float health = 0;
			double best = 1.5;
			for (Entity entity : server.overworld().getAllEntities()) {
				double away = Math.hypot(entity.getX() - start.getX() - 0.5 - dx, entity.getZ() - start.getZ() - 0.5 - dz);
				if (entity instanceof LivingEntity living && !(entity instanceof net.minecraft.world.entity.player.Player) && away < best) {
					best = away;
					health = living.getHealth();
				}
			}
			return health;
		});
	}

	void combat() {
		// Four opponents at once that fight back
		at(0, 0);
		clearing(14);
		equip("minecraft:netherite_sword");
		for (int[] place : new int[][] {{6, 4}, {-6, 3}, {3, -7}, {-4, -5}}) {
			zombie(place[0], place[1], 20);
		}
		on(Modules.AURA);
		context.waitTicks(30);
		shot("fx-real-aura");
		int ticks = 30;
		while (zombies() > 0 && ticks < 500) {
			context.waitTick();
			ticks++;
		}
		check(zombies() == 0 && health() > 8, String.format("kill aura defeats four attackers (%d left, %.1f s, health %.0f)", zombies(), ticks / 20.0, health()));

		// Every way of turning
		for (String way : new String[] {"Weiche Kamera", "Nur für den Server", "Gar nicht"}) {
			at(0, 0);
			equip("minecraft:netherite_sword");
			set(Modules.AURA, "turn_mode", way);
			still(-2, 1.5, 60);
			look(0, 0);
			context.waitTicks(2);
			on(Modules.AURA);
			context.waitTicks(70);
			float yaw = context.computeOnClient(c -> c.player.getYRot());
			float left = healthAt(-2, 1.5);
			boolean turned = Math.abs(yaw) > 30;
			check(left < 45 && turned == way.equals("Weiche Kamera"), String.format("kill aura, turning \"%s\": %.0f of 60 health left, camera at %.0f degrees", way, left, yaw));
		}

		// Settings really decide who is hit
		at(0, 0);
		equip("minecraft:netherite_sword");
		still(0, 4.2, 40);
		on(Modules.AURA);
		context.waitTicks(40);
		check(healthAt(0, 4.2) == 40, "kill aura keeps its range");
		set(Modules.AURA, "range", 4.5);
		context.waitTicks(50);
		check(healthAt(0, 4.2) < 40, "kill aura reaches further with a larger range");

		at(0, 0);
		equip("minecraft:netherite_sword");
		command("summon minecraft:cow " + (start.getX() + 0.5) + " " + start.getY() + " " + (start.getZ() + 2.7) + " {NoAI:1b,PersistenceRequired:1b}");
		on(Modules.AURA);
		context.waitTicks(40);
		boolean spared = healthAt(0, 2.2) == 10;
		set(Modules.AURA, "animals", true);
		context.waitTicks(60);
		check(spared && healthAt(0, 2.2) == 0, "kill aura spares animals until you allow it");

		at(0, 0);
		equip("minecraft:netherite_sword");
		still(-1.5, 2, 80);
		still(1.5, 2, 30);
		set(Modules.AURA, "priority", "Wenig Leben");
		on(Modules.AURA);
		context.waitTicks(40);
		check(healthAt(-1.5, 2) == 80 && healthAt(1.5, 2) < 30, "kill aura takes the weakest first (" + healthAt(-1.5, 2) + " and " + healthAt(1.5, 2) + ")");

		at(0, 0);
		equip("minecraft:netherite_sword");
		still(0, -2.5, 40);
		look(0, 0);
		set(Modules.AURA, "view", 90.0);
		on(Modules.AURA);
		context.waitTicks(40);
		check(healthAt(0, -2.5) == 40, "kill aura respects the field of view");

		// Aim assist brings the crosshair, the trigger bot hits
		at(0, 0);
		equip("minecraft:netherite_sword");
		command("effect give @p minecraft:resistance 600 4 true");
		zombie(5, 7, 60);
		look(-20, 0);
		set(Modules.AIM_ASSIST, "when", "Immer");
		set(Modules.AIM_ASSIST, "range", 12.0);
		set(Modules.AIM_ASSIST, "angle", 120.0);
		on(Modules.AIM_ASSIST);
		on(Modules.TRIGGER_BOT);
		context.waitTicks(200);
		float left = huskHealth();
		check(left < 40, "aim assist and trigger bot fight together (" + left + " of 60 left)");

		// Aim lock follows a moving opponent
		at(0, 0);
		command("effect give @p minecraft:resistance 600 4 true");
		zombie(4, 7, 200);
		look(-30, 0);
		set(Modules.AIM_LOCK, "angle", 180.0);
		on(Modules.AIM_LOCK);
		context.waitTicks(20);
		double sum = 0;
		for (int i = 0; i < 60; i++) {
			context.waitTick();
			sum += context.computeOnClient(c -> husk(c) == null ? 90.0 : Aim.angleTo(c.player, husk(c).getBoundingBox().getCenter())) / 60;
		}
		check(sum < 6, String.format("aim lock stays on a moving opponent (%.1f degrees off on average)", sum));
	}

	// ------------------------------------------------------------------ seeing

	private BufferedImage picture(String name) {
		Path path = context.takeScreenshot(TestScreenshotOptions.of(name).withSize(854, 480));
		try {
			return ImageIO.read(path.toFile());
		} catch (IOException exception) {
			throw new AssertionError(exception);
		}
	}

	/** Share of pixels that differ clearly in a box around the middle, from 0 to 1. */
	private static double difference(BufferedImage a, BufferedImage b, double part) {
		int width = (int) (a.getWidth() * part);
		int height = (int) (a.getHeight() * part);
		int left = (a.getWidth() - width) / 2;
		int top = (a.getHeight() - height) / 2;
		int changed = 0;
		for (int x = left; x < left + width; x++) {
			for (int y = top; y < top + height; y++) {
				int p = a.getRGB(x, y);
				int q = b.getRGB(x, y);
				int d = Math.abs((p >> 16 & 255) - (q >> 16 & 255)) + Math.abs((p >> 8 & 255) - (q >> 8 & 255)) + Math.abs((p & 255) - (q & 255));
				changed += d > 45 ? 1 : 0;
			}
		}
		return changed / (double) (width * height);
	}

	/** Draws the same view without and with a module and compares both. */
	private void visible(Module module, String what, double part, double least, int wait) {
		world.getClientWorld().waitForChunksRender(false, 6000);
		BufferedImage before = picture("off-" + module.id());
		on(module);
		context.waitTicks(wait);
		BufferedImage after = picture("fx-real-see-" + module.id());
		double share = difference(before, after, part) * 100;
		check(client(c -> module.isEnabled()) && share >= least, String.format("%s (%.1f %% of the middle changed)", what, share));
		off(module);
		context.waitTicks(3);
	}

	/** Looks at a place next to the start. */
	private void lookAt(double dx, double dy, double dz) {
		context.runOnClient(c -> {
			float[] angles = Aim.angles(c.player.getEyePosition(), new net.minecraft.world.phys.Vec3(start.getX() + 0.5 + dx, start.getY() + dy, start.getZ() + 0.5 + dz));
			c.player.setYRot(angles[0]);
			c.player.setXRot(angles[1]);
			c.player.yRotO = angles[0];
			c.player.xRotO = angles[1];
		});
		context.waitTicks(3);
	}

	void seeing() {
		at(0, 0);
		clearing(16);
		context.runOnClient(c -> {
			Modules.hud().forEach(module -> module.setEnabled(false));
			// Messages that fade away must not count as a change.
			c.options.hideGui = true;
			c.gui.getChat().clearMessages(true);
		});
		String wall = (start.getX() - 5) + " " + start.getY() + " " + (start.getZ() + 5) + " " + (start.getX() + 5) + " " + (start.getY() + 5) + " " + (start.getZ() + 5);
		command("fill " + wall + " minecraft:stone");
		context.runOnClient(c -> c.gui.getChat().clearMessages(true));
		still(0, 9, 20);
		lookAt(0, 1, 9);
		visible(Modules.ESP, "esp shows an opponent behind a wall", 0.25, 2, 5);
		visible(Modules.NAMETAGS, "name tags stay off for creatures until you want them", 0.3, 0, 5);
		set(Modules.NAMETAGS, "mobs", true);
		visible(Modules.NAMETAGS, "name tags are readable through a wall", 0.35, 0.8, 5);
		set(Modules.TRACERS, "monsters", true);
		lookAt(3, 1, 9);
		visible(Modules.TRACERS, "tracers point to an opponent behind a wall", 0.5, 0.15, 5);
		command("kill @e[type=!player]");
		lookAt(0, 1, 9);

		String behind = start.getX() + " " + (start.getY() + 1) + " " + (start.getZ() + 9);
		command("setblock " + behind + " minecraft:diamond_ore");
		command("setblock " + start.getX() + " " + start.getY() + " " + (start.getZ() + 9) + " minecraft:diamond_ore");
		context.waitTicks(5);
		visible(Modules.BLOCK_ESP, "block esp shows ores behind a wall", 0.25, 0.8, 60);
		command("setblock " + behind + " minecraft:chest");
		command("setblock " + start.getX() + " " + start.getY() + " " + (start.getZ() + 9) + " minecraft:air");
		context.waitTicks(5);
		visible(Modules.STORAGE_ESP, "storage esp shows chests behind a wall", 0.25, 0.8, 30);
		command("setblock " + behind + " minecraft:air");
		command("summon minecraft:item " + (start.getX() + 0.5) + " " + (start.getY() + 0.2) + " " + (start.getZ() + 9.5) + " {Item:{id:\"minecraft:diamond\",count:3},Age:-32768,PickupDelay:32767}");
		context.waitTicks(10);
		lookAt(0, 0.6, 9);
		visible(Modules.ITEM_ESP, "item esp shows and names items behind a wall", 0.3, 0.3, 5);
		command("kill @e[type=item]");
		command("fill " + wall + " minecraft:air");

		// Holes and dark places
		String hole = (start.getX() - 1) + " " + (start.getY() - 2) + " " + (start.getZ() + 5) + " " + (start.getX() + 1) + " " + (start.getY() - 1) + " " + (start.getZ() + 7);
		command("fill " + hole + " minecraft:obsidian");
		command("setblock " + start.getX() + " " + (start.getY() - 1) + " " + (start.getZ() + 6) + " minecraft:air");
		lookAt(0, -0.5, 6);
		visible(Modules.HOLE_ESP, "holes esp shows a safe hole", 0.35, 0.5, 30);
		visible(Modules.LIGHT_ESP, "light debug marks dark ground", 0.6, 0.5, 30);
		command("time set midnight");
		context.waitTicks(10);
		visible(Modules.FULLBRIGHT, "fullbright makes the night bright", 0.9, 50, 20);
		command("time set noon");
		context.runOnClient(c -> c.options.hideGui = false);
	}
}
