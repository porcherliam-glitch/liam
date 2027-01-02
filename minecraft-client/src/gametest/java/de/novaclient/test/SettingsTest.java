package de.novaclient.test;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.feature.world.XRayModule;
import de.novaclient.module.HudModule;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.RangeSetting;
import de.novaclient.setting.Setting;
import de.novaclient.util.Aim;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** The settings of the modules: every value must do what its name promises. */
@SuppressWarnings("UnstableApiUsage")
final class SettingsTest extends MoreModulesTest {
	SettingsTest(ClientSmokeTest test, ClientGameTestContext context, TestSingleplayerContext world) {
		super(test, context, world);
	}

	private double x() {
		return context.computeOnClient(c -> c.player.getX());
	}

	private double z() {
		return context.computeOnClient(c -> c.player.getZ());
	}

	void extras() {
		scaffold();
		faster();
		holding();
		seeing();
		everySetting();
	}

	private void scaffold() {
		fresh();
		command("give @p minecraft:cobblestone 64");
		context.waitTicks(4);
		on(Modules.SCAFFOLD);
		double low = y();
		input.holdKey(options -> options.keyJump);
		context.waitTicks(70);
		input.releaseKey(options -> options.keyJump);
		check(y() > low + 3, String.format("scaffold builds a tower while you hold jump (%.1f blocks high)", y() - low));
		off(Modules.SCAFFOLD);
		command("fill -3 -60 -3 3 -30 3 minecraft:air");

		// Without blocks nobody falls off the edge.
		fresh();
		command("fill -1 -50 -1 1 -50 1 minecraft:stone");
		command("tp @p 0.5 -49 0.5 0 0");
		context.waitTicks(10);
		on(Modules.SCAFFOLD);
		input.holdKey(options -> options.keyUp);
		context.waitTicks(40);
		input.releaseKey(options -> options.keyUp);
		check(y() == -49, "scaffold holds you at the edge (height " + y() + ")");
		off(Modules.SCAFFOLD);
		command("fill -1 -50 -1 1 -50 1 minecraft:air");
	}

	private double walked(int ticks) {
		double before = z();
		input.holdKey(options -> options.keyUp);
		context.waitTicks(ticks);
		input.releaseKey(options -> options.keyUp);
		return z() - before;
	}

	private void faster() {
		fresh();
		double normal = walked(30);
		for (String type : new String[] {"Am Boden", "Mit Sprüngen", "Boden und Luft"}) {
			fresh();
			set(Modules.SPEED, "type", type);
			set(Modules.SPEED, "factor", 1.6);
			on(Modules.SPEED);
			double fast = walked(30);
			check(fast > normal * 1.5, String.format("speed \"%s\": %.1f instead of %.1f blocks", type, fast, normal));
			off(Modules.SPEED);
			context.runOnClient(c -> c.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO));
		}

		fresh();
		set(Modules.FREECAM, "glide", 80.0);
		on(Modules.FREECAM);
		input.holdKey(options -> options.keyUp);
		context.waitTicks(15);
		input.releaseKey(options -> options.keyUp);
		double away = context.computeOnClient(c -> Modules.FREECAM.cameraPosition(1).distanceTo(c.player.getEyePosition()));
		double own = Math.abs(z() - 0.5);
		check(away > 3 && own < 0.1, String.format("freecam glides away (%.1f blocks) while you stay (%.2f)", away, own));
		off(Modules.FREECAM);

		fresh();
		set(Modules.FAKE_PLAYER, "move", "Läuft im Kreis");
		set(Modules.AIM_LOCK, "range", 20.0);
		set(Modules.AIM_LOCK, "angle", 180.0);
		on(Modules.FAKE_PLAYER);
		context.waitTicks(20);
		double first = context.computeOnClient(c -> copy(c) == null ? -999 : copy(c).getX());
		on(Modules.AIM_LOCK);
		context.waitTicks(25);
		double second = context.computeOnClient(c -> copy(c) == null ? -999 : copy(c).getX());
		double off = context.computeOnClient(c -> copy(c) == null ? 90.0 : Aim.angleTo(c.player, copy(c).getBoundingBox().getCenter()));
		check(Math.abs(first - second) > 0.3 && off < 15, String.format("the fake player walks (%.1f to %.1f) and aim lock follows it (%.1f degrees off)", first, second, off));
		off(Modules.FAKE_PLAYER);
		off(Modules.AIM_LOCK);
	}

	private static Entity copy(net.minecraft.client.Minecraft client) {
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof RemotePlayer) {
				return entity;
			}
		}
		return null;
	}

	private void holding() {
		fresh();
		command("give @p minecraft:totem_of_undying 1");
		command("item replace entity @p inventory.5 with minecraft:totem_of_undying");
		command("item replace entity @p inventory.6 with minecraft:totem_of_undying");
		set(Modules.AUTO_TOTEM, "hotbar", true);
		context.waitTicks(4);
		on(Modules.AUTO_TOTEM);
		context.waitTicks(15);
		check(client(c -> c.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) && c.player.getInventory().getItem(8).is(Items.TOTEM_OF_UNDYING)),
				"auto totem holds one totem and keeps a second one ready");
		off(Modules.AUTO_TOTEM);

		fresh();
		command("item replace entity @p armor.chest with minecraft:elytra");
		command("give @p minecraft:netherite_chestplate");
		context.waitTicks(4);
		on(Modules.AUTO_ARMOR);
		context.waitTicks(20);
		boolean kept = client(c -> c.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.ELYTRA));
		set(Modules.AUTO_ARMOR, "elytra", false);
		context.waitTicks(25);
		check(kept && client(c -> c.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.NETHERITE_CHESTPLATE)), "auto armor keeps the elytra until you allow the change");
		off(Modules.AUTO_ARMOR);

		fresh();
		command("item replace entity @p inventory.3 with minecraft:cooked_beef 8");
		command("effect give @p minecraft:hunger 6 200 true");
		context.waitTicks(100);
		int before = context.computeOnClient(c -> c.player.getFoodData().getFoodLevel());
		on(Modules.AUTO_EAT);
		context.waitTicks(70);
		int after = context.computeOnClient(c -> c.player.getFoodData().getFoodLevel());
		check(after > before, "auto eat fetches food from the inventory (" + before + " -> " + after + ")");
		off(Modules.AUTO_EAT);

		fresh();
		command("give @p minecraft:obsidian 8");
		command("give @p minecraft:end_crystal 8");
		set(Modules.CRYSTAL_MACRO, "obsidian", true);
		context.waitTicks(4);
		context.runOnClient(c -> c.player.getInventory().setSelectedSlot(1));
		look(0, 45);
		context.waitTicks(3);
		on(Modules.CRYSTAL_MACRO);
		input.holdKey(options -> options.keyUse);
		context.waitTicks(20);
		input.releaseKey(options -> options.keyUse);
		check(server(level -> {
			int obsidian = 0;
			for (var pos : net.minecraft.core.BlockPos.betweenClosed(-3, -61, 0, 3, -58, 4)) {
				obsidian += level.getBlockState(pos).is(Blocks.OBSIDIAN) ? 1 : 0;
			}
			return obsidian;
		}) > 0 && items(Items.END_CRYSTAL) < 8, "crystal macro puts obsidian down first");
		off(Modules.CRYSTAL_MACRO);
		repairGround();
	}

	private void seeing() {
		fresh();
		set(Modules.XRAY, "coal", false);
		on(Modules.XRAY);
		check(client(c -> XRayModule.isVisible(Blocks.DIAMOND_ORE.defaultBlockState()) && !XRayModule.isVisible(Blocks.COAL_ORE.defaultBlockState())), "xray shows only the chosen ores");
		text(Modules.XRAY, "more", "obsidian");
		context.waitTicks(3);
		check(client(c -> XRayModule.isVisible(Blocks.OBSIDIAN.defaultBlockState())), "xray accepts more blocks");
		off(Modules.XRAY);
		context.waitTicks(20);

		// Shapes of the crosshair and looks of the displays
		fresh();
		on(Modules.CROSSHAIR);
		set(Modules.CROSSHAIR, "length", 14.0);
		ModeSetting style = (ModeSetting) Modules.CROSSHAIR.settings().stream().filter(s -> s.id().equals("style")).findFirst().orElseThrow();
		for (String option : style.options()) {
			set(Modules.CROSSHAIR, "style", option);
			context.waitTicks(2);
			shot("fx-crosshair-" + style.index());
		}
		works(Modules.CROSSHAIR);
		off(Modules.CROSSHAIR);
		for (HudModule module : Modules.hud()) {
			on(module);
		}
		for (String look : new String[] {"Dunkel", "Glas", "Farbverlauf"}) {
			for (HudModule module : Modules.hud()) {
				set(module, "plate_style", look);
				set(module, "border", look.equals("Dunkel") ? "Fein" : look.equals("Glas") ? "Farbig" : "Leuchtend");
			}
			context.waitTicks(10);
			shot("fx-hud-" + look.toLowerCase(java.util.Locale.ROOT));
		}
		for (HudModule module : Modules.hud()) {
			if (!module.isEnabled()) {
				check(false, module.name() + " draws in every look");
			}
		}
	}

	/** Every mode of every module for a moment: nothing may fail. */
	private void everySetting() {
		fresh();
		command("gamemode creative @p");
		husk(3.5, 6.5, 400);
		int count = context.computeOnClient(c -> Modules.all().size());
		int tried = 0;
		for (int i = 0; i < count; i++) {
			int place = i;
			Module module = context.computeOnClient(c -> Modules.all().get(place));
			if (module.id().equals("relog") || module.id().equals("quick_start") || module.id().equals("mini_games") || module.id().equals("command_macro") || module.id().equals("timer")) {
				continue;
			}
			int options = context.computeOnClient(c -> module.settings().stream().filter(ModeSetting.class::isInstance).mapToInt(s -> ((ModeSetting) s).options().size()).max().orElse(1));
			for (int option = 0; option < options; option++) {
				int index = option;
				context.runOnClient(c -> {
					for (Setting<?> setting : module.settings()) {
						if (setting instanceof ModeSetting mode && index < mode.options().size()) {
							mode.set(mode.options().get(index));
						} else if (setting instanceof RangeSetting range) {
							range.setFraction(index % 2 == 0, index % 2);
						} else if (setting instanceof de.novaclient.setting.BoolSetting bool) {
							bool.set(index % 2 == 0);
						}
					}
					module.setEnabled(true);
				});
				context.waitTicks(3);
				tried++;
			}
			context.runOnClient(c -> module.restoreDefaults());
		}
		NovaClient.LOGGER.info("{} choices tried", tried);
		check(tried > 400, "every choice of every module was tried (" + tried + ")");
		command("gamemode survival @p");
	}
}
