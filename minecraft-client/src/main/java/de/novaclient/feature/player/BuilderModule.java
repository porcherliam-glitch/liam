package de.novaclient.feature.player;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import de.novaclient.Modules;
import de.novaclient.feature.bot.BotModule;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.util.Blueprint;
import de.novaclient.util.Work;
import de.novaclient.util.path.Goal;
import de.novaclient.util.path.Navigator;
import de.novaclient.util.path.PathFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Builds the recorded building or simple shapes, with a preview of what is missing. Walks by itself. */
public final class BuilderModule extends BotModule {
	private static final String[] HEART = {".XX.XX.", "XXXXXXX", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X..."};
	private static boolean creating;

	private final boolean printer;
	private ModeSetting shape;
	private NumberSetting size;
	private NumberSetting length;
	private NumberSetting height;
	private BoolSetting hollow;
	private TextSetting material;
	private ModeSetting turn;
	private BoolSetting mirror;
	private BoolSetting effect;
	private NumberSetting delay;
	private BoolSetting walk;
	private final Blueprint plan = new Blueprint();
	private final Set<BlockPos> given = new HashSet<>();
	private boolean planned;
	private int total;
	private int wait;
	private int lost;
	private boolean steps;

	/** @param printer builds what the recorder has seen */
	public BuilderModule(boolean printer) {
		super(remember(printer) ? "printer" : "auto_builder", printer ? "Printer" : "Auto Builder", printer ? Category.PLAYER : Category.BOTS,
				printer ? "Baut die letzte Aufnahme vom Build Recorder dort nach, wo du hinschaust." : "Baut zwölf Formen von selbst: Plattform, Wand, Haus, Turm, Ring, Kuppel, Kugel, Pyramide, Treppe, Brücke, runder Turm und Herz.");
		this.printer = printer;
	}

	private static boolean remember(boolean printer) {
		creating = printer;
		return printer;
	}

	@Override
	protected void describe() {
		if (creating) {
			turn = mode("turn", "Drehen", "Wie aufgenommen", "90 Grad", "180 Grad", "270 Grad");
			mirror = bool("mirror", "Spiegelverkehrt bauen", false);
		} else {
			shape = mode("shape", "Form", "Plattform", "Wand", "Turm", "Ring", "Kuppel", "Treppe", "Haus", "Brücke", "Pyramide", "Kugel", "Runder Turm", "Herz");
			size = number("size", "Breite", 5, 1, 31, 1);
			length = number("length", "Länge", 5, 1, 64, 1);
			length.showIf(() -> shape.index() == 0 || shape.index() == 6 || shape.index() == 7);
			height = number("height", "Höhe", 4, 1, 32, 1);
			height.showIf(() -> shape.index() == 1 || shape.index() == 2 || shape.index() == 5 || shape.index() == 6 || shape.index() == 10);
			hollow = bool("hollow", "Nur der Rand", false);
			hollow.showIf(() -> shape.index() < 2 || shape.index() == 8);
			material = text("material", "Block", "", "leer = irgendein Block, sonst zum Beispiel stone_bricks");
		}
		delay = number("delay", "Pause zwischen Blöcken (Ticks)", 1, 0, 20, 1);
		walk = bool("walk", "Selbst hinlaufen", true);
		effect = bool("effect", "Jeder neue Block leuchtet kurz", true);
	}

	@Override
	protected void onEnable(Minecraft client) {
		super.onEnable(client);
		planned = false;
		given.clear();
		lost = 0;
		steps = false;
		wait = 0;
	}

	@Override
	protected void onDisable(Minecraft client) {
		super.onDisable(client);
		plan.clear();
	}

	@Override
	protected boolean mayReturn() {
		return true;
	}

	/** For the test. */
	public int open() {
		return plan.size();
	}

	private Item item() {
		return material == null || material.get().isBlank() ? null : BuiltInRegistries.ITEM.getOptional(Identifier.tryParse(material.get().trim().toLowerCase(Locale.ROOT))).orElse(null);
	}

	private void draw(Minecraft client) {
		plan.clear();
		BlockPos feet = client.player.blockPosition();
		Direction ahead = client.player.getDirection();
		Direction side = ahead.getClockWise();
		if (printer) {
			BlockPos start = client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos().relative(hit.getDirection()) : feet.relative(ahead, 2);
			for (Map.Entry<BlockPos, BlockState> entry : Modules.BUILD_RECORDER.recorded().entrySet()) {
				BlockPos pos = entry.getKey();
				if (mirror.on()) {
					pos = new BlockPos(-pos.getX(), pos.getY(), pos.getZ());
				}
				for (int i = 0; i < turn.index(); i++) {
					pos = new BlockPos(-pos.getZ(), pos.getY(), pos.getX());
				}
				plan.add(start.offset(pos), entry.getValue().getBlock().asItem());
			}
			return;
		}
		Item item = item();
		int width = size.asInt();
		int deep = length.asInt();
		int up = height.asInt();
		int half = width / 2;
		switch (shape.index()) {
			case 0 -> {
				for (int a = 0; a < width; a++) {
					for (int b = 0; b < deep; b++) {
						if (!hollow.on() || a == 0 || b == 0 || a == width - 1 || b == deep - 1) {
							plan.add(feet.below().relative(side, a - half).relative(ahead, b - deep / 2), item);
						}
					}
				}
			}
			case 1 -> {
				for (int y = 0; y < up; y++) {
					for (int a = 0; a < width; a++) {
						if (!hollow.on() || a == 0 || a == width - 1 || y == 0 || y == up - 1) {
							plan.add(feet.relative(ahead, 2).relative(side, a - half).above(y), item);
						}
					}
				}
			}
			case 2 -> {
				for (int y = 0; y < up; y++) {
					plan.add(feet.relative(ahead, 2).above(y), item);
				}
			}
			case 3, 4 -> {
				double radius = Math.max(1.5, width / 2.0);
				int reach = (int) Math.ceil(radius);
				for (int y = 0; y <= (shape.index() == 3 ? 0 : reach); y++) {
					for (int a = -reach; a <= reach; a++) {
						for (int b = -reach; b <= reach; b++) {
							double away = Math.sqrt(a * a + b * b + y * y);
							if (away <= radius + 0.25 && away > radius - 0.85) {
								plan.add(feet.offset(a, y, b), item);
							}
						}
					}
				}
			}
			case 5 -> {
				for (int step = 0; step < up; step++) {
					for (int a = 0; a < width; a++) {
						plan.add(feet.relative(ahead, 2 + step).relative(side, a - half).above(step), item);
					}
				}
			}
			case 6 -> {
				BlockPos corner = feet.relative(ahead, 2).relative(side, -half);
				for (int y = 0; y <= up; y++) {
					for (int a = 0; a < width; a++) {
						for (int b = 0; b < deep; b++) {
							boolean wall = a == 0 || b == 0 || a == width - 1 || b == deep - 1;
							boolean door = b == 0 && a == half && y < 2;
							boolean window = y == 2 && wall && (a + b) % 3 == 1 && width > 3;
							if (y == up || wall && !door && !window) {
								plan.add(corner.relative(side, a).relative(ahead, b).above(y), item);
							}
						}
					}
				}
			}
			case 8 -> {
				BlockPos middle = feet.relative(ahead, 2 + half);
				for (int y = 0; y <= half; y++) {
					int reach = half - y;
					for (int a = -reach; a <= reach; a++) {
						for (int b = -reach; b <= reach; b++) {
							if (!hollow.on() || Math.abs(a) == reach || Math.abs(b) == reach) {
								plan.add(middle.relative(side, a).relative(ahead, b).above(y), item);
							}
						}
					}
				}
			}
			case 9 -> {
				double radius = Math.max(1.5, width / 2.0);
				int reach = (int) Math.ceil(radius);
				BlockPos middle = feet.relative(ahead, 2 + reach).above(reach);
				for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-reach, -reach, -reach), new BlockPos(reach, reach, reach))) {
					double away = Math.sqrt(pos.distSqr(BlockPos.ZERO));
					if (away <= radius + 0.25 && away > radius - 0.85) {
						plan.add(middle.offset(pos), item);
					}
				}
			}
			case 10 -> {
				double radius = Math.max(1.5, width / 2.0);
				int reach = (int) Math.ceil(radius);
				BlockPos middle = feet.relative(ahead, 2 + reach);
				for (int y = 0; y < up; y++) {
					for (int a = -reach; a <= reach; a++) {
						for (int b = -reach; b <= reach; b++) {
							double away = Math.sqrt(a * a + b * b);
							boolean door = y < 2 && a == 0 && b < 0;
							if (away <= radius + 0.25 && away > radius - 0.85 && !door) {
								plan.add(middle.relative(side, a).relative(ahead, b).above(y), item);
							}
						}
					}
				}
			}
			case 11 -> {
				for (int y = 0; y < width; y++) {
					for (int a = 0; a < width; a++) {
						if (HEART[Math.min(6, (width - 1 - y) * 7 / width)].charAt(Math.min(6, a * 7 / width)) == 'X') {
							plan.add(feet.relative(ahead, 2).relative(side, a - half).above(y), item);
						}
					}
				}
			}
			default -> {
				for (int b = 1; b <= deep; b++) {
					for (int a = 0; a < width; a++) {
						plan.add(feet.below().relative(ahead, b).relative(side, a - half), item);
					}
				}
			}
		}
	}

	@Override
	protected void work(Minecraft client, LocalPlayer player) {
		if (!planned) {
			planned = true;
			if (material != null && !material.get().isBlank() && item() == null) {
				finish("Den Block „" + material.get() + "“ gibt es nicht", false);
				return;
			}
			draw(client);
			plan.tidy(client);
			total = plan.size();
			if (total == 0) {
				finish(printer ? "Zuerst mit dem Build Recorder etwas aufnehmen" : "Hier steht schon alles", false);
				return;
			}
		}
		plan.tidy(client);
		if (plan.size() == 0) {
			finish(lost == 0 ? "Fertig gebaut" : "Fertig, " + lost + " Blöcke waren nicht erreichbar", lost == 0);
			return;
		}
		progress(1 - plan.size() / (double) Math.max(1, total));
		status("Baut, noch " + plan.size() + " von " + total + " Blöcken (" + Math.round(progress() * 100) + " %)");
		if (--wait > 0) {
			return;
		}
		BlockPos next = plan.next(client);
		if (next != null) {
			int slot = plan.slotFor(client, next);
			if (slot < 0) {
				status("Es fehlt: " + plan.missing());
				return;
			}
			navigator.stop();
			Work.Result result = Work.place(client, next, slot, turnSpeed());
			if (result == Work.Result.DONE) {
				wait = delay.asInt() + 1;
				if (effect.on()) {
					new Particles.Kind(Shape.SPARK).size(0.07F, 0.5F).life(16).gravity(0.004F).drag(0.88F).color(0xFFFFFFFF, argb()).burst(next.getX() + 0.5, next.getY() + 0.5, next.getZ() + 0.5, 7, 0.12);
				}
				// A new block is something to hold on to for others.
				given.clear();
				steps = false;
			} else if (result == Work.Result.IMPOSSIBLE) {
				plan.remove(next);
				lost++;
			}
			return;
		}
		if (!walk.on()) {
			status("Komm näher heran, noch " + plan.size() + " Blöcke");
			return;
		}
		BlockPos far = plan.nearest(client, given);
		if (far == null) {
			if (!steps) {
				// Once again, now with steps and bridges of its own
				steps = true;
				given.clear();
			} else {
				lost += plan.size();
				plan.clear();
			}
			return;
		}
		if (player.getBoundingBox().intersects(new AABB(far))) {
			navigator.rules(PathFinder.Rules.WALK);
			navigator.go(client, Goal.away(far, 2));
			return;
		}
		navigator.rules(new PathFinder.Rules(false, steps, true, 3));
		Navigator.State state = navigator.go(client, Goal.build(far));
		if (state == Navigator.State.UNREACHABLE || state == Navigator.State.ARRIVED) {
			given.add(far);
			navigator.stop();
		}
	}

	@Override
	protected void mark(WorldCanvas canvas, Minecraft client, float partialTick) {
		plan.render(canvas, argb());
	}
}
