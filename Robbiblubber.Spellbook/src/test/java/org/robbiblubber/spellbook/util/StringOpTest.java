package org.robbiblubber.spellbook.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;



/**
 * Tests for StringOp; expected values are taken from the .NET library.
 */
public class StringOpTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Random strings use the whole alphabet.
	 */
	@Test
	public void randomUsesWholeAlphabet()
	{
		String r = StringOp.random(2000, "ab");

		assertEquals(2000, r.length());
		assertTrue(r.contains("a") && r.contains("b"));
		String s = StringOp.random(5000);
		assertTrue(s.contains("Z") && s.contains("0") && s.contains("z"));
		assertEquals(24, StringOp.random(StringOp.PASSWORD_ALPHABET).length());
		assertEquals("", StringOp.random(0));
	}


	/**
	 * Invalid parameters throw.
	 */
	@Test
	public void randomInvalidThrows()
	{
		assertThrows(IllegalArgumentException.class, () -> StringOp.random(5, ""));
		assertThrows(IllegalArgumentException.class, () -> StringOp.random(-1));
	}


	/**
	 * Unique strings are unique and alphanumeric.
	 */
	@Test
	public void unique()
	{
		Set<String> set = new HashSet<>();
		for(int i = 0; i < 10000; i++) { assertTrue(set.add(StringOp.unique())); }

		assertEquals(24, StringOp.unique().length());
		assertEquals(8, StringOp.unique(8).length());
		assertTrue(StringOp.unique().matches("[0-9a-zA-Z]+"));
	}


	/**
	 * Numbers in other bases are identical to Spellbook.NET.
	 * @param value Value.
	 * @param alpha Base 62.
	 * @param bin Base 2.
	 * @param hex Base 16.
	 * @param b36 Base 36.
	 */
	@ParameterizedTest
	@CsvSource({
		"123456789, 8m0Kx, 111010110111100110100010101, 75bcd15, 21i3v9",
		"638650000000000000, Lb1too3RBe, 100011011100111100001100101010010001110011011010000000000000, 8dcf0ca91cda000, 4uoej3ohnchs",
		"9223372036854775807, aZl8N0y58M7, 111111111111111111111111111111111111111111111111111111111111111, 7fffffffffffffff, 1y2p0ij32e8e7",
		"-42, -G, -101010, -2a, -16",
		"-1, -1, -1, -1, -1"
	})
	public void baseCompatible(long value, String alpha, String bin, String hex, String b36)
	{
		assertEquals(alpha, StringOp.toAlpha(value));
		assertEquals(bin, StringOp.toString(value, 2));
		assertEquals(hex, StringOp.toString(value, 16));
		assertEquals(b36, StringOp.toString(value, 36));
		assertEquals(Long.toString(value, 36), StringOp.toString(value, 36));
		assertEquals(value, StringOp.parseLong(alpha, 62));
		assertEquals(value, StringOp.parseLong(bin, 2));
		assertEquals(value, StringOp.parseLong(hex, 16));
		assertEquals(value, StringOp.parseLong(b36, 36));
	}


	/**
	 * Zero and the minimum value are converted.
	 */
	@Test
	public void baseZeroAndMinimum()
	{
		assertEquals("0", StringOp.toString(0, 16));
		assertEquals("0", StringOp.toAlpha(0));
		assertEquals("-8000000000000000", StringOp.toString(Long.MIN_VALUE, 16));
		assertEquals(Long.MIN_VALUE, StringOp.parseLong("-8000000000000000", 16));
		assertEquals("-300", StringOp.toString(-300, 10));
		assertEquals(Integer.MIN_VALUE, StringOp.parseInt(StringOp.toString(Integer.MIN_VALUE, 62), 62));
	}


	/**
	 * Numbers are parsed.
	 */
	@Test
	public void baseParse()
	{
		assertEquals(255, StringOp.parseLong("FF", 16));
		assertEquals(1295, StringOp.parseLong("ZZ", 36));
		assertEquals(12, StringOp.parseLong(" +12 "));
		assertEquals(-12, StringOp.parseInt("-12"));
		assertEquals(61, StringOp.parseLong("Z", 62));
		assertEquals(15, StringOp.parseLong("f", 16, "0123456789ABCDEF"));
	}


	/**
	 * Invalid numbers throw.
	 */
	@Test
	public void baseInvalidThrows()
	{
		assertThrows(NumberFormatException.class, () -> StringOp.parseLong("1x"));
		assertThrows(NumberFormatException.class, () -> StringOp.parseLong("12", 2));
		assertThrows(NumberFormatException.class, () -> StringOp.parseLong(""));
		assertThrows(NumberFormatException.class, () -> StringOp.parseLong("-"));
		assertThrows(NumberFormatException.class, () -> StringOp.parseLong("1 2"));
		assertThrows(NumberFormatException.class, () -> StringOp.parseLong("99999999999999999999"));
		assertThrows(NumberFormatException.class, () -> StringOp.parseLong("18446744073709551616"));
		assertThrows(NumberFormatException.class, () -> StringOp.parseLong("9223372036854775808"));
		assertThrows(NumberFormatException.class, () -> StringOp.parseLong("-8000000000000001", 16));
		assertThrows(NumberFormatException.class, () -> StringOp.parseInt("3000000000"));
		assertThrows(IllegalArgumentException.class, () -> StringOp.toString(5, 1));
		assertThrows(IllegalArgumentException.class, () -> StringOp.toString(5, 63));
		assertEquals(Long.MAX_VALUE, StringOp.parseLong("9223372036854775807"));
	}


	/**
	 * Strings are converted to Boolean values.
	 * @param s String.
	 * @param expected Expected value.
	 */
	@ParameterizedTest
	@CsvSource(nullValues = "NULL", value = {
		"true, true", "TRUE, true", "T, true", "yes, true", "Y, true", "On, true", "' yes ', true", "1, true", "-3, true",
		"1.5, true", "0, false", "0.0, false", "false, false", "no, false", "off, false", "Tschüss, false", "'', false", "NULL, false"
	})
	public void toBoolean(String s, boolean expected)
	{
		assertEquals(expected, StringOp.toBoolean(s));
	}


	/**
	 * Wildcard patterns are matched.
	 * @param expression String.
	 * @param pattern Pattern.
	 * @param expected Expected result.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"file.txt|*.txt|true", "file.txt|*.TXT|false", "file.txt|file.???|true", "file.txt|file.??|false", "file.txt|*|true",
		"''|*|true", "''|''|true", "a|''|false", "a+b|a+b|true", "aab|a+b|false", "a(b)[c]|a(*)[c]|true",
		"C:\\temp\\x.log|C:\\temp\\*.log|true", "abcabcabd|*abd|true", "abcabcabd|a*c*d|true", "abcabcabd|a*c*e|false",
		"mississippi|m*iss*ppi|true"
	})
	public void matches(String expression, String pattern, boolean expected)
	{
		assertEquals(expected, StringOp.matches(expression, pattern));
	}


	/**
	 * Options of the pattern matching.
	 */
	@Test
	public void matchesOptions()
	{
		assertTrue(StringOp.matches("file.txt", false, "*.TXT"));
		assertTrue(StringOp.matches("file.txt", "*.doc", "*.txt"));
		assertFalse(StringOp.matches("file.txt", true, List.of("*.doc")));
		assertFalse(StringOp.matches("file.txt", false, (Iterable<String>) null));
		assertFalse(StringOp.matches("file.txt", true, (String) null));
		assertFalse(StringOp.matches("file.txt", new String[0]));
	}


	/**
	 * Parts before and after separators.
	 */
	@Test
	public void beforeAndAfter()
	{
		String s = "a.b.c";

		assertEquals("a", StringOp.beforeFirst(s, "."));
		assertEquals("a.b", StringOp.beforeLast(s, "."));
		assertEquals("b.c", StringOp.afterFirst(s, "."));
		assertEquals("c", StringOp.afterLast(s, "."));
		assertEquals("a", StringOp.beforeFirst(s, ".b"));
		assertEquals("b.c", StringOp.afterFirst(s, "a."));
		assertEquals("", StringOp.afterLast(s, ".c"));
		assertEquals(s, StringOp.beforeFirst(s, "x"));
		assertEquals(s, StringOp.beforeLast(s, "x"));
		assertEquals(s, StringOp.afterFirst(s, "x"));
		assertEquals(s, StringOp.afterLast(s, "x"));
	}


	/**
	 * Strings are replaced without regular expressions.
	 */
	@Test
	public void replaceAll()
	{
		assertEquals("AAA", StringOp.replaceAll("aaa", "a", "A", false));
		assertEquals("aab", StringOp.replaceAll("ab", "A", "aa", false));
		assertEquals("Hello bye", StringOp.replaceAll("Hello hello", "hello", "bye", true));
		assertEquals("bye bye", StringOp.replaceAll("Hello hello", "HELLO", "bye", false));
		assertEquals("İy", StringOp.replaceAll("İx", "X", "y", false));
		assertEquals("a$1b", StringOp.replaceAll("a.b", ".", "$1", false));
		assertThrows(IllegalArgumentException.class, () -> StringOp.replaceAll("ab", "", "x", true));
	}


	/**
	 * The first occurrence is replaced.
	 */
	@Test
	public void replaceFirst()
	{
		assertEquals("a-b.c", StringOp.replaceFirst("a.b.c", ".", "-", true));
		assertEquals("x.a", StringOp.replaceFirst("A.a", "a", "x", false));
		assertEquals("abc", StringOp.replaceFirst("abc", "x", "y", true));
		assertThrows(IllegalArgumentException.class, () -> StringOp.replaceFirst("ab", "", "x", true));
	}


	/**
	 * Repeated occurrences at the start and the end are replaced.
	 */
	@Test
	public void replaceStartAndEnd()
	{
		assertEquals("yzyzab", StringOp.replaceStart("xxab", "x", "yz", true));
		assertEquals("ab---", StringOp.replaceEnd("abXXx", "x", "-", false));
		assertEquals("abXX-", StringOp.replaceEnd("abXXx", "x", "-", true));
		assertEquals("ab", StringOp.replaceStart("ab", "x", "y", true));
		assertEquals("", StringOp.replaceStart("xx", "x", "", true));
		assertThrows(IllegalArgumentException.class, () -> StringOp.replaceStart("ab", "", "x", true));
		assertThrows(IllegalArgumentException.class, () -> StringOp.replaceEnd("ab", "", "x", true));
	}
}
