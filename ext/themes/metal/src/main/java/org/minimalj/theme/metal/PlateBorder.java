package org.minimalj.theme.metal;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Insets;

import javax.swing.JSplitPane;
import javax.swing.border.AbstractBorder;

/**
 * Border which shows its component as floating metal plate: outside the gap to the neighbours (with the shadow), then the
 * plate with round corners and inside a padding, so that square children don't cover the corners. Swing paints a border
 * after the content of the component (it would cover the tabs of a JTabbedPane). Therefore the plate is painted by
 * MetalRootPaneUI below everything, the component must be transparent.
 */
class PlateBorder extends AbstractBorder {
	private static final long serialVersionUID = 1L;

	private final Insets margin;
	private final int padding;
	private final int arc;
	private final String prefix;

	PlateBorder(Insets margin, int padding, int arc, String prefix) {
		this.margin = margin;
		this.padding = padding;
		this.arc = arc;
		this.prefix = prefix;
	}

	@Override
	public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
		// painted by MetalRootPaneUI with paintPlate
	}

	/**
	 * Paints the plate of the component. x, y is the position of the component relative to the Graphics object.
	 */
	void paintPlate(Component c, Graphics g, int x, int y, int width, int height) {
		Insets margin = getMargin(c);
		MetalPainter.paintPlate(g, x + margin.left, y + margin.top, width - margin.left - margin.right,
				height - margin.top - margin.bottom, arc, prefix);
	}

	// if the navigation is hidden the divider of the JSplitPane is missing as gap at the left of the content
	private Insets getMargin(Component c) {
		if (margin.left == 0 && c.getParent() instanceof JSplitPane && ((JSplitPane) c.getParent()).getLeftComponent() == null) {
			return new Insets(margin.top, margin.top, margin.bottom, margin.right);
		}
		return margin;
	}

	@Override
	public Insets getBorderInsets(Component c, Insets insets) {
		Insets margin = getMargin(c);
		insets.top = margin.top + padding;
		insets.left = margin.left + padding;
		insets.bottom = margin.bottom + padding;
		insets.right = margin.right + padding;
		return insets;
	}

	@Override
	public boolean isBorderOpaque() {
		return false;
	}
}
