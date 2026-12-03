package org.robbiblubber.spellbook.util;

import java.security.SecureRandom;
import java.util.Objects;

import org.robbiblubber.spellbook.encoding.InvertedBase62;



/**
 * This class provides string operations.
 * <p>Text is compared ordinally; comparisons that ignore case compare upper and lower case forms of single characters,
 * independent of the locale. Numbers in other bases use the alphanumeric alphabet {@code 0-9a-zA-Z} by default, so base 16
 * and base 36 are compatible with {@link Long#toString(long, int)}, and base 62 is compatible with Spellbook.NET.</p>
 */
public final class StringOp
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Values that are read as {@code true}.
	 */
	private static final String[] _TRUE = { "true", "t", "yes", "y", "on" };



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static fields                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Random number generator.
	 */
	private static final SecureRandom _random = new SecureRandom();



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Prevents instantiation.
	 */
	private StringOp()
	{}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Checks a number base.
	 * @param base Base.
	 * @param alphabet Alphabet.
	 * @throws IllegalArgumentException Thrown when the base is invalid.
	 */
	private static void _checkBase(int base, String alphabet)
	{
		if((base < 2) || (base > alphabet.length()))
		{
			throw new IllegalArgumentException("The base must be between 2 and the alphabet length (" + alphabet.length() + ").");
		}
	}


	/**
	 * Gets the value of a digit.
	 * @param c Character.
	 * @param base Base.
	 * @param alphabet Alphabet.
	 * @return Returns the value of the digit or -1 if the character is not a digit of the base.
	 */
	private static int _digit(char c, int base, String alphabet)
	{
		int rval = alphabet.indexOf(c);
		if(((rval < 0) || (rval >= base)) && (base <= 36))
		{
			rval = alphabet.indexOf(Character.isUpperCase(c) ? Character.toLowerCase(c) : Character.toUpperCase(c));
		}

		return (((rval >= 0) && (rval < base)) ? rval : -1);
	}


	/**
	 * Compares two characters.
	 * @param a Character.
	 * @param b Character.
	 * @param caseSensitive Determines if the comparison is case-sensitive.
	 * @return Returns TRUE if the characters are equal, otherwise returns FALSE.
	 */
	private static boolean _equals(char a, char b, boolean caseSensitive)
	{
		if(a == b) { return true; }
		if(caseSensitive) { return false; }

		return ((Character.toUpperCase(a) == Character.toUpperCase(b)) || (Character.toLowerCase(a) == Character.toLowerCase(b)));
	}


	/**
	 * Finds a string.
	 * @param s String.
	 * @param find String to find.
	 * @param from Start index.
	 * @param caseSensitive Determines if the search is case-sensitive.
	 * @return Returns the index or -1 if the string has not been found.
	 */
	private static int _indexOf(String s, String find, int from, boolean caseSensitive)
	{
		if(caseSensitive) { return s.indexOf(find, from); }

		for(int i = from; i <= (s.length() - find.length()); i++)
		{
			if(s.regionMatches(true, i, find, 0, find.length())) { return i; }
		}
		return -1;
	}


	/**
	 * Checks a search string.
	 * @param find String.
	 * @throws IllegalArgumentException Thrown when the string is empty.
	 */
	private static void _checkFind(String find)
	{
		if((find == null) || find.isEmpty()) { throw new IllegalArgumentException("The text to replace must not be empty."); }
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public constants                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Alphabet for passwords.
	 */
	public static final String PASSWORD_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz!$%&#*+.:_";

	/**
	 * Alphanumeric alphabet ({@code 0-9a-zA-Z}).
	 */
	public static final String ALPHANUMERIC = InvertedBase62.ALPHABET;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a cryptographically secure random alphanumeric string with 24 characters.
	 * @return Returns the string.
	 */
	public static String random()
	{
		return random(24, ALPHANUMERIC);
	}


	/**
	 * Creates a cryptographically secure random string with 24 characters.
	 * @param alphabet Characters to use.
	 * @return Returns the string.
	 * @throws IllegalArgumentException Thrown when the alphabet is empty.
	 */
	public static String random(String alphabet)
	{
		return random(24, alphabet);
	}


	/**
	 * Creates a cryptographically secure random alphanumeric string.
	 * @param length Length.
	 * @return Returns the string.
	 * @throws IllegalArgumentException Thrown when the length is negative.
	 */
	public static String random(int length)
	{
		return random(length, ALPHANUMERIC);
	}


	/**
	 * Creates a cryptographically secure random string.
	 * @param length Length.
	 * @param alphabet Characters to use.
	 * @return Returns the string.
	 * @throws IllegalArgumentException Thrown when the length is negative or the alphabet is empty.
	 */
	public static String random(int length, String alphabet)
	{
		if(length < 0) { throw new IllegalArgumentException("The length must not be negative."); }
		if((alphabet == null) || alphabet.isEmpty()) { throw new IllegalArgumentException("The alphabet must not be empty."); }

		char[] rval = new char[length];
		for(int i = 0; i < length; i++) { rval[i] = alphabet.charAt(_random.nextInt(alphabet.length())); }

		return new String(rval);
	}


	/**
	 * Creates a unique alphanumeric string with 24 characters (about 143 bits).
	 * @return Returns the string.
	 */
	public static String unique()
	{
		return random(24, ALPHANUMERIC);
	}


	/**
	 * Creates a unique alphanumeric string.
	 * @param length Length.
	 * @return Returns the string.
	 */
	public static String unique(int length)
	{
		return random(length, ALPHANUMERIC);
	}


	/**
	 * Converts a number to a string in another base, with the alphanumeric alphabet.
	 * @param value Value.
	 * @param base Base; from 2 to 62.
	 * @return Returns the string.
	 * @throws IllegalArgumentException Thrown when the base is invalid.
	 */
	public static String toString(long value, int base)
	{
		return toString(value, base, ALPHANUMERIC);
	}


	/**
	 * Converts a number to a string in another base.
	 * @param value Value.
	 * @param base Base; from 2 to the length of the alphabet.
	 * @param alphabet Digits.
	 * @return Returns the string.
	 * @throws IllegalArgumentException Thrown when the base is invalid.
	 */
	public static String toString(long value, int base, String alphabet)
	{
		_checkBase(base, alphabet);

		long v = ((value < 0) ? -value : value);         // Long.MIN_VALUE stays negative and is handled as unsigned
		char[] buf = new char[65];
		int pos = buf.length;

		do
		{
			buf[--pos] = alphabet.charAt((int) Long.remainderUnsigned(v, base));
			v = Long.divideUnsigned(v, base);
		}
		while(v != 0);

		if(value < 0) { buf[--pos] = '-'; }
		return new String(buf, pos, buf.length - pos);
	}


	/**
	 * Converts a number to a base 62 string, compatible with Spellbook.NET {@code ToAlpha()}.
	 * @param value Value.
	 * @return Returns the string.
	 */
	public static String toAlpha(long value)
	{
		return toString(value, 62, ALPHANUMERIC);
	}


	/**
	 * Parses a decimal number.
	 * @param s String; leading and trailing white space and a sign are allowed.
	 * @return Returns the value.
	 * @throws NumberFormatException Thrown when the string is not a valid number or the value does not fit.
	 */
	public static long parseLong(String s)
	{
		return parseLong(s, 10, ALPHANUMERIC);
	}


	/**
	 * Parses a number in another base, with the alphanumeric alphabet.
	 * @param s String; leading and trailing white space and a sign are allowed. Up to base 36, case is ignored.
	 * @param base Base; from 2 to 62.
	 * @return Returns the value.
	 * @throws NumberFormatException Thrown when the string is not a valid number or the value does not fit.
	 * @throws IllegalArgumentException Thrown when the base is invalid.
	 */
	public static long parseLong(String s, int base)
	{
		return parseLong(s, base, ALPHANUMERIC);
	}


	/**
	 * Parses a number in another base.
	 * @param s String; leading and trailing white space and a sign are allowed. Up to base 36, case is ignored.
	 * @param base Base; from 2 to the length of the alphabet.
	 * @param alphabet Digits.
	 * @return Returns the value.
	 * @throws NumberFormatException Thrown when the string is not a valid number or the value does not fit.
	 * @throws IllegalArgumentException Thrown when the base is invalid.
	 */
	public static long parseLong(String s, int base, String alphabet)
	{
		_checkBase(base, alphabet);

		String v = s.strip();
		boolean neg = false;
		if((!v.isEmpty()) && ((v.charAt(0) == '-') || (v.charAt(0) == '+')))
		{
			neg = (v.charAt(0) == '-');
			v = v.substring(1);
		}
		if(v.isEmpty()) { throw new NumberFormatException("The string does not contain a number."); }

		long limit = Long.divideUnsigned(-1L, base);
		long rval = 0;
		for(int i = 0; i < v.length(); i++)
		{
			int d = _digit(v.charAt(i), base, alphabet);
			if(d < 0) { throw new NumberFormatException("Invalid digit '" + v.charAt(i) + "' for base " + base + "."); }
			if(Long.compareUnsigned(rval, limit) > 0) { throw new NumberFormatException("The value is too large for a long integer."); }

			long n = ((rval * base) + d);
			if(Long.compareUnsigned(n, rval * base) < 0) { throw new NumberFormatException("The value is too large for a long integer."); }
			rval = n;
		}

		if(neg)
		{
			if(Long.compareUnsigned(rval, Long.MIN_VALUE) > 0) { throw new NumberFormatException("The value is too small for a long integer."); }
			return -rval;
		}
		if(rval < 0) { throw new NumberFormatException("The value is too large for a long integer."); }

		return rval;
	}


	/**
	 * Parses a decimal integer.
	 * @param s String.
	 * @return Returns the value.
	 * @throws NumberFormatException Thrown when the string is not a valid number or the value does not fit.
	 */
	public static int parseInt(String s)
	{
		return parseInt(s, 10, ALPHANUMERIC);
	}


	/**
	 * Parses an integer in another base, with the alphanumeric alphabet.
	 * @param s String.
	 * @param base Base; from 2 to 62.
	 * @return Returns the value.
	 * @throws NumberFormatException Thrown when the string is not a valid number or the value does not fit.
	 */
	public static int parseInt(String s, int base)
	{
		return parseInt(s, base, ALPHANUMERIC);
	}


	/**
	 * Parses an integer in another base.
	 * @param s String.
	 * @param base Base; from 2 to the length of the alphabet.
	 * @param alphabet Digits.
	 * @return Returns the value.
	 * @throws NumberFormatException Thrown when the string is not a valid number or the value does not fit.
	 */
	public static int parseInt(String s, int base, String alphabet)
	{
		long rval = parseLong(s, base, alphabet);
		if((rval < Integer.MIN_VALUE) || (rval > Integer.MAX_VALUE)) { throw new NumberFormatException("The value does not fit into an integer."); }

		return (int) rval;
	}


	/**
	 * Converts a string to a Boolean value.
	 * @param s String.
	 * @return Returns TRUE for "true", "t", "yes", "y", "on" (ignoring case and surrounding white space) and numbers other
	 *         than 0, otherwise returns FALSE.
	 */
	public static boolean toBoolean(String s)
	{
		if(s == null) { return false; }

		String v = s.strip();
		for(String i: _TRUE)
		{
			if(v.equalsIgnoreCase(i)) { return true; }
		}

		try
		{
			return (Double.parseDouble(v) != 0);
		}
		catch(NumberFormatException ex) { return false; }
	}


	/**
	 * Returns if a string matches a pattern with the wildcards '*' and '?'.
	 * @param expression String.
	 * @param caseSensitive Determines if the comparison is case-sensitive.
	 * @param pattern Pattern; {@code null} never matches.
	 * @return Returns TRUE if the string matches the pattern, otherwise returns FALSE.
	 */
	public static boolean matches(String expression, boolean caseSensitive, String pattern)
	{
		if(pattern == null) { return false; }

		int e = 0, p = 0, star = -1, mark = 0;
		while(e < expression.length())
		{
			if((p < pattern.length()) && (pattern.charAt(p) == '*'))
			{
				star = p++;
				mark = e;
			}
			else if((p < pattern.length()) && ((pattern.charAt(p) == '?') || _equals(pattern.charAt(p), expression.charAt(e), caseSensitive)))
			{
				p++;
				e++;
			}
			else if(star >= 0)
			{
				p = (star + 1);
				e = ++mark;
			}
			else { return false; }
		}

		while((p < pattern.length()) && (pattern.charAt(p) == '*')) { p++; }
		return (p == pattern.length());
	}


	/**
	 * Returns if a string matches one of several patterns with the wildcards '*' and '?'.
	 * @param expression String.
	 * @param caseSensitive Determines if the comparison is case-sensitive.
	 * @param patterns Patterns; {@code null} never matches.
	 * @return Returns TRUE if the string matches one of the patterns, otherwise returns FALSE.
	 */
	public static boolean matches(String expression, boolean caseSensitive, Iterable<String> patterns)
	{
		if(patterns == null) { return false; }

		for(String i: patterns)
		{
			if(matches(expression, caseSensitive, i)) { return true; }
		}
		return false;
	}


	/**
	 * Returns if a string matches one of several patterns with the wildcards '*' and '?', case-sensitive.
	 * @param expression String.
	 * @param patterns Patterns.
	 * @return Returns TRUE if the string matches one of the patterns, otherwise returns FALSE.
	 */
	public static boolean matches(String expression, String... patterns)
	{
		return matches(expression, true, patterns);
	}


	/**
	 * Returns if a string matches one of several patterns with the wildcards '*' and '?'.
	 * @param expression String.
	 * @param caseSensitive Determines if the comparison is case-sensitive.
	 * @param patterns Patterns.
	 * @return Returns TRUE if the string matches one of the patterns, otherwise returns FALSE.
	 */
	public static boolean matches(String expression, boolean caseSensitive, String... patterns)
	{
		if(patterns == null) { return false; }

		for(String i: patterns)
		{
			if(matches(expression, caseSensitive, i)) { return true; }
		}
		return false;
	}


	/**
	 * Gets the part of a string before the first occurrence of a separator.
	 * @param s String.
	 * @param separator Separator.
	 * @return Returns the part before the separator, or the whole string if it does not contain the separator.
	 */
	public static String beforeFirst(String s, String separator)
	{
		int i = s.indexOf(separator);
		return ((i < 0) ? s : s.substring(0, i));
	}


	/**
	 * Gets the part of a string before the last occurrence of a separator.
	 * @param s String.
	 * @param separator Separator.
	 * @return Returns the part before the separator, or the whole string if it does not contain the separator.
	 */
	public static String beforeLast(String s, String separator)
	{
		int i = s.lastIndexOf(separator);
		return ((i < 0) ? s : s.substring(0, i));
	}


	/**
	 * Gets the part of a string after the first occurrence of a separator.
	 * @param s String.
	 * @param separator Separator.
	 * @return Returns the part after the separator, or the whole string if it does not contain the separator.
	 */
	public static String afterFirst(String s, String separator)
	{
		int i = s.indexOf(separator);
		return ((i < 0) ? s : s.substring(i + separator.length()));
	}


	/**
	 * Gets the part of a string after the last occurrence of a separator.
	 * @param s String.
	 * @param separator Separator.
	 * @return Returns the part after the separator, or the whole string if it does not contain the separator.
	 */
	public static String afterLast(String s, String separator)
	{
		int i = s.lastIndexOf(separator);
		return ((i < 0) ? s : s.substring(i + separator.length()));
	}


	/**
	 * Replaces all occurrences of a string without regular expressions.
	 * @param s String.
	 * @param find String to replace.
	 * @param replace Replacement.
	 * @param caseSensitive Determines if the search is case-sensitive.
	 * @return Returns the result.
	 * @throws IllegalArgumentException Thrown when the string to replace is empty.
	 */
	public static String replaceAll(String s, String find, String replace, boolean caseSensitive)
	{
		_checkFind(find);
		Objects.requireNonNull(replace);
		if(caseSensitive) { return s.replace(find, replace); }

		StringBuilder rval = new StringBuilder(s.length());
		int pos = 0, i;
		while((i = _indexOf(s, find, pos, false)) >= 0)
		{
			rval.append(s, pos, i).append(replace);
			pos = (i + find.length());
		}

		return rval.append(s, pos, s.length()).toString();
	}


	/**
	 * Replaces the first occurrence of a string.
	 * @param s String.
	 * @param find String to replace.
	 * @param replace Replacement.
	 * @param caseSensitive Determines if the search is case-sensitive.
	 * @return Returns the result.
	 * @throws IllegalArgumentException Thrown when the string to replace is empty.
	 */
	public static String replaceFirst(String s, String find, String replace, boolean caseSensitive)
	{
		_checkFind(find);

		int i = _indexOf(s, find, 0, caseSensitive);
		return ((i < 0) ? s : (s.substring(0, i) + replace + s.substring(i + find.length())));
	}


	/**
	 * Replaces a string that occurs (repeatedly) at the start of a string; each occurrence is replaced.
	 * @param s String.
	 * @param find String to replace.
	 * @param replace Replacement.
	 * @param caseSensitive Determines if the search is case-sensitive.
	 * @return Returns the result.
	 * @throws IllegalArgumentException Thrown when the string to replace is empty.
	 */
	public static String replaceStart(String s, String find, String replace, boolean caseSensitive)
	{
		_checkFind(find);

		int pos = 0, n = 0;
		while(s.regionMatches((!caseSensitive), pos, find, 0, find.length()))
		{
			pos += find.length();
			n++;
		}

		return ((n == 0) ? s : (replace.repeat(n) + s.substring(pos)));
	}


	/**
	 * Replaces a string that occurs (repeatedly) at the end of a string; each occurrence is replaced.
	 * @param s String.
	 * @param find String to replace.
	 * @param replace Replacement.
	 * @param caseSensitive Determines if the search is case-sensitive.
	 * @return Returns the result.
	 * @throws IllegalArgumentException Thrown when the string to replace is empty.
	 */
	public static String replaceEnd(String s, String find, String replace, boolean caseSensitive)
	{
		_checkFind(find);

		int len = s.length(), n = 0;
		while((len >= find.length()) && s.regionMatches((!caseSensitive), len - find.length(), find, 0, find.length()))
		{
			len -= find.length();
			n++;
		}

		return ((n == 0) ? s : (s.substring(0, len) + replace.repeat(n)));
	}
}
