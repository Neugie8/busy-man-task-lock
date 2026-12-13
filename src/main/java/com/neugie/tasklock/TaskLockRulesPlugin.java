package com.neugie.tasklock;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.inject.Provides;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "Task Lock Rules",
	description = "House rules for a task-locked account: rerolls, chat vetoes, minigame skips and the Quest Gate",
	tags = {"task", "taskman", "tasklock", "collection", "log", "reroll", "stream"}
)
public class TaskLockRulesPlugin extends Plugin
{
	static final String CONFIG_GROUP = "tasklockrules";
	private static final String STATE_KEY = "state";

	// "Your Vorkath kill count is: 12." / "Your completed Chambers of Xeric count is: 7." / "Your Barrows chest count is: 310."
	private static final Pattern KILL_COUNT = Pattern.compile("^Your (?:completed )?(.+?) count is:? ([\\d,]+)");
	private static final Pattern LOG_SLOT = Pattern.compile("New item added to your collection log: (.+)");

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ConfigManager configManager;

	@Inject
	private Gson gson;

	@Inject
	private TaskLockRulesConfig config;

	@Inject
	private TaskLockOverlay overlay;

	private RulesState state = new RulesState();
	private TaskLockPanel panel;
	private NavigationButton navButton;

	@Provides
	TaskLockRulesConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(TaskLockRulesConfig.class);
	}

	@Override
	protected void startUp()
	{
		loadState();
		panel = new TaskLockPanel(this, config);
		navButton = NavigationButton.builder()
			.tooltip("Task Lock Rules")
			.icon(buildIcon())
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
		overlayManager.add(overlay);
		refreshPanel();
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		clientToolbar.removeNavigation(navButton);
		panel = null;
		navButton = null;
	}

	// ---------------------------------------------------------------- events

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM)
		{
			return;
		}

		String message = Text.removeTags(event.getMessage());

		Matcher kc = KILL_COUNT.matcher(message);
		if (kc.find())
		{
			String name = kc.group(1).replaceAll("(?i) kill$", "");
			synchronized (this)
			{
				state.lastKillCount = name + ": " + kc.group(2);
			}
			saveAndRefresh();
			return;
		}

		Matcher log = LOG_SLOT.matcher(message);
		if (log.find())
		{
			synchronized (this)
			{
				state.lastLogSlot = log.group(1).trim();
			}
			saveAndRefresh();
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (CONFIG_GROUP.equals(event.getGroup()) && !STATE_KEY.equals(event.getKey()))
		{
			refreshPanel();
		}
	}

	// ----------------------------------------------------------------- rules

	/** Called when you paste in the task Collection Log Master just rolled. */
	public synchronized void setCurrentTask(String task)
	{
		state.currentTask = task == null ? "" : task.trim();
		if (state.questGateStatus == RulesState.QuestGateStatus.LOCKED && questGateTrigger() != null)
		{
			state.questGateStatus = RulesState.QuestGateStatus.OPEN;
			announce("The Quest Gate is open: " + config.gatedQuest() + " is now a quest arc.");
		}
		saveAndRefresh();
	}

	/** Task finished in Collection Log Master. Counts toward the next earned reroll. */
	public synchronized void completeTask()
	{
		state.tasksCompleted++;
		countTowardReroll();
		state.currentTask = "";
		saveAndRefresh();
	}

	private void countTowardReroll()
	{
		if (state.earnedRerolls >= config.maxRerolls())
		{
			// At the cap: progress doesn't bank up past it.
			state.progressToNextReroll = 0;
			return;
		}
		state.progressToNextReroll++;
		if (state.progressToNextReroll >= config.tasksPerReroll())
		{
			state.progressToNextReroll = 0;
			state.earnedRerolls++;
			announce("Reroll earned! You now hold " + state.totalRerolls() + ".");
		}
	}

	public synchronized boolean canUseEarnedReroll()
	{
		return state.earnedRerolls > 0 && !state.currentTask.isEmpty();
	}

	public synchronized boolean canUseQuestArcReroll()
	{
		return state.questArcRerolls > 0 && !state.currentTask.isEmpty();
	}

	public synchronized boolean canUseChatVeto()
	{
		return !state.chatVetoUsed && !state.currentTask.isEmpty();
	}

	public synchronized boolean canSkipMinigame()
	{
		return freeSkipMatch() != null;
	}

	public synchronized void useEarnedReroll()
	{
		if (!canUseEarnedReroll())
		{
			return;
		}
		state.earnedRerolls--;
		logReroll("Earned reroll");
	}

	public synchronized void useQuestArcReroll()
	{
		if (!canUseQuestArcReroll())
		{
			return;
		}
		state.questArcRerolls--;
		logReroll("Quest arc reroll");
	}

	public synchronized void useChatVeto()
	{
		if (!canUseChatVeto())
		{
			return;
		}
		state.chatVetoUsed = true;
		logReroll("Chat veto");
	}

	public synchronized void skipMinigame()
	{
		String match = freeSkipMatch();
		if (match == null)
		{
			return;
		}
		if (config.skipsCountAsCompleted())
		{
			state.tasksCompleted++;
			countTowardReroll();
		}
		logReroll("Free minigame skip (" + match + ")");
	}

	/** Quest arc finished: the gate closes for good and you get a bonus reroll. */
	public synchronized void completeQuestArc()
	{
		if (state.questGateStatus != RulesState.QuestGateStatus.OPEN)
		{
			return;
		}
		state.questGateStatus = RulesState.QuestGateStatus.COMPLETE;
		state.questArcRerolls++;
		announce("Quest arc complete! Bonus reroll added.");
		saveAndRefresh();
	}

	/** Start of a stream: chat gets its veto back. */
	public synchronized void newStream()
	{
		state.chatVetoUsed = false;
		saveAndRefresh();
	}

	public synchronized void resetAll()
	{
		state = new RulesState();
		saveAndRefresh();
	}

	private void logReroll(String type)
	{
		String task = state.currentTask.isEmpty() ? "(no task set)" : state.currentTask;
		state.rerollLog.add(0, new RulesState.RerollEntry(
			LocalDate.now().toString(), task, type, state.totalRerolls()));
		state.currentTask = "";
		saveAndRefresh();
	}

	// --------------------------------------------------------------- lookups

	public synchronized RulesState snapshot()
	{
		RulesState copy = gson.fromJson(gson.toJson(state), RulesState.class);
		return copy == null ? new RulesState() : copy;
	}

	public synchronized String freeSkipMatch()
	{
		return RuleLists.firstMatch(state.currentTask, config.freeSkipMinigames());
	}

	public synchronized String allowedMinigameMatch()
	{
		return RuleLists.firstMatch(state.currentTask, config.allowedMinigames());
	}

	public synchronized String grindMinigameMatch()
	{
		return RuleLists.firstMatch(state.currentTask, config.grindMinigames());
	}

	private String questGateTrigger()
	{
		return RuleLists.firstMatch(state.currentTask, config.questGateTriggers());
	}

	public synchronized int tasksUntilNextReroll()
	{
		if (state.earnedRerolls >= config.maxRerolls())
		{
			return -1;
		}
		return config.tasksPerReroll() - state.progressToNextReroll;
	}

	// ----------------------------------------------------------- persistence

	private void loadState()
	{
		String json = configManager.getConfiguration(CONFIG_GROUP, STATE_KEY);
		RulesState loaded = null;
		if (json != null && !json.isEmpty())
		{
			try
			{
				loaded = gson.fromJson(json, RulesState.class);
			}
			catch (JsonSyntaxException e)
			{
				log.warn("Couldn't read saved Task Lock Rules state, starting fresh", e);
			}
		}
		state = loaded == null ? new RulesState() : loaded;
		if (state.currentTask == null)
		{
			state.currentTask = "";
		}
		if (state.rerollLog == null)
		{
			state.rerollLog = new ArrayList<>();
		}
		if (state.questGateStatus == null)
		{
			state.questGateStatus = RulesState.QuestGateStatus.LOCKED;
		}
		if (state.lastKillCount == null)
		{
			state.lastKillCount = "";
		}
		if (state.lastLogSlot == null)
		{
			state.lastLogSlot = "";
		}
	}

	private void saveAndRefresh()
	{
		String json;
		synchronized (this)
		{
			json = gson.toJson(state);
		}
		configManager.setConfiguration(CONFIG_GROUP, STATE_KEY, json);
		refreshPanel();
	}

	private void refreshPanel()
	{
		TaskLockPanel p = panel;
		if (p != null)
		{
			SwingUtilities.invokeLater(p::refresh);
		}
	}

	/** Puts a line in the game chat box, if you're logged in. */
	private void announce(String message)
	{
		clientThread.invokeLater(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "[Task Lock] " + message, null);
			}
		});
	}

	private static BufferedImage buildIcon()
	{
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		// Padlock: shackle and body
		g.setColor(new Color(220, 180, 60));
		g.setStroke(new BasicStroke(2f));
		g.drawArc(4, 1, 8, 9, 0, 180);
		g.fillRoundRect(2, 7, 12, 8, 3, 3);
		g.setColor(new Color(60, 40, 10));
		g.fillOval(7, 9, 2, 3);
		g.dispose();
		return img;
	}
}
