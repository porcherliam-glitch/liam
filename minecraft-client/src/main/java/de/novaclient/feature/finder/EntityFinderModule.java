package de.novaclient.feature.finder;

import java.util.HashSet;
import java.util.Set;

import de.novaclient.fx.Marks;
import de.novaclient.fx.ScreenOverlay;
import de.novaclient.fx.SoundFx;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Marks special creatures and things. */
public final class EntityFinderModule extends Module implements WorldEffect, ScreenOverlay {
	public enum Kind {
		TRADER("trader_finder", "TraderFinder", "Zeigt fahrende Händler und Dorfbewohner durch Wände."),
		ELYTRA("elytra_finder", "Elytra Finder", "Zeigt Elytren in Endschiffen und liegende Elytren."),
		LOOT("loot_esp", "LootESP", "Zeigt Namen und Menge liegender Items, wertvolle leuchten.");

		private final String id;
		private final String title;
		private final String description;

		Kind(String id, String title, String description) {
			this.id = id;
			this.title = title;
			this.description = description;
		}
	}

	private final Kind kind;
	private final BoolSetting tracers;
	private final BoolSetting onlyValuable;
	private final BoolSetting villagers;
	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 128, 8, 256, 8);
	private final NumberSetting size = number("size", "Licht (%)", 100, 0, 200, 10);
	private final ThemedColor color = themedColor();
	private final BoolSetting tell;
	private final BoolSetting pointer;
	private final BoolSetting group;
	private final Set<Integer> told = new HashSet<>();
	private Vec3 nearest;
	private String nearestTitle = "";
	private int shown;

	public EntityFinderModule(Kind kind) {
		super(kind.id, kind.title, Category.FINDER, kind.description);
		this.kind = kind;
		tracers = bool("tracers", "Linien dorthin", kind != Kind.LOOT);
		onlyValuable = kind == Kind.LOOT ? bool("only_valuable", "Nur wertvolle Items", false) : null;
		tell = kind == Kind.LOOT ? null : bool("tell", "Meldung mit Ton beim ersten Mal", true);
		pointer = bool("pointer", "Pfeil zum nächsten, wenn er nicht im Bild ist", kind != Kind.LOOT);
		group = kind == Kind.LOOT ? bool("group", "Gleiche Items nebeneinander zusammenzählen", true) : null;
		villagers = kind == Kind.TRADER ? bool("villagers", "Auch Dorfbewohner", false) : null;
	}

	/** For the test. */
	public int shown() {
		return shown;
	}

	/** Gray for common things up to gold for the best ones. */
	private static int value(ItemStack stack) {
		String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		if (stack.is(Items.ELYTRA) || stack.is(Items.ENCHANTED_GOLDEN_APPLE) || stack.is(Items.MACE) || name.contains("netherite") || name.contains("shulker") || name.contains("spawner")) {
			return 0xFFFFB938;
		}
		if (name.contains("diamond") || stack.is(Items.TOTEM_OF_UNDYING) || stack.is(Items.END_CRYSTAL) || stack.is(Items.TRIDENT) || stack.is(Items.ENCHANTED_BOOK)) {
			return 0xFF4FE3E8;
		}
		if (name.contains("gold") || name.contains("emerald") || stack.is(Items.ENDER_PEARL) || stack.isEnchanted()) {
			return 0xFFB77BFF;
		}
		return 0xFFB9BCCB;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		shown = 0;
		nearest = null;
		double best = Double.MAX_VALUE;
		Set<Integer> counted = new HashSet<>();
		for (Entity entity : client.level.entitiesForRendering()) {
			String title = null;
			int tint = color.argb();
			ItemStack stack = entity instanceof ItemEntity item ? item.getItem() : ItemStack.EMPTY;
			switch (kind) {
				case TRADER -> title = entity instanceof WanderingTrader ? "Fahrender Händler" : villagers.on() && entity instanceof Villager villager ? villager.getVillagerData().profession().value().name().getString() : null;
				case ELYTRA -> title = entity instanceof ItemFrame frame && frame.getItem().is(Items.ELYTRA) || stack.is(Items.ELYTRA) ? "Elytra" : null;
				default -> {
					if (!stack.isEmpty()) {
						tint = value(stack);
						if (counted.contains(entity.getId())) {
							break;
						}
						int count = stack.getCount();
						if (group.on()) {
							for (ItemEntity other : client.level.getEntitiesOfClass(ItemEntity.class, entity.getBoundingBox().inflate(2.5))) {
								if (other != entity && ItemStack.isSameItem(other.getItem(), stack) && counted.add(other.getId())) {
									count += other.getItem().getCount();
								}
							}
						}
						title = onlyValuable.on() && tint == 0xFFB9BCCB ? null : stack.getHoverName().getString() + (count > 1 ? " ×" + count : "");
					}
				}
			}
			if (title == null) {
				continue;
			}
			shown++;
			Vec3 at = entity.getPosition(partialTick);
			double away = canvas.distance(at.x, at.y, at.z);
			if (away > range.get()) {
				continue;
			}
			if (away < best && (kind != Kind.LOOT || tint != 0xFFB9BCCB)) {
				best = away;
				nearest = at.add(0, entity.getBbHeight() / 2, 0);
				nearestTitle = title;
			}
			if (tell != null && tell.on() && told.add(entity.getId())) {
				Toasts.success(title, Math.round(away) + " m entfernt bei " + Math.round(at.x) + " " + Math.round(at.y) + " " + Math.round(at.z));
				SoundFx.play("hit.pling", 0.5F, 1.2F);
			}
			if (kind == Kind.LOOT) {
				canvas.glow(at.x, at.y + 0.25, at.z, 0.7F, Colors.fade(tint, 0.45F * Math.min(2, size.asFloat() / 100)));
				if (tint != 0xFFB9BCCB) {
					canvas.beam(at.x, at.y, at.z, 0.10F, 3 * size.asFloat() / 100, Colors.fade(tint, 0.7F), AnimationManager.time() * 0.4F);
				}
			} else {
				if (kind == Kind.TRADER) {
					Marks.figure(canvas, entity, at, tint, 0.9F);
				} else {
					AABB box = entity.getBoundingBox().move(at.subtract(entity.position())).inflate(0.05);
					canvas.box(box, tint, 0.14F, 0);
					Marks.corners(canvas, box, tint, 0.3F);
				}
				canvas.beam(at.x, at.y + entity.getBbHeight(), at.z, 0.18F, 24, Colors.fade(tint, 0.5F), AnimationManager.time() * 0.4F);
			}
			canvas.label(at.add(0, entity.getBbHeight() + 0.55, 0), title, Math.round(away) + " m", tint);
			if (tracers.on()) {
				canvas.tracer(at.add(0, entity.getBbHeight() / 2, 0), 1, Colors.fade(tint, 0.8F));
			}
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		told.clear();
		nearest = null;
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		if (pointer.on() && nearest != null) {
			Marks.pointer(canvas, client, width, height, nearest, nearestTitle + " " + Math.round(nearest.distanceTo(client.player.position())) + " m", color.argb(), kind == Kind.LOOT ? 1 : 0);
		}
	}
}
