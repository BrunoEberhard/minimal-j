package org.minimalj.theme.metal;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.TexturePaint;
import java.awt.Window;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;

/**
 * Paints metal surfaces like metal.css: gradient from bright on top to darker at the bottom, fine vertical brush strokes,
 * a diagonal gleam and edges. The colors are in MetalLaf.properties.
 * <p>
 * The surface is defined by {@code MetalTheme.texture} (see {@link Texture}): {@code brushed} (theme "Metal") or
 * {@code grain} (theme "Industrial": matte, blasted aluminium with fine grain, less gloss, a broad gleam only on the
 * background).
 * <p>
 * The diagonal gradients are expensive in Java2D (some 100 ms for a whole window). Therefore every surface is painted
 * once per size in an image (with the resolution of the screen) and then only copied.
 * <p>
 * While the border of the window or the divider is dragged the size changes permanently. Then the last image of the
 * surface is only stretched. After a short pause ({@link #SETTLE_DELAY}) it is painted again with the correct size.
 */
class MetalPainter {

	// margin around a plate for its shadow
	private static final int SHADOW = 6;

	// pause after the last change of the size until the images are painted again (ms)
	private static final int SETTLE_DELAY = 200;

	// images by surface and size; only used in the event dispatch thread
	private static final Map<String, BufferedImage> CACHE = new LinkedHashMap<String, BufferedImage>(16, 0.75f, true) {
		private static final long serialVersionUID = 1L;

		@Override
		protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> eldest) {
			return size() > 16;
		}
	};

	// last image of every surface independent of the size; only used in the event dispatch thread
	private static final Map<String, BufferedImage> LATEST = new HashMap<>();

	private static long settledAt;

	private static final Timer SETTLE_TIMER = new Timer(SETTLE_DELAY, e -> {
		settledAt = System.currentTimeMillis();
		for (Window window : Window.getWindows()) {
			if (window.isShowing()) {
				window.repaint();
			}
		}
	});

	static {
		SETTLE_TIMER.setRepeats(false);
	}

	// fine grain (blasted aluminium): bright and dark dots, repeated as tile
	private static final BufferedImage GRAIN = createGrain(128);

	private enum Texture {
		brushed, grain;
	}

	private interface Painter {
		void paint(Graphics2D g);
	}

	private MetalPainter() {
		// only static
	}

	/**
	 * Paints with the cached image. x, y, width, height are logical pixels.
	 */
	private static void paintCached(Graphics graphics, String key, int x, int y, int width, int height, Painter painter) {
		Graphics2D g = (Graphics2D) graphics.create();
		try {
			AffineTransform transform = g.getTransform();
			double scaleX = transform.getScaleX();
			double scaleY = transform.getScaleY();
			int imageWidth = (int) Math.ceil(width * scaleX);
			int imageHeight = (int) Math.ceil(height * scaleY);
			if (imageWidth <= 0 || imageHeight <= 0) {
				return;
			}
			String scaleKey = key + "@" + scaleX + "," + scaleY;
			String cacheKey = scaleKey + ":" + imageWidth + "x" + imageHeight;
			BufferedImage image = CACHE.get(cacheKey);
			g.translate(x, y);
			g.scale(1 / scaleX, 1 / scaleY);
			if (image == null) {
				BufferedImage latest = LATEST.get(scaleKey);
				if (latest != null && SwingUtilities.isEventDispatchThread()
						&& System.currentTimeMillis() - settledAt > SETTLE_DELAY) {
					// size is changing: paint stretched, create the image after the pause
					g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
					g.drawImage(latest, 0, 0, imageWidth, imageHeight, null);
					SETTLE_TIMER.restart();
					return;
				}
				image = new BufferedImage(imageWidth, imageHeight, BufferedImage.TYPE_INT_ARGB_PRE);
				Graphics2D ig = image.createGraphics();
				ig.scale(scaleX, scaleY);
				painter.paint(ig);
				ig.dispose();
				CACHE.put(cacheKey, image);
			}
			LATEST.put(scaleKey, image);
			g.drawImage(image, 0, 0, null);
		} finally {
			g.dispose();
		}
	}

	/**
	 * Rectangular surface (title pane) with a light edge on top and a dark edge at the bottom
	 *
	 * @param prefix prefix of the colors, for example "MetalTheme.TitlePane"
	 * @param active if false (inactive window) flatter and without gleam
	 */
	static void paint(Graphics graphics, int width, int height, String prefix, boolean active) {
		paintCached(graphics, "bar:" + prefix + ":" + active, 0, 0, width, height, g -> {
			paintSurface(g, width, height, prefix, active);
			g.setColor(new Color(255, 255, 255, 200));
			g.fillRect(0, 0, width, 1);
			g.setColor(color(prefix + ".bottomLine"));
			g.fillRect(0, height - 1, width, 1);
		});
	}

	/**
	 * Floating plate with round corners like the plates of the html frontend: soft shadow below, metal surface, fine dark
	 * edge and a light edge on top.
	 */
	static void paintPlate(Graphics graphics, int x, int y, int width, int height, int arc, String prefix) {
		if (width <= 0 || height <= 0) {
			return;
		}
		paintCached(graphics, "plate:" + prefix + ":" + arc, x - SHADOW, y - SHADOW, width + 2 * SHADOW, height + 2 * SHADOW, g -> {
			g.translate(SHADOW, SHADOW);
			paintPlate(g, width, height, arc, prefix);
		});
	}

	private static void paintPlate(Graphics2D graphics, int width, int height, int arc, String prefix) {
		int x = 0, y = 0;
		Graphics2D g = (Graphics2D) graphics.create();
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

			// shadow: some layers, moved down
			int shadowAlpha = UIManager.getInt("MetalTheme.Plate.shadowAlpha");
			for (int i = 4; i >= 1; i--) {
				g.setColor(new Color(15, 20, 30, shadowAlpha + (4 - i) * shadowAlpha / 2));
				g.fill(new RoundRectangle2D.Float(x - i * 0.5f, y + i, width + i, height + i * 0.5f, arc + i * 2, arc + i * 2));
			}

			// surface: rectangular in an image (with the resolution of the target), then fill the round shape with it. With a
			// round clip every brush stroke would be expensive.
			double scaleX = g.getTransform().getScaleX();
			double scaleY = g.getTransform().getScaleY();
			BufferedImage surface = new BufferedImage((int) Math.ceil(width * scaleX), (int) Math.ceil(height * scaleY),
					BufferedImage.TYPE_INT_ARGB_PRE);
			Graphics2D sg = surface.createGraphics();
			sg.scale(scaleX, scaleY);
			paintSurface(sg, width, height, prefix, true);
			sg.dispose();
			g.setPaint(new TexturePaint(surface, new Rectangle2D.Float(x, y, width, height)));
			g.fill(new RoundRectangle2D.Float(x, y, width, height, arc, arc));

			// edges
			g.setColor(color(prefix + ".edge"));
			g.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, width - 1, height - 1, arc, arc));
			g.setColor(new Color(255, 255, 255, 230));
			g.clipRect(x, y, width, arc);
			g.draw(new RoundRectangle2D.Float(x + 1.5f, y + 1.5f, width - 3, height - 3, arc - 2, arc - 2));
		} finally {
			g.dispose();
		}
	}

	/**
	 * Titanium background of the window like the body in metal.css
	 */
	static void paintBackground(Graphics graphics, int width, int height) {
		paintCached(graphics, "background", 0, 0, width, height, g -> paintBackground(g, width, height));
	}

	private static void paintBackground(Graphics2D graphics, int width, int height) {
		Texture texture = texture();
		Graphics2D g = (Graphics2D) graphics.create();
		try {
			g.setPaint(new LinearGradientPaint(0, 0, width * 0.6f, height, new float[] { 0f, 0.45f, 0.7f, 1f },
					new Color[] { color("MetalTheme.Background.1"), color("MetalTheme.Background.2"), color("MetalTheme.Background.3"),
							color("MetalTheme.Background.4") }));
			g.fillRect(0, 0, width, height);

			Color clear = new Color(255, 255, 255, 0);
			if (texture == Texture.grain) {
				// one broad, soft gleam
				g.setPaint(new LinearGradientPaint(0, 0, width, height * 0.6f, new float[] { 0f, 0.18f, 0.38f, 0.58f, 1f },
						new Color[] { clear, clear, new Color(255, 255, 255, 40), clear, clear }));
				g.fillRect(0, 0, width, height);

				paintGrain(g, width, height);
				return;
			}

			g.setPaint(new LinearGradientPaint(0, 0, width, height * 0.5f,
					new float[] { 0f, 0.20f, 0.32f, 0.44f, 0.62f, 0.72f, 0.82f, 1f },
					new Color[] { clear, clear, new Color(255, 255, 255, 56), clear, clear, new Color(255, 255, 255, 36), clear,
							clear }));
			g.fillRect(0, 0, width, height);

			g.setColor(new Color(255, 255, 255, 9));
			for (int x = 0; x < width; x += 3) {
				g.fillRect(x, 0, 1, height);
			}
			g.setColor(new Color(0, 0, 0, 9));
			for (int x = 1; x < width; x += 3) {
				g.fillRect(x, 0, 1, height);
			}
		} finally {
			g.dispose();
		}
	}

	private static void paintSurface(Graphics2D g, int width, int height, String prefix, boolean active) {
		Color top = color(prefix + (active ? ".top" : ".inactiveTop"));
		Color bottom = color(prefix + (active ? ".bottom" : ".inactiveBottom"));

		// basic gradient
		g.setPaint(new GradientPaint(0, 0, top, 0, height, bottom));
		g.fillRect(0, 0, width, height);
		Texture texture = texture();
		if (texture == Texture.grain) {
			// light gloss on top, not higher than 24 pixels: matte metal
			float sheenHeight = Math.min(height * 0.4f, 24);
			g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, active ? 50 : 30), 0, sheenHeight,
					new Color(255, 255, 255, 0)));
			g.fillRect(0, 0, width, (int) sheenHeight + 1);

			paintGrain(g, width, height);
			return;
		}

		// gloss on top, not higher than 40 pixels, otherwise big plates would look milky
		float sheenHeight = Math.min(height * 0.5f, 40);
		g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, active ? 110 : 60), 0, sheenHeight,
				new Color(255, 255, 255, 0)));
		g.fillRect(0, 0, width, (int) sheenHeight + 1);

		// brush strokes
		g.setColor(new Color(255, 255, 255, 14));
		for (int x = 0; x < width; x += 4) {
			g.fillRect(x, 0, 1, height);
		}
		g.setColor(new Color(0, 0, 0, 5));
		for (int x = 2; x < width; x += 4) {
			g.fillRect(x, 0, 1, height);
		}

		// diagonal gleam, two stripes
		if (active) {
			Color clear = new Color(255, 255, 255, 0);
			g.setPaint(new LinearGradientPaint(0, 0, width, Math.min(height, 200) * 0.4f,
					new float[] { 0f, 0.28f, 0.36f, 0.44f, 0.66f, 0.73f, 0.80f, 1f },
					new Color[] { clear, clear, new Color(255, 255, 255, 70), clear, clear, new Color(255, 255, 255, 45),
							clear, clear }));
			g.fillRect(0, 0, width, height);
		}
	}

	private static void paintGrain(Graphics2D g, int width, int height) {
		g.setPaint(new TexturePaint(GRAIN, new Rectangle2D.Float(0, 0, GRAIN.getWidth(), GRAIN.getHeight())));
		g.fillRect(0, 0, width, height);
	}

	private static BufferedImage createGrain(int size) {
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		// fixed seed: same grain at every start
		Random random = new Random(4711);
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				int alpha = random.nextInt(14);
				int argb = random.nextBoolean() ? (alpha << 24) | 0xffffff : (alpha << 24);
				image.setRGB(x, y, argb);
			}
		}
		return image;
	}

	// default is brushed
	private static Texture texture() {
		Object value = UIManager.get("MetalTheme.texture");
		return value != null ? Texture.valueOf(value.toString()) : Texture.brushed;
	}

	private static Color color(String key) {
		Color color = UIManager.getColor(key);
		return color != null ? color : Color.GRAY;
	}
}
