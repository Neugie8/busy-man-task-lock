package com.neugie.tasklock;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything the plugin remembers between sessions. Saved as JSON in the RuneLite config.
 */
public class RulesState
{
	public String currentTask = "";
	public int tasksCompleted = 0;
	/** Tasks completed since the last reroll was earned (or since the cap was hit). */
	public int progressToNextReroll = 0;
	public int earnedRerolls = 0;
	/** Rerolls from finished quest arcs. These sit outside the earned cap. */
	public int questArcRerolls = 0;
	public boolean chatVetoUsed = false;
	public QuestGateStatus questGateStatus = QuestGateStatus.LOCKED;
	public String lastKillCount = "";
	public String lastLogSlot = "";
	public List<RerollEntry> rerollLog = new ArrayList<>();

	public int totalRerolls()
	{
		return earnedRerolls + questArcRerolls;
	}

	public enum QuestGateStatus
	{
		LOCKED("Locked"),
		OPEN("Open: quest arc"),
		COMPLETE("Arc complete");

		private final String label;

		QuestGateStatus(String label)
		{
			this.label = label;
		}

		public String getLabel()
		{
			return label;
		}
	}

	public static class RerollEntry
	{
		public String date;
		public String task;
		public String type;
		public int rerollsLeft;

		public RerollEntry(String date, String task, String type, int rerollsLeft)
		{
			this.date = date;
			this.task = task;
			this.type = type;
			this.rerollsLeft = rerollsLeft;
		}
	}
}
