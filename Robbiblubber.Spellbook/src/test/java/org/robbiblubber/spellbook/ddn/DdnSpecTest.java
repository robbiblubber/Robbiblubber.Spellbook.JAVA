package org.robbiblubber.spellbook.ddn;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;



/**
 * Tests the samples of the ddn specification and files written by the .NET library.
 */
public class DdnSpecTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Reads the representations described in the specification.
	 */
	@Test
	public void representations()
	{
		DdnElement ddn = Ddn.create("""
			sep = \\,; sp = \\_; av = 6.02214076E+23; b1 = yes; b2 = OFF; day = friday;
			z = 2026-10-19T10:00Z; o = 2026-10-19 10:00+0200; due = 2026-10-19;
			start = 08:30:00; timeout = 1.12:00:00; arr = Peter, 2, \\0, Mary;
			id = 9b2e4c4a-6f1d-4a8e-9c1e-2f0d6b1a7c33; web = https:\\/\\/robbiblubber.org; n = \\0;
			""");

		assertEquals(',', ddn.get("sep").get(Character.class));
		assertEquals(' ', ddn.get("sp").get(Character.class));
		assertEquals(6.02214076E+23, ddn.get("av").getDouble());
		assertTrue(ddn.get("b1").getBoolean());
		assertFalse(ddn.get("b2").getBoolean(true));
		assertEquals(DayOfWeek.FRIDAY, ddn.get("day").get(DayOfWeek.class));
		assertEquals(Instant.parse("2026-10-19T10:00:00Z"), ddn.get("z").get(Instant.class));
		assertEquals(ZoneOffset.ofHours(2), ddn.get("o").get(OffsetDateTime.class).getOffset());
		assertEquals(LocalDate.of(2026, 10, 19), ddn.get("due").get(LocalDate.class));
		assertEquals(LocalTime.of(8, 30), ddn.get("start").get(LocalTime.class));
		assertEquals(Duration.ofHours(36), ddn.get("timeout").get(Duration.class));
		assertArrayEquals(new String[] { "Peter", "2", null, "Mary" }, ddn.get("arr").getStringArray());
		assertEquals("https://robbiblubber.org", ddn.get("web").getString());
		assertTrue(ddn.get("n").isNull());
	}


	/**
	 * Reads a file in the format of version 3.1 as written by .NET.
	 */
	@Test
	public void readVersion31File()
	{
		DdnElement ddn = Ddn.create("""
			state = 2;
			when = 2024-05-06 07:08:09.010+02:00;
			empty = \\0;
			path = c:\\\\temp\\/x;

			layout
			{
				main
				{
					pos = 10, 20;
					size = 800, 600;
					state = 2;
				}
			}
			""");

		assertEquals(DayOfWeek.WEDNESDAY, ddn.get("state").get(DayOfWeek.class));
		assertEquals(Instant.parse("2024-05-06T05:08:09.010Z"), ddn.get("when").get(Instant.class));
		assertTrue(ddn.get("empty").isNull());
		assertNull(ddn.get("empty").get(String.class));
		assertEquals("c:\\temp/x", ddn.get("path").getString());
		assertArrayEquals(new int[] { 10, 20 }, ddn.get("layout").get("main").get("pos").getIntArray());
	}


	/**
	 * Uses the pattern of the recent list store.
	 */
	@Test
	public void patternRecentListStore()
	{
		DdnElement cfg = Ddn.create();
		String section = "recent/files/";

		for(int i = 0; i < 2; i++)
		{
			String entry = section + "[" + i + "]/";
			cfg.set(entry + "key", "file" + i);
			cfg.set(entry + "pinned", ((i == 0) ? 1 : 0));
		}
		cfg.set(section + "length", 2);

		DdnElement read = Ddn.create(cfg.toString());
		assertEquals(2, read.get(section + "length").getInt());
		assertEquals("file1", read.get(section + "[1]/key").getString());
		assertEquals(1, read.get(section + "[0]/pinned").getInt());
		assertEquals(0, read.get(section + "format").getInt());
	}


	/**
	 * Uses the pattern of the window layout store.
	 */
	@Test
	public void patternWindowLayoutStore()
	{
		DdnElement cfg = Ddn.create();
		cfg.get("layout").get("main").set("window", new int[] { 1, 2, 3, 4, 0, 2 });
		cfg.get("layout").get("main").set("split", new int[] { 120 });
		cfg.get("layout").get("other").set("window", new int[] { 5 });

		DdnElement section = Ddn.create(cfg.toString()).get("layout").get("main");
		assertArrayEquals(new int[] { 1, 2, 3, 4, 0, 2 }, section.get("window").getIntArray());
		assertEquals(0, section.get("missing").getIntArray().length);
		assertEquals(2, cfg.get("layout").getElementCount());
	}
}
