package org.robbiblubber.spellbook.ddn;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;



/**
 * Tests for the ddn parser.
 */
public class DdnParserTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Sample from the specification.
	 */
	private static final String _SPEC_SAMPLE = """
		type = T;                                  // value
		time = 2022-11-19 05:33:20+00:00;
		winpath = \\\\\\\\svr1\\\\folder;

		sec1                                       // section
		{
		   type = S;
		   fab = Cotton;
		   n = 20;

		   sub1                                    // subsection
		   {
			  vals = 1.2, 1.4, 1.3;
		   }

		   sub2
		   {
			  vals = 2.3, 2.6, 1.7;
		   }
		}

		sec2
		{
		   /* a multi line comment in a single line */
		   type = X;
		   unused = true;
		}
		""";



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Parses the specification sample.
	 */
	@Test
	public void parseSpecificationSample()
	{
		DdnElement ddn = Ddn.create(_SPEC_SAMPLE);

		assertEquals("T", ddn.get("type").getString());
		assertEquals(Instant.parse("2022-11-19T05:33:20Z"), ddn.get("time").get(Instant.class));
		assertEquals("\\\\svr1\\folder", ddn.get("winpath").getString());
		assertEquals("Cotton", ddn.get("sec1/fab").getString());
		assertEquals(20, ddn.get("sec1/n").getInt());
		assertArrayEquals(new double[] { 1.2, 1.4, 1.3 }, ddn.get("sec1/sub1/vals").getDoubleArray());
		assertArrayEquals(new double[] { 2.3, 2.6, 1.7 }, ddn.get("/sec1/sub2/vals").getDoubleArray());
		assertTrue(ddn.get("sec2/unused").getBoolean());
		assertEquals("X", ddn.get("sec2/type").getString());
		assertEquals(5, ddn.getElementCount());
		assertEquals(List.of("sub1", "sub2"), ddn.get("sec1").getSections().stream().map(DdnElement::getName).toList());
		assertEquals(OffsetDateTime.parse("2022-11-19T05:33:20Z"), ddn.get("time").get(OffsetDateTime.class));
	}


	/**
	 * Parses masked characters.
	 */
	@Test
	public void parseMaskedCharacters()
	{
		DdnElement ddn = Ddn.create("a = x\\=y\\;z\\,w\\{v\\}u\\/t\\\\s; b = \\_padded\\_; c = line1\\nline2\\ttab; d = \\0; e = ;");

		assertEquals("x=y;z,w{v}u/t\\s", ddn.get("a").getString());
		assertEquals(" padded ", ddn.get("b").getString());
		assertEquals("line1" + System.lineSeparator() + "line2\ttab", ddn.get("c").getString());
		assertTrue(ddn.get("d").isNull());
		assertNull(ddn.get("d").get(String.class));
		assertFalse(ddn.get("e").isNull());
		assertEquals("", ddn.get("e").get(String.class));
	}


	/**
	 * Parses masked names.
	 */
	@Test
	public void parseMaskedNames()
	{
		DdnElement ddn = Ddn.create("a\\/b = 1; \\_x\\_ = 2; s\\=t { [0] = 3; }");

		assertEquals(1, ddn.element("a/b").getInt());
		assertEquals(1, ddn.get("a\\/b").getInt());
		assertEquals(2, ddn.element(" x ").getInt());
		assertEquals(3, ddn.get("s=t/[0]").getInt());
	}


	/**
	 * Parses comments.
	 */
	@Test
	public void parseComments()
	{
		DdnElement ddn = Ddn.create("""
			// comment at start
			a = 1; // trailing comment
			b = 2;// directly after semicolon
			/* multi
			   line */ c = 3;
			d = x /* inside */ y;
			e = 5;/* after semicolon */
			""");

		assertEquals(1, ddn.get("a").getInt());
		assertEquals(2, ddn.get("b").getInt());
		assertEquals(3, ddn.get("c").getInt());
		assertEquals("x   y", ddn.get("d").getString());
		assertEquals(5, ddn.get("e").getInt());
		assertEquals(5, ddn.getElementCount());
	}


	/**
	 * Keeps slashes in values.
	 */
	@Test
	public void parseSlashesInValues()
	{
		DdnElement ddn = Ddn.create("url = https://robbiblubber.org/path; file = c:/temp//x; next = 1;");

		assertEquals("https://robbiblubber.org/path", ddn.get("url").getString());
		assertEquals("c:/temp//x", ddn.get("file").getString());
		assertEquals(1, ddn.get("next").getInt());
	}


	/**
	 * Parses a comment after an equals sign.
	 */
	@Test
	public void parseCommentAfterEquals()
	{
		DdnElement ddn = Ddn.create("a =// comment\n5; b = 6;");

		assertEquals(5, ddn.get("a").getInt());
		assertEquals(6, ddn.get("b").getInt());
	}


	/**
	 * Accepts lenient syntax.
	 */
	@Test
	public void parseLenient()
	{
		DdnElement ddn = Ddn.create("s { a = 1 } b = 2");
		assertEquals(1, ddn.get("s/a").getInt());
		assertEquals(2, ddn.get("b").getInt());

		ddn = Ddn.create("flag; a = 1;");
		assertTrue(ddn.contains("flag"));
		assertTrue(ddn.get("flag").isNull());

		ddn = Ddn.create("s = { a = 1; }");
		assertTrue(ddn.get("s").isSection());
		assertEquals(1, ddn.get("s/a").getInt());

		ddn = Ddn.create("} a = 1; s { b = 2;");
		assertEquals(1, ddn.get("a").getInt());
		assertEquals(2, ddn.get("s/b").getInt());

		ddn = Ddn.create("a = 1; /* b = 2;");
		assertEquals(1, ddn.get("a").getInt());
		assertFalse(ddn.contains("b"));

		ddn = Ddn.create("{ a = 1; } b = 2;");
		assertEquals(1, ddn.get("a").getInt());
		assertEquals(2, ddn.get("b").getInt());
	}


	/**
	 * Parses an empty section.
	 */
	@Test
	public void parseEmptySection()
	{
		DdnElement ddn = Ddn.create("s { }");

		assertTrue(ddn.get("s").isSection());
		assertFalse(ddn.get("s").hasElements());
		assertFalse(ddn.get("s").isNull());
	}


	/**
	 * Replaces duplicate values.
	 */
	@Test
	public void parseDuplicateValues()
	{
		DdnElement ddn = Ddn.create("a = 1; b = 2; a = 3;");

		assertEquals(3, ddn.get("a").getInt());
		assertEquals(List.of("a", "b"), ddn.stream().map(DdnElement::getName).toList());
		assertEquals(List.of("/a"), ddn.getParsedDuplicates().stream().map(DdnElement::getPath).toList());
	}


	/**
	 * Merges duplicate sections.
	 */
	@Test
	public void parseDuplicateSections()
	{
		DdnElement ddn = Ddn.create("s { a = 1; t { x = 1; } } s { b = 2; t { y = 2; } }");

		assertEquals(1, ddn.get("s/a").getInt());
		assertEquals(2, ddn.get("s/b").getInt());
		assertEquals(1, ddn.get("s/t/x").getInt());
		assertEquals(2, ddn.get("s/t/y").getInt());
		assertEquals(Set.of("/s", "/s/t"), ddn.getParsedDuplicates().stream().map(DdnElement::getPath).collect(Collectors.toSet()));
	}


	/**
	 * Trims white space and joins lines.
	 */
	@Test
	public void parseWhitespace()
	{
		assertEquals("some  value", Ddn.create("\t my name \t=\r\n  some  value \t;").get("my name").getString());
		assertArrayEquals(new int[] { 1, 2, 3 }, Ddn.create("vals = 1,\r\n       2,\r\n       3;").get("vals").getIntArray());
		assertEquals("x", Ddn.create("a = \u00A0x\u00A0;").get("a").getString());
	}


	/**
	 * Replaces the contents when the text is set.
	 */
	@Test
	public void textReplacesContents()
	{
		DdnElement ddn = Ddn.create("a = 1;");
		ddn.setText("b = 2;");

		assertFalse(ddn.contains("a"));
		assertEquals(2, ddn.get("b").getInt());
	}
}
