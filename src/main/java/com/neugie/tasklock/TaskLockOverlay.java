package com.neugie.tasklock;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

/**
 * The on-screen box for stream: current task, rerolls, veto and kill count.
 */
public class TaskLockOverlay extends OverlayPanel
{
	private static final int MAX_TASK_CHARS = 34;
	private static final Color GOLD = new Color(255, 200, 60);
	private static final Color GREEN = new Color(90, 220, 90);
	private static final Color RED = new Color(230, 80, 80);
	private static final Color ORANGE = new Color(255, 150, 40);

	private final TaskLockRulesPlugin plugin;
	private final TaskLockRulesConfig config;

	@Inject
	TaskLockOverlay(TaskLockRulesPlugin plugin, TaskLockRulesConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showOverlay())
		{
			return null;
		}

		RulesState s = plugin.snapshot();

		panelComponent.getChildren().add(TitleComponent.builder()
			.text("Task Lock")
			.color(GOLD)
			.build());

		String task = s.currentTask.isEmpty() ? "Spin it!" : shorten(s.currentTask);
		panelComponent.getChildren().add(LineComponent.builder()
			.left(task)
			.leftColor(Color.WHITE)
			.build());

		String freeSkip = plugin.freeSkipMatch();
		if (freeSkip != null)
		{
			panelComponent.getChildren().add(TitleComponent.builder()
				.text("FREE SKIP")
				.color(GREEN)
				.build());
		}
		else if (plugin.allowedMinigameMatch() != null)
		{
			panelComponent.getChildren().add(TitleComponent.builder()
				.text("Allowed minigame: no skip")
				.color(ORANGE)
				.build());
		}

		if (s.questGateStatus == RulesState.QuestGateStatus.OPEN)
		{
			panelComponent.getChildren().add(TitleComponent.builder()
				.text("QUEST GATE OPEN")
				.color(ORANGE)
				.build());
		}

		panelComponent.getChildren().add(LineComponent.builder()
			.left("Tasks done")
			.right(String.valueOf(s.tasksCompleted))
			.build());

		int untilNext = plugin.tasksUntilNextReroll();
		panelComponent.getChildren().add(LineComponent.builder()
			.left("Rerolls")
			.right(s.totalRerolls() + (untilNext < 0 ? " (max)" : " (next in " + untilNext + ")"))
			.rightColor(s.totalRerolls() > 0 ? GREEN : Color.WHITE)
			.build());

		panelComponent.getChildren().add(LineComponent.builder()
			.left("Chat veto")
			.right(s.chatVetoUsed ? "Used" : "Ready")
			.rightColor(s.chatVetoUsed ? RED : GREEN)
			.build());

		if (config.showKillCount() && !s.lastKillCount.isEmpty())
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("KC")
				.right(shorten(s.lastKillCount))
				.build());
		}

		if (config.showLastLogSlot() && !s.lastLogSlot.isEmpty())
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("New slot")
				.right(shorten(s.lastLogSlot))
				.rightColor(GOLD)
				.build());
		}

		return super.render(graphics);
	}

	private static String shorten(String text)
	{
		return text.length() <= MAX_TASK_CHARS ? text : text.substring(0, MAX_TASK_CHARS - 1) + "…";
	}
}
