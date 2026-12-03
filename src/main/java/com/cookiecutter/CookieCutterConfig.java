package com.cookiecutter;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;

@ConfigGroup(CookieCutterConfig.GROUP)
public interface CookieCutterConfig extends Config
{
	String GROUP = "cookiecutter";

	enum Profile
	{
		PROFILE_1("Profile 1"),
		PROFILE_2("Profile 2"),
		PROFILE_3("Profile 3"),
		PROFILE_4("Profile 4"),
		PROFILE_5("Profile 5"),
		PROFILE_6("Profile 6"),
		PROFILE_7("Profile 7"),
		PROFILE_8("Profile 8"),
		PROFILE_9("Profile 9"),
		PROFILE_10("Profile 10");

		private final String name;

		Profile(String name)
		{
			this.name = name;
		}

		public int getIndex()
		{
			return ordinal() + 1;
		}

		@Override
		public String toString()
		{
			return name;
		}
	}

	@ConfigSection(
			name = "Profiles",
			description = "Saved rectangle (x,y,width,height) ",
			position = 100,
			closedByDefault = true
	)
	String rectSection = "rectSection";

	@ConfigItem(
			keyName = "activeProfile",
			name = "Active profile",
			description = "Profile",
			position = 0
	)
	default Profile activeProfile()
	{
		return Profile.PROFILE_1;
	}

	@ConfigItem(
			keyName = "toggleHotkey",
			name = "Toggle clip hotkey",
			description = "Turns the clipping on/off",
			position = 1
	)
	default Keybind toggleHotkey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
			keyName = "drawHotkey",
			name = "Draw rectangle hotkey",
			description = "Left-click-drag to create or replace cutouts; right-click-drag to add more cutouts.",
			position = 2
	)
	default Keybind drawHotkey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
			keyName = "moveHotkey",
			name = "Move window hotkey (hold)",
			description = "While held, the window follows your mouse around the screen",
			position = 4
	)
	default Keybind moveHotkey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
			keyName = "alwaysOnTopWhenClipped",
			name = "Always on top when clipped",
			description = "Keeps the window above other windows while it is clipped",
			position = 5
	)
	default boolean alwaysOnTopWhenClipped()
	{
		return true;
	}

	@ConfigItem(
			keyName = "profile1",
			name = "Profile 1",
			description = "x,y,w,h. Separate extra cutouts with ; (max 5).",
			section = rectSection,
			position = 102
	)
	default String profile1()
	{
		return "";
	}

	@ConfigItem(
			keyName = "profile2",
			name = "Profile 2",
			description = "x,y,w,h. Separate extra cutouts with ; (max 5).",
			section = rectSection,
			position = 104
	)
	default String profile2()
	{
		return "";
	}

	@ConfigItem(
			keyName = "profile3",
			name = "Profile 3",
			description = "x,y,w,h. Separate extra cutouts with ; (max 5).",
			section = rectSection,
			position = 106
	)
	default String profile3()
	{
		return "";
	}

	@ConfigItem(
			keyName = "profile4",
			name = "Profile 4",
			description = "x,y,w,h. Separate extra cutouts with ; (max 5).",
			section = rectSection,
			position = 108
	)
	default String profile4()
	{
		return "";
	}

	@ConfigItem(
			keyName = "profile5",
			name = "Profile 5",
			description = "x,y,w,h. Separate extra cutouts with ; (max 5).",
			section = rectSection,
			position = 110
	)
	default String profile5()
	{
		return "";
	}

	@ConfigItem(
			keyName = "profile6",
			name = "Profile 6",
			description = "x,y,w,h. Separate extra cutouts with ; (max 5).",
			section = rectSection,
			position = 112
	)
	default String profile6()
	{
		return "";
	}

	@ConfigItem(
			keyName = "profile7",
			name = "Profile 7",
			description = "x,y,w,h. Separate extra cutouts with ; (max 5).",
			section = rectSection,
			position = 114
	)
	default String profile7()
	{
		return "";
	}

	@ConfigItem(
			keyName = "profile8",
			name = "Profile 8",
			description = "x,y,w,h. Separate extra cutouts with ; (max 5).",
			section = rectSection,
			position = 116
	)
	default String profile8()
	{
		return "";
	}

	@ConfigItem(
			keyName = "profile9",
			name = "Profile 9",
			description = "x,y,w,h. Separate extra cutouts with ; (max 5).",
			section = rectSection,
			position = 118
	)
	default String profile9()
	{
		return "";
	}

	@ConfigItem(
			keyName = "profile10",
			name = "Profile 10",
			description = "x,y,w,h. Separate extra cutouts with ; (max 5).",
			section = rectSection,
			position = 120
	)
	default String profile10()
	{
		return "";
	}
}