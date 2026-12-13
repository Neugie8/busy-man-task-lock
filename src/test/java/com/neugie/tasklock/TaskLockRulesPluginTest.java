package com.neugie.tasklock;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class TaskLockRulesPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(TaskLockRulesPlugin.class);
		RuneLite.main(args);
	}
}
