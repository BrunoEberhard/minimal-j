package org.minimalj.theme.light;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.fonts.inter.FlatInterFont;

/**
 * Look&amp;Feel of the theme "Light" for the swing frontend, counterpart of light.css: almost white surfaces, tool bar,
 * navigation and content separated by lines of 1px, font Inter, blue as accent. The plates have no round corners and a
 * gap of 1px, the background between has the color of the lines.
 * <p>
 * Needs the library flatlaf-fonts-inter.
 */
public class LightLaf extends PlateLaf {
	private static final long serialVersionUID = 1L;

	public static final String NAME = "Minimal-J Light";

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
		FlatInterFont.install();
		FlatLaf.setPreferredFontFamily(FlatInterFont.FAMILY);
		FlatLaf.setPreferredLightFontFamily(FlatInterFont.FAMILY_LIGHT);
		FlatLaf.setPreferredSemiboldFontFamily(FlatInterFont.FAMILY_SEMIBOLD);
		return setupTheme(new LightLaf());
	}
}
