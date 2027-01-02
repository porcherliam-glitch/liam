package de.novaclient.feature.combat;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import de.novaclient.util.Work;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Puts cobwebs or a cage of obsidian around an opponent. */
public final class AutoTrapModule extends TargetingModule implements WorldEffect {
	private final boolean webs;
	private final ModeSetting style;
	private final NumberSetting range = number("range", "Reichweite", 4, 2, 5, 0.5);
	private final NumberSetting perTick = number("per_tick", "Blöcke pro Tick", 2, 1, 8, 1);
	private final NumberSetting delay = number("delay", "Pause danach (Ticks)", 1, 0, 10, 1);
	private final NumberSetting predict = number("predict", "Bewegung vorausberechnen (Ticks)", 2, 0, 8, 0.5);
	private final BoolSetting once = bool("once", "Ausschalten, wenn er gefangen ist", false);
	private final BoolSetting show = bool("show", "Geplante Blöcke zeigen", true);
	private final ThemedColor color = themedColor();
	private final List<BlockPos> planned = new ArrayList<>();
	private LivingEntity caught;
	private int wait;

	/** @param webs cobwebs instead of a cage */
	public AutoTrapModule(boolean webs) {
		super(webs ? "auto_web" : "auto_trap", webs ? "AutoWeb" : "AutoTrap", Category.COMBAT,
				webs ? "Setzt Gegner in Spinnweben." : "Baut einen Käfig aus Obsidian um Gegner.");
		this.webs = webs;
		style = webs ? mode("style", "Wo", "Füße", "Füße und Kopf") : mode("style", "Käfig", "Ganz einmauern", "Nur unten herum", "Nur oben herum");
	}

	@Override
	protected void onDisable(Minecraft client) {
		super.onDisable(client);
		planned.clear();
		caught = null;
	}

	/** Everything that still has to be placed, in the order in which each block finds something to hold on to. */
	private List<BlockPos> places(Minecraft client, LivingEntity target) {
		Vec3 way = Targets.movement(target).scale(predict.get());
		AABB box = target.getBoundingBox().move(way.x, 0, way.z).deflate(0.06, 0, 0.06);
		int y = Mth.floor(target.getY() + 0.1);
		// Whoever stands on an edge fills up to four columns.
		List<BlockPos> columns = new ArrayList<>();
		for (int x = Mth.floor(box.minX); x <= Mth.floor(box.maxX); x++) {
			for (int z = Mth.floor(box.minZ); z <= Mth.floor(box.maxZ); z++) {
				columns.add(new BlockPos(x, y, z));
			}
		}
		List<BlockPos> places = new ArrayList<>();
		if (webs) {
			places.addAll(columns);
			if (style.index() == 1) {
				columns.forEach(pos -> places.add(pos.above()));
			}
		} else {
			for (int up = style.index() == 2 ? 1 : 0; up <= (style.index() == 1 ? 0 : 1); up++) {
				for (BlockPos pos : columns) {
					for (Direction direction : Direction.Plane.HORIZONTAL) {
						BlockPos side = pos.relative(direction);
						if (!columns.contains(side) && !places.contains(side.above(up))) {
							places.add(side.above(up));
						}
					}
				}
			}
			if (style.index() != 1) {
				for (BlockPos pos : columns) {
					BlockPos roof = pos.above(2);
					if (Work.support(client, roof) == null) {
						// The roof needs a neighbor at its own height first.
						Direction.Plane.HORIZONTAL.stream().map(roof::relative).filter(side -> !columns.contains(side.below(2))).findFirst().ifPresent(places::add);
					}
					places.add(roof);
				}
			}
		}
		places.removeIf(pos -> !client.level.getBlockState(pos).canBeReplaced() || webs && client.level.getBlockState(pos).is(Blocks.COBWEB));
		return places;
	}

	@Override
	public void onTick(Minecraft client) {
		planned.clear();
		if (--wait > 0 || client.screen != null) {
			return;
		}
		// Behind the walls nobody can be seen any more, but the roof is still missing.
		boolean inside = caught != null && caught.isAlive() && Targets.reachDistance(client.player, caught) <= range.get();
		LivingEntity target = inside ? caught : pick(client, range.get(), false);
		caught = target;
		int slot = Hotbar.find(client, stack -> webs ? stack.is(Items.COBWEB) : stack.is(Items.OBSIDIAN) || stack.is(Items.CRYING_OBSIDIAN) || stack.is(Items.NETHERITE_BLOCK));
		if (target == null || slot < 0) {
			return;
		}
		planned.addAll(places(client, target));
		if (planned.isEmpty()) {
			if (once.on()) {
				Toasts.success(name(), target.getName().getString() + " sitzt fest");
				setEnabled(false);
			}
			return;
		}
		int placed = 0;
		for (BlockPos pos : planned) {
			if (placed < perTick.asInt() && Hotbar.place(client, pos, slot)) {
				placed++;
			}
		}
		if (placed > 0) {
			wait = delay.asInt() + 1;
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (show.on()) {
			for (BlockPos pos : planned) {
				canvas.box(new AABB(pos).inflate(0.003), color.argb(), 0.10F, 0.016F);
			}
		}
	}
}
