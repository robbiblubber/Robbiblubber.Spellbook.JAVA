package org.robbiblubber.spellbook.ddn;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;



/**
 * This class parses ddn text.
 * <p>The parser is lenient: a missing semicolon before a closing bracket or at the end of the text, a statement without equals
 * sign (NULL value), unbalanced brackets and the obsolete equals sign in section declarations are accepted.</p>
 * <p>Values are kept in their masked form; comments inside values are replaced by a space.</p>
 */
final class _DdnParser
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Text.
	 */
	private final String _text;

	/**
	 * Duplicate element list.
	 */
	private final List<DdnElement> _duplicates;

	/**
	 * Statement buffer.
	 */
	private final StringBuilder _statement = new StringBuilder();

	/**
	 * Position of the first unmasked equals sign in the statement buffer.
	 */
	private int _equals = -1;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class.
	 * @param text Text.
	 * @param duplicates List that receives elements that are defined more than once, or {@code null}.
	 */
	private _DdnParser(String text, List<DdnElement> duplicates)
	{
		_text = text;
		_duplicates = duplicates;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Parses ddn text into an element.
	 * @param text Text.
	 * @param root Element that receives the parsed elements.
	 * @param duplicates List that receives elements that are defined more than once, or {@code null}.
	 */
	static void _parse(String text, DdnElement root, List<DdnElement> duplicates)
	{
		new _DdnParser(text, duplicates)._parse(root);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Clears the statement buffer.
	 */
	private void _reset()
	{
		_statement.setLength(0);
		_equals = -1;
	}


	/**
	 * Adds the value statement in the buffer to a section.
	 * @param section Section.
	 */
	private void _addValue(DdnElement section)
	{
		String stmt = _statement.toString();
		int eq = _equals;
		_reset();

		if(_DdnText._isBlank(stmt)) { return; }

		String name = _DdnText._unmask(_DdnText._trim((eq < 0) ? stmt : stmt.substring(0, eq)));
		String text = ((eq < 0) ? _DdnText._NULL : _DdnText._trim(stmt.substring(eq + 1)));
		if(name.isEmpty()) { return; }

		boolean duplicate = section._hasChild(name);
		var elm = section._parseChild(name, false);
		elm._setText(text);
		if(duplicate && (_duplicates != null)) { _duplicates.add(elm); }
	}


	/**
	 * Opens a section for the section declaration in the buffer.
	 * @param section Parent section.
	 * @return Returns the new section; a section without name returns the parent section, its elements are added there.
	 */
	private DdnElement _openSection(DdnElement section)
	{
		String stmt = _statement.toString();
		if((_equals >= 0) && _DdnText._isBlank(stmt.substring(_equals + 1))) { stmt = stmt.substring(0, _equals); }
		_reset();

		String name = _DdnText._unmask(_DdnText._trim(stmt));
		if(name.isEmpty()) { return section; }

		boolean duplicate = section._hasChild(name);
		var rval = section._parseChild(name, true);
		if(duplicate && (_duplicates != null)) { _duplicates.add(rval); }

		return rval;
	}


	/**
	 * Parses the text into an element.
	 * @param root Root element.
	 */
	private void _parse(DdnElement root)
	{
		Deque<DdnElement> sections = new ArrayDeque<>();
		DdnElement cur = root;
		String t = _text;

		for(int i = 0; i < t.length(); i++)
		{
			char c = t.charAt(i);

			if(c == '\\')
			{
				_statement.append(c);
				if((i + 1) < t.length()) { _statement.append(t.charAt(++i)); }
				continue;
			}

			if((c == '/') && _DdnText._isCommentStart(t, i))
			{
				if(t.charAt(i + 1) == '/')
				{
					while(((i + 1) < t.length()) && (t.charAt(i + 1) != '\n')) { i++; }
				}
				else
				{
					int end = t.indexOf("*/", i + 2);
					i = ((end < 0) ? t.length() : (end + 1));
				}

				_statement.append(' ');
				continue;
			}

			switch(c)
			{
				case '=' ->
				{
					if(_equals < 0) { _equals = _statement.length(); }
					_statement.append(c);
				}
				case ';' -> _addValue(cur);
				case '{' ->
				{
					sections.push(cur);
					cur = _openSection(cur);
				}
				case '}' ->
				{
					_addValue(cur);
					if(!sections.isEmpty()) { cur = sections.pop(); }
				}
				default -> _statement.append(c);
			}
		}

		_addValue(cur);
	}
}
