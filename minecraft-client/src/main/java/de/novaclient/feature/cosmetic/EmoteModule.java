package de.novaclient.feature.cosmetic;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Particles;
import de.novaclient.fx.Sparkle;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.emote.EmoteWheelScreen;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Movements of your figure. Only you see them. */
public final class EmoteModule extends Module {
	/** Names and pictures of all emotes, in the order of the wheel. */
	public static final String[][] ALL = {{"Winken", "hand"}, {"Tanzen", "music"}, {"Dab", "zap"}, {"T-Pose", "move-horizontal"}, {"Klatschen", "sparkles"}, {"Jubeln", "party-popper"}, {"Roboter", "bot"},
			{"Meditieren", "flower"}, {"Floss", "activity"}, {"Salto", "rotate-ccw"}, {"Verbeugen", "arrow-down"}, {"Salutieren", "shield"}, {"Herz zeigen", "heart"}, {"Facepalm", "eye-off"},
			{"Liegestütze", "dumbbell"}, {"Hampelmann", "star"}, {"Luftgitarre", "guitar"}, {"Breakdance", "refresh-cw"}, {"Sitzen", "armchair"}, {"Weinen", "droplet"}};
	private final boolean idle;
	private final BoolSetting wheel;
	private final BoolSetting sparkle;
	private boolean choosing;
	private final ModeSetting emote;
	private final NumberSetting after;
	private final BoolSetting camera;
	private float start;
	private Vec3 place;
	private int still;
	private CameraType before;

	/** @param idle plays by itself when you stand still */
	public EmoteModule(boolean idle) {
		super(idle ? "idle_emote" : "emotes", idle ? "Idle Emote" : "Emotes", Category.COSMETICS,
				idle ? "Deine Figur streckt sich, setzt sich hin, macht Liegestütze oder tanzt, wenn du stehen bleibst." : "20 Emotes mit Auswahlrad: Tanzen, Floss, Salto, Breakdance, Herz, Luftgitarre und mehr. Laufen beendet das Emote.");
		this.idle = idle;
		emote = idle ? mode("emote", "Was", "Umschauen", "Strecken", "Ungeduldig", "Tanzen", "Hinsetzen", "Liegestütze machen", "Wechselt ab") : mode("emote", "Emote", Arrays.stream(ALL).map(one -> one[0]).toArray(String[]::new));
		wheel = idle ? null : bool("wheel", "Taste öffnet das Auswahlrad", true);
		sparkle = bool("sparkle", "Noten, Herzen und Funken dazu", true);
		after = idle ? number("after", "Nach ... Sekunden", 5, 1, 60, 1) : null;
		camera = idle ? null : bool("camera", "Kamera von vorne", true);
	}

	@Override
	public boolean remembersState() {
		return idle;
	}

	@Override
	protected void onEnable(Minecraft client) {
		start = AnimationManager.time();
		place = null;
		still = 0;
		if (idle || client.options == null) {
			return;
		}
		if (wheel.on() && client.screen == null && client.player != null) {
			choosing = true;
			client.setScreen(new EmoteWheelScreen(this));
		} else {
			lookAtMe(client);
		}
	}

	private void lookAtMe(Minecraft client) {
		if (camera.on() && before == null) {
			before = client.options.getCameraType();
			client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		}
	}

	/** Called by the wheel. */
	public void play(String name) {
		choosing = false;
		emote.set(name);
		start = AnimationManager.time();
		place = null;
		lookAtMe(Minecraft.getInstance());
	}

	/** The wheel was closed without a choice. */
	public void cancel() {
		if (choosing) {
			choosing = false;
			setEnabled(false);
		}
	}

	public boolean isChoosing() {
		return choosing;
	}

	public String current() {
		return emote.get();
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (before != null) {
			client.options.setCameraType(before);
			before = null;
		}
	}

	@Override
	public void onTick(Minecraft client) {
		if (choosing) {
			return;
		}
		Vec3 now = client.player.position();
		boolean moved = place != null && place.distanceToSqr(now) > 1.0E-3 || client.player.swinging || client.player.isUsingItem();
		place = now;
		if (!idle && moved) {
			setEnabled(false);
			return;
		}
		still = moved ? 0 : still + 1;
		if (sparkle.on() && !client.options.getCameraType().isFirstPerson() && (!idle || still > after.asInt() * 20)) {
			decorate(client);
		}
		if (idle && still == after.asInt() * 20) {
			start = AnimationManager.time();
		}
	}

	/** Called after the game has posed the model. */
	public void pose(PlayerModel model) {
		if (!isEnabled() || choosing || idle && still < after.asInt() * 20) {
			return;
		}
		float time = AnimationManager.time() - start;
		float in = Math.min(1, time * 4);
		String name = emote.get();
		if (name.equals("Wechselt ab")) {
			String[] turns = {"Umschauen", "Strecken", "Ungeduldig", "Hinsetzen", "Tanzen"};
			name = turns[(int) (time / 9) % turns.length];
			in = Math.min(1, time % 9 * 2);
		}
		switch (name) {
			case "Winken" -> {
				turn(model.rightArm, in, -2.75F, 0, 0.35F + 0.38F * Mth.sin(time * 9));
				turn(model.head, in, 0, 0.1F, 0.10F);
			}
			case "Tanzen" -> {
				float beat = time * 8;
				turn(model.rightArm, in, -1.5F + 0.9F * Mth.sin(beat), 0, 0.35F);
				turn(model.leftArm, in, -1.5F - 0.9F * Mth.sin(beat), 0, -0.35F);
				turn(model.rightLeg, in, 0.35F * Mth.sin(beat), 0, 0.10F);
				turn(model.leftLeg, in, -0.35F * Mth.sin(beat), 0, -0.10F);
				turn(model.head, in, 0.15F * Mth.sin(beat * 2), 0.30F * Mth.sin(beat * 0.5F), 0);
				turn(model.body, in, 0, 0.18F * Mth.sin(beat * 0.5F), 0);
				model.root().y -= Math.abs(Mth.sin(beat)) * 1.6F * in;
				model.root().yRot += Mth.sin(beat * 0.25F) * 0.5F * in;
			}
			case "Dab" -> {
				turn(model.rightArm, in, -1.75F, -0.75F, 0);
				turn(model.leftArm, in, -0.25F, 0.2F, -1.95F);
				turn(model.head, in, 0.55F, 0.55F, 0.1F);
			}
			case "T-Pose" -> {
				turn(model.rightArm, in, 0, 0, 1.57F);
				turn(model.leftArm, in, 0, 0, -1.57F);
				turn(model.head, in, 0, 0, 0);
			}
			case "Klatschen" -> {
				float clap = 0.25F + 0.30F * Math.abs(Mth.sin(time * 9));
				turn(model.rightArm, in, -1.35F, -clap, 0);
				turn(model.leftArm, in, -1.35F, clap, 0);
			}
			case "Jubeln" -> {
				turn(model.rightArm, in, -2.9F, 0, 0.25F + 0.15F * Mth.sin(time * 12));
				turn(model.leftArm, in, -2.9F, 0, -0.25F - 0.15F * Mth.sin(time * 12));
				turn(model.head, in, -0.3F, 0, 0);
				model.root().y -= Math.max(0, Mth.sin(time * 7)) * 3 * in;
			}
			case "Roboter" -> {
				// Stops between the movements
				float step = (float) Math.floor(time * 3);
				turn(model.rightArm, in, step % 2 == 0 ? -1.57F : 0, 0, 0.1F);
				turn(model.leftArm, in, step % 2 == 0 ? 0 : -1.57F, 0, -0.1F);
				turn(model.head, in, 0, (step % 4 - 1.5F) * 0.5F, 0);
				model.root().yRot += (step % 4 < 2 ? 0.25F : -0.25F) * in;
			}
			case "Meditieren" -> {
				turn(model.rightArm, in, -0.75F, -0.15F, 0.35F);
				turn(model.leftArm, in, -0.75F, 0.15F, -0.35F);
				turn(model.rightLeg, in, -1.45F, 0.45F, 0.1F);
				turn(model.leftLeg, in, -1.45F, -0.45F, -0.1F);
				turn(model.head, in, 0.15F, 0, 0);
				model.root().y += (4 - 2.5F * Mth.sin(time * 1.4F)) * in;
				model.root().yRot += time * 0.5F;
			}
			case "Floss" -> {
				float swing = Mth.sin(time * 9);
				float front = Mth.sin(time * 4.5F) > 0 ? 1 : -1;
				turn(model.rightArm, in, 0.45F * front, 0, 0.15F + 0.85F * swing);
				turn(model.leftArm, in, 0.45F * front, 0, -0.15F + 0.85F * swing);
				turn(model.rightLeg, in, 0, 0, 0.10F - 0.16F * swing);
				turn(model.leftLeg, in, 0, 0, -0.10F - 0.16F * swing);
				turn(model.head, in, 0, 0.15F * swing, 0);
				model.root().x -= 1.6F * swing * in;
				model.root().zRot += 0.07F * swing * in;
			}
			case "Salto" -> {
				// A short run-up, the jump and a soft landing, again and again
				float round = time % 1.9F;
				float fly = Mth.clamp((round - 0.35F) / 0.75F, 0, 1);
				float ease = fly * fly * (3 - 2 * fly);
				float crouch = round < 0.35F ? Mth.sin(round / 0.35F * Mth.PI) : round > 1.1F ? Mth.sin(Mth.clamp((round - 1.1F) / 0.35F, 0, 1) * Mth.PI) : 0;
				float angle = -Mth.TWO_PI * ease;
				float high = Mth.sin(fly * Mth.PI) * 17;
				model.root().xRot += angle * in;
				model.root().y += (12 - 12 * Mth.cos(angle) - high + 3 * crouch) * in;
				model.root().z += -12 * Mth.sin(angle) * in;
				float tuck = Mth.sin(fly * Mth.PI);
				turn(model.rightLeg, in, -1.5F * tuck - 0.5F * crouch, 0, 0.05F);
				turn(model.leftLeg, in, -1.5F * tuck - 0.5F * crouch, 0, -0.05F);
				turn(model.rightArm, in, -2.6F * (1 - tuck) * (fly > 0 && fly < 1 ? 1 : 0.3F) - 1.0F * tuck, 0, 0.2F);
				turn(model.leftArm, in, -2.6F * (1 - tuck) * (fly > 0 && fly < 1 ? 1 : 0.3F) - 1.0F * tuck, 0, -0.2F);
			}
			case "Verbeugen" -> {
				float round = time % 3.4F;
				float bow = 1.05F * Mth.clamp(Math.min(round * 1.8F, (2.6F - round) * 1.8F), 0, 1);
				hips(model, bow * in);
				turn(model.rightArm, in, -0.5F * bow, -0.9F * bow, 0.1F);
				turn(model.leftArm, in, 0.6F * bow, 0, -0.35F * bow);
				turn(model.head, in, 0.25F * bow, 0, 0);
			}
			case "Salutieren" -> {
				turn(model.rightArm, in, -2.25F, -0.55F, 0.15F);
				turn(model.leftArm, in, 0, 0, -0.04F);
				turn(model.head, in, -0.08F, 0, 0);
				turn(model.rightLeg, in, 0, 0, 0.02F);
				turn(model.leftLeg, in, 0, 0, -0.02F);
			}
			case "Herz zeigen" -> {
				float beat = 0.05F * Mth.sin(time * 6);
				turn(model.rightArm, in, -2.95F, 0, -0.42F - beat);
				turn(model.leftArm, in, -2.95F, 0, 0.42F + beat);
				turn(model.head, in, -0.1F, 0, 0.14F * Mth.sin(time * 3));
				model.root().y -= Math.max(0, beat) * 12 * in;
			}
			case "Facepalm" -> {
				turn(model.rightArm, in, -2.05F + 0.05F * Mth.sin(time * 2), -0.62F, 0);
				turn(model.leftArm, in, -0.55F, 0.75F, 0);
				turn(model.head, in, 0.50F, 0.10F * Mth.sin(time * 5), 0);
			}
			case "Liegestütze", "Liegestütze machen" -> {
				float down = 0.5F - 0.5F * Mth.cos(time * 3.6F);
				float angle = 1.50F - 0.06F * (1 - down);
				model.root().xRot += angle * in;
				model.root().y += (24 - 10.5F + 6.0F * down) * in;
				model.root().z += -8 * in;
				turn(model.rightArm, in, -1.50F + 0.35F * down, 0, 0.18F + 0.5F * down);
				turn(model.leftArm, in, -1.50F + 0.35F * down, 0, -0.18F - 0.5F * down);
				turn(model.rightLeg, in, 0.06F, 0, 0.03F);
				turn(model.leftLeg, in, 0.06F, 0, -0.03F);
				turn(model.head, in, -0.35F, 0, 0);
			}
			case "Hampelmann" -> {
				float open = 0.5F - 0.5F * Mth.cos(time * 8);
				turn(model.rightArm, in, 0, 0, 0.15F + 2.6F * open);
				turn(model.leftArm, in, 0, 0, -0.15F - 2.6F * open);
				turn(model.rightLeg, in, 0, 0, 0.03F + 0.42F * open);
				turn(model.leftLeg, in, 0, 0, -0.03F - 0.42F * open);
				turn(model.head, in, -0.05F, 0, 0);
				model.root().y -= Math.abs(Mth.sin(time * 8)) * 2.4F * in;
			}
			case "Luftgitarre" -> {
				float beat = time * 11;
				turn(model.leftArm, in, -1.05F, 0.35F + 0.10F * Mth.sin(time * 2), -0.55F);
				turn(model.rightArm, in, -0.72F + 0.28F * Mth.sin(beat), -0.62F, 0);
				turn(model.head, in, 0.32F + 0.38F * Mth.sin(beat * 0.5F), 0.18F, 0);
				turn(model.leftLeg, in, -0.28F, 0, -0.12F);
				turn(model.rightLeg, in, 0.22F, 0, 0.12F);
				model.root().xRot -= 0.16F * in;
				model.root().y -= Math.abs(Mth.sin(beat * 0.25F)) * 0.8F * in;
			}
			case "Breakdance" -> {
				float spin = time * 7;
				model.root().xRot += Mth.PI * in;
				model.root().y += 16 * in;
				model.root().yRot += spin;
				turn(model.head, in, 0, 0, 0);
				turn(model.rightArm, in, -2.5F, 0.3F, 0.75F);
				turn(model.leftArm, in, -2.5F, -0.3F, -0.75F);
				turn(model.rightLeg, in, 0.6F + 0.35F * Mth.sin(spin * 0.5F), 0, 0.85F);
				turn(model.leftLeg, in, -0.6F + 0.35F * Mth.sin(spin * 0.5F), 0, -0.85F);
			}
			case "Sitzen", "Hinsetzen" -> {
				turn(model.rightLeg, in, -1.45F, 0.28F, 0.05F);
				turn(model.leftLeg, in, -1.45F, -0.28F, -0.05F);
				turn(model.rightArm, in, 0.45F, 0, 0.25F);
				turn(model.leftArm, in, 0.45F, 0, -0.25F);
				turn(model.head, in, -0.05F + 0.04F * Mth.sin(time), 0.35F * Mth.sin(time * 0.6F), 0);
				model.root().y += 10 * in;
				model.root().xRot -= 0.10F * in;
			}
			case "Weinen" -> {
				float sob = Mth.sin(time * 9) * 0.06F;
				turn(model.rightArm, in, -2.15F + sob, -0.50F, 0);
				turn(model.leftArm, in, -2.15F + sob, 0.50F, 0);
				turn(model.head, in, 0.42F + sob, 0, 0);
				model.root().y += (0.6F + sob * 6) * in;
				turn(model.body, in, 0.08F, 0, 0);
			}
			case "Umschauen" -> turn(model.head, in, 0.15F * Mth.sin(time * 0.7F), 0.9F * Mth.sin(time * 0.9F), 0);
			case "Strecken" -> {
				float stretch = (1 - Mth.cos(time * 1.6F)) / 2;
				turn(model.rightArm, in * stretch, -3.0F, 0, 0.25F);
				turn(model.leftArm, in * stretch, -3.0F, 0, -0.25F);
				turn(model.head, in * stretch, -0.45F, 0, 0);
			}
			default -> {
				turn(model.rightLeg, in, -0.25F * Math.max(0, Mth.sin(time * 10)), 0, 0.05F);
				turn(model.rightArm, in, -0.55F, -0.95F, 0);
				turn(model.leftArm, in, -0.55F, 0.95F, 0);
				turn(model.head, in, 0.1F, 0.35F * Mth.sin(time * 1.2F), 0);
			}
		}
	}

	static void turn(ModelPart part, float amount, float x, float y, float z) {
		part.xRot = Mth.lerp(amount, part.xRot, x);
		part.yRot = Mth.lerp(amount, part.yRot, y);
		part.zRot = Mth.lerp(amount, part.zRot, z);
	}

	/** Bends the upper body around the hips; the legs stay upright. */
	private static void hips(PlayerModel model, float angle) {
		model.root().xRot += angle;
		model.root().y += 12 - 12 * Mth.cos(angle);
		model.root().z += -12 * Mth.sin(angle);
		model.rightLeg.xRot -= angle;
		model.leftLeg.xRot -= angle;
	}

	/** Small things that fit the emote. */
	private void decorate(Minecraft client) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		Vec3 feet = client.player.position();
		double high = client.player.getBbHeight();
		Sparkle kind = switch (emote.get()) {
			case "Tanzen", "Floss", "Luftgitarre", "Breakdance" -> Sparkle.NOTES;
			case "Herz zeigen" -> Sparkle.HEARTS;
			case "Jubeln", "Hampelmann" -> Sparkle.RAINBOW;
			case "Meditieren" -> Sparkle.SPARKS;
			case "Salto" -> Sparkle.STARS;
			case "Weinen" -> Sparkle.BUBBLES;
			default -> null;
		};
		if (kind == null || random.nextInt(4) > 0) {
			return;
		}
		double angle = random.nextDouble() * Math.PI * 2;
		double far = kind == Sparkle.HEARTS || kind == Sparkle.BUBBLES ? 0.28 : 0.55 + random.nextDouble() * 0.4;
		double y = kind == Sparkle.HEARTS ? high + 0.45 : kind == Sparkle.BUBBLES ? high * 0.85 : high * (0.3 + random.nextDouble() * 0.8);
		Particles.Kind what = kind.kind(ThemeManager.primary(), kind == Sparkle.BUBBLES ? 0.45F : 0.8F).drag(0.95F);
		if (kind == Sparkle.BUBBLES) {
			what.gravity(0.012F).color(0xFF7FC8FF, 0xFFBFE6FF);
		}
		what.add(feet.x + Math.cos(angle) * far, feet.y + y, feet.z + Math.sin(angle) * far, 0, kind == Sparkle.BUBBLES ? -0.01 : 0.03, 0);
	}
}
