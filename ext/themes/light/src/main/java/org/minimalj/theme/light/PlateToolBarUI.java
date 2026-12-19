package org.minimalj.theme.light;

import java.awt.Component;
import java.awt.Graphics;

import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.plaf.ComponentUI;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.ui.FlatToolBarUI;

/**
 * Like FlatToolBarUI, but the tool bar has a line at the bottom and the label in it is transparent.
 */
public class PlateToolBarUI extends FlatToolBarUI {

	public static ComponentUI createUI(JComponent c) {
		return new PlateToolBarUI();
	}

	@Override
	public void update(Graphics g, JComponent c) {
		if (c.isOpaque()) {
			PlatePainter.paintBar(g, c.getWidth(), c.getHeight(), "PlateTheme.ToolBar", true);
		}
		makeLabelFieldsTransparent(c);
		paint(g, c);
	}

	// SwingToolBar uses a not editable text field as label (indexLabel). Its background would stand out from the tool bar.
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
