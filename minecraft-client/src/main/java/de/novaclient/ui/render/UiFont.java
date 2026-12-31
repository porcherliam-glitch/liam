package de.novaclient.ui.render;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;

/** The two weights of the interface font. All sizes are in the units of the canvas. */
public enum UiFont {
	MEDIUM, SEMIBOLD;

	static final class Metrics {
		/** advance, then (for visible letters) offset x/y, texture x/y, width and height. */
		final Int2ObjectOpenHashMap<float[]> glyphs = new Int2ObjectOpenHashMap<>();
		final Int2FloatOpenHashMap kerning = new Int2FloatOpenHashMap();
		final float capHeight;

		Metrics(float capHeight) {
			this.capHeight = capHeight;
		}

		float[] glyph(int code) {
			float[] glyph = glyphs.get(code);
			return glyph != null ? glyph : glyphs.get('?');
		}

		float kerning(int left, int right) {
			return left < 0x8000 && right < 0x10000 ? kerning.get(left << 16 | right) : 0;
		}
	}

	public float width(String text, float size) {
		Metrics metrics = Atlas.font(this);
		float width = 0;
		int previous = 0;
		for (int i = 0; i < text.length();) {
			int code = text.codePointAt(i);
			i += Character.charCount(code);
			width += metrics.glyph(code)[0] + metrics.kerning(previous, code);
			previous = code;
		}
		return width * size;
	}

	/** Height of a capital letter, used to center text. */
	public float capHeight(float size) {
		return Atlas.font(this).capHeight * size;
	}

	/** Shortens text that does not fit and adds an ellipsis. */
	public String fit(String text, float size, float maxWidth) {
		if (width(text, size) <= maxWidth) {
			return text;
		}
		int end = text.length();
		while (end > 0 && width(text.substring(0, end).stripTrailing() + "…", size) > maxWidth) {
			end--;
		}
		return text.substring(0, end).stripTrailing() + "…";
	}

	/** Breaks text into at most {@code maxLines} lines. */
	public List<String> wrap(String text, float size, float maxWidth, int maxLines) {
		List<String> lines = new ArrayList<>();
		String rest = text;
		while (!rest.isEmpty()) {
			if (lines.size() == maxLines - 1 || width(rest, size) <= maxWidth) {
				lines.add(fit(rest, size, maxWidth));
				break;
			}
			int end = 0;
			for (int space = rest.indexOf(' '); space >= 0; space = rest.indexOf(' ', space + 1)) {
				if (width(rest.substring(0, space), size) > maxWidth) {
					break;
				}
				end = space;
			}
			if (end == 0) {
				lines.add(fit(rest, size, maxWidth));
				break;
			}
			lines.add(rest.substring(0, end));
			rest = rest.substring(end + 1);
		}
		return lines;
	}
}
