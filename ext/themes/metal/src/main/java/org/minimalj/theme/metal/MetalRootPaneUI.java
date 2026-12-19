package org.minimalj.theme.metal;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.Window;

import javax.swing.JComponent;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.plaf.ComponentUI;

import com.formdev.flatlaf.ui.FlatRootPaneUI;
import com.formdev.flatlaf.ui.FlatTitlePane;

/**
 * Like FlatRootPaneUI, but the own title pane (Linux, Windows) is a metal surface with a gradient. The menu bar
 * embedded in the title pane is transparent, so the gradient is also below the menu. In the main window (see
 * MetalFrameDecorator) the titanium background is below.
 */
public class MetalRootPaneUI extends FlatRootPaneUI {

	public static ComponentUI createUI(JComponent c) {
		return new MetalRootPaneUI();
	}

	@Override
	public void update(Graphics g, JComponent c) {
		if (Boolean.TRUE.equals(c.getClientProperty(MetalFrameDecorator.METAL_FRAME))) {
			MetalPainter.paintBackground(g, c.getWidth(), c.getHeight());
			paintPlates(g, c, ((JRootPane) c).getContentPane());
			paint(g, c);
		} else {
			super.update(g, c);
		}
	}

	// plates below tool bar, navigation and content (PlateBorder), only for the upper levels of the window
	private static void paintPlates(Graphics g, JComponent rootPane, Container container) {
		for (Component component : container.getComponents()) {
			if (!component.isVisible() || !(component instanceof JComponent)) {
				continue;
			}
			JComponent child = (JComponent) component;
			if (child.getBorder() instanceof PlateBorder) {
				PlateBorder plateBorder = (PlateBorder) child.getBorder();
				Rectangle r = SwingUtilities.convertRectangle(container, child.getBounds(), rootPane);
				plateBorder.paintPlate(child, g, r.x, r.y, r.width, r.height);
			} else if (!child.isOpaque()) {
				paintPlates(g, rootPane, child);
			}
		}
	}

	@Override
	protected FlatTitlePane createTitlePane() {
		return new MetalTitlePane(rootPane);
	}

	private static class MetalTitlePane extends FlatTitlePane {
		private static final long serialVersionUID = 1L;

		public MetalTitlePane(JRootPane rootPane) {
			super(rootPane);
		}

		@Override
		protected void paintComponent(Graphics g) {
			if (isFullWindowContent()) {
				return;
			}
			Window window = SwingUtilities.getWindowAncestor(this);
			boolean active = window == null || window.isActive();
			MetalPainter.paint(g, getWidth(), getHeight(), "MetalTheme.TitlePane", active);
		}
	}
}
