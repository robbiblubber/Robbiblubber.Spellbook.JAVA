package org.robbiblubber.spellbook.util;

import java.util.Objects;
import java.util.function.IntPredicate;



/**
 * This class reads a string character by character, for example to write a small parser.
 * <p>{@link #getPosition()} is the index of the current character; it is -1 before the first character has been read. Read
 * methods consume characters up to and including the new position. At the end of the string the reader stays on the last
 * character.</p>
 * <p>Characters are UTF-16 code units; a character outside the Basic Multilingual Plane (e.g. an emoji) is read as two
 * characters.</p>
 */
public final class StringRdr
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Underlying string.
	 */
	private final String _string;

	/**
	 * Position.
	 */
	private int _position = -1;

	/**
	 * Delimiter found by the last call of a {@code readTo} method.
	 */
	private String _delimiter = null;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class.
	 * @param s String; {@code null} is read as an empty string.
	 */
	public StringRdr(String s)
	{
		_string = ((s == null) ? "" : s);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Returns if the string continues with the given text at a position.
	 * @param pos Position.
	 * @param s Text.
	 * @param ignoreCase Determines if the case is ignored.
	 * @return Returns {@code true} if the text follows, otherwise {@code false}.
	 */
	private boolean _matches(int pos, String s, boolean ignoreCase)
	{
		return _string.regionMatches(ignoreCase, pos, s, 0, s.length());
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the underlying string.
	 * @return Returns the string.
	 */
	public String getString()
	{
		return _string;
	}


	/**
	 * Gets the string length.
	 * @return Returns the length.
	 */
	public int length()
	{
		return _string.length();
	}


	/**
	 * Gets the position of the current character.
	 * @return Returns the position; -1 before the first character.
	 */
	public int getPosition()
	{
		return _position;
	}


	/**
	 * Sets the position of the current character.
	 * @param value Position; -1 moves the reader before the first character.
	 * @throws IndexOutOfBoundsException Thrown when the position is less than -1 or not less than the length.
	 */
	public void setPosition(int value)
	{
		if((value < -1) || (value >= length()))
		{
			throw new IndexOutOfBoundsException("The position must be between -1 and " + (length() - 1) + ".");
		}
		_position = value;
	}


	/**
	 * Gets if more characters can be read.
	 * @return Returns {@code true} if more characters can be read, otherwise {@code false}.
	 */
	public boolean hasMore()
	{
		return (_position < (length() - 1));
	}


	/**
	 * Gets the current character.
	 * @return Returns the character; '\0' before the first character.
	 */
	public char getCurrent()
	{
		return peek(0);
	}


	/**
	 * Gets the character before the current character.
	 * @return Returns the character; '\0' if there is none.
	 */
	public char getPreceding()
	{
		return peek(-1);
	}


	/**
	 * Gets the next character without reading it.
	 * @return Returns the character; '\0' at the end of the string.
	 */
	public char getNext()
	{
		return peek(1);
	}


	/**
	 * Gets the part of the string from the beginning up to and including the current character.
	 * @return Returns the text.
	 */
	public String getLead()
	{
		return _string.substring(0, _position + 1);
	}


	/**
	 * Gets the part of the string after the current character.
	 * @return Returns the text.
	 */
	public String getTail()
	{
		return _string.substring(_position + 1);
	}


	/**
	 * Gets the delimiter found by the last call of {@link #readTo(char)} or {@link #readTo(String...)}.
	 * @return Returns the delimiter, {@code null} if the end of the string has been reached.
	 */
	public String getDelimiter()
	{
		return _delimiter;
	}


	/**
	 * Gets the next character without reading it.
	 * @return Returns the character; '\0' at the end of the string.
	 */
	public char peek()
	{
		return peek(1);
	}


	/**
	 * Gets a character relative to the current position without reading it.
	 * @param offset Offset; 0 is the current character, 1 the next character.
	 * @return Returns the character; '\0' if the position is outside the string.
	 */
	public char peek(int offset)
	{
		long i = (((long) _position) + offset);
		return (((i < 0) || (i >= length())) ? '\0' : _string.charAt((int) i));
	}


	/**
	 * Returns if the string continues with the given text after the current character.
	 * @param s Text.
	 * @return Returns {@code true} if the text follows, otherwise {@code false}.
	 */
	public boolean isNext(String s)
	{
		return isNext(s, false);
	}


	/**
	 * Returns if the string continues with the given text after the current character.
	 * @param s Text.
	 * @param ignoreCase Determines if the case is ignored.
	 * @return Returns {@code true} if the text follows, otherwise {@code false}.
	 */
	public boolean isNext(String s, boolean ignoreCase)
	{
		Objects.requireNonNull(s, "s");
		return _matches(_position + 1, s, ignoreCase);
	}


	/**
	 * Reads the next character.
	 * @return Returns {@code true} if a character has been read, {@code false} at the end of the string.
	 */
	public boolean read()
	{
		if(!hasMore()) { return false; }

		_position++;
		return true;
	}


	/**
	 * Reads a number of characters.
	 * @param count Number of characters.
	 * @return Returns the characters read; fewer characters at the end of the string.
	 * @throws IllegalArgumentException Thrown when the count is negative.
	 */
	public String read(int count)
	{
		if(count < 0) { throw new IllegalArgumentException("The count must not be negative."); }

		int start = (_position + 1);
		int n = Math.min(count, length() - start);
		_position += n;

		return _string.substring(start, start + n);
	}


	/**
	 * Reads the given text if the string continues with it.
	 * @param s Text.
	 * @return Returns {@code true} if the text has been read, otherwise {@code false}.
	 */
	public boolean tryRead(String s)
	{
		return tryRead(s, false);
	}


	/**
	 * Reads the given text if the string continues with it.
	 * @param s Text.
	 * @param ignoreCase Determines if the case is ignored.
	 * @return Returns {@code true} if the text has been read, otherwise {@code false}.
	 */
	public boolean tryRead(String s, boolean ignoreCase)
	{
		if(!isNext(s, ignoreCase)) { return false; }

		_position += s.length();
		return true;
	}


	/**
	 * Reads characters as long as they match a condition.
	 * @param predicate Condition, for example {@code Character::isLetter}.
	 * @return Returns the characters read.
	 */
	public String readWhile(IntPredicate predicate)
	{
		Objects.requireNonNull(predicate, "predicate");

		int start = (_position + 1);
		while(hasMore() && predicate.test(_string.charAt(_position + 1))) { _position++; }

		return _string.substring(start, _position + 1);
	}


	/**
	 * Skips white space.
	 * @return Returns the number of characters skipped.
	 */
	public int skipWhiteSpace()
	{
		return readWhile(m -> (Character.isWhitespace(m) || Character.isSpaceChar(m))).length();
	}


	/**
	 * Reads up to the next occurrence of a delimiter and reads the delimiter as well.
	 * <p>The delimiter is stored in {@link #getDelimiter()}; {@code null} if the end has been reached.</p>
	 * @param delimiter Delimiter.
	 * @return Returns the text before the delimiter, or the rest of the string if the delimiter does not occur.
	 */
	public String readTo(char delimiter)
	{
		int start = (_position + 1);
		int i = _string.indexOf(delimiter, start);

		if(i < 0)
		{
			_delimiter = null;
			i = length();
			_position = (length() - 1);
		}
		else
		{
			_delimiter = String.valueOf(delimiter);
			_position = i;
		}

		return _string.substring(start, i);
	}


	/**
	 * Reads up to the next occurrence of any of the delimiters and reads the delimiter as well.
	 * <p>The delimiter is stored in {@link #getDelimiter()}; {@code null} if the end has been reached. If several delimiters
	 * start at the same position, the longest one is used. Delimiters are compared ordinally.</p>
	 * @param delimiters Delimiters.
	 * @return Returns the text before the delimiter, or the rest of the string if no delimiter occurs.
	 * @throws IllegalArgumentException Thrown when no delimiter is given or a delimiter is empty.
	 */
	public String readTo(String... delimiters)
	{
		if((delimiters == null) || (delimiters.length == 0)) { throw new IllegalArgumentException("At least one delimiter is required."); }

		int start = (_position + 1);
		int pos = length();
		String del = null;

		for(String i: delimiters)
		{
			if((i == null) || i.isEmpty()) { throw new IllegalArgumentException("Delimiters must not be empty."); }

			int n = _string.indexOf(i, start);
			if((n < 0) || (n > pos)) { continue; }

			if((n < pos) || (del == null) || (i.length() > del.length()))
			{
				pos = n;
				del = i;
			}
		}

		_delimiter = del;
		_position = ((del == null) ? (length() - 1) : (pos + del.length() - 1));

		return _string.substring(start, pos);
	}


	/**
	 * Moves the reader before the first character.
	 */
	public void reset()
	{
		_position = -1;
		_delimiter = null;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [override] Object                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Returns the underlying string.
	 * @return Returns the string.
	 */
	@Override
	public String toString()
	{
		return _string;
	}
}
