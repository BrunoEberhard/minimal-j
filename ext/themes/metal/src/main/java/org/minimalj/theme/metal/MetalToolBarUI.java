package org.minimalj.theme.metal;

import java.awt.Component;
import java.awt.Graphics;

import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.plaf.ComponentUI;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.ui.FlatToolBarUI;

/**
 * Like FlatToolBarUI, but the tool bar is a metal surface with a gradient.
 */
public class MetalToolBarUI extends FlatToolBarUI {

	public static ComponentUI createUI(JComponent c) {
		return new MetalToolBarUI();
	}

	@Override
	public void update(Graphics g, JComponent c) {
		if (c.isOpaque()) {
			MetalPainter.paint(g, c.getWidth(), c.getHeight(), "MetalTheme.ToolBar", true);
		}
		makeLabelFieldsTransparent(c);
		paint(g, c);
	}

	// SwingToolBar uses a not editable text field as label (indexLabel). Its background would interrupt the gradient.
	private static void makeLabelFieldsTransparent(JComponent toolBar) {
		for (Component component : toolBar.getComponents()) {
			if (component instanceof JTextField) {
				JTextField textField = (JTextField) component;
				if (!textField.isEditable() && textField.getClientProperty(FlatClientProperties.STYLE) == null) {
					textField.putClientProperty(FlatClientProperties.STYLE, "inactiveBackground: #00000000");
				}
			}
		}
	}
}
