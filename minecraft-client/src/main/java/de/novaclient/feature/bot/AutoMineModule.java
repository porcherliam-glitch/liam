package de.novaclient.feature.bot;

import java.util.Arrays;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.util.Miner;
import de.novaclient.util.Tools;
import de.novaclient.util.Walker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Digs whatever is in front of the crosshair, again and again. */
public final class AutoMineModule extends BotModule {
	private BoolSetting hold;
	private BoolSetting walk;
	private BoolSetting tool;
	private ModeSetting only;
	private TextSetting blocks;
	private NumberSetting most;
	private BoolSetting full;
	private BlockPos last;
	private BlockState lastState;
	private int mined;

	public AutoMineModule() {
		super("auto_mine", "AutoMine", "Baut immer weiter ab, was vor dir ist (gut für Generatoren), zählt mit und hört nach Wunsch auf.");
	}

	@Override
	protected void describe() {
		hold = bool("hold", "Blick festhalten", true);
		walk = bool("walk", "Dabei vorwärts laufen", false);
		tool = bool("tool", "Bestes Werkzeug nehmen", true);
		only = mode("only", "Was abbauen", "Alles", "Nur diese Blöcke", "Alles außer diesen");
		blocks = text("blocks", "Blöcke", "", "zum Beispiel cobblestone, stone");
		blocks.showIf(() -> only.index() > 0);
		most = number("most", "Aufhören nach (Blöcke, 0 = nie)", 0, 0, 5000, 50);
		full = bool("full", "Stoppen, wenn das Inventar voll ist", false);
	}

	@Override
	protected void onEnable(Minecraft client) {
		super.onEnable(client);
		last = null;
		mined = 0;
	}

	/** Read by the mouse mixin: the view stays where it was when the bot started. */
	public boolean holdsView() {
		return isEnabled() && hold.on() && Minecraft.getInstance().screen == null;
	}

	private boolean fits(BlockState state) {
		if (only.index() == 0) {
			return true;
		}
		String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
		boolean listed = Arrays.stream(blocks.get().split(",")).anyMatch(part -> name.equals(part.trim()));
		return listed == (only.index() == 1);
	}

	@Override
	protected void work(Minecraft client, LocalPlayer player) {
		if (last != null && client.level.getBlockState(last) != lastState) {
			mined++;
			last = null;
		}
		if (most.get() > 0) {
			progress(mined / most.get());
			if (mined >= most.asInt()) {
				finish(mined + " Blöcke abgebaut", true);
				return;
			}
		}
		if (full.on() && player.getInventory().getFreeSlot() < 0) {
			finish("Das Inventar ist voll, " + mined + " Blöcke abgebaut", true);
			return;
		}
		if (walk.on()) {
			Walker.forward(player, false, false);
		}
		if (!(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			status("Wartet auf einen Block");
			return;
		}
		BlockState state = client.level.getBlockState(hit.getBlockPos());
		if (state.getDestroySpeed(client.level, hit.getBlockPos()) < 0 || !fits(state)) {
			status("Dieser Block bleibt stehen");
			return;
		}
		if (tool.on()) {
			Tools.take(client, state);
		}
		Miner.dig(client, hit.getBlockPos(), hit.getDirection());
		last = hit.getBlockPos().immutable();
		lastState = state;
		status("Baut " + state.getBlock().getName().getString() + " ab (" + mined + " geschafft)");
	}

	@Override
	protected void mark(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (last != null) {
			markWork(canvas, client, last, null);
		}
	}
}
