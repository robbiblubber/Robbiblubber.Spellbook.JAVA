package org.robbiblubber.spellbook.ddn;

import java.util.ArrayList;
import java.util.List;



/**
 * This class provides masking and splitting of ddn text.
 * <p>Element values are kept in their masked form (as they appear in a ddn document). This class converts between masked and
 * plain text, splits masked lists and paths and trims masked text.</p>
 */
final class _DdnText
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Prevents instances of this class.
	 */
	private _DdnText()
	{}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Returns if the character at a position is masked by a preceding backslash.
	 * @param text Masked text.
	 * @param pos Position.
	 * @return Returns {@code true} if the character is masked, otherwise {@code false}.
	 */
	private static boolean _isMasked(String text, int pos)
	{
		int n = 0;
		for(int i = (pos - 1); ((i >= 0) && (text.charAt(i) == '\\')); i--) { n++; }

		return ((n % 2) == 1);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Masked NULL value.
	 */
	static final String _NULL = "\\0";



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Returns if a character is white space.
	 * <p>Includes non-breaking spaces, as {@code char.IsWhiteSpace} in .NET does.</p>
	 * @param c Character.
	 * @return Returns {@code true} if the character is white space, otherwise {@code false}.
	 */
	static boolean _isWhiteSpace(char c)
	{
		return (Character.isWhitespace(c) || Character.isSpaceChar(c));
	}


	/**
	 * Returns if a string is empty or consists of white space only.
	 * @param s String.
	 * @return Returns {@code true} if the string is blank, otherwise {@code false}.
	 */
	static boolean _isBlank(String s)
	{
		for(int i = 0; i < s.length(); i++)
		{
			if(!_isWhiteSpace(s.charAt(i))) { return false; }
		}
		return true;
	}


	/**
	 * Masks a string for use as a ddn name or value.
	 * @param value Plain text.
	 * @return Returns the masked text.
	 */
	static String _mask(String value)
	{
		String v = value.replace("\r\n", "\n");
		var rval = new StringBuilder(v.length() + 8);

		int first = 0;
		while((first < v.length()) && (v.charAt(first) == ' ')) { first++; }

		int last = v.length();
		while((last > first) && (v.charAt(last - 1) == ' ')) { last--; }

		for(int i = 0; i < v.length(); i++)
		{
			char c = v.charAt(i);
			switch(c)
			{
				case ' ' -> rval.append(((i < first) || (i >= last)) ? "\\_" : " ");
				case '\\', '/', '=', ';', ',', '{', '}' -> rval.append('\\').append(c);
				case '\n', '\r' -> rval.append("\\n");
				case '\t' -> rval.append("\\t");
				default -> rval.append(c);
			}
		}

		return rval.toString();
	}


	/**
	 * Converts masked text to plain text.
	 * @param text Masked text.
	 * @return Returns the plain text; {@code \n} becomes the line separator of the system.
	 */
	static String _unmask(String text)
	{
		if(text.indexOf('\\') < 0) { return text; }

		var rval = new StringBuilder(text.length());
		for(int i = 0; i < text.length(); i++)
		{
			char c = text.charAt(i);
			if((c != '\\') || (i == (text.length() - 1))) { rval.append(c); continue; }

			c = text.charAt(++i);
			switch(c)
			{
				case 'n' -> rval.append(System.lineSeparator());
				case 't' -> rval.append('\t');
				case '_' -> rval.append(' ');
				case '0' -> {}
				default -> rval.append(c);
			}
		}

		return rval.toString();
	}


	/**
	 * Removes unmasked leading and trailing whitespace from masked text.
	 * @param text Masked text.
	 * @return Returns the trimmed text.
	 */
	static String _trim(String text)
	{
		int first = 0;
		while((first < text.length()) && _isWhiteSpace(text.charAt(first))) { first++; }

		int last = text.length();
		while((last > first) && _isWhiteSpace(text.charAt(last - 1)) && (!_isMasked(text, last - 1))) { last--; }

		return text.substring(first, last);
	}


	/**
	 * Splits masked text at unmasked separators.
	 * @param text Masked text.
	 * @param separator Separator.
	 * @return Returns the masked parts.
	 */
	static List<String> _split(String text, char separator)
	{
		List<String> rval = new ArrayList<>();
		int start = 0;

		for(int i = 0; i < text.length(); i++)
		{
			if(text.charAt(i) == '\\') { i++; continue; }

			if(text.charAt(i) == separator)
			{
				rval.add(text.substring(start, i));
				start = (i + 1);
			}
		}
		rval.add(text.substring(start));

		return rval;
	}


	/**
	 * Splits a masked list value into its masked items.
	 * @param text Masked value text.
	 * @return Returns the trimmed, masked items. An empty value returns an empty list.
	 */
	static List<String> _splitList(String text)
	{
		List<String> rval = new ArrayList<>();
		if(_isBlank(text)) { return rval; }

		for(String i: _split(text, ',')) { rval.add(_trim(i)); }
		return rval;
	}


	/**
	 * Parses a ddn path.
	 * @param path Path.
	 * @return Returns the plain names of the path; "." and ".." are returned as they are.
	 */
	static _Path _parsePath(String path)
	{
		String p = _trim(path);
		List<String> names = new ArrayList<>();

		for(String i: _split(p, '/'))
		{
			String name = _trim(i);
			if(name.isEmpty()) { continue; }

			names.add((name.equals(".") || name.equals("..")) ? name : _unmask(name));
		}

		return new _Path(names, p.startsWith("/"));
	}


	/**
	 * Returns if a comment may start at a position.
	 * <p>A comment starts with {@code //} or {@code /*} at the beginning of the text, after whitespace or after a structural
	 * character ({@code ;}, <code>{</code>, <code>}</code>, {@code =}).</p>
	 * @param text Text.
	 * @param pos Position of the slash.
	 * @return Returns {@code true} if the slash starts a comment, otherwise {@code false}.
	 */
	static boolean _isCommentStart(String text, int pos)
	{
		if((pos + 1) >= text.length()) { return false; }
		if((text.charAt(pos + 1) != '/') && (text.charAt(pos + 1) != '*')) { return false; }
		if(pos == 0) { return true; }

		char prev = text.charAt(pos - 1);
		if(_isMasked(text, pos - 1)) { return false; }

		return (_isWhiteSpace(prev) || (prev == ';') || (prev == '{') || (prev == '}') || (prev == '='));
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] _Path                                                                                                    //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * This record represents a parsed path.
	 * @param names Plain names.
	 * @param absolute Determines if the path is absolute.
	 */
	record _Path(List<String> names, boolean absolute)
	{}
}
