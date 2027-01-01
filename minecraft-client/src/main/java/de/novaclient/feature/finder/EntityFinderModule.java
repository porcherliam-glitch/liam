package de.novaclient.feature.finder;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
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
import net.minecraft.world.phys.Vec3;

/** Marks special creatures and things. */
public final class EntityFinderModule extends Module implements WorldEffect {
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
	private int shown;

	public EntityFinderModule(Kind kind) {
		super(kind.id, kind.title, Category.FINDER, kind.description);
		this.kind = kind;
		tracers = bool("tracers", "Linien dorthin", kind != Kind.LOOT);
		onlyValuable = kind == Kind.LOOT ? bool("only_valuable", "Nur wertvolle Items", false) : null;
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
		for (Entity entity : client.level.entitiesForRendering()) {
			String title = null;
			int tint = color.argb();
			ItemStack stack = entity instanceof ItemEntity item ? item.getItem() : ItemStack.EMPTY;
			switch (kind) {
				case TRADER -> title = entity instanceof WanderingTrader ? "Fahrender Händler" : villagers.on() && entity instanceof Villager ? "Dorfbewohner" : null;
				case ELYTRA -> title = entity instanceof ItemFrame frame && frame.getItem().is(Items.ELYTRA) || stack.is(Items.ELYTRA) ? "Elytra" : null;
				default -> {
					if (!stack.isEmpty()) {
						tint = value(stack);
						title = onlyValuable.on() && tint == 0xFFB9BCCB ? null : stack.getHoverName().getString() + (stack.getCount() > 1 ? " ×" + stack.getCount() : "");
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
			if (kind == Kind.LOOT) {
				canvas.glow(at.x, at.y + 0.25, at.z, 0.7F, Colors.fade(tint, 0.45F * Math.min(2, size.asFloat() / 100)));
				if (tint != 0xFFB9BCCB) {
					canvas.beam(at.x, at.y, at.z, 0.10F, 3 * size.asFloat() / 100, Colors.fade(tint, 0.7F), AnimationManager.time() * 0.4F);
				}
			} else {
				canvas.box(entity.getBoundingBox().move(at.subtract(entity.position())).inflate(0.05), tint, 0.16F, 0.02F);
			}
			canvas.label(at.add(0, entity.getBbHeight() + 0.55, 0), title, Math.round(away) + " m", tint);
			if (tracers.on()) {
				canvas.tracer(at.add(0, entity.getBbHeight() / 2, 0), 1, Colors.fade(tint, 0.8F));
			}
		}
	}
}
