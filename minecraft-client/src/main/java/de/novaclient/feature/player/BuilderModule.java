package de.novaclient.feature.player;

import java.util.Map;

import de.novaclient.Modules;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Blueprint;
import de.novaclient.util.Walker;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Builds the recorded building or simple shapes, with a preview of what is missing. */
public final class BuilderModule extends Module implements WorldEffect {
	private final boolean printer;
	private final ModeSetting shape;
	private final NumberSetting size;
	private final NumberSetting height;
	private final NumberSetting perTick = number("per_tick", "Blöcke pro Tick", 1, 1, 6, 1);
	private final BoolSetting walk = bool("walk", "Selbst hinlaufen", false);
	private final ThemedColor color = themedColor();
	private final Blueprint plan = new Blueprint();
	private BlockPos start;
	private boolean planned;
	private String told;

	/** @param printer builds what the recorder has seen */
	public BuilderModule(boolean printer) {
		super(printer ? "printer" : "auto_builder", printer ? "Printer" : "Auto Builder", printer ? Category.PLAYER : Category.BOTS,
				printer ? "Baut die letzte Aufnahme vom Build Recorder dort nach, wo du hinschaust." : "Baut Plattform, Wand, Turm, Ring oder Kuppel von selbst.");
		this.printer = printer;
		shape = printer ? null : mode("shape", "Form", "Plattform", "Wand", "Turm", "Ring", "Kuppel", "Treppe");
		size = printer ? null : number("size", "Breite", 5, 1, 21, 1);
		height = printer ? null : number("height", "Höhe", 4, 1, 20, 1);
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		planned = false;
		told = null;
	}

	@Override
	protected void onDisable(Minecraft client) {
		plan.clear();
	}

	/** For the test. */
	public int open() {
		return plan.size();
	}

	private void draw(Minecraft client) {
		plan.clear();
		BlockPos feet = client.player.blockPosition();
		Direction ahead = client.player.getDirection();
		Direction side = ahead.getClockWise();
		start = client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos().relative(hit.getDirection()) : feet.relative(ahead, 2);
		if (printer) {
			for (Map.Entry<BlockPos, BlockState> entry : Modules.BUILD_RECORDER.recorded().entrySet()) {
				plan.add(start.offset(entry.getKey()), entry.getValue().getBlock().asItem());
			}
			return;
		}
		int width = size.asInt();
		int up = height.asInt();
		int half = width / 2;
		switch (shape.index()) {
			case 0 -> {
				for (int a = -half; a < width - half; a++) {
					for (int b = -half; b < width - half; b++) {
						plan.add(feet.below().offset(a, 0, b), null);
					}
				}
			}
			case 1 -> {
				for (int y = 0; y < up; y++) {
					for (int a = -half; a < width - half; a++) {
						plan.add(feet.relative(ahead, 2).relative(side, a).above(y), null);
					}
				}
			}
			case 2 -> {
				for (int y = 0; y < up; y++) {
					plan.add(feet.relative(ahead, 2).above(y), null);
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
								plan.add(feet.offset(a, y, b), null);
							}
						}
					}
				}
			}
			default -> {
				for (int step = 0; step < up; step++) {
					plan.add(feet.relative(ahead, 2 + step).above(step), null);
				}
			}
		}
	}

	@Override
	public void onTick(Minecraft client) {
		if (!planned) {
			planned = true;
			draw(client);
			if (plan.size() == 0) {
				Toasts.error(name(), "Zuerst mit dem Build Recorder etwas aufnehmen");
				setEnabled(false);
				return;
			}
		}
		if (client.screen != null) {
			return;
		}
		if (plan.build(client, perTick.asInt())) {
			Toasts.success(name(), "Fertig gebaut");
			setEnabled(false);
			return;
		}
		if (plan.missing() != null && !plan.missing().equals(told)) {
			told = plan.missing();
			Toasts.error(name(), "Es fehlt: " + told);
		}
		BlockPos far = walk.on() ? plan.outOfReach(client) : null;
		if (far != null) {
			Walker.towards(client, Vec3.atBottomCenterOf(far), 2.5, false);
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		plan.render(canvas, color.argb());
	}
}
