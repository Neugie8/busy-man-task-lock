package com.neugie.tasklock;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup(TaskLockRulesPlugin.CONFIG_GROUP)
public interface TaskLockRulesConfig extends Config
{
	@ConfigSection(
		name = "Rerolls",
		description = "How rerolls are earned and held",
		position = 0
	)
	String rerollSection = "rerolls";

	@ConfigSection(
		name = "Minigames",
		description = "Which minigames are allowed, grind options or free skips",
		position = 1
	)
	String minigameSection = "minigames";

	@ConfigSection(
		name = "Quest Gate",
		description = "Quests that stay locked until a task forces them",
		position = 2
	)
	String questGateSection = "questGate";

	@ConfigSection(
		name = "Overlay",
		description = "What the stream overlay shows",
		position = 3
	)
	String overlaySection = "overlay";

	// ---- Rerolls ----

	@Range(min = 1, max = 50)
	@ConfigItem(
		keyName = "tasksPerReroll",
		name = "Tasks per reroll",
		description = "Completed tasks needed to earn one reroll",
		section = rerollSection,
		position = 0
	)
	default int tasksPerReroll()
	{
		return 5;
	}

	@Range(min = 1, max = 10)
	@ConfigItem(
		keyName = "maxRerolls",
		name = "Max earned rerolls",
		description = "Most earned rerolls you can hold at once",
		section = rerollSection,
		position = 1
	)
	default int maxRerolls()
	{
		return 2;
	}

	@ConfigItem(
		keyName = "skipsCountAsCompleted",
		name = "Skips count toward rerolls",
		description = "Whether a free minigame skip counts as a completed task for earning rerolls",
		section = rerollSection,
		position = 2
	)
	default boolean skipsCountAsCompleted()
	{
		return false;
	}

	// ---- Minigames ----

	@ConfigItem(
		keyName = "allowedMinigames",
		name = "Allowed minigames",
		description = "Comma-separated. Real account upgrades: these tasks must be done.",
		section = minigameSection,
		position = 0
	)
	default String allowedMinigames()
	{
		return "Magic Training Arena, Barbarian Assault, Guardians of the Rift, Hallowed Sepulchre";
	}

	@ConfigItem(
		keyName = "grindMinigames",
		name = "Grind minigames",
		description = "Comma-separated. Skilling minigames that suit the off-stream Grind slot.",
		section = minigameSection,
		position = 1
	)
	default String grindMinigames()
	{
		return "Giants' Foundry, Mastering Mixology, Tithe Farm, Mahogany Homes, Temple Trekking";
	}

	@ConfigItem(
		keyName = "freeSkipMinigames",
		name = "Free-skip minigames",
		description = "Comma-separated. Tasks from these can be skipped without spending a reroll.",
		section = minigameSection,
		position = 2
	)
	default String freeSkipMinigames()
	{
		return "Castle Wars, Clan Wars, Soul Wars, Last Man Standing, Trouble Brewing, Gnome Restaurant, "
			+ "Brimhaven Agility Arena, Shades of Mort'ton, Volcanic Mine";
	}

	// ---- Quest Gate ----

	@ConfigItem(
		keyName = "gatedQuest",
		name = "Gated quest",
		description = "The quest that stays locked until a task forces it",
		section = questGateSection,
		position = 0
	)
	default String gatedQuest()
	{
		return "Desert Treasure II";
	}

	@ConfigItem(
		keyName = "questGateTriggers",
		name = "Unlock triggers",
		description = "Comma-separated. A task mentioning any of these opens the Quest Gate.",
		section = questGateSection,
		position = 1
	)
	default String questGateTriggers()
	{
		return "Vardorvis, Duke Sucellus, Leviathan, Whisperer, Ultor, Magus, Venator, Bellator, "
			+ "Virtus, Soulreaper, Desert Treasure II";
	}

	// ---- Overlay ----

	@ConfigItem(
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Show the task and reroll overlay in game",
		section = overlaySection,
		position = 0
	)
	default boolean showOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showKillCount",
		name = "Show last kill count",
		description = "Show the most recent kill count message on the overlay",
		section = overlaySection,
		position = 1
	)
	default boolean showKillCount()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showLastLogSlot",
		name = "Show last log slot",
		description = "Show the most recent collection log item on the overlay",
		section = overlaySection,
		position = 2
	)
	default boolean showLastLogSlot()
	{
		return true;
	}
}
