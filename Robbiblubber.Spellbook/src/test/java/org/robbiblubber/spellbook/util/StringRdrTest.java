package org.robbiblubber.spellbook.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;



/**
 * Tests for {@link StringRdr}.
 */
public class StringRdrTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Reads characters one by one.
	 */
	@Test
	public void readCharacters()
	{
		var re = new StringRdr("ab");
		assertEquals(-1, re.getPosition());
		assertEquals('\0', re.getCurrent());
		assertEquals('a', re.getNext());
		assertTrue(re.hasMore());

		assertTrue(re.read());
		assertEquals('a', re.getCurrent());
		assertEquals('\0', re.getPreceding());

		assertTrue(re.read());
		assertEquals('b', re.getCurrent());
		assertEquals('a', re.getPreceding());
		assertEquals('\0', re.getNext());
		assertFalse(re.hasMore());

		assertFalse(re.read());
		assertEquals(1, re.getPosition());
		assertEquals('b', re.getCurrent());
	}


	/**
	 * Reads an empty string.
	 */
	@Test
	public void readEmpty()
	{
		var re = new StringRdr(null);
		assertEquals("", re.getString());
		assertFalse(re.hasMore());
		assertFalse(re.read());
		assertEquals("", re.readTo(","));
		assertEquals("", re.readWhile(Character::isLetter));
		assertEquals("", re.read(3));
		assertEquals(-1, re.getPosition());
	}


	/**
	 * Reads a number of characters.
	 */
	@Test
	public void readCount()
	{
		var re = new StringRdr("abcde");
		assertEquals("ab", re.read(2));
		assertEquals('b', re.getCurrent());
		assertEquals("cde", re.read(10));
		assertEquals("", re.read(1));
		assertThrows(IllegalArgumentException.class, () -> re.read(-1));
	}


	/**
	 * Peeks at characters.
	 */
	@Test
	public void peek()
	{
		var re = new StringRdr("abc");
		re.read();
		assertEquals('b', re.peek());
		assertEquals('c', re.peek(2));
		assertEquals('\0', re.peek(3));
		assertEquals('\0', re.peek(-1));
		assertEquals('a', re.peek(0));
		assertEquals('\0', re.peek(Integer.MAX_VALUE));
		assertEquals('\0', re.peek(Integer.MIN_VALUE));
		assertEquals(0, re.getPosition());
	}


	/**
	 * Gets lead and tail.
	 */
	@Test
	public void leadAndTail()
	{
		var re = new StringRdr("abc");
		assertEquals("", re.getLead());
		assertEquals("abc", re.getTail());
		re.read();
		assertEquals("a", re.getLead());
		assertEquals("bc", re.getTail());
	}


	/**
	 * Validates the position.
	 */
	@Test
	public void positionValidated()
	{
		var re = new StringRdr("ab");
		re.setPosition(1);
		assertEquals('b', re.getCurrent());
		re.setPosition(-1);
		assertEquals('\0', re.getCurrent());

		assertThrows(IndexOutOfBoundsException.class, () -> re.setPosition(2));
		assertThrows(IndexOutOfBoundsException.class, () -> re.setPosition(-2));
		assertThrows(IndexOutOfBoundsException.class, () -> new StringRdr("").setPosition(0));
	}


	/**
	 * Reads while a condition is met.
	 */
	@Test
	public void readWhile()
	{
		var re = new StringRdr("abc123 x");
		assertEquals("abc", re.readWhile(Character::isLetter));
		assertEquals('c', re.getCurrent());
		assertEquals("", re.readWhile(Character::isLetter));
		assertEquals("123", re.readWhile(Character::isDigit));
		assertEquals(1, re.skipWhiteSpace());
		assertEquals(0, re.skipWhiteSpace());
		assertEquals("x", re.readWhile(Character::isLetter));
		assertFalse(re.hasMore());
	}


	/**
	 * Checks and reads text.
	 */
	@Test
	public void isNextAndTryRead()
	{
		var re = new StringRdr("SELECT * FROM t");
		assertFalse(re.isNext("select"));
		assertTrue(re.isNext("select", true));
		assertFalse(re.tryRead("FROM"));
		assertEquals(-1, re.getPosition());
		assertTrue(re.tryRead("SELECT"));
		assertEquals('T', re.getCurrent());
		assertFalse(re.isNext(" * FROM t and more"));
		assertTrue(re.isNext(""));
	}


	/**
	 * Reads to a character.
	 */
	@Test
	public void readToChar()
	{
		var re = new StringRdr("a,bc,,d");
		assertEquals("a", re.readTo(','));
		assertEquals(",", re.getDelimiter());
		assertEquals("bc", re.readTo(','));
		assertEquals("", re.readTo(','));
		assertTrue(re.hasMore());
		assertEquals("d", re.readTo(','));
		assertNull(re.getDelimiter());
		assertFalse(re.hasMore());
	}


	/**
	 * Reads to the longest of several delimiters.
	 */
	@Test
	public void readToLongestDelimiter()
	{
		var re = new StringRdr("line1\r\nline2\nline3");
		assertEquals("line1", re.readTo("\r", "\n", "\r\n"));
		assertEquals("\r\n", re.getDelimiter());
		assertEquals("line2", re.readTo("\r", "\n", "\r\n"));
		assertEquals("\n", re.getDelimiter());
		assertEquals("line3", re.readTo("\r", "\n", "\r\n"));
		assertNull(re.getDelimiter());

		assertEquals("a\r", new StringRdr("a\r\nb").readTo("\n"));
		assertThrows(IllegalArgumentException.class, () -> re.readTo(""));
		assertThrows(IllegalArgumentException.class, () -> re.readTo(new String[0]));
	}


	/**
	 * Uses the reader as a tokenizer.
	 */
	@Test
	public void tokenizer()
	{
		var re = new StringRdr("  sum(12, x) ");
		List<String> tokens = new ArrayList<>();

		for(re.skipWhiteSpace(); re.hasMore(); re.skipWhiteSpace())
		{
			if(Character.isLetter(re.getNext())) { tokens.add(re.readWhile(Character::isLetterOrDigit)); }
			else if(Character.isDigit(re.getNext())) { tokens.add(re.readWhile(Character::isDigit)); }
			else { tokens.add(re.read(1)); }
		}

		assertEquals(List.of("sum", "(", "12", ",", "x", ")"), tokens);
	}


	/**
	 * Resets the reader.
	 */
	@Test
	public void reset()
	{
		var re = new StringRdr("a,b");
		re.readTo(',');
		re.reset();
		assertEquals(-1, re.getPosition());
		assertNull(re.getDelimiter());
		assertEquals("a,b", re.toString());
		assertEquals(3, re.length());
	}
}
