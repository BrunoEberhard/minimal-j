package org.minimalj.theme.metal;

import java.awt.Color;

import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLightLaf;

/**
 * Look&amp;Feel of the theme "Metal" for the swing frontend, counterpart of metal.css: surfaces in aluminium gray,
 * buttons with a glossy gradient, steel blue as accent. The values are in MetalLaf.properties, FlatLaf loads them by
 * the name of the class.
 */
public class MetalLaf extends FlatLightLaf {
	private static final long serialVersionUID = 1L;

	public static final String NAME = "Minimal-J Metal";

	@Override
	public String getName() {
		return NAME;
	}

	/**
	 * Sets the Look&amp;Feel. Must be called before the first window is opened, for example in
	 * Application.initFrontend(). Otherwise tool bar, navigation and content are not shown as plates.
	 * 
	 * @return false if the Look&amp;Feel could not be set
	 */
	public static boolean setup() {
		return setupTheme(new MetalLaf());
	}

	/**
	 * Sets the Look&amp;Feel and does what a variant of this theme needs in addition
	 * 
	 * @param laf the Look&amp;Feel to set
	 * @return false if the Look&amp;Feel could not be set
	 */
	protected static boolean setupTheme(MetalLaf laf) {
		if (!setup(laf)) {
			return false;
		}
		// The SwingFrontend puts these colors directly in the UIManager (setUIManagerProperties). There they have
		// priority over the values of the properties file and have to be replaced.
		for (String key : new String[] { "Group.Background", "Group.BorderColor", "Table.background", "Table.gridColor",
				"Action.forground" }) {
			Color color = UIManager.getLookAndFeelDefaults().getColor("MetalTheme." + key);
			UIManager.put(key, color);
		}
		MetalFrameDecorator.install();
		return true;
	}
}
