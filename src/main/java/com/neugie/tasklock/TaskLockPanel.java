package com.neugie.tasklock;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * The side panel: set the rolled task, mark it done, spend rerolls and read the log.
 */
public class TaskLockPanel extends PluginPanel
{
	private static final int LOG_LINES = 10;

	private final TaskLockRulesPlugin plugin;
	private final TaskLockRulesConfig config;

	private final JTextField taskField = new JTextField();
	private final JLabel taskLabel = new JLabel();
	private final JLabel statusLabel = new JLabel();
	private final JLabel rerollLabel = new JLabel();
	private final JLabel vetoLabel = new JLabel();
	private final JLabel gateLabel = new JLabel();

	private final JButton completeButton = new JButton("Task complete");
	private final JButton earnedButton = new JButton("Use earned reroll");
	private final JButton vetoButton = new JButton("Chat veto reroll");
	private final JButton arcRerollButton = new JButton("Use quest arc reroll");
	private final JButton skipButton = new JButton("Free minigame skip");
	private final JButton arcCompleteButton = new JButton("Quest arc complete");
	private final JButton newStreamButton = new JButton("New stream (reset veto)");

	private final JTextArea minigameArea = new JTextArea();
	private final JTextArea logArea = new JTextArea();

	TaskLockPanel(TaskLockRulesPlugin plugin, TaskLockRulesConfig config)
	{
		super();
		this.plugin = plugin;
		this.config = config;

		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

		add(header("Current task"));
		JPanel setRow = new JPanel(new BorderLayout(4, 0));
		setRow.setBackground(ColorScheme.DARK_GRAY_COLOR);
		JButton setButton = new JButton("Set");
		setButton.addActionListener(e ->
		{
			plugin.setCurrentTask(taskField.getText());
			taskField.setText("");
		});
		taskField.addActionListener(e -> setButton.doClick());
		taskField.setToolTipText("Paste the task Collection Log Master rolled, then press Set");
		setRow.add(taskField, BorderLayout.CENTER);
		setRow.add(setButton, BorderLayout.EAST);
		setRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
		add(setRow);
		add(Box.createVerticalStrut(4));
		add(wrapLabel(taskLabel));
		add(wrapLabel(statusLabel));

		add(Box.createVerticalStrut(8));
		add(header("Rerolls"));
		add(wrapLabel(rerollLabel));
		add(wrapLabel(vetoLabel));
		add(buttonGrid(completeButton, earnedButton, vetoButton, arcRerollButton, skipButton, newStreamButton));

		add(Box.createVerticalStrut(8));
		add(header("Quest Gate"));
		add(wrapLabel(gateLabel));
		add(buttonGrid(arcCompleteButton));

		add(Box.createVerticalStrut(8));
		add(header("Minigame list"));
		add(textBlock(minigameArea));

		add(Box.createVerticalStrut(8));
		add(header("Reroll log (latest first)"));
		add(textBlock(logArea));

		add(Box.createVerticalStrut(8));
		JButton resetButton = new JButton("Reset everything");
		resetButton.setForeground(new Color(230, 80, 80));
		resetButton.addActionListener(e ->
		{
			int answer = JOptionPane.showConfirmDialog(this,
				"Reset tasks, rerolls, the Quest Gate and the reroll log? This can't be undone.",
				"Task Lock Rules", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
			if (answer == JOptionPane.YES_OPTION)
			{
				plugin.resetAll();
			}
		});
		add(buttonGrid(resetButton));

		completeButton.addActionListener(e -> plugin.completeTask());
		earnedButton.addActionListener(e -> plugin.useEarnedReroll());
		vetoButton.addActionListener(e -> plugin.useChatVeto());
		arcRerollButton.addActionListener(e -> plugin.useQuestArcReroll());
		skipButton.addActionListener(e -> plugin.skipMinigame());
		arcCompleteButton.addActionListener(e -> plugin.completeQuestArc());
		newStreamButton.addActionListener(e -> plugin.newStream());

		refresh();
	}

	/** Re-reads the plugin state. Always called on the Swing thread. */
	void refresh()
	{
		RulesState s = plugin.snapshot();

		taskLabel.setText(html(s.currentTask.isEmpty() ? "No task set. Roll one in Collection Log Master." : s.currentTask));

		String skip = plugin.freeSkipMatch();
		String allowed = plugin.allowedMinigameMatch();
		String grind = plugin.grindMinigameMatch();
		if (skip != null)
		{
			statusLabel.setText(html("<font color='#5adc5a'>Free skip: " + skip + "</font>"));
		}
		else if (allowed != null)
		{
			statusLabel.setText(html("<font color='#ff9628'>Allowed minigame (" + allowed + "): must be done</font>"));
		}
		else if (grind != null)
		{
			statusLabel.setText(html("Grind-slot minigame: " + grind));
		}
		else
		{
			statusLabel.setText("");
		}

		int untilNext = plugin.tasksUntilNextReroll();
		rerollLabel.setText(html("Tasks done: " + s.tasksCompleted
			+ "<br>Earned rerolls: " + s.earnedRerolls + " / " + config.maxRerolls()
			+ (untilNext < 0 ? " (at max)" : " (next in " + untilNext + ")")
			+ "<br>Quest arc rerolls: " + s.questArcRerolls));
		vetoLabel.setText(html("Chat veto this stream: " + (s.chatVetoUsed ? "used" : "ready")));
		gateLabel.setText(html(config.gatedQuest() + ": " + s.questGateStatus.getLabel()));

		boolean hasTask = !s.currentTask.isEmpty();
		completeButton.setEnabled(hasTask);
		earnedButton.setEnabled(plugin.canUseEarnedReroll());
		vetoButton.setEnabled(plugin.canUseChatVeto());
		arcRerollButton.setEnabled(plugin.canUseQuestArcReroll());
		skipButton.setEnabled(plugin.canSkipMinigame());
		arcCompleteButton.setEnabled(s.questGateStatus == RulesState.QuestGateStatus.OPEN);

		minigameArea.setText("Allowed (must do):\n" + bullets(config.allowedMinigames())
			+ "\nGrind slot:\n" + bullets(config.grindMinigames())
			+ "\nFree skips:\n" + bullets(config.freeSkipMinigames()));

		StringBuilder log = new StringBuilder();
		List<RulesState.RerollEntry> entries = s.rerollLog;
		for (int i = 0; i < Math.min(LOG_LINES, entries.size()); i++)
		{
			RulesState.RerollEntry e = entries.get(i);
			log.append(e.date).append("  ").append(e.type).append('\n')
				.append("  ").append(e.task).append('\n')
				.append("  Rerolls left: ").append(e.rerollsLeft).append('\n');
		}
		logArea.setText(log.length() == 0 ? "No rerolls yet." : log.toString());

		revalidate();
		repaint();
	}

	private static String bullets(String csv)
	{
		StringBuilder sb = new StringBuilder();
		for (String item : RuleLists.parse(csv))
		{
			sb.append("  • ").append(item).append('\n');
		}
		return sb.toString();
	}

	private static String html(String text)
	{
		return "<html><body style='width:180px'>" + text + "</body></html>";
	}

	private static JLabel header(String text)
	{
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeBoldFont());
		label.setForeground(new Color(255, 200, 60));
		label.setAlignmentX(Component.LEFT_ALIGNMENT);
		label.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
		return label;
	}

	private static JPanel wrapLabel(JLabel label)
	{
		JPanel p = new JPanel(new BorderLayout());
		p.setBackground(ColorScheme.DARK_GRAY_COLOR);
		p.add(label, BorderLayout.CENTER);
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		return p;
	}

	private static JPanel buttonGrid(JButton... buttons)
	{
		JPanel p = new JPanel(new GridLayout(0, 1, 0, 4));
		p.setBackground(ColorScheme.DARK_GRAY_COLOR);
		p.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
		for (JButton b : buttons)
		{
			b.setFocusPainted(false);
			p.add(b);
		}
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		return p;
	}

	private static JTextArea textBlock(JTextArea area)
	{
		area.setEditable(false);
		area.setLineWrap(true);
		area.setWrapStyleWord(true);
		area.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		area.setForeground(Color.LIGHT_GRAY);
		area.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
		area.setAlignmentX(Component.LEFT_ALIGNMENT);
		return area;
	}
}
