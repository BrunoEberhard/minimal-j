package org.minimalj.theme.light;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.UIManager;

/**
 * Paints the background of the main window, the plates on it (tool bar, navigation, content) and the title pane,
 * everything in plain colors. The colors are in the properties of the Look&amp;Feel.
 */
class PlatePainter {

	// margin around a plate for its shadow
	private static final int SHADOW = 6;

	private PlatePainter() {
		// only static
	}

	/**
	 * Rectangular bar with a line at the bottom
	 *
	 * @param prefix prefix of the colors, for example "PlateTheme.TitlePane"
	 * @param active if false (inactive window) with the color for inactive
	 */
	static void paintBar(Graphics g, int width, int height, String prefix, boolean active) {
		g.setColor(color(prefix + (active ? ".background" : ".inactiveBackground")));
		g.fillRect(0, 0, width, height);
		g.setColor(color(prefix + ".bottomLine"));
		g.fillRect(0, height - 1, width, 1);
	}

	/**
	 * Plate with round corners, fine edge and soft shadow (except shadowAlpha is 0)
	 */
	static void paintPlate(Graphics graphics, int x, int y, int width, int height, int arc, String prefix) {
		if (width <= 0 || height <= 0) {
			return;
		}
		Graphics2D g = (Graphics2D) graphics.create();
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

			if (UIManager.getInt("PlateTheme.Plate.shadowAlpha") > 0) {
				// paint only at the border: in the middle the shadow is below the plate, it would be expensive to fill it there
				int border = SHADOW + arc;
				int outerX = x - SHADOW, outerY = y - SHADOW, outerWidth = width + 2 * SHADOW, outerHeight = height + 2 * SHADOW;
				if (width <= 2 * arc || height <= 2 * arc) {
					paintShadow(g, x, y, width, height, arc, outerX, outerY, outerWidth, outerHeight);
				} else {
					int innerHeight = outerHeight - 2 * border;
					paintShadow(g, x, y, width, height, arc, outerX, outerY, outerWidth, border);
					paintShadow(g, x, y, width, height, arc, outerX, outerY + border + innerHeight, outerWidth, border);
					paintShadow(g, x, y, width, height, arc, outerX, outerY + border, border, innerHeight);
					paintShadow(g, x, y, width, height, arc, outerX + outerWidth - border, outerY + border, border, innerHeight);
				}
			}

			g.setColor(color(prefix + ".background"));
			g.fill(new RoundRectangle2D.Float(x, y, width, height, arc, arc));

			g.setColor(color(prefix + ".edge"));
			g.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, width - 1, height - 1, arc, arc));
		} finally {
			g.dispose();
		}
	}

	// shadow of the plate, only inside of clip: some layers, moved down
	private static void paintShadow(Graphics2D graphics, int x, int y, int width, int height, int arc, int clipX, int clipY,
			int clipWidth, int clipHeight) {
		int shadowAlpha = UIManager.getInt("PlateTheme.Plate.shadowAlpha");
		Graphics2D g = (Graphics2D) graphics.create();
		try {
			g.clipRect(clipX, clipY, clipWidth, clipHeight);
			for (int i = 4; i >= 1; i--) {
				g.setColor(new Color(15, 20, 30, shadowAlpha + (4 - i) * shadowAlpha / 2));
				g.fill(new RoundRectangle2D.Float(x - i * 0.5f, y + i, width + i, height + i * 0.5f, arc + i * 2, arc + i * 2));
			}
		} finally {
			g.dispose();
		}
	}

	/**
	 * Background of the main window, visible between the plates
	 */
	static void paintBackground(Graphics g, int width, int height) {
		g.setColor(color("PlateTheme.Frame.background"));
		g.fillRect(0, 0, width, height);
	}

	private static Color color(String key) {
		Color color = UIManager.getColor(key);
		return color != null ? color : Color.GRAY;
	}
}
