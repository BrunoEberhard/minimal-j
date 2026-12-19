package org.minimalj.theme.office;

import org.minimalj.theme.light.PlateLaf;

/**
 * Look&amp;Feel of the theme "Office" for the swing frontend after Microsoft Fluent 2, counterpart of office.css: tool
 * bar, navigation and content as white cards with light shadow on a bright gray surface, brand blue as accent, small
 * round corners.
 */
public class OfficeLaf extends PlateLaf {
	private static final long serialVersionUID = 1L;

	public static final String NAME = "Minimal-J Office";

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
		return setupTheme(new OfficeLaf());
	}
}
