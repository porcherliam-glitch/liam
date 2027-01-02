package de.novaclient.fx;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Short-lived glowing shapes, for example after a hit. Everything lives in plain arrays, so thousands of
 * them cost almost nothing.
 */
public final class Particles {
	private static final int MAX = 4096;

	private static final Shape[] SHAPE = new Shape[MAX];
	/** Set instead of the shape for particles that are 3D models. */
	private static final Model3d[] MODEL = new Model3d[MAX];
	/** x, y, z, then the position one tick earlier, then the speed. */
	private static final double[] PLACE = new double[MAX * 9];
	/** size, rotation, spin, gravity, drag, glow, phase, light, tail, sway, twinkle, bounce. */
	private static final int LOOKS = 12;
	/** Height of the ground below a particle that bounces. */
	private static final double[] FLOOR = new double[MAX];
	private static final float[] LOOK = new float[MAX * LOOKS];
	private static final int[] AGE = new int[MAX];
	private static final int[] LIFE = new int[MAX];
	private static final int[] COLOR = new int[MAX];
	private static final int[] END_COLOR = new int[MAX];
	private static final Matrix4f PLACE_IN_WORLD = new Matrix4f();
	private static int count;

	private Particles() {
	}

	/** Describes one particle; the values can be changed between calls of {@link #add}. */
	public static final class Kind {
		private final Shape shape;
		private final Model3d model;
		private float light = 1;
		private float size = 0.1F;
		private float sizeSpread = 0.3F;
		private int life = 20;
		private float gravity;
		private float drag = 0.92F;
		private float spin;
		private float glow = 1;
		private int color = 0xFFFFFFFF;
		private int endColor = 0xFFFFFFFF;
		private float tail;
		private float sway;
		private float twinkle;
		private float bounce = -1;
		private double floor;

		public Kind(Shape shape) {
			this.shape = shape;
			this.model = null;
		}

		/** Particles that are 3D models and tumble through the air. */
		public Kind(Model3d model) {
			this.shape = null;
			this.model = model;
		}

		/** Brightness of the surroundings for models, see {@link Body#light}. */
		public Kind light(float value) {
			light = value;
			return this;
		}

		public Kind size(float value, float spread) {
			size = value;
			sizeSpread = spread;
			return this;
		}

		public Kind life(int ticks) {
			life = ticks;
			return this;
		}

		/** Blocks per tick and tick; positive falls. */
		public Kind gravity(float value) {
			gravity = value;
			return this;
		}

		public Kind drag(float value) {
			drag = value;
			return this;
		}

		public Kind spin(float value) {
			spin = value;
			return this;
		}

		public Kind glow(float value) {
			glow = value;
			return this;
		}

		public Kind color(int from, int to) {
			color = from;
			endColor = to;
			return this;
		}

		/** Light behind the particle, as long as its way in so many ticks. */
		public Kind tail(float ticks) {
			tail = ticks;
			return this;
		}

		/** Swings from side to side like a falling leaf, in blocks per tick. */
		public Kind sway(float value) {
			sway = value;
			return this;
		}

		/** Flickers like a star; 0 is steady, 1 goes out in between. */
		public Kind twinkle(float value) {
			twinkle = value;
			return this;
		}

		/** Jumps up again from the ground. @param strength share of the speed that is left */
		public Kind bounce(double ground, float strength) {
			floor = ground;
			bounce = strength;
			return this;
		}

		public void add(double x, double y, double z, double speedX, double speedY, double speedZ) {
			if (count == MAX) {
				return;
			}
			ThreadLocalRandom random = ThreadLocalRandom.current();
			int i = count++;
			int p = i * 9;
			SHAPE[i] = shape;
			PLACE[p] = PLACE[p + 3] = x;
			PLACE[p + 1] = PLACE[p + 4] = y;
			PLACE[p + 2] = PLACE[p + 5] = z;
			PLACE[p + 6] = speedX;
			PLACE[p + 7] = speedY;
			PLACE[p + 8] = speedZ;
			MODEL[i] = model;
			int l = i * LOOKS;
			LOOK[l] = size * (1 + (random.nextFloat() * 2 - 1) * sizeSpread);
			LOOK[l + 1] = spin == 0 ? 0 : random.nextFloat() * Mth.TWO_PI;
			LOOK[l + 2] = spin * (random.nextFloat() * 2 - 1);
			LOOK[l + 3] = gravity;
			LOOK[l + 4] = drag;
			LOOK[l + 5] = glow;
			LOOK[l + 6] = random.nextFloat() * 10;
			LOOK[l + 7] = light;
			LOOK[l + 8] = tail;
			LOOK[l + 9] = sway;
			LOOK[l + 10] = twinkle;
			LOOK[l + 11] = bounce;
			FLOOR[i] = floor;
			AGE[i] = 0;
			LIFE[i] = Math.max(2, Math.round(life * (0.7F + 0.6F * random.nextFloat())));
			COLOR[i] = color;
			END_COLOR[i] = endColor;
		}

		/** Sends particles in all directions. */
		public void burst(double x, double y, double z, int amount, double speed) {
			ThreadLocalRandom random = ThreadLocalRandom.current();
			for (int i = 0; i < amount; i++) {
				double height = random.nextDouble() * 2 - 1;
				double angle = random.nextDouble() * Math.PI * 2;
				double flat = Math.sqrt(1 - height * height);
				double strength = speed * (0.35 + 0.65 * random.nextDouble());
				add(x, y, z, Math.cos(angle) * flat * strength, height * strength, Math.sin(angle) * flat * strength);
			}
		}

		/** Sends particles up like water from a well. */
		public void fountain(double x, double y, double z, int amount, double speed) {
			ThreadLocalRandom random = ThreadLocalRandom.current();
			for (int i = 0; i < amount; i++) {
				double angle = random.nextDouble() * Math.PI * 2;
				double wide = speed * 0.45 * Math.sqrt(random.nextDouble());
				add(x, y, z, Math.cos(angle) * wide, speed * (0.7 + 0.6 * random.nextDouble()), Math.sin(angle) * wide);
			}
		}

		/** Sends particles outwards in one plane. @param lift speed upwards */
		public void ring(double x, double y, double z, int amount, double radius, double speed, double lift) {
			double start = ThreadLocalRandom.current().nextDouble() * Math.PI * 2;
			for (int i = 0; i < amount; i++) {
				double angle = start + i * Math.PI * 2 / amount;
				double c = Math.cos(angle);
				double d = Math.sin(angle);
				add(x + c * radius, y, z + d * radius, c * speed, lift, d * speed);
			}
		}
	}

	/** Height of the ground below a place, at most six blocks down. */
	public static double ground(double x, double y, double z) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			return y - 6;
		}
		return client.level.clip(new ClipContext(new Vec3(x, y, z), new Vec3(x, y - 6, z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, client.player)).getLocation().y;
	}

	static void tick() {
		for (int i = 0; i < count; i++) {
			if (++AGE[i] >= LIFE[i]) {
				move(--count, i);
				i--;
				continue;
			}
			int p = i * 9;
			int l = i * LOOKS;
			for (int axis = 0; axis < 3; axis++) {
				PLACE[p + 3 + axis] = PLACE[p + axis];
				PLACE[p + axis] += PLACE[p + 6 + axis];
				PLACE[p + 6 + axis] *= LOOK[l + 4];
			}
			PLACE[p + 7] -= LOOK[l + 3];
			LOOK[l + 1] += LOOK[l + 2];
			float sway = LOOK[l + 9];
			if (sway > 0) {
				float swing = AGE[i] * 0.22F + LOOK[l + 6];
				PLACE[p] += Mth.sin(swing) * sway;
				PLACE[p + 2] += Mth.cos(swing * 0.8F) * sway;
			}
			if (LOOK[l + 11] >= 0 && PLACE[p + 1] < FLOOR[i] + LOOK[l] * 0.5) {
				PLACE[p + 1] = FLOOR[i] + LOOK[l] * 0.5;
				if (PLACE[p + 7] < 0) {
					PLACE[p + 6] *= 0.72;
					PLACE[p + 7] *= -LOOK[l + 11];
					PLACE[p + 8] *= 0.72;
				}
			}
		}
	}

	private static void move(int from, int to) {
		if (from == to) {
			return;
		}
		SHAPE[to] = SHAPE[from];
		System.arraycopy(PLACE, from * 9, PLACE, to * 9, 9);
		MODEL[to] = MODEL[from];
		System.arraycopy(LOOK, from * LOOKS, LOOK, to * LOOKS, LOOKS);
		AGE[to] = AGE[from];
		LIFE[to] = LIFE[from];
		FLOOR[to] = FLOOR[from];
		COLOR[to] = COLOR[from];
		END_COLOR[to] = END_COLOR[from];
	}

	static void render(WorldCanvas canvas, float partialTick) {
		for (int i = 0; i < count; i++) {
			int p = i * 9;
			int l = i * LOOKS;
			float progress = (AGE[i] + partialTick) / LIFE[i];
			// Appears quickly, shrinks slowly.
			float size = LOOK[l] * Math.min(1, progress * 8) * (1 - progress * progress * 0.75F);
			float fade = Math.min(1, (1 - progress) * 3);
			float seen = LOOK[l + 10] == 0 ? fade : fade * (1 - LOOK[l + 10] * (0.5F + 0.5F * Mth.sin((AGE[i] + partialTick) * 0.9F + LOOK[l + 6] * 9)));
			double x = Mth.lerp(partialTick, PLACE[p + 3], PLACE[p]);
			double y = Mth.lerp(partialTick, PLACE[p + 4], PLACE[p + 1]);
			double z = Mth.lerp(partialTick, PLACE[p + 5], PLACE[p + 2]);
			if (MODEL[i] != null) {
				float seed = LOOK[l + 6];
				float turn = (AGE[i] + partialTick) * LOOK[l + 2];
				canvas.place(PLACE_IN_WORLD, x, y, z);
				if (LOOK[l + 2] == 0) {
					// Friends and hearts look at you and only sway a little.
					canvas.faceCamera(PLACE_IN_WORLD, x, z).rotateY(0.45F * Mth.sin(seed + progress * 5)).rotateZ(0.2F * Mth.cos(seed * 3 + progress * 4));
				} else {
					PLACE_IN_WORLD.rotateXYZ(seed + turn * 1.3F, seed * 2.7F + turn * 2, seed * 1.9F + turn);
				}
				// Models do not fade, they shrink away.
				canvas.draw(MODEL[i], PLACE_IN_WORLD.scale(size * fade), Colors.mix(COLOR[i], END_COLOR[i], progress), seed + progress * 2, LOOK[l + 7], false);
				continue;
			}
			int color = Colors.fade(Colors.mix(COLOR[i], END_COLOR[i], progress), seen);
			float tail = LOOK[l + 8];
			if (tail > 0) {
				double long_ = tail * Math.min(1, (AGE[i] + partialTick) / tail);
				canvas.ribbon(new Vec3(x - PLACE[p + 6] * long_, y - PLACE[p + 7] * long_, z - PLACE[p + 8] * long_), new Vec3(x, y, z), 0, size * 0.34F, Colors.fade(color, 0), Colors.fade(color, 0.75F), LOOK[l + 5]);
			}
			// The phase of butterflies, flames and bubbles moves on, everything else stands still.
			canvas.billboard(SHAPE[i], x, y, z, size, LOOK[l + 1] + LOOK[l + 2] * partialTick, color, LOOK[l + 5], 0.5F, 0, LOOK[l + 6] + (AGE[i] + partialTick) * 0.05F);
		}
	}

	public static int count() {
		return count;
	}

	static void clear() {
		count = 0;
		Arrays.fill(SHAPE, null);
	}
}
