package org.minimalj.theme.light;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Container;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.event.ContainerEvent;
import java.awt.event.WindowEvent;

import javax.swing.JComponent;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JInternalFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JToolBar;
import javax.swing.UIManager;

/**
 * Shows tool bar, navigation and content of the main window as plates on the background of the window. The window is built by SwingFrame: tool bar on top, below a JSplitPane with navigation and pages.
 * When a window is opened these components get a PlateBorder and become transparent, the background is painted by
 * PlateRootPaneUI.
 * <p>
 * Every page is in a JScrollPane (SwingTab.addPageOrDetail), its border would be a second border inside of the plate.
 * It is removed as soon as the page is shown. A page without content (the empty page of a new tab) is an empty JPanel.
 * This panel and the panels and the JInternalFrame of SwingTab between page and tab area become transparent, otherwise
 * their gray area would stand out from the plate.
 */
class PlateFrameDecorator {

	static final String PLATE_FRAME = "PlateTheme.plateFrame";

	private static boolean installed;

	private PlateFrameDecorator() {
		// only static
	}

	static synchronized void install() {
		if (!installed) {
			installed = true;
			Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
				if (event.getID() == WindowEvent.WINDOW_OPENED && event.getSource() instanceof JFrame) {
					decorate((JFrame) event.getSource());
				} else if (event.getID() == ContainerEvent.COMPONENT_ADDED && event instanceof ContainerEvent) {
					Component child = ((ContainerEvent) event).getChild();
					if (child instanceof JComponent) {
						flattenPage((JComponent) child);
					}
				}
			}, AWTEvent.WINDOW_EVENT_MASK | AWTEvent.CONTAINER_EVENT_MASK);
		}
	}

	static void decorate(JFrame frame) {
		if (!isPlateLaf()) {
			return;
		}
		int gap = UIManager.getInt("PlateTheme.Plate.gap");
		int arc = UIManager.getInt("PlateTheme.Plate.arc");

		Container contentPane = frame.getContentPane();
		boolean decorated = false;
		for (Component component : contentPane.getComponents()) {
			if (component instanceof JToolBar) {
				// optional. Not named "padding", FlatLaf would expect insets
				Object innerGap = UIManager.get("PlateTheme.ToolBar.innerGap");
				int padding = innerGap instanceof Integer ? (Integer) innerGap : 2;
				plate((JToolBar) component, new Insets(gap, gap, 0, gap), padding, arc, "PlateTheme.ToolBar");
				decorated = true;
			} else if (component instanceof JSplitPane) {
				JSplitPane splitPane = (JSplitPane) component;
				splitPane.setOpaque(false);
				// navigation left, pages right; the gap between is the divider of the JSplitPane
				if (splitPane.getLeftComponent() instanceof JTabbedPane) {
					plate((JTabbedPane) splitPane.getLeftComponent(), new Insets(gap, gap, gap, 0), 4, arc, "PlateTheme.Plate");
				}
				if (splitPane.getRightComponent() instanceof JTabbedPane) {
					plate((JTabbedPane) splitPane.getRightComponent(), new Insets(gap, 0, gap, gap), 4, arc, "PlateTheme.Plate");
				}
				decorated = true;
			}
		}
		if (decorated) {
			((JComponent) contentPane).setOpaque(false);
			frame.getRootPane().putClientProperty(PLATE_FRAME, Boolean.TRUE);
			frame.getRootPane().revalidate();
			frame.getRootPane().repaint();
		}
	}

	// SwingTab sets the client property "page" on the outermost container of a page
	private static void flattenPage(JComponent component) {
		if (component.getClientProperty("page") == null || !isPlateLaf()) {
			return;
		}
		if (component instanceof JScrollPane) {
			((JScrollPane) component).setBorder(BorderFactory.createEmptyBorder());
		} else if (component instanceof JPanel && component.getComponentCount() == 0) {
			component.setOpaque(false);
		}
		for (Container parent = component.getParent(); parent != null && !(parent instanceof JTabbedPane); parent = parent.getParent()) {
			// FlatInternalFrameUI fills a JInternalFrame (EditablePanel) even if not opaque, except it was set explicitly
			if (parent instanceof JPanel || parent instanceof JInternalFrame) {
				((JComponent) parent).setOpaque(false);
			}
		}
	}

	private static boolean isPlateLaf() {
		return UIManager.getLookAndFeel() instanceof PlateLaf;
	}

	private static void plate(JComponent component, Insets margin, int padding, int arc, String prefix) {
		component.setOpaque(false);
		component.setBorder(new PlateBorder(margin, padding, arc, prefix));
	}
}
