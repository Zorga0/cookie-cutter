package com.cookiecutter;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class CookieCutterPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(CookieCutterPlugin.class);
		RuneLite.main(args);
	}
}