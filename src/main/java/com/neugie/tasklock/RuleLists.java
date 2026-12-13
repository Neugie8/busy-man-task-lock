package com.neugie.tasklock;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Matches a task's text against the comma-separated lists in the config.
 */
public final class RuleLists
{
	private RuleLists()
	{
	}

	public static List<String> parse(String csv)
	{
		List<String> out = new ArrayList<>();
		if (csv == null)
		{
			return out;
		}
		for (String part : csv.split(","))
		{
			String trimmed = part.trim();
			if (!trimmed.isEmpty())
			{
				out.add(trimmed);
			}
		}
		return out;
	}

	/** Returns the first list entry that the task mentions, or null. */
	public static String firstMatch(String task, String csv)
	{
		String haystack = normalize(task);
		if (haystack.isEmpty())
		{
			return null;
		}
		for (String entry : parse(csv))
		{
			if (haystack.contains(normalize(entry)))
			{
				return entry;
			}
		}
		return null;
	}

	/** Lower case, curly apostrophes made straight, so "Mort’ton" matches "Mort'ton". */
	static String normalize(String s)
	{
		if (s == null)
		{
			return "";
		}
		return s.replace('’', '\'')
			.replace('‘', '\'')
			.toLowerCase(Locale.ROOT)
			.trim();
	}
}
