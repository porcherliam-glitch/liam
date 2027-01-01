package de.novaclient.ui.render;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

/**
 * Draws the interface in its own units, independent of the game's GUI scale. Everything between
 * {@link #begin} and {@link #end} becomes one draw call; clipping happens here, not on the graphics card.
 */
public final class Canvas {
	/** Corner bits for {@link #corners}. */
	public static final int TOP_LEFT = 1;
	public static final int TOP_RIGHT = 2;
	public static final int BOTTOM_RIGHT = 4;
	public static final int BOTTOM_LEFT = 8;
	public static final int ALL = 15;

	private static final int FIXED = 8;

	private final List<Batch> batches = new ArrayList<>();
	private int used;
	private Batch batch;
	private GuiGraphics graphics;
	private float guiScale;

	// Current transform in real pixels, with a small stack for save() and restore().
	private float originX;
	private float originY;
	private float scale;
	private float opacity;
	private final float[] saved = new float[4 * 16];
	private int savedCount;

	private final float[] clips = new float[4 * 16];
	private int clipCount;
	private int corners = ALL;

	/** @param pixelsPerUnit size of one unit in real screen pixels */
	public void begin(GuiGraphics target, float pixelsPerUnit) {
		graphics = target;
		guiScale = Minecraft.getInstance().getWindow().getGuiScale();
		originX = 0;
		originY = 0;
		scale = pixelsPerUnit;
		opacity = 1;
		savedCount = 0;
		clipCount = 0;
		corners = ALL;
		used = 0;
		nextBatch();
	}

	public void end() {
		flush();
		graphics = null;
	}

	/** Hands over what was drawn so far, so that the game can draw something of its own on top. */
	public void flush() {
		if (!batch.isEmpty()) {
			batch.finish();
			graphics.guiRenderState.submitGuiElement(batch);
			nextBatch();
		}
	}

	private void nextBatch() {
		if (used == batches.size()) {
			batches.add(new Batch());
		}
		batch = batches.get(used++);
		batch.reset();
	}

	public GuiGraphics target() {
		return graphics;
	}

	/** Number of rectangles since the last flush (for the performance test). */
	public int quads() {
		return batch.quads();
	}

	// Transform

	public void save() {
		int i = savedCount++ * 4;
		saved[i] = originX;
		saved[i + 1] = originY;
		saved[i + 2] = scale;
		saved[i + 3] = opacity;
	}

	public void restore() {
		int i = --savedCount * 4;
		originX = saved[i];
		originY = saved[i + 1];
		scale = saved[i + 2];
		opacity = saved[i + 3];
	}

	public void translate(float x, float y) {
		originX += x * scale;
		originY += y * scale;
	}

	/** Scales around a fixed point. */
	public void scale(float factor, float aroundX, float aroundY) {
		originX += aroundX * scale * (1 - factor);
		originY += aroundY * scale * (1 - factor);
		scale *= factor;
	}

	public void opacity(float factor) {
		opacity *= Math.max(0, Math.min(1, factor));
	}

	public float pixelsPerUnit() {
		return scale;
	}

	/** Width of a hairline: at least one real pixel. */
	public float hairline() {
		return Math.max(1, Math.round(scale * 0.8F)) / scale;
	}

	/** Which corners the following rectangles round off. */
	public void corners(int mask) {
		corners = mask;
	}

	// Clipping

	public void pushClip(float x, float y, float width, float height) {
		float left = Math.round(originX + x * scale);
		float top = Math.round(originY + y * scale);
		float right = Math.round(originX + (x + width) * scale);
		float bottom = Math.round(originY + (y + height) * scale);
		int i = clipCount * 4;
		if (clipCount > 0) {
			left = Math.max(left, clips[i - 4]);
			top = Math.max(top, clips[i - 3]);
			right = Math.min(right, clips[i - 2]);
			bottom = Math.min(bottom, clips[i - 1]);
		}
		clips[i] = left;
		clips[i + 1] = top;
		clips[i + 2] = right;
		clips[i + 3] = bottom;
		clipCount++;
	}

	public void popClip() {
		clipCount--;
	}

	// Shapes

	public void rect(float x, float y, float width, float height, float radius, int color) {
		shape(x, y, width, height, radius, 0, 0, color, color, color, color);
	}

	public void gradientX(float x, float y, float width, float height, float radius, int left, int right) {
		shape(x, y, width, height, radius, 0, 0, left, right, right, left);
	}

	public void gradientY(float x, float y, float width, float height, float radius, int top, int bottom) {
		shape(x, y, width, height, radius, 0, 0, top, top, bottom, bottom);
	}

	public void gradientDiagonal(float x, float y, float width, float height, float radius, int from, int to) {
		int middle = Colors.mix(from, to, 0.5F);
		shape(x, y, width, height, radius, 0, 0, from, middle, to, middle);
	}

	/** An outline inside the given bounds. */
	public void outline(float x, float y, float width, float height, float radius, float thickness, int color) {
		shape(x, y, width, height, radius, thickness, 0, color, color, color, color);
	}

	public void outlineGradient(float x, float y, float width, float height, float radius, float thickness, int from, int to) {
		int middle = Colors.mix(from, to, 0.5F);
		shape(x, y, width, height, radius, thickness, 0, from, middle, to, middle);
	}

	/** A soft shadow or glow around the given bounds. */
	public void shadow(float x, float y, float width, float height, float radius, float blur, int color) {
		shape(x, y, width, height, radius, 0, blur, color, color, color, color);
	}

	public void circle(float centerX, float centerY, float radius, int color) {
		shape(centerX - radius, centerY - radius, radius * 2, radius * 2, radius, 0, 0, color, color, color, color);
	}

	/** A line with round ends in any direction. Not cut off by {@link #pushClip}. */
	public void line(float fromX, float fromY, float toX, float toY, float thickness, float blur, int color) {
		color = Colors.fade(color, opacity);
		float x0 = originX + fromX * scale;
		float y0 = originY + fromY * scale;
		float dx = (toX - fromX) * scale;
		float dy = (toY - fromY) * scale;
		float length = (float) Math.sqrt(dx * dx + dy * dy);
		if (length < 1.0E-3F || color >>> 24 == 0) {
			return;
		}
		float halfHeight = thickness * scale / 2;
		float halfWidth = length / 2 + halfHeight;
		float softness = blur * scale;
		float u = halfWidth + 1 + softness;
		float v = halfHeight + 1 + softness;
		dx /= length;
		dy /= length;
		float middleX = x0 + dx * length / 2;
		float middleY = y0 + dy * length / 2;
		int size = Math.round(halfWidth * FIXED) << 16 | Math.round(halfHeight * FIXED) & 0xFFFF;
		int kind = (Math.round(halfHeight * FIXED) << 4 | ALL) << 16;
		lineCorner(middleX, middleY, dx, dy, -u, -v, color, size, kind, softness);
		lineCorner(middleX, middleY, dx, dy, -u, v, color, size, kind, softness);
		lineCorner(middleX, middleY, dx, dy, u, v, color, size, kind, softness);
		lineCorner(middleX, middleY, dx, dy, u, -v, color, size, kind, softness);
	}

	private void lineCorner(float middleX, float middleY, float dx, float dy, float u, float v, int color, int size, int kind, float softness) {
		batch.vertex((middleX + dx * u - dy * v) / guiScale, (middleY + dy * u + dx * v) / guiScale, u, v, color, size, kind, softness);
	}

	/** An open arrow head. @param angle 0 points up, clockwise, in radians */
	public void arrow(float x, float y, float size, float angle, int color) {
		float sin = (float) Math.sin(angle);
		float cos = (float) Math.cos(angle);
		float tipX = x + sin * size * 0.5F;
		float tipY = y - cos * size * 0.5F;
		for (int pass = 0; pass < 2; pass++) {
			for (int side = -1; side <= 1; side += 2) {
				float localX = side * size * 0.85F;
				float localY = size * 0.42F;
				float endX = x + cos * localX - sin * localY;
				float endY = y + sin * localX + cos * localY;
				line(tipX, tipY, endX, endY, pass == 0 ? 2.5F : 3.2F, pass == 0 ? 7 : 0, pass == 0 ? Colors.fade(color, 0.6F) : color);
			}
		}
	}

	private void shape(float x, float y, float width, float height, float radius, float thickness, float blur,
			int topLeft, int topRight, int bottomRight, int bottomLeft) {
		float left = originX + x * scale;
		float top = originY + y * scale;
		float right = left + width * scale;
		float bottom = top + height * scale;
		// Whole pixels keep the edges crisp. Small dots and moving knobs stay smooth.
		if (blur == 0 && width * scale > 12) {
			left = Math.round(left);
			right = Math.round(right);
		}
		if (blur == 0 && height * scale > 12 || height * scale < 3) {
			top = Math.round(top);
			bottom = Math.max(top + 1, Math.round(bottom));
		}
		if (right <= left || bottom <= top) {
			return;
		}
		float softness = blur * scale;
		float margin = 1 + softness;
		float halfWidth = (right - left) / 2;
		float halfHeight = (bottom - top) / 2;
		float pixels = Math.min(250, Math.min(radius * scale, Math.min(halfWidth, halfHeight)));
		int size = Math.round(halfWidth * FIXED) << 16 | Math.round(halfHeight * FIXED) & 0xFFFF;
		int kind = (Math.round(pixels * FIXED) << 4 | corners) << 16 | Math.max(thickness > 0 ? FIXED : 0, Math.round(thickness * scale * FIXED));
		quad(left - margin, top - margin, right + margin, bottom + margin,
				-halfWidth - margin, -halfHeight - margin, halfWidth + margin, halfHeight + margin,
				topLeft, topRight, bottomRight, bottomLeft, size, kind, softness);
	}

	// Text and icons

	/** Draws text with its baseline at y and returns the width. */
	public float text(UiFont font, float size, String text, float x, float baseline, int color) {
		return text(font, size, text, x, baseline, 0, color, color, 0, 0);
	}

	/** Text that is vertically centered on a line. */
	public float textCentered(UiFont font, float size, String text, float x, float centerY, int color) {
		return text(font, size, text, x, centerY + font.capHeight(size) / 2, color);
	}

	/** Text whose middle is at the given point. */
	public void textMiddle(UiFont font, float size, String text, float centerX, float centerY, int color) {
		textCentered(font, size, text, centerX - font.width(text, size) / 2, centerY, color);
	}

	/** Text that ends at x. */
	public void textRight(UiFont font, float size, String text, float right, float centerY, int color) {
		textCentered(font, size, text, right - font.width(text, size), centerY, color);
	}

	/** Text with a color gradient; tracking is extra space between the letters. */
	public float textGradient(UiFont font, float size, String text, float x, float baseline, float tracking, int from, int to) {
		return text(font, size, text, x, baseline, tracking, from, to, x, font.width(text, size) + tracking * text.length());
	}

	private float text(UiFont font, float size, String text, float x, float baseline, float tracking, int from, int to,
			float gradientStart, float gradientWidth) {
		UiFont.Metrics metrics = Atlas.font(font);
		float pixels = size * scale;
		float texel = pixels / Atlas.EM;
		float sharpness = 2 * Atlas.SPREAD * texel;
		float start = originX + x * scale;
		float pen = start;
		float line = Math.round(originY + baseline * scale);
		boolean gradient = from != to;
		int previous = 0;
		for (int i = 0; i < text.length();) {
			int code = text.codePointAt(i);
			i += Character.charCount(code);
			float[] glyph = metrics.glyph(code);
			pen += metrics.kerning(previous, code) * pixels;
			if (glyph.length > 1) {
				float left = pen + glyph[1] * texel;
				float top = line + glyph[2] * texel;
				float right = left + glyph[5] * texel;
				float bottom = top + glyph[6] * texel;
				int leftColor = from;
				int rightColor = from;
				if (gradient) {
					leftColor = Colors.mix(from, to, (left - originX - gradientStart * scale) / (gradientWidth * scale));
					rightColor = Colors.mix(from, to, (right - originX - gradientStart * scale) / (gradientWidth * scale));
				}
				quad(left, top, right, bottom, glyph[3] / Atlas.WIDTH, glyph[4] / Atlas.HEIGHT,
						(glyph[3] + glyph[5]) / Atlas.WIDTH, (glyph[4] + glyph[6]) / Atlas.HEIGHT,
						leftColor, rightColor, rightColor, leftColor, 0, -1 << 16, sharpness);
			}
			pen += glyph[0] * pixels + tracking * scale;
			previous = code;
		}
		return (pen - start) / scale;
	}

	public void icon(Icon icon, float centerX, float centerY, float size, int color) {
		iconGradient(icon, centerX, centerY, size, color, color);
	}

	public void iconGradient(Icon icon, float centerX, float centerY, float size, int from, int to) {
		float[] cell = Atlas.icon(icon);
		float pixels = Math.round(size * scale);
		float texel = pixels / cell[2];
		float padding = (Atlas.SPREAD - 1) * texel;
		float left = Math.round(originX + centerX * scale - pixels / 2);
		float top = Math.round(originY + centerY * scale - pixels / 2);
		int middle = Colors.mix(from, to, 0.5F);
		quad(left - padding, top - padding, left + pixels + padding, top + pixels + padding,
				(cell[0] - Atlas.SPREAD + 1) / Atlas.WIDTH, (cell[1] - Atlas.SPREAD + 1) / Atlas.HEIGHT,
				(cell[0] + cell[2] + Atlas.SPREAD - 1) / Atlas.WIDTH, (cell[1] + cell[2] + Atlas.SPREAD - 1) / Atlas.HEIGHT,
				from, middle, to, middle, 0, -1 << 16, 2 * Atlas.SPREAD * texel);
	}

	/** Draws a whole texture. */
	public void image(Identifier texture, float x, float y, float width, float height) {
		flush();
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate((originX + x * scale) / guiScale, (originY + y * scale) / guiScale);
		pose.scale(width * scale / guiScale / 256, height * scale / guiScale / 256);
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0, 0, 256, 256, 256, 256);
		pose.popMatrix();
	}

	/** Draws a game item, including count and durability bar if wanted. */
	public void item(ItemStack stack, float x, float y, float size, boolean decorations) {
		if (stack.isEmpty() || opacity < 0.5F) {
			return;
		}
		flush();
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate((originX + x * scale) / guiScale, (originY + y * scale) / guiScale);
		float factor = size * scale / guiScale / 16;
		pose.scale(factor, factor);
		graphics.renderItem(stack, 0, 0);
		if (decorations) {
			graphics.renderItemDecorations(Minecraft.getInstance().font, stack, 0, 0);
		}
		pose.popMatrix();
	}

	// Clips the rectangle on the processor, so that the clip area never splits the draw call.
	private void quad(float left, float top, float right, float bottom, float u0, float v0, float u1, float v1,
			int topLeft, int topRight, int bottomRight, int bottomLeft, int size, int kind, float softness) {
		if (clipCount > 0) {
			int i = (clipCount - 1) * 4;
			float clippedLeft = Math.max(left, clips[i]);
			float clippedTop = Math.max(top, clips[i + 1]);
			float clippedRight = Math.min(right, clips[i + 2]);
			float clippedBottom = Math.min(bottom, clips[i + 3]);
			if (clippedLeft >= clippedRight || clippedTop >= clippedBottom) {
				return;
			}
			if (clippedLeft != left || clippedTop != top || clippedRight != right || clippedBottom != bottom) {
				float x0 = (clippedLeft - left) / (right - left);
				float x1 = (clippedRight - left) / (right - left);
				float y0 = (clippedTop - top) / (bottom - top);
				float y1 = (clippedBottom - top) / (bottom - top);
				if (topLeft != topRight || topLeft != bottomRight || topLeft != bottomLeft) {
					int a = corner(topLeft, topRight, bottomRight, bottomLeft, x0, y0);
					int b = corner(topLeft, topRight, bottomRight, bottomLeft, x1, y0);
					int c = corner(topLeft, topRight, bottomRight, bottomLeft, x1, y1);
					int d = corner(topLeft, topRight, bottomRight, bottomLeft, x0, y1);
					topLeft = a;
					topRight = b;
					bottomRight = c;
					bottomLeft = d;
				}
				float width = u1 - u0;
				float height = v1 - v0;
				u1 = u0 + width * x1;
				u0 += width * x0;
				v1 = v0 + height * y1;
				v0 += height * y0;
				left = clippedLeft;
				top = clippedTop;
				right = clippedRight;
				bottom = clippedBottom;
			}
		}
		if (opacity < 1) {
			topLeft = Colors.fade(topLeft, opacity);
			topRight = Colors.fade(topRight, opacity);
			bottomRight = Colors.fade(bottomRight, opacity);
			bottomLeft = Colors.fade(bottomLeft, opacity);
		}
		if ((topLeft | topRight | bottomRight | bottomLeft) >>> 24 == 0) {
			return;
		}
		batch.vertex(left / guiScale, top / guiScale, u0, v0, topLeft, size, kind, softness);
		batch.vertex(left / guiScale, bottom / guiScale, u0, v1, bottomLeft, size, kind, softness);
		batch.vertex(right / guiScale, bottom / guiScale, u1, v1, bottomRight, size, kind, softness);
		batch.vertex(right / guiScale, top / guiScale, u1, v0, topRight, size, kind, softness);
	}

	private static int corner(int topLeft, int topRight, int bottomRight, int bottomLeft, float x, float y) {
		return Colors.mix(Colors.mix(topLeft, topRight, x), Colors.mix(bottomLeft, bottomRight, x), y);
	}
}
