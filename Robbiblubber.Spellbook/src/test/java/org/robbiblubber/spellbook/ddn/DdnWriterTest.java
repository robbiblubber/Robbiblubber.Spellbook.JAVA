package org.robbiblubber.spellbook.ddn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;

import org.junit.jupiter.api.Test;



/**
 * Tests for writing ddn text.
 */
public class DdnWriterTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a sample document.
	 * @return Returns the document.
	 */
	private static DdnElement _createSample()
	{
		DdnElement rval = Ddn.create();
		rval.set("name", "Sample");
		rval.set("window/size", new int[] { 800, 600 });
		rval.set("window/state", DayOfWeek.MONDAY);
		rval.set("count", 3);
		rval.get("empty").setNull();

		return rval;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Writes with default options.
	 */
	@Test
	public void toStringDefault()
	{
		assertEquals("count = 3;\r\n" +
					 "empty = \\0;\r\n" +
					 "name = Sample;\r\n" +
					 "\r\n" +
					 "window\r\n" +
					 "{\r\n" +
					 "    size = 800, 600;\r\n" +
					 "    state = MONDAY;\r\n" +
					 "}\r\n", _createSample().toString());
	}


	/**
	 * Writes a single line.
	 */
	@Test
	public void toStringSingleLine()
	{
		assertEquals("count = 3; empty = \\0; name = Sample; window { size = 800, 600; state = MONDAY; }",
					 _createSample().toString(Ddn.Options.SINGLE_LINE));
	}


	/**
	 * Writes in the order of creation.
	 */
	@Test
	public void toStringUnordered()
	{
		assertEquals("name = Sample; count = 3; empty = \\0; window { size = 800, 600; state = MONDAY; }",
					 _createSample().toString(Ddn.Options.DEFAULT.withOrdered(false).withMultiLine(false)));
	}


	/**
	 * Omits NULL values.
	 */
	@Test
	public void toStringIgnoreNull()
	{
		assertFalse(_createSample().toString(Ddn.Options.SINGLE_LINE.withIgnoreNullElements(true)).contains("empty"));
	}


	/**
	 * Uses indentation and line break settings.
	 */
	@Test
	public void toStringFormatting()
	{
		DdnElement ddn = Ddn.create("a = 1; s { b = 2; t { c = 3; } }");

		assertEquals("a = 1;\ns\n{\n\tb = 2;\n\tt\n\t{\n\t\tc = 3;\n\t}\n}\n",
					 ddn.toString(Ddn.Options.DEFAULT.withIndent("\t").withNewLine("\n").withSectionSpacing(false)));
	}


	/**
	 * Sorts numbers in names numerically.
	 */
	@Test
	public void toStringNaturalOrder()
	{
		DdnElement ddn = Ddn.create();
		for(String i: new String[] { "[10]", "[2]", "[1]", "b", "a10", "a9", "A" }) { ddn.set(i, 0); }

		assertEquals("A = 0; [1] = 0; [2] = 0; [10] = 0; a9 = 0; a10 = 0; b = 0;", ddn.toString(Ddn.Options.SINGLE_LINE));
	}


	/**
	 * Writes an empty section.
	 */
	@Test
	public void toStringEmptySection()
	{
		DdnElement ddn = Ddn.create("s { }");

		assertEquals("s\r\n{\r\n}\r\n", ddn.toString());
		assertTrue(Ddn.create(ddn.toString()).get("s").isSection());
	}


	/**
	 * Writes sections and values on their own.
	 */
	@Test
	public void toStringSectionAndValue()
	{
		DdnElement ddn = Ddn.create("s { a = 1; } v = x;");

		assertEquals("a = 1;", ddn.get("s").toString(Ddn.Options.SINGLE_LINE));
		assertEquals("v = x;", ddn.get("v").toString(Ddn.Options.SINGLE_LINE));
		assertEquals("a = 1;\r\n", ddn.get("s").getText());
	}


	/**
	 * Masks names.
	 */
	@Test
	public void toStringMaskedNames()
	{
		DdnElement ddn = Ddn.create();
		ddn.element(" a=b/c ").set(1);

		assertEquals("\\_a\\=b\\/c\\_ = 1;", ddn.toString(Ddn.Options.SINGLE_LINE));
		assertEquals(1, Ddn.create(ddn.toString()).element(" a=b/c ").getInt());
	}


	/**
	 * Keeps parsed values unchanged.
	 */
	@Test
	public void toStringParsedValuesUnchanged()
	{
		String text = "url = https://robbiblubber.org;\r\nvals = 1.2, 1.4;\r\nwinpath = \\\\\\\\svr1\\\\folder;\r\n";
		assertEquals(text, Ddn.create(text).toString());
	}


	/**
	 * Reads written text back.
	 */
	@Test
	public void roundTrip()
	{
		DdnElement ddn = _createSample();
		ddn.set("deep/a/b/c/d", "x;y");
		ddn.set("deep/a/list", new String[] { "1,2", "3" });

		String text = ddn.toString();
		assertEquals(text, Ddn.create(text).toString());
		assertEquals(text, Ddn.create(ddn.toString(Ddn.Options.SINGLE_LINE)).toString());
	}
}
