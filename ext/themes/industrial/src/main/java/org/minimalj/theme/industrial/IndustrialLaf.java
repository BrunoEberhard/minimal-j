package org.minimalj.theme.industrial;

import org.minimalj.theme.metal.MetalLaf;

/**
 * Look&amp;Feel of the theme "Industrial" for the swing frontend, counterpart of industrial.css: like the theme "Metal"
 * but matte, blasted aluminium with a fine grain instead of brush strokes and with matte buttons. FlatLaf loads
 * MetalLaf.properties first and then the different values of IndustrialLaf.properties.
 */
public class IndustrialLaf extends MetalLaf {
	private static final long serialVersionUID = 1L;

	public static final String NAME = "Minimal-J Industrial";

	@Override
	public String getName() {
		return NAME;
	}

	/**
	 * Sets the Look&amp;Feel. Must be called before the first window is opened, for example in
	 * Application.initFrontend().
	 * 
	 * @return false if the Look&amp;Feel could not be set
	 */
	public static boolean setup() {
		return setupTheme(new IndustrialLaf());
	}
}
