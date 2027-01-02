package de.novaclient.feature.bot;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import de.novaclient.feature.combat.AimPoint;
import de.novaclient.fx.Marks;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Aim;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import de.novaclient.util.path.Goal;
import de.novaclient.util.path.Navigator;
import de.novaclient.util.path.PathFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.Vec3;

/** Goes from villager to villager and repeats the offers you want. */
public final class VillagerTraderModule extends BotModule {
	private static final String[] JOBS = {"farmer", "librarian", "cleric", "armorer", "weaponsmith", "toolsmith", "butcher", "cartographer", "fisherman", "fletcher", "leatherworker", "mason", "shepherd"};
	private ModeSetting choice;
	private NumberSetting offer;
	private TextSetting item;
	private NumberSetting price;
	private NumberSetting delay;
	private BoolSetting walk;
	private ModeSetting job;
	private NumberSetting most;
	private int emeralds;
	private NumberSetting radius;
	private final Map<Integer, Integer> visited = new HashMap<>();
	private Villager current;
	private int wait;
	private int opening;
	private int tried = -1;
	private int trades;

	public VillagerTraderModule() {
		super("villager_trader", "Villager Trader", "Läuft zu Dorfbewohnern und tauscht, bis nichts mehr geht.");
	}

	@Override
	protected void describe() {
		choice = mode("choice", "Was tauschen", "Bestimmtes Item kaufen", "Alles für Smaragde verkaufen", "Angebot nach Nummer");
		item = text("item", "Gesuchtes Item", "", "zum Beispiel bread oder enchanted_book");
		item.showIf(() -> choice.index() == 0);
		offer = number("offer", "Angebot Nummer", 1, 1, 12, 1);
		offer.showIf(() -> choice.index() == 2);
		price = number("price", "Höchstens bezahlen (Stück)", 64, 1, 64, 1);
		job = mode("job", "Nur dieser Beruf", "Alle", "Bauer", "Bibliothekar", "Geistlicher", "Rüstungsschmied", "Waffenschmied", "Werkzeugschmied", "Fleischer", "Kartograf", "Fischer", "Pfeilmacher", "Gerber", "Maurer",
				"Schäfer");
		most = number("most", "Aufhören nach (Tausche, 0 = nie)", 0, 0, 1000, 10);
		delay = number("delay", "Pause (Ticks)", 2, 1, 20, 1);
		walk = bool("walk", "Selbst zu Dorfbewohnern laufen", true);
		radius = number("radius", "Umkreis", 24, 4, 64, 4);
		radius.showIf(walk::on);
	}

	@Override
	protected void onEnable(Minecraft client) {
		super.onEnable(client);
		visited.clear();
		current = null;
		trades = 0;
		tried = -1;
		emeralds = client.player == null ? 0 : Hotbar.countAll(client, Items.EMERALD);
	}

	@Override
	protected void onDisable(Minecraft client) {
		super.onDisable(client);
		if (trades > 0 && client.player != null) {
			int change = Hotbar.countAll(client, Items.EMERALD) - emeralds;
			Toasts.success(name(), trades + " Tausche, " + (change >= 0 ? change + " Smaragde verdient" : -change + " Smaragde ausgegeben"));
			trades = 0;
		}
	}

	private boolean works(Villager villager) {
		String name = villager.getVillagerData().profession().unwrapKey().map(key -> key.identifier().getPath()).orElse("none");
		return job.index() == 0 || name.equals(JOBS[job.index() - 1]);
	}

	@Override
	protected boolean worksInMenus() {
		return Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.inventory.MerchantScreen;
	}

	@Override
	protected void work(Minecraft client, LocalPlayer player) {
		visited.replaceAll((id, ticks) -> ticks - 1);
		visited.values().removeIf(ticks -> ticks <= 0);
		if (--wait > 0) {
			return;
		}
		if (most.get() > 0) {
			progress(trades / most.get());
			if (trades >= most.asInt()) {
				player.closeContainer();
				finish(trades + " Tausche geschafft", true);
				return;
			}
		}
		if (player.containerMenu instanceof MerchantMenu menu) {
			trade(client, menu);
			return;
		}
		tried = -1;
		if (current == null || current.isRemoved() || visited.containsKey(current.getId())) {
			current = null;
			double best = walk.on() ? radius.get() : 3;
			for (Entity entity : client.level.entitiesForRendering()) {
				if (entity instanceof Villager villager && !villager.isBaby() && !villager.isSleeping() && works(villager) && !visited.containsKey(entity.getId()) && entity.distanceTo(player) < best) {
					best = entity.distanceTo(player);
					current = villager;
				}
			}
			navigator.stop();
			opening = 0;
		}
		if (current == null) {
			status("Alle Dorfbewohner besucht, wartet auf neue Angebote (" + trades + " Tausche)");
			return;
		}
		if (Targets.reachDistance(player, current) > 2.6 || !player.hasLineOfSight(current)) {
			status("Läuft zu einem Dorfbewohner");
			navigator.rules(PathFinder.Rules.WALK);
			if (navigator.go(client, Goal.near(current.blockPosition(), 2)) == Navigator.State.UNREACHABLE) {
				visited.put(current.getId(), 1200);
			}
			return;
		}
		navigator.stop();
		Aim.at(Aim.WORK, AimPoint.of(current, 1, 0), turnSpeed());
		if (Aim.angleTo(player, current.getEyePosition()) < 12 && --opening <= 0) {
			client.gameMode.interact(player, current, InteractionHand.MAIN_HAND);
			player.swing(InteractionHand.MAIN_HAND);
			opening = 30;
			if (++tried > 4) {
				visited.put(current.getId(), 1200);
			}
		}
	}

	private boolean fits(int index, MerchantOffer offers) {
		if (offers.isOutOfStock() || offers.getCostA().getCount() > price.asInt()) {
			return false;
		}
		return switch (choice.index()) {
			case 0 -> !item.get().isBlank() && BuiltInRegistries.ITEM.getKey(offers.getResult().getItem()).getPath().contains(item.get().trim().toLowerCase(Locale.ROOT));
			case 1 -> offers.getResult().is(Items.EMERALD);
			default -> index == offer.asInt() - 1;
		};
	}

	private boolean canPay(Minecraft client, MerchantOffer offers) {
		return Hotbar.count(client, offers.getCostA().getItem()) >= offers.getCostA().getCount()
				&& (offers.getCostB().isEmpty() || Hotbar.count(client, offers.getCostB().getItem()) >= offers.getCostB().getCount());
	}

	private void trade(Minecraft client, MerchantMenu menu) {
		wait = delay.asInt();
		if (menu.getSlot(2).hasItem()) {
			Hotbar.click(client, 2, 0, ClickType.QUICK_MOVE);
			trades++;
			tried = -1;
			status("Tauscht (" + trades + ")");
			return;
		}
		if (menu.getOffers().isEmpty()) {
			// The offers arrive a moment after the window.
			wait = 3;
			if (++opening > 20) {
				close(client);
			}
			return;
		}
		for (int index = 0; index < menu.getOffers().size(); index++) {
			MerchantOffer offers = menu.getOffers().get(index);
			if (index != tried && fits(index, offers) && canPay(client, offers)) {
				menu.setSelectionHint(index);
				menu.tryMoveItems(index);
				client.player.connection.send(new ServerboundSelectTradePacket(index));
				tried = index;
				wait = Math.max(3, delay.asInt());
				return;
			}
		}
		close(client);
	}

	private void close(Minecraft client) {
		if (current != null) {
			visited.put(current.getId(), 2400);
		}
		current = null;
		tried = -1;
		client.player.closeContainer();
	}

	@Override
	protected void mark(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof Villager villager) || villager.isBaby() || entity.distanceTo(client.player) > radius.get() + 8 || !works(villager)) {
				continue;
			}
			Vec3 at = entity.getPosition(partialTick);
			if (villager == current) {
				Marks.figure(canvas, villager, at, argb(), 0.9F);
				canvas.label(at.add(0, 2.35, 0), villager.getVillagerData().profession().value().name().getString(), trades + " Tausche", argb());
			} else {
				boolean seen = visited.containsKey(entity.getId());
				canvas.ground(Shape.RING, at.x, at.y + 0.05, at.z, 0.6F, 0, Colors.fade(seen ? ThemeManager.SUCCESS : argb(), seen ? 0.9F : 0.5F), 1, 0.85F, 0.05F, 0);
			}
		}
		canvas.throughWalls(false);
	}
}
