package org.robbiblubber.spellbook.ddn;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;



/**
 * Tests for the conversion of ddn values.
 */
@Isolated
public class DdnValueTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Default locale before the test.
	 */
	private Locale _locale;

	/**
	 * Field providing a generic list type.
	 */
	private List<Integer> _intList;

	/**
	 * Field providing a generic set type.
	 */
	private SortedSet<Long> _longSet;

	/**
	 * Field providing a generic collection type.
	 */
	private Collection<DayOfWeek> _days;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Sets a locale with different number formats.
	 */
	@BeforeEach
	public void setUp()
	{
		_locale = Locale.getDefault();
		Locale.setDefault(Locale.GERMANY);
	}


	/**
	 * Restores the locale.
	 */
	@AfterEach
	public void tearDown()
	{
		Locale.setDefault(_locale);
	}


	/**
	 * Writes and reads numbers independent of the locale.
	 */
	@Test
	public void numbersInvariant()
	{
		DdnElement ddn = Ddn.create();
		ddn.set("i", -42).set("l", Long.MIN_VALUE).set("f", -1.5f).set("d", 3.1415926536).set("m", new BigDecimal("-1234567.891"));
		ddn.set("b", (byte) -128).set("s", (short) -32768).set("bi", new BigInteger("18446744073709551615"));

		String text = ddn.toString();
		assertTrue(text.contains("i = -42;"));
		assertTrue(text.contains("d = 3.1415926536;"));
		assertTrue(text.contains("m = -1234567.891;"));
		assertTrue(text.contains("f = -1.5;"));

		DdnElement read = Ddn.create(text);
		assertEquals(-42, read.get("i").getInt());
		assertEquals(Long.MIN_VALUE, read.get("l").getLong());
		assertEquals(-1.5f, read.get("f").get(float.class));
		assertEquals(3.1415926536, read.get("d").getDouble());
		assertEquals(new BigDecimal("-1234567.891"), read.get("m").get(BigDecimal.class));
		assertEquals((byte) -128, read.get("b").get(Byte.class));
		assertEquals((short) -32768, read.get("s").get(Short.class));
		assertEquals(new BigInteger("18446744073709551615"), read.get("bi").get(BigInteger.class));
		assertNull(read.get("bi").get(Long.class));
	}


	/**
	 * Formats floating point numbers like .NET.
	 */
	@Test
	public void floatingPointFormat()
	{
		DdnElement ddn = Ddn.create();
		ddn.set("a", 6.02214076E+23).set("b", 1e-5).set("c", 1e15).set("d", 123456789012345.0).set("e", 0.0001).set("f", -0.0);
		ddn.set("g", 1.0).set("h", 1e7f).set("i", 1234567f).set("j", 0.1f).set("k", Double.POSITIVE_INFINITY).set("l", Double.NaN);
		ddn.set("m", Double.MAX_VALUE).set("n", 1e-300);

		String text = ddn.toString(Ddn.Options.SINGLE_LINE);
		assertEquals("a = 6.02214076E+23; b = 1E-05; c = 1E+15; d = 123456789012345; e = 0.0001; f = -0; g = 1; h = 1E+07; " +
					 "i = 1234567; j = 0.1; k = Infinity; l = NaN; m = 1.7976931348623157E+308; n = 1E-300;", text);
	}


	/**
	 * Reads written doubles back exactly.
	 */
	@Test
	public void doubleRoundTrip()
	{
		double[] values = { 0.1, 1.0 / 3.0, Double.MAX_VALUE, Double.MIN_VALUE, -0.0, 1e-300, Double.NEGATIVE_INFINITY };
		DdnElement ddn = Ddn.create();
		ddn.set("v", values);

		assertArrayEquals(values, Ddn.create(ddn.toString()).get("v").getDoubleArray());
		assertEquals(0.5, Ddn.create("a = .5;").get("a").getDouble());
		assertEquals(new BigDecimal("-0.25"), Ddn.create("a = -.25;").get("a").get(BigDecimal.class));
		assertEquals(1000f, Ddn.create("a = 1e3;").get("a").get(Float.class));
		assertEquals(Double.POSITIVE_INFINITY, Ddn.create("a = ∞;").get("a").getDouble());
	}


	/**
	 * Returns defaults for invalid values.
	 */
	@Test
	public void invalidValues()
	{
		DdnElement ddn = Ddn.create("a = abc; b = 1,5; c = 99999999999; d = ; e = 0x10; f = 1d; g = ١;");

		assertEquals(0, ddn.get("a").getInt());
		assertNull(ddn.get("a").get(Integer.class));
		assertEquals(7, ddn.get("a").getInt(7));
		assertTrue(ddn.get("a").tryGet(Integer.class).isEmpty());
		assertEquals(0, ddn.get("b").getDouble());
		assertNull(ddn.get("c").get(Integer.class));
		assertEquals(99999999999L, ddn.get("c").getLong());
		assertNull(ddn.get("d").get(Integer.class));
		assertEquals("", ddn.get("d").getString());
		assertNull(ddn.get("e").get(Integer.class));
		assertNull(ddn.get("f").get(Double.class));
		assertNull(ddn.get("g").get(Integer.class));
	}


	/**
	 * Reads Boolean values.
	 */
	@Test
	public void booleans()
	{
		DdnElement ddn = Ddn.create("a = true; b = False; c = 1; d = 0; e = yes; f = no; g = maybe; h = -1; i = ON; j = off;");

		assertTrue(ddn.get("a").getBoolean());
		assertFalse(ddn.get("b").getBoolean(true));
		assertTrue(ddn.get("c").getBoolean());
		assertFalse(ddn.get("d").getBoolean(true));
		assertTrue(ddn.get("e").getBoolean());
		assertEquals(Boolean.FALSE, ddn.get("f").get(Boolean.class));
		assertNull(ddn.get("g").get(Boolean.class));
		assertTrue(ddn.get("h").getBoolean());
		assertTrue(ddn.get("i").getBoolean());
		assertFalse(ddn.get("j").getBoolean(true));

		ddn.set("x", true).set("y", false);
		assertTrue(ddn.toString().contains("x = true;"));
		assertTrue(ddn.toString().contains("y = false;"));
	}


	/**
	 * Reads written strings back.
	 */
	@Test
	public void stringsRoundTrip()
	{
		String[] values = { "plain", "  padded  ", "a=b;c,d{e}f/g\\h", "line1\r\nline2", "tab\there", "", " ", "//comment?",
							"/*x*/", "\\0", "ä€😀" };
		DdnElement ddn = Ddn.create();
		for(int i = 0; i < values.length; i++) { ddn.set("s" + i, values[i]); }

		DdnElement read = Ddn.create(ddn.toString());
		for(int i = 0; i < values.length; i++)
		{
			assertEquals(values[i].replace("\r\n", System.lineSeparator()), read.get("s" + i).getString(), "value " + i);
		}
	}


	/**
	 * Writes and reads characters.
	 */
	@Test
	public void chars()
	{
		DdnElement ddn = Ddn.create();
		ddn.set("a", 'x').set("b", ';').set("c", ' ');

		DdnElement read = Ddn.create(ddn.toString());
		assertEquals('x', read.get("a").get(char.class));
		assertEquals(';', read.get("b").get(Character.class));
		assertEquals(' ', read.get("c").get(Character.class));
		assertNull(read.get("missing").get(Character.class));
	}


	/**
	 * Writes and reads timestamps.
	 */
	@Test
	public void timestampsRoundTrip()
	{
		var local = LocalDateTime.of(2026, 10, 19, 8, 15, 30, 123_000_000);
		var utc = Instant.parse("2026-01-02T03:04:05.006Z");
		var odt = OffsetDateTime.of(2026, 10, 19, 8, 15, 30, 500_000_000, ZoneOffset.ofHoursMinutes(-3, -30));

		DdnElement ddn = Ddn.create();
		ddn.set("local", local).set("utc", utc).set("odt", odt).set("zdt", odt.toZonedDateTime());

		String text = ddn.toString();
		assertTrue(text.contains("utc = 2026-01-02 03:04:05.006+00:00;"));
		assertTrue(text.contains("odt = 2026-10-19 08:15:30.500-03:30;"));
		assertTrue(text.contains("zdt = 2026-10-19 08:15:30.500-03:30;"));

		DdnElement read = Ddn.create(text);
		assertEquals(local, read.get("local").get(LocalDateTime.class));
		assertEquals(utc, read.get("utc").get(Instant.class));
		assertEquals(odt, read.get("odt").get(OffsetDateTime.class));
		assertEquals(odt.toZonedDateTime(), read.get("zdt").get(java.time.ZonedDateTime.class));
		assertEquals(LocalDate.of(2026, 10, 19), read.get("odt").get(LocalDate.class));
	}


	/**
	 * Reads partial timestamps.
	 */
	@Test
	public void partialTimestamps()
	{
		DdnElement ddn = Ddn.create("""
			d1 = 1977-08-14;
			d2 = 1977-08-14 15:27;
			d3 = 1977-08-14 15:27:22;
			d4 = 1977-08-14 15:27:22.926;
			d5 = 1977-08-14 15:27:22.926+02:00;
			d6 = 1977-08-14 15:27:22.926-05:30;
			d7 = 1977-08-14T15:27:22Z;
			d8 = 1977-08-14 15:27:22+0200;
			d9 = 1977-08-14 15:27:22.1234567+00:00;
			x1 = 14.08.1977;
			x2 = 1977-13-01;
			""");

		assertEquals(LocalDateTime.of(1977, 8, 14, 0, 0), ddn.get("d1").get(LocalDateTime.class));
		assertEquals(LocalDateTime.of(1977, 8, 14, 15, 27), ddn.get("d2").get(LocalDateTime.class));
		assertEquals(LocalDateTime.of(1977, 8, 14, 15, 27, 22), ddn.get("d3").get(LocalDateTime.class));
		assertEquals(LocalDateTime.of(1977, 8, 14, 15, 27, 22, 926_000_000), ddn.get("d4").get(LocalDateTime.class));
		assertEquals(Instant.parse("1977-08-14T13:27:22.926Z"), ddn.get("d5").get(Instant.class));
		assertEquals(Instant.parse("1977-08-14T20:57:22.926Z"), ddn.get("d6").get(Instant.class));
		assertEquals(Instant.parse("1977-08-14T15:27:22Z"), ddn.get("d7").get(Instant.class));
		assertEquals(Instant.parse("1977-08-14T13:27:22Z"), ddn.get("d8").get(Instant.class));
		assertEquals(123_456_700, ddn.get("d9").get(Instant.class).getNano());
		assertNull(ddn.get("x1").get(LocalDateTime.class));
		assertNull(ddn.get("x2").get(LocalDateTime.class));
	}


	/**
	 * Writes and reads dates, times and durations in the .NET format.
	 */
	@Test
	public void dateTimeTypesRoundTrip()
	{
		var date = LocalDate.of(1977, 8, 14);
		var time = LocalTime.of(15, 27, 22, 926_000_000);
		Duration span = Duration.ofDays(3).plusHours(4).plusMinutes(5).plusSeconds(6).plusMillis(7);

		DdnElement ddn = Ddn.create();
		ddn.set("date", date).set("time", time).set("span", span).set("neg", span.negated()).set("short", Duration.ofMinutes(90));

		String text = ddn.toString();
		assertTrue(text.contains("date = 1977-08-14;"));
		assertTrue(text.contains("time = 15:27:22.926;"));
		assertTrue(text.contains("span = 3.04:05:06.0070000;"));
		assertTrue(text.contains("neg = -3.04:05:06.0070000;"));
		assertTrue(text.contains("short = 01:30:00;"));

		DdnElement read = Ddn.create(text);
		assertEquals(date, read.get("date").get(LocalDate.class));
		assertEquals(time, read.get("time").get(LocalTime.class));
		assertEquals(span, read.get("span").get(Duration.class));
		assertEquals(span.negated(), read.get("neg").get(Duration.class));
		assertEquals(LocalTime.of(7, 5), Ddn.create("t = 7:05;").get("t").get(LocalTime.class));
		assertEquals(Duration.ofHours(36), Ddn.create("t = 1.12:00:00;").get("t").get(Duration.class));
		assertEquals(Duration.ofDays(2), Ddn.create("t = 2;").get("t").get(Duration.class));
		assertEquals(Duration.ofMinutes(-90), Ddn.create("t = -01:30;").get("t").get(Duration.class));
		assertNull(Ddn.create("t = 25:00;").get("t").get(Duration.class));
	}


	/**
	 * Writes and reads UUIDs, URIs, paths and classes with string factories.
	 */
	@Test
	public void otherScalars()
	{
		UUID g = UUID.randomUUID();
		DdnElement ddn = Ddn.create();
		ddn.set("g", g).set("u", URI.create("https://robbiblubber.org/a?b=c")).set("p", Path.of("a", "b.txt"));
		ddn.set("v", Runtime.version());

		DdnElement read = Ddn.create(ddn.toString());
		assertEquals(g, read.get("g").get(UUID.class));
		assertEquals(URI.create("https://robbiblubber.org/a?b=c"), read.get("u").get(URI.class));
		assertEquals(Path.of("a", "b.txt"), read.get("p").get(Path.class));
		assertEquals(Runtime.version(), read.get("v").get(Runtime.Version.class));
		assertEquals(UUID.fromString("9b2e4c4a-6f1d-4a8e-9c1e-2f0d6b1a7c33"),
					 Ddn.create("id = \\{9B2E4C4A6F1D4A8E9C1E2F0D6B1A7C33\\};").get("id").get(UUID.class));
		assertNull(Ddn.create("id = 1-2-3-4-5;").get("id").get(UUID.class));
	}


	/**
	 * Writes enum names and reads names and ordinals.
	 */
	@Test
	public void enums()
	{
		DdnElement ddn = Ddn.create();
		ddn.set("a", DayOfWeek.FRIDAY).set("l", new DayOfWeek[] { DayOfWeek.MONDAY, DayOfWeek.SUNDAY });

		String text = ddn.toString();
		assertTrue(text.contains("a = FRIDAY;"));
		assertTrue(text.contains("l = MONDAY, SUNDAY;"));

		DdnElement read = Ddn.create(text + "c = friday; d = 4; e = Nonsense; f = 99; g = 1, Saturday;");
		assertEquals(DayOfWeek.FRIDAY, read.get("a").get(DayOfWeek.class));
		assertEquals(DayOfWeek.FRIDAY, read.get("c").get(DayOfWeek.class));
		assertEquals(DayOfWeek.FRIDAY, read.get("d").get(DayOfWeek.class));
		assertNull(read.get("e").get(DayOfWeek.class));
		assertEquals(DayOfWeek.SUNDAY, read.get("f").getEnum(DayOfWeek.class, DayOfWeek.SUNDAY));
		assertArrayEquals(new DayOfWeek[] { DayOfWeek.MONDAY, DayOfWeek.SUNDAY }, read.get("l").get(DayOfWeek[].class));
		assertEquals(List.of(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY), read.get("g").getList(DayOfWeek.class));
	}


	/**
	 * Writes and reads arrays.
	 */
	@Test
	public void arraysRoundTrip()
	{
		DdnElement ddn = Ddn.create();
		ddn.set("s", new String[] { "Peter", "Paul, Mary", " x ", "" });
		ddn.set("sn", new String[] { "a", null, "b" });
		ddn.set("i", new int[] { 1, -2, 3 });
		ddn.set("in", new Integer[] { 1, null, 3 });
		ddn.set("l", new long[] { Long.MAX_VALUE, Long.MIN_VALUE });
		ddn.set("b", new boolean[] { true, false });
		ddn.set("by", new byte[] { 0, -128, 127 });
		ddn.set("dt", List.of(LocalDate.of(2000, 1, 1), LocalDate.of(2001, 2, 3)));
		ddn.set("e", new int[0]);

		DdnElement read = Ddn.create(ddn.toString());
		assertArrayEquals(new String[] { "Peter", "Paul, Mary", " x ", "" }, read.get("s").getStringArray());
		assertArrayEquals(new String[] { "a", null, "b" }, read.get("sn").getStringArray());
		assertArrayEquals(new int[] { 1, -2, 3 }, read.get("i").getIntArray());
		assertArrayEquals(new Integer[] { 1, null, 3 }, read.get("in").get(Integer[].class));
		assertArrayEquals(new int[] { 1, 0, 3 }, read.get("in").getIntArray());
		assertArrayEquals(new long[] { Long.MAX_VALUE, Long.MIN_VALUE }, read.get("l").getLongArray());
		assertArrayEquals(new boolean[] { true, false }, read.get("b").getBooleanArray());
		assertArrayEquals(new byte[] { 0, -128, 127 }, read.get("by").get(byte[].class));
		assertEquals(List.of(LocalDate.of(2000, 1, 1), LocalDate.of(2001, 2, 3)), read.get("dt").getList(LocalDate.class));
		assertEquals(0, read.get("e").getIntArray().length);
		assertNull(read.get("missing").get(int[].class));
		assertEquals(0, read.get("missing").getIntArray().length);
		assertTrue(read.get("missing").getStringList().isEmpty());
	}


	/**
	 * Reads collections of generic types.
	 * @throws ReflectiveOperationException Thrown when a field is missing.
	 */
	@Test
	public void collections() throws ReflectiveOperationException
	{
		DdnElement ddn = Ddn.create("v = 3, 1, 2, 1;");

		assertEquals(List.of(3, 1, 2, 1), ddn.get("v").get(getClass().getDeclaredField("_intList").getGenericType()));
		assertEquals(new TreeSet<>(List.of(1L, 2L, 3L)), ddn.get("v").get(getClass().getDeclaredField("_longSet").getGenericType()));
		assertEquals(new ArrayList<>(List.of(DayOfWeek.THURSDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.TUESDAY)),
					 ddn.get("v").get(getClass().getDeclaredField("_days").getGenericType()));
		assertEquals(List.of("3", "1", "2", "1"), ddn.get("v").get(List.class));
		assertEquals(List.of(3, 1, 2, 1), ddn.get("v").getList(Integer.class));

		ddn.set("h", new LinkedHashSet<>(List.of("x", "y")));
		assertArrayEquals(new String[] { "x", "y" }, ddn.get("h").getStringArray());
		assertEquals(Set.of("x", "y"), ddn.get("h").get(Set.class));
	}


	/**
	 * Reads single values as arrays and arrays as strings.
	 */
	@Test
	public void arraysAndStrings()
	{
		DdnElement ddn = Ddn.create("a = 5; b = Peter, Paul\\, Mary;");

		assertArrayEquals(new int[] { 5 }, ddn.get("a").getIntArray());
		assertEquals("Peter, Paul, Mary", ddn.get("b").getString());
		assertArrayEquals(new String[] { "Peter", "Paul, Mary" }, ddn.get("b").getStringArray());
	}


	/**
	 * Sections, NULL and missing elements have no value.
	 */
	@Test
	public void sectionsAndNull()
	{
		DdnElement ddn = Ddn.create("s { a = 1; } n = \\0;");

		assertNull(ddn.get("s").get(Integer.class));
		assertNull(ddn.get("s").get(String.class));
		assertEquals("", ddn.get("s").getString());
		assertNull(ddn.get("n").get(String.class));
		assertEquals("default", ddn.get("n").getString("default"));
		assertNull(ddn.get("n").get(int[].class));
		assertEquals(3, ddn.get("n").getInt(3));
		assertEquals(1, ddn.get("s/a").get(int.class));
	}


	/**
	 * Types that are not ddn values are serialized.
	 */
	@Test
	public void complexTypesAreSerialized()
	{
		DdnElement ddn = Ddn.create("a = 1;");

		assertNull(ddn.get("a").get(Map.class));
		assertNull(ddn.get("a").get(int[][].class));

		ddn.set("x", new HashMap<String, String>());
		assertTrue(ddn.get("x").isSection());
		assertFalse(ddn.get("x").hasElements());
	}
}
