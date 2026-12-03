package org.robbiblubber.spellbook.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;



/**
 * Tests for {@link CalendarOp}.
 */
public class CalendarOpTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Parses timestamps with time zone.
	 * @param s Timestamp.
	 * @param utc Expected instant.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"2024-05-01 12:00:00.000+02:00|2024-05-01T10:00:00Z",
		"2024-05-01 12:00:00-02:00|2024-05-01T14:00:00Z",
		"2024-05-01T12:00:00Z|2024-05-01T12:00:00Z",
		"2024-05-01T12:00:00.123Z|2024-05-01T12:00:00.123Z",
		"2024-05-01 12:00:00.1234567+00:00|2024-05-01T12:00:00.1234567Z",
		"2024-05-01 12:00:00.123456789+00:00|2024-05-01T12:00:00.123456789Z",
		"2024-05-01 12:00:00.5+0530|2024-05-01T06:30:00.5Z",
		"2024-05-01 12:00+01|2024-05-01T11:00:00Z",
		"' 2024-5-1 8:05:09 Z '|2024-05-01T08:05:09Z" })
	public void parseTimestampZoned(String s, String utc)
	{
		assertEquals(Instant.parse(utc), CalendarOp.parseTimestamp(s).toInstant());
		assertEquals(LocalDateTime.ofInstant(Instant.parse(utc), java.time.ZoneId.systemDefault()), CalendarOp.parseLocalTimestamp(s));
	}


	/**
	 * Parses timestamps without time zone.
	 */
	@Test
	public void parseTimestampLocal()
	{
		assertEquals(LocalDateTime.of(2024, 5, 1, 12, 0), CalendarOp.parseLocalTimestamp("2024-05-01 12:00:00"));
		assertEquals(LocalDateTime.of(2024, 5, 1, 0, 0), CalendarOp.parseLocalTimestamp("2024-05-01"));

		OffsetDateTime o = CalendarOp.parseTimestamp("2024-05-01 12:00");
		assertEquals(CalendarOp.getLocalOffset(LocalDateTime.of(2024, 5, 1, 12, 0)), o.getOffset());
	}


	/**
	 * Rejects invalid timestamps.
	 * @param s Text.
	 */
	@ParameterizedTest
	@ValueSource(strings = { "hello", "", "2024-13-01", "2024-02-30 12:00", "2024-05-01 25:00", "2024-05-01 12:00:00+" })
	public void parseTimestampInvalid(String s)
	{
		assertTrue(CalendarOp.tryParseTimestamp(s).isEmpty());
		assertThrows(DateTimeParseException.class, () -> CalendarOp.parseTimestamp(s));

		var def = LocalDateTime.of(2000, 1, 1, 0, 0);
		assertEquals(def, CalendarOp.parseLocalTimestamp(s, def));
		assertTrue(CalendarOp.tryParseTimestamp(null).isEmpty());
	}


	/**
	 * Writes timestamps.
	 */
	@Test
	public void toTimestampRoundTrip()
	{
		assertEquals("2024-05-01 12:00:00.500+00:00", CalendarOp.toTimestamp(Instant.parse("2024-05-01T12:00:00.5Z")));
		assertEquals("2024-05-01 12:00:00.007-03:30",
					 CalendarOp.toTimestamp(OffsetDateTime.of(2024, 5, 1, 12, 0, 0, 7_000_000, ZoneOffset.ofHoursMinutes(-3, -30))));

		var local = LocalDateTime.of(2024, 5, 1, 12, 0, 0, 500_000_000);
		String s = CalendarOp.toTimestamp(local);
		assertTrue(s.startsWith("2024-05-01 12:00:00.500" + ((CalendarOp.getLocalOffset(local).getTotalSeconds() < 0) ? "-" : "+")));
		assertEquals(local, CalendarOp.parseLocalTimestamp(s));
	}


	/**
	 * Parses compact dates.
	 */
	@Test
	public void parseYYYYMMDD()
	{
		assertEquals(LocalDateTime.of(2024, 5, 1, 0, 0), CalendarOp.parseYYYYMMDD("20240501"));
		assertEquals(LocalDateTime.of(2024, 5, 1, 12, 34, 56), CalendarOp.parseYYYYMMDD("20240501123456"));
		assertThrows(DateTimeParseException.class, () -> CalendarOp.parseYYYYMMDD("2024050112"));
		assertThrows(DateTimeParseException.class, () -> CalendarOp.parseYYYYMMDD("20241301"));
	}
}
