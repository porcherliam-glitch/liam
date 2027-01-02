package de.novaclient.fx;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import de.novaclient.Modules;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Replaces items in hands by 3D models. The game tells where it would draw an item; the models are drawn
 * right after the other parts of the same step.
 */
public final class HeldItems {
	/** Items remember which model replaces them. Implemented by the mixin of the game's item state. */
	public interface Holder {
		/** @param weapon true for everything that leaves a trail */
		void nova$hold(Model3d model, boolean weapon);
	}

	private enum Stage {
		NONE, WORLD, HAND
	}

	private record Held(Model3d model, Matrix4f place, float light) {
	}

	/** Lower and upper end of the blade in front of the camera, and when it was there. */
	public record Cut(Vector3f low, Vector3f high, float time) {
	}

	private static final List<Held> HELD = new ArrayList<>();
	private static final Deque<Cut> CUTS = new ArrayDeque<>();
	/** Places of the hands in the coordinates of the hand step: main hand, other hand. */
	private static final Vector3f[] HANDS = new Vector3f[2];
	private static Stage stage = Stage.NONE;

	private HeldItems() {
	}

	static void beginWorld() {
		HELD.clear();
		stage = Stage.WORLD;
	}

	public static void beginHand() {
		HELD.clear();
		HANDS[0] = HANDS[1] = null;
		stage = Stage.HAND;
	}

	/** Called for every hand the game draws. */
	public static void onHand(Matrix4fc pose, boolean main, boolean right) {
		if (stage == Stage.HAND) {
			HANDS[main ? 0 : 1] = pose.transformPosition(new Vector3f(right ? 0.58F : -0.58F, -0.48F, -0.74F));
		}
	}

	/** Place of a hand in this frame, or null. */
	public static Vector3f hand(boolean main) {
		return HANDS[main ? 0 : 1];
	}

	/** Our own way to hold a model in first person: the whole weapon is in the picture and leans away from you. */
	private static Matrix4f showcase(Model3d model, boolean left, float size) {
		float side = left ? -1 : 1;
		// The blade of the scythe points forwards, not out of the picture.
		float turn = model == Model3d.SCYTHE ? 142 : -38;
		return new Matrix4f().translate(side * 0.06F, -0.04F, -0.14F)
				.rotateZ((float) Math.toRadians(side * 3))
				.rotateX((float) Math.toRadians(-22))
				.rotateY((float) Math.toRadians(side * turn))
				.scale(0.80F * size);
	}

	/** Where the game puts a sword in the given hand, for a model that stands upright on its grip. */
	private static Matrix4f pose(ItemDisplayContext context, float size) {
		boolean first = context.firstPerson();
		boolean left = context.leftHand();
		Matrix4f matrix = new Matrix4f();
		if (first) {
			matrix.translate((left ? -1.13F : 1.13F) / 16, 3.2F / 16, 1.13F / 16);
		} else {
			matrix.translate(0, 4F / 16, 0.5F / 16);
		}
		matrix.rotate(new Quaternionf().rotationXYZ(0, (float) -Math.PI / 2, (float) Math.toRadians(first ? 25 : 55)));
		float scale = first ? 0.68F : 0.85F;
		// From the lower left corner of the picture of the item to the upper right one
		return matrix.scale(scale).translate(-0.5F, -0.5F, -0.5F).translate(0.09F, 0.09F, 0.5F).rotateZ((float) -Math.PI / 4).scale(size);
	}

	/** Called when the game draws an item. Returns true if it must not do so itself. */
	public static boolean onDraw(Model3d model, boolean weapon, ItemDisplayContext context, Matrix4fc pose, int light) {
		if (stage == Stage.NONE || !isHand(context)) {
			return false;
		}
		float size = Modules.SWORDS.size();
		if (stage == Stage.HAND && weapon && !context.leftHand()) {
			recordCut(pose, model != null ? showcase(model, false, size) : pose(context, 1));
		}
		if (model == null) {
			return false;
		}
		Minecraft client = Minecraft.getInstance();
		float sky = Math.max(0, LightTexture.sky(light) - (client.level == null ? 0 : client.level.getSkyDarken())) / 15F;
		float brightness = 0.25F + 0.75F * Math.max(sky, LightTexture.block(light) / 15F);
		HELD.add(new Held(model, new Matrix4f(pose).mul(stage == Stage.HAND ? showcase(model, context.leftHand(), size) : pose(context, size)), brightness));
		return true;
	}

	public static boolean isHand(ItemDisplayContext context) {
		return context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
				|| context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
	}

	private static void recordCut(Matrix4fc pose, Matrix4fc held) {
		if (!Modules.WEAPON_TRAIL.isEnabled()) {
			return;
		}
		// In front of the camera instead of in the world, so that turning the head does not bend the trail
		Matrix4f full = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose).mul(held);
		float now = AnimationManager.time();
		if (Minecraft.getInstance().player.getAttackAnim(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)) > 0) {
			CUTS.addFirst(new Cut(full.transformPosition(new Vector3f(0, 0.55F, 0)), full.transformPosition(new Vector3f(0, 1.42F, 0)), now));
		}
		float keep = Modules.WEAPON_TRAIL.seconds();
		for (Iterator<Cut> last = CUTS.descendingIterator(); last.hasNext() && now - last.next().time() > keep;) {
			last.remove();
		}
	}

	static Deque<Cut> cuts() {
		return CUTS;
	}

	/** Hands the collected models over to the canvas. */
	static void draw(WorldCanvas canvas) {
		float time = AnimationManager.time();
		for (Held held : HELD) {
			canvas.drawHeld(held.model, held.place, Modules.SWORDS.color(), time, held.light);
			Modules.SWORDS.drawBlade(canvas, held.place);
		}
		HELD.clear();
	}

	static void end() {
		stage = Stage.NONE;
	}
}
