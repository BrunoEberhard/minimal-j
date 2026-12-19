package org.minimalj.theme.light;

import java.awt.Color;

import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLightLaf;

/**
 * Base for a Look&amp;Feel which shows tool bar, navigation and content of the swing frontend as plates in plain colors.
 * The values are in a properties file with the name of the extending class, FlatLaf loads it by the name of the class.
 * The keys for the plates start with "PlateTheme.", see LightLaf.properties.
 */
public abstract class PlateLaf extends FlatLightLaf {
	private static final long serialVersionUID = 1L;

	/**
	 * Sets the Look&amp;Feel. Must be called before the first window is opened. Otherwise tool bar, navigation and
	 * content are not shown as plates.
	 * 
	 * @param laf the Look&amp;Feel to set
	 * @return false if the Look&amp;Feel could not be set
	 */
	protected static boolean setupTheme(PlateLaf laf) {
		if (!setup(laf)) {
			return false;
		}
		// The SwingFrontend puts these colors directly in the UIManager (setUIManagerProperties). There they have
		// priority over the values of the properties file and have to be replaced.
		for (String key : new String[] { "Group.Background", "Group.BorderColor", "Table.background", "Table.gridColor",
				"Action.forground" }) {
			Color color = UIManager.getLookAndFeelDefaults().getColor("PlateTheme." + key);
			UIManager.put(key, color);
		}
		PlateFrameDecorator.install();
		return true;
	}
}
