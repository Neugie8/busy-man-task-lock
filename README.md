# Task Lock Rules

A RuneLite plugin for OS Neugie's task-locked Ironman series. It runs **alongside Collection Log Master**: that plugin still rolls the task, and this one enforces the house rules.

## What it does

- **Reroll counter:** 1 earned reroll per 5 completed tasks, hold up to 2 (both changeable in settings). Progress doesn't bank up while you're at the cap.
- **Chat veto:** one free reroll per stream. Press "New stream" at the start of each stream to give chat its veto back.
- **Free minigame skips:** if the current task names a free-skip minigame (Castle Wars, Volcanic Mine, Shades of Mort'ton and so on), the panel and overlay say FREE SKIP and the skip button lights up. Allowed minigames show "must be done".
- **Quest Gate:** Desert Treasure II stays locked. Setting a task that mentions Vardorvis, Duke Sucellus, the Leviathan, the Whisperer or their uniques opens it as a quest arc. Marking the arc complete gives a bonus reroll.
- **Reroll log:** every reroll and skip is saved with the date, task, type and rerolls left.
- **Stream overlay:** current task, tasks done, rerolls, veto status, your latest kill count and your latest new collection log slot (read from game chat).

All lists (minigames, Quest Gate triggers) can be edited in the plugin's settings.

## How to use it on stream

1. Roll a task in Collection Log Master.
2. Paste the task text into the Task Lock Rules side panel and press **Set**.
3. When you finish it, press **Task complete** here and complete it in Collection Log Master too.
4. To reroll: press the matching reroll button here, then do the Collection Log Master reroll steps (complete, roll the new task, mark the old one incomplete).

## Building and testing it

You need JDK 11 or newer and IntelliJ IDEA (Community is free).

1. Make a copy of RuneLite's official plugin template: https://gh.ali360.cloudns.ch/runelite/example-plugin
2. Replace its `src` folder, `build.gradle`, `settings.gradle` and `runelite-plugin.properties` with the ones in this folder.
3. Open the folder in IntelliJ and let Gradle finish loading.
4. Run `TaskLockRulesPluginTest` (under `src/test`). It opens a RuneLite window in developer mode with the plugin loaded.

This only runs on your computer. To make it available to everyone (and inside the normal RuneLite launcher), submit it to the RuneLite Plugin Hub, where it gets reviewed first.

## Jagex rules

The plugin never clicks, types or moves anything in the game. It only reads chat messages and shows panels and overlays, which is what the Plugin Hub allows.
