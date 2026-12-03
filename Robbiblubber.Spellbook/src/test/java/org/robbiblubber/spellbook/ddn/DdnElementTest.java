package org.robbiblubber.spellbook.ddn;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;



/**
 * Tests for {@link DdnElement}.
 */
public class DdnElementTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the names of the child elements.
	 * @param elm Element.
	 * @return Returns the names.
	 */
	private static List<String> _names(DdnElement elm)
	{
		return elm.stream().map(DdnElement::getName).toList();
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Reading a missing path does not create it.
	 */
	@Test
	public void getMissingPathDoesNotCreate()
	{
		DdnElement ddn = Ddn.create();
		int n = ddn.get("a/b/c").getInt();
		DdnElement elm = ddn.get("x").get("y");

		assertEquals(0, n);
		assertFalse(elm.exists());
		assertTrue(elm.isNull());
		assertEquals(0, ddn.getElementCount());
		assertEquals("", ddn.toString());
	}


	/**
	 * Writing a missing path creates it.
	 */
	@Test
	public void setMissingPathCreatesPath()
	{
		DdnElement ddn = Ddn.create();
		ddn.get("layout").get("main").get("window").set(new int[] { 1, 2, 3 });
		ddn.set("a/b/c", 5);

		assertArrayEquals(new int[] { 1, 2, 3 }, ddn.get("layout/main/window").getIntArray());
		assertEquals(5, ddn.get("a/b/c").getInt());
		assertTrue(ddn.get("layout").isSection());
		assertTrue(ddn.get("a/b").exists());
	}


	/**
	 * Two handles to a missing path share the element.
	 */
	@Test
	public void twoHandlesToMissingPathShareElement()
	{
		DdnElement ddn = Ddn.create();
		DdnElement a = ddn.get("x");
		DdnElement b = ddn.get("x");

		a.set("p", 1);
		b.set("q", 2);
		a.set("r", 3);

		assertEquals(List.of("p", "q", "r"), _names(ddn.get("x")));
		assertEquals(3, b.get("r").getInt());
		assertEquals(3, b.getElementCount());
	}


	/**
	 * A handle sees an element created later.
	 */
	@Test
	public void handleSeesLaterCreatedElement()
	{
		DdnElement ddn = Ddn.create();
		DdnElement h = ddn.get("s/v");
		ddn.set("s/v", "hello");

		assertTrue(h.exists());
		assertEquals("hello", h.getString());
	}


	/**
	 * Resolves relative and absolute paths.
	 */
	@Test
	public void paths()
	{
		DdnElement ddn = Ddn.create("a { b { c = 1; } d = 2; } e = 3;");
		DdnElement b = ddn.get("a/b");

		assertEquals(1, b.get("./c").getInt());
		assertEquals(2, b.get("../d").getInt());
		assertEquals(3, b.get("../../e").getInt());
		assertEquals(2, ddn.get("a/b/../d").getInt());
		assertEquals(3, ddn.get("../e").getInt());
		assertEquals(3, b.get("/e").getInt());
		assertEquals(1, b.get("/a/b/c").getInt());
		assertSame(ddn, b.get("/"));

		b.set("/f", 4);
		assertEquals(4, ddn.get("f").getInt());
	}


	/**
	 * Gets path, root and parent.
	 */
	@Test
	public void pathAndRoot()
	{
		DdnElement ddn = Ddn.create("a { b { c = 1; } }");
		DdnElement c = ddn.get("a/b/c");

		assertEquals("/a/b/c", c.getPath());
		assertSame(ddn, c.getRoot());
		assertEquals("b", c.getParent().getName());
		assertTrue(ddn.isRoot());
		assertFalse(c.isRoot());
		assertEquals("/", ddn.getPath());
		assertEquals("/x/y", ddn.get("x/y").getPath());
	}


	/**
	 * Masks names in paths.
	 */
	@Test
	public void pathMaskedNames()
	{
		DdnElement ddn = Ddn.create();
		ddn.element("a/b").set(1);

		assertEquals("/a\\/b", ddn.element("a/b").getPath());
		assertEquals(1, ddn.get(ddn.element("a/b").getPath()).getInt());
		assertFalse(ddn.contains("a"));
	}


	/**
	 * Keeps the order of elements.
	 */
	@Test
	public void elementsKeepOrder()
	{
		DdnElement ddn = Ddn.create();
		ddn.set("z", 1).set("a", 2).set("m", 3);

		assertEquals(List.of("z", "a", "m"), _names(ddn));
	}


	/**
	 * Lists sections and values.
	 */
	@Test
	public void sectionsAndValues()
	{
		DdnElement ddn = Ddn.create("a = 1; s { x = 1; } b = 2; t { }");

		assertEquals(List.of("a", "b"), ddn.getValues().stream().map(DdnElement::getName).toList());
		assertEquals(List.of("s", "t"), ddn.getSections().stream().map(DdnElement::getName).toList());
		assertTrue(ddn.hasElements());
		assertEquals(4, ddn.getElementCount());

		int n = 0;
		for(DdnElement i: ddn) { n += ((i != null) ? 1 : 0); }
		assertEquals(4, n);
	}


	/**
	 * Checks if elements exist.
	 */
	@Test
	public void contains()
	{
		DdnElement ddn = Ddn.create("a { b = 1; }");

		assertTrue(ddn.contains("a"));
		assertTrue(ddn.contains("a/b"));
		assertFalse(ddn.contains("a/c"));
		assertFalse(ddn.contains("x/y"));
		assertTrue(ddn.get("a").contains("../a/b"));
	}


	/**
	 * Removes elements.
	 */
	@Test
	public void remove()
	{
		DdnElement ddn = Ddn.create("a { b = 1; c = 2; }");
		DdnElement b = ddn.get("a/b");

		assertTrue(b.remove());
		assertFalse(ddn.contains("a/b"));
		assertTrue(b.isRoot());
		assertEquals(1, b.getInt());
		assertFalse(b.remove());

		assertTrue(ddn.remove("a/c"));
		assertFalse(ddn.remove("a/c"));
		assertFalse(ddn.remove("x/y"));
		assertFalse(ddn.get("a").hasElements());

		ddn.set("a/b", 7);
		assertEquals(7, ddn.get("a/b").getInt());
		assertEquals(1, b.getInt());
	}


	/**
	 * Clears elements.
	 */
	@Test
	public void clear()
	{
		DdnElement ddn = Ddn.create("a { b = 1; } c = 2;");
		ddn.get("a").clear();
		ddn.get("c").clear();
		ddn.get("missing").clear();

		assertFalse(ddn.get("a").hasElements());
		assertTrue(ddn.get("a").isNull());
		assertTrue(ddn.get("c").isNull());
		assertFalse(ddn.contains("missing"));
	}


	/**
	 * Setting a value on a section removes the children.
	 */
	@Test
	public void setValueOnSectionRemovesChildren()
	{
		DdnElement ddn = Ddn.create("a { b = 1; }");
		DdnElement b = ddn.get("a/b");
		ddn.set("a", 5);

		assertFalse(ddn.get("a").isSection());
		assertEquals(5, ddn.get("a").getInt());
		assertTrue(b.isRoot());

		ddn = Ddn.create("a { b = 1; }");
		ddn.get("a").setNull();
		assertTrue(ddn.get("a").isNull());
		assertFalse(ddn.get("a").hasElements());
		assertEquals("a = \\0;\r\n", ddn.toString());
	}


	/**
	 * Setting an element copies its contents.
	 */
	@Test
	public void setElementCopiesContents()
	{
		DdnElement src = Ddn.create("s { a = 1; t { b = 2; } }");
		DdnElement ddn = Ddn.create();
		ddn.set("copy", src.get("s"));
		src.set("s/a", 9);

		assertEquals(1, ddn.get("copy/a").getInt());
		assertEquals(2, ddn.get("copy/t/b").getInt());
		assertEquals(2, src.get("s/t/b").getInt());

		ddn = Ddn.create("s { a = 1; }");
		ddn.set("s/inner", ddn.get("s"));
		assertEquals(1, ddn.get("s/inner/a").getInt());
		assertEquals(1, ddn.get("s/a").getInt());

		ddn = Ddn.create("s { a = 1; }");
		ddn.set("s", ddn.get("s"));
		assertEquals(1, ddn.get("s/a").getInt());
	}


	/**
	 * Renames elements.
	 */
	@Test
	public void rename()
	{
		DdnElement ddn = Ddn.create("a = 1; b = 2;");
		ddn.get("a").setName("c");

		assertFalse(ddn.contains("a"));
		assertEquals(1, ddn.get("c").getInt());
		assertEquals(List.of("c", "b"), _names(ddn));
		assertThrows(IllegalArgumentException.class, () -> ddn.get("c").setName("b"));
	}


	/**
	 * Moves elements.
	 */
	@Test
	public void moveTo()
	{
		DdnElement ddn = Ddn.create("a { x = 1; } b { x = 2; y = 3; }");
		ddn.get("b/x").moveTo(ddn.get("a"));
		ddn.get("b/y").moveTo(ddn.get("c"));

		assertEquals(2, ddn.get("a/x").getInt());
		assertEquals(3, ddn.get("c/y").getInt());
		assertFalse(ddn.get("b").hasElements());
		assertThrows(IllegalArgumentException.class, () -> ddn.get("a").moveTo(ddn.get("a")));
		assertThrows(IllegalArgumentException.class, () -> ddn.get("c").moveTo(ddn.get("c/y")));
	}


	/**
	 * Copies elements.
	 */
	@Test
	public void copyTo()
	{
		DdnElement ddn = Ddn.create("a { x = 1; } b { }");
		DdnElement copy = ddn.get("a").copyTo(ddn.get("b"));
		copy.set("x", 5);

		assertEquals(1, ddn.get("a/x").getInt());
		assertEquals(5, ddn.get("b/a/x").getInt());
	}


	/**
	 * Merges documents.
	 */
	@Test
	public void merge()
	{
		DdnElement ddn = Ddn.create("a = 1; s { x = 1; y = 1; t { p = 1; } }");
		DdnElement defaults = Ddn.create("a = 2; b = 2; s { y = 2; z = 2; t { q = 2; } }");
		ddn.merge(defaults);

		assertEquals(2, ddn.get("a").getInt());
		assertEquals(2, ddn.get("b").getInt());
		assertEquals(1, ddn.get("s/x").getInt());
		assertEquals(2, ddn.get("s/y").getInt());
		assertEquals(2, ddn.get("s/z").getInt());
		assertEquals(1, ddn.get("s/t/p").getInt());
		assertEquals(2, ddn.get("s/t/q").getInt());
		assertEquals(2, defaults.get("s/t/q").getInt());
	}


	/**
	 * Clones elements.
	 */
	@Test
	public void cloneElement()
	{
		DdnElement ddn = Ddn.create("s { a = 1; t { } }");
		DdnElement copy = ddn.get("s").clone();
		copy.set("a", 2);

		assertTrue(copy.isRoot());
		assertEquals("s", copy.getName());
		assertTrue(copy.get("t").isSection());
		assertEquals(1, ddn.get("s/a").getInt());
	}


	/**
	 * Gets and sets plain values.
	 */
	@Test
	public void value()
	{
		DdnElement ddn = Ddn.create("a = x\\,y; b = \\0; s { }");

		assertEquals("x,y", ddn.get("a").getValue());
		assertNull(ddn.get("b").getValue());
		assertNull(ddn.get("s").getValue());
		assertNull(ddn.get("missing").getValue());

		ddn.get("c").setValue("a;b");
		assertTrue(ddn.toString().contains("c = a\\;b;"));
	}


	/**
	 * Removes elements while iterating.
	 */
	@Test
	public void iterateWhileModifying()
	{
		DdnElement ddn = Ddn.create("a = 1; b = 2; c = 3;");
		for(DdnElement i: ddn) { i.remove(); }

		assertEquals(0, ddn.getElementCount());
	}


	/**
	 * Gets elements by plain name.
	 */
	@Test
	public void elementByName()
	{
		DdnElement ddn = Ddn.create("a { b = 1; }");
		DdnElement x = ddn.element("x/y");

		assertEquals(1, ddn.get("a").element("b").getInt());
		assertFalse(x.exists());

		x.set("z", 2);
		assertEquals(2, ddn.element("x/y").element("z").getInt());
		assertFalse(ddn.contains("x"));
	}


	/**
	 * Creates elements from text.
	 */
	@Test
	public void constructorText()
	{
		var ddn = new DdnElement("a = 1; s { b = 2; }");

		assertTrue(ddn.isRoot());
		assertTrue(ddn.exists());
		assertEquals(2, ddn.get("s/b").getInt());
		assertEquals(0, new DdnElement().getElementCount());
	}


	/**
	 * Turns an element into a section.
	 */
	@Test
	public void setSection()
	{
		DdnElement ddn = Ddn.create("v = 1;");
		ddn.get("v").setSection();
		ddn.get("new").setSection();

		assertTrue(ddn.get("v").isSection());
		assertTrue(ddn.get("new").isSection());
		assertEquals("new { } v { }", ddn.toString(Ddn.Options.SINGLE_LINE));
	}
}
