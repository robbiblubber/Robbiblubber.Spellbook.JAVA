package org.robbiblubber.spellbook.ddn;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;



/**
 * Tests for ddn serialization.
 */
@Isolated
public class DdnSerializerTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Field providing a generic list type.
	 */
	private List<Integer> _ints;

	/**
	 * Field providing a generic list type.
	 */
	private List<Address> _addresses;

	/**
	 * Field providing a generic map type.
	 */
	private Map<String, Double> _doubles;

	/**
	 * Field providing a generic map type.
	 */
	private Map<Integer, Integer> _intMap;

	/**
	 * Field providing a generic map type.
	 */
	private Map<String, Integer> _intValues;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the generic type of a field of this class.
	 * @param name Field name.
	 * @return Returns the type.
	 */
	private static Type _type(String name)
	{
		try
		{
			return DdnSerializerTest.class.getDeclaredField(name).getGenericType();
		}
		catch(NoSuchFieldException ex) { throw new IllegalStateException(ex); }
	}


	/**
	 * Serializes an object to text and deserializes it.
	 * @param <T> Type.
	 * @param obj Object.
	 * @param options Options.
	 * @return Returns the deserialized object.
	 */
	@SuppressWarnings("unchecked")
	private static <T> T _roundTrip(T obj, DdnSerializationOptions options)
	{
		String text = Ddn.serialize(obj, options).toString();
		return (T) Ddn.deserialize(obj.getClass(), Ddn.create(text), options);
	}


	/**
	 * Serializes an object to text and deserializes it.
	 * @param <T> Type.
	 * @param obj Object.
	 * @return Returns the deserialized object.
	 */
	private static <T> T _roundTrip(T obj)
	{
		return _roundTrip(obj, null);
	}


	/**
	 * Creates a person.
	 * @return Returns the person.
	 */
	private static Person _createPerson()
	{
		Person rval = new Person();
		rval.setName("Debbie / \"Deb\"; {x} = y");
		rval.setAge(37);
		rval.setSalary(new BigDecimal("1234.56"));
		rval.setBirthday(LocalDateTime.of(1988, 4, 3, 0, 0));
		rval.setDayOff(DayOfWeek.FRIDAY);
		rval.setTags(new String[] { "a", "b, c", "" });
		rval.setHome(new Address("Main Street 1", "Vienna"));
		rval.setAddresses(List.of(new Address("One", null), new Address("Two", "Graz")));
		rval.setScores(new LinkedHashMap<>(Map.of("math", 1, "a/b", 2, "x y", 3)));

		return rval;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Removes the serializers registered by the tests.
	 */
	@AfterEach
	public void tearDown()
	{
		Ddn.unregisterSerializer(Color.class);
		Ddn.unregisterSerializer(Size.class);
	}


	/**
	 * A class with values, collections, nested objects and maps survives a text round trip.
	 */
	@Test
	public void pocoRoundTrip()
	{
		Person p = _createPerson();
		Person r = _roundTrip(p);

		assertEquals(p.getName(), r.getName());
		assertEquals(37, r.getAge());
		assertEquals(new BigDecimal("1234.56"), r.getSalary());
		assertEquals(p.getBirthday(), r.getBirthday());
		assertEquals(DayOfWeek.FRIDAY, r.getDayOff());
		assertArrayEquals(p.getTags(), r.getTags());
		assertEquals("Main Street 1", r.getHome().getStreet());
		assertEquals("Vienna", r.getHome().getCity());
		assertEquals(List.of("One", "Two"), r.getAddresses().stream().map(Address::getStreet).toList());
		assertNull(r.getAddresses().get(0).getCity());
		assertEquals(p.getScores(), r.getScores());
	}


	/**
	 * Serialization writes values, sections and arrays.
	 */
	@Test
	public void pocoStructure()
	{
		DdnElement ddn = Ddn.serialize(_createPerson());

		assertEquals("37", ddn.get("age").getValue());
		assertEquals("FRIDAY", ddn.get("dayOff").getValue());
		assertTrue(ddn.get("home").isSection());
		assertEquals("Vienna", ddn.get("home/city").getValue());
		assertEquals("Two", ddn.get("addresses").element("1").get("street").getString());
		assertEquals(2, ddn.get("scores").element("a/b").getInt());
		assertFalse(ddn.get("tags").isSection());
		assertFalse(ddn.contains("$type"));
		assertFalse(ddn.contains("class"));
	}


	/**
	 * Missing elements keep the values set by the constructor.
	 */
	@Test
	public void missingElementsKeepDefaults()
	{
		Defaults d = Ddn.deserialize(Defaults.class, Ddn.create("b = changed;"));

		assertEquals(17, d.getA());
		assertEquals("changed", d.getB());
	}


	/**
	 * An existing object is filled.
	 */
	@Test
	public void existingObjectIsFilled()
	{
		Person p = new Person();
		p.setName("Old");
		p.setAge(5);
		p.setTags(new String[] { "x" });

		Person r = Ddn.deserializeInto(p, Ddn.create("age = 6;"));

		assertSame(p, r);
		assertEquals("Old", p.getName());
		assertEquals(6, p.getAge());
		assertArrayEquals(new String[] { "x" }, p.getTags());
	}


	/**
	 * Unknown elements are ignored, names are matched case-insensitively.
	 */
	@Test
	public void unknownElementsIgnored()
	{
		Defaults d = Ddn.deserialize(Defaults.class, Ddn.create("X = 1; Y { Z = 2; } A = 4;"));
		assertEquals(4, d.getA());
	}


	/**
	 * NULL members are written and read as NULL.
	 */
	@Test
	public void nullMembers()
	{
		Person p = new Person();
		DdnElement ddn = Ddn.serialize(p);

		assertTrue(ddn.get("home").isNull());
		assertTrue(ddn.get("birthday").isNull());

		Person r = new Person();
		r.setHome(new Address());
		r.setBirthday(LocalDateTime.now());
		Ddn.deserializeInto(r, Ddn.create(ddn.toString()));

		assertNull(r.getHome());
		assertNull(r.getBirthday());
	}


	/**
	 * Invalid values keep the existing value.
	 */
	@Test
	public void invalidValueKeepsExisting()
	{
		assertEquals(17, Ddn.deserialize(Defaults.class, Ddn.create("a = abc;")).getA());
	}


	/**
	 * Enums are read by name and ordinal.
	 */
	@Test
	public void enumNamesAndOrdinals()
	{
		assertEquals(DayOfWeek.THURSDAY, Ddn.deserialize(Person.class, Ddn.create("dayOff = 3;")).getDayOff());
		assertEquals(DayOfWeek.MONDAY, Ddn.deserialize(Person.class, Ddn.create("dayOff = monday;")).getDayOff());
	}


	/**
	 * Scalars at the root are written to the element "value".
	 */
	@Test
	public void rootScalarUsesValueElement()
	{
		DdnElement ddn = Ddn.serialize(42);

		assertEquals(42, ddn.get("value").getInt());
		assertEquals(42, Ddn.deserialize(Integer.class, Ddn.create(ddn.toString())));
		assertEquals(42, Ddn.deserialize(int.class, ddn));
		assertEquals("hello", Ddn.deserialize(String.class, Ddn.serialize("hello")));
	}


	/**
	 * Arrays of scalars at the root are written to the element "value".
	 */
	@Test
	public void rootArrayUsesValueElement()
	{
		DdnElement ddn = Ddn.serialize(new int[] { 1, 2, 3 });

		assertEquals("1, 2, 3", ddn.get("value").getValue());
		assertEquals(List.of(1, 2, 3), Ddn.deserialize(_type("_ints"), ddn, null));
		assertArrayEquals(new int[] { 1, 2, 3 }, Ddn.deserialize(int[].class, ddn));
	}


	/**
	 * Scalars below the root are written to the element.
	 */
	@Test
	public void nonRootScalar()
	{
		DdnElement ddn = Ddn.create();
		Ddn.serialize(5, ddn.get("a/b"));

		assertEquals(5, ddn.get("a/b").getInt());
		assertEquals(5, Ddn.deserialize(int.class, ddn.get("a/b")));
	}


	/**
	 * Collections and maps of objects can be serialized at the root.
	 */
	@Test
	public void rootCollections()
	{
		DdnElement ddn = Ddn.serialize(List.of(new Address("A", null), new Address("B", null)));

		@SuppressWarnings("unchecked")
		List<Address> list = (List<Address>) Ddn.deserialize(_type("_addresses"), Ddn.create(ddn.toString()), null);
		assertEquals(List.of("A", "B"), list.stream().map(Address::getStreet).toList());

		Map<String, Double> map = Map.of("pi", 3.14, "e", 2.72);
		assertEquals(map, Ddn.deserialize(_type("_doubles"), Ddn.create(Ddn.serialize(map).toString()), null));
	}


	/**
	 * Missing elements return {@code null} or the default value of primitive types.
	 */
	@Test
	public void missingReturnsDefault()
	{
		DdnElement ddn = Ddn.create();

		assertNull(Ddn.deserialize(Person.class, ddn.get("nothing")));
		assertEquals(0, Ddn.deserialize(int.class, ddn.get("nothing")));
		assertNull(Ddn.deserialize((Type) Person.class, ddn.get("nothing"), null));
	}


	/**
	 * Serialization replaces the contents of the element.
	 */
	@Test
	public void serializeReplacesContents()
	{
		DdnElement ddn = Ddn.create("old = 1; s { x = 2; }");
		Ddn.serialize(new Defaults(), ddn.get("s"));

		assertFalse(ddn.get("s/x").exists());
		assertEquals(17, ddn.get("s/a").getInt());
		assertEquals(1, ddn.get("old").getInt());
	}


	/**
	 * Records are created with the canonical constructor.
	 */
	@Test
	public void recordRoundTrip()
	{
		assertEquals(new Point(3, -4), _roundTrip(new Point(3, -4)));

		DdnElement ddn = Ddn.serialize(new Line(new Point(1, 2), new Point(3, 4), "x"));
		assertEquals(-4, Ddn.serialize(new Point(3, -4)).get("y").getInt());
		assertFalse(ddn.contains("label"));
		assertEquals(new Line(new Point(1, 2), new Point(3, 4), null), Ddn.deserialize(Line.class, ddn));
	}


	/**
	 * Records are recreated when deserialized into an existing record.
	 */
	@Test
	public void recordInto()
	{
		Line l = new Line(new Point(1, 2), new Point(3, 4), "label");
		Line r = Ddn.deserializeInto(l, Ddn.create("to { x = 9; }"));

		assertEquals(new Line(new Point(1, 2), new Point(9, 0), "label"), r);
	}


	/**
	 * Classes without default constructor are created with a constructor whose parameters match members.
	 */
	@Test
	public void constructorParameters()
	{
		Immutable i = Ddn.deserialize(Immutable.class, Ddn.create("name = n;"));

		assertEquals("n", i.getName());
		assertEquals(0, i.getCount());
		assertEquals(7, Ddn.deserialize(Immutable.class, Ddn.create("name = n; count = 7;")).getCount());
	}


	/**
	 * Getter-only properties of scalar types are not serialized.
	 */
	@Test
	public void computedPropertiesNotSerialized()
	{
		DdnElement ddn = Ddn.serialize(new Immutable("a", 1));

		assertFalse(ddn.contains("computed"));
		assertEquals("a1", _roundTrip(new Immutable("a", 1)).getComputed());
	}


	/**
	 * Element members are copied.
	 */
	@Test
	public void ddnElementMember()
	{
		Shape s = new Shape();
		s.setData(Ddn.create("a = 1; b { c = 2; }"));
		DdnElement ddn = Ddn.serialize(s);

		assertEquals(2, ddn.get("data/b/c").getInt());

		Shape r = Ddn.deserialize(Shape.class, Ddn.create(ddn.toString()));
		assertEquals(2, r.getData().get("b/c").getInt());
		assertTrue(r.getData().isRoot());
	}


	/**
	 * Members are selected by accessors and annotations.
	 */
	@Test
	public void memberSelection()
	{
		Accessors a = new Accessors();
		a.setOriginal(7);
		a.setWriteOnly(8);
		a.setInternal(9);
		a.setIgnored(2);
		a.setPrivate(4);
		a.hide(6);
		a.receiveStored("Abc");
		a.getFilled().add(1);
		a.getInner().setStreet("S");
		a.setActive(true);

		DdnElement ddn = Ddn.serialize(a);

		assertEquals(4, ddn.get("privateSet").getInt());
		assertEquals("1", ddn.get("filled").getValue());
		assertEquals("S", ddn.get("inner/street").getValue());
		assertTrue(ddn.get("active").getBoolean());
		assertEquals(7, ddn.get("renamed").getInt());
		assertFalse(ddn.contains("original"));
		assertEquals(8, ddn.get("writeOnly").getInt());
		assertEquals(6, ddn.get("hidden").getInt());
		assertEquals("ABC", ddn.get("stored").getValue());
		assertFalse(ddn.contains("ignored"));
		assertFalse(ddn.contains("internal"));
		assertFalse(ddn.contains("field"));
		assertFalse(ddn.contains("computed"));
		assertFalse(ddn.contains("loose"));
		assertEquals(8, ddn.getElementCount());
	}


	/**
	 * Members are deserialized by accessors and annotations.
	 */
	@Test
	public void memberSelectionDeserialize()
	{
		Accessors a = Ddn.deserialize(Accessors.class, Ddn.create("privateSet = 1; filled = 3, 4; inner { street = s; } ignored = 5; " +
																  "renamed = 6; writeOnly = 7; internal = 8; hidden = 9; stored = XyZ; " +
																  "active = true;"));

		assertEquals(1, a.getPrivateSet());
		assertEquals(List.of(3, 4), a.getFilled());
		assertEquals("s", a.getInner().getStreet());
		assertEquals(1, a.getIgnored());
		assertEquals(6, a.getOriginal());
		assertEquals(0, a.getWriteOnly());
		assertEquals(0, a.getInternal());
		assertEquals(9, a.hidden());
		assertEquals("XYZ", a.provideStored());
		assertTrue(a.isActive());
	}


	/**
	 * Getter-only collections are cleared and filled.
	 */
	@Test
	public void fillOnlyCollectionCleared()
	{
		Accessors a = new Accessors();
		a.getFilled().addAll(List.of(1, 2, 3));
		List<Integer> filled = a.getFilled();

		Ddn.deserializeInto(a, Ddn.create("filled = 9;"));

		assertSame(filled, a.getFilled());
		assertEquals(List.of(9), a.getFilled());
	}


	/**
	 * Fields are serialized with {@link DdnSerializable}; leading underscores are removed from element names.
	 */
	@Test
	public void serializableFields()
	{
		WithFields w = new WithFields();
		w.a = 1;
		w.setB("b");
		w.setP(2);

		DdnElement ddn = Ddn.serialize(w);

		assertEquals(1, ddn.get("a").getInt());
		assertEquals("b", ddn.get("b").getValue());
		assertFalse(ddn.contains("p"));
		assertFalse(ddn.contains("_b"));
		assertFalse(ddn.contains("skipped"));

		WithFields r = Ddn.deserialize(WithFields.class, Ddn.create(ddn.toString()));
		assertEquals(1, r.a);
		assertEquals("b", r.getB());
	}


	/**
	 * Arrays, lists, sets and maps survive a text round trip.
	 */
	@Test
	public void collectionsRoundTrip()
	{
		Collections c = new Collections();
		c.setArray(new int[] { 1, 2, 3 });
		c.setNullables(Arrays.asList(1, null, 3));
		c.setNested(List.of(List.of(1, 2), List.of(), List.of(3)));
		c.setMatrix(new int[][] { { 1, 2 }, {}, { 3 } });
		c.setObjects(Arrays.asList(new Address("a", null), null, new Address("c", null)));
		c.setSet(Set.of("x", "y"));
		c.setReadOnly(List.of("r1", "r2"));
		c.setByNumber(Map.of(10, new Address("ten", null), 2, new Address("two", null)));
		c.setMap(Map.of("k", "v", "{odd} = key;", "w"));
		c.setLists(Map.of("a", List.of(1, 2), "b", List.of()));
		c.setLinked(new LinkedList<>(List.of(5, 6)));

		Collections r = _roundTrip(c);

		assertArrayEquals(c.getArray(), r.getArray());
		assertEquals(c.getNullables(), r.getNullables());
		assertEquals(c.getNested(), r.getNested());
		assertArrayEquals(c.getMatrix(), r.getMatrix());
		assertEquals(3, r.getObjects().size());
		assertNull(r.getObjects().get(1));
		assertEquals("c", r.getObjects().get(2).getStreet());
		assertEquals(c.getSet(), r.getSet());
		assertEquals(c.getReadOnly(), r.getReadOnly());
		assertEquals("ten", r.getByNumber().get(10).getStreet());
		assertEquals("two", r.getByNumber().get(2).getStreet());
		assertEquals(c.getMap(), r.getMap());
		assertEquals(List.of(1, 2), r.getLists().get("a"));
		assertTrue(r.getLists().get("b").isEmpty());
		assertEquals(List.of(5, 6), r.getLinked());
	}


	/**
	 * List items are ordered by their index.
	 */
	@Test
	public void listItemsOrderedByIndex()
	{
		@SuppressWarnings("unchecked")
		List<Address> list = (List<Address>) Ddn.deserialize(_type("_addresses"),
															 Ddn.create("10 { street = c; } 2 { street = b; } 1 { street = a; }"), null);

		assertEquals(List.of("a", "b", "c"), list.stream().map(Address::getStreet).toList());
	}


	/**
	 * Scalar arrays can be read from sections.
	 */
	@Test
	public void scalarListFromSection()
	{
		assertArrayEquals(new int[] { 5, 6 }, Ddn.deserialize(int[].class, Ddn.create("x { 0 = 5; 1 = 6; }").get("x")));
	}


	/**
	 * Lists of objects that contain scalars are written as values.
	 */
	@Test
	public void objectListOfScalars()
	{
		DdnElement ddn = Ddn.create();
		ddn.get("x").set(Arrays.asList(1, "a", null));

		assertTrue(ddn.toString().contains("x = 1, a, \\0;"));
		assertEquals(Arrays.asList("1", "a", null), ddn.get("x").get(List.class));
	}


	/**
	 * Invalid map keys throw an exception.
	 */
	@Test
	public void invalidKeyThrows()
	{
		assertThrows(DdnSerializeException.class, () -> Ddn.deserialize(_type("_intMap"), Ddn.create("abc = 1;"), null));
		assertThrows(DdnSerializeException.class, () -> Ddn.serialize(Map.of(new Address(), 1)));
	}


	/**
	 * Without type names abstract members cannot be deserialized.
	 */
	@Test
	public void typeNamesNone()
	{
		Zoo z = new Zoo();
		z.setStar(new Dog());
		DdnElement ddn = Ddn.serialize(z);

		assertFalse(ddn.contains("star/$type"));
		assertThrows(DdnSerializeException.class, () -> Ddn.deserialize(Zoo.class, ddn));
	}


	/**
	 * Automatic type names are written for values whose class differs from the declared type.
	 */
	@Test
	public void typeNamesAuto()
	{
		DdnSerializationOptions opt = DdnSerializationOptions.DEFAULT.withTypeNames(DdnTypeNameHandling.AUTO);

		Cat star = new Cat();
		star.setName("Tom");
		star.setLives(9);
		Dog rex = new Dog();
		rex.setName("Rex");
		rex.setBarks(true);

		Zoo z = new Zoo();
		z.setStar(star);
		z.setAnimals(List.of(rex, new Cat()));
		z.setKeepers(new LinkedList<>(List.of(new Address("a", null))));

		DdnElement ddn = Ddn.serialize(z, opt);

		assertFalse(ddn.contains("$type"));
		assertFalse(ddn.contains("animals/$type"));
		assertEquals(Cat.class.getName(), ddn.get("star/$type").getValue());
		assertEquals(LinkedList.class.getName(), ddn.get("keepers/$type").getValue());

		Zoo r = Ddn.deserialize(Zoo.class, Ddn.create(ddn.toString()), opt);

		assertInstanceOf(Cat.class, r.getStar());
		assertEquals(9, ((Cat) r.getStar()).getLives());
		assertInstanceOf(Dog.class, r.getAnimals().get(0));
		assertTrue(((Dog) r.getAnimals().get(0)).isBarks());
		assertInstanceOf(Cat.class, r.getAnimals().get(1));
		assertInstanceOf(LinkedList.class, r.getKeepers());
		assertEquals("a", r.getKeepers().get(0).getStreet());
	}


	/**
	 * With all type names every section gets a type name.
	 */
	@Test
	public void typeNamesAll()
	{
		DdnSerializationOptions opt = DdnSerializationOptions.DEFAULT.withTypeNames(DdnTypeNameHandling.ALL);

		Person p = new Person();
		p.setHome(new Address());
		p.setAddresses(new ArrayList<>(List.of(new Address("x", null))));
		DdnElement ddn = Ddn.serialize(p, opt);

		assertTrue(ddn.contains("$type"));
		assertTrue(ddn.contains("home/$type"));
		assertTrue(ddn.contains("addresses/$type"));
		assertFalse(ddn.get("age").isSection());

		Person r = Ddn.deserialize(Person.class, ddn, opt);
		assertNotNull(r.getHome());
		assertEquals("x", r.getAddresses().get(0).getStreet());
	}


	/**
	 * Type names that are not assignable to the declared type throw an exception.
	 */
	@Test
	public void typeNamesNotAssignableThrows()
	{
		DdnSerializationOptions opt = DdnSerializationOptions.DEFAULT.withTypeNames(DdnTypeNameHandling.AUTO);
		DdnElement ddn = Ddn.create();
		ddn.set("star/$type", Address.class.getName());

		assertThrows(DdnSerializeException.class, () -> Ddn.deserialize(Zoo.class, ddn, opt));
	}


	/**
	 * Unknown type names throw an exception.
	 */
	@Test
	public void typeNamesUnknownThrows()
	{
		DdnSerializationOptions opt = DdnSerializationOptions.DEFAULT.withTypeNames(DdnTypeNameHandling.AUTO);
		assertThrows(DdnSerializeException.class, () -> Ddn.deserialize(Zoo.class, Ddn.create("star { $type = no.such.Type; }"), opt));
	}


	/**
	 * Type names are ignored when type names are off.
	 */
	@Test
	public void typeNamesIgnoredWithNone()
	{
		DdnElement ddn = Ddn.serialize(new Address("s", null), DdnSerializationOptions.DEFAULT.withTypeNames(DdnTypeNameHandling.ALL));
		assertEquals("s", Ddn.deserialize(Address.class, ddn).getStreet());
	}


	/**
	 * Circular references throw an exception with the path.
	 */
	@Test
	public void circularReferenceThrows()
	{
		Node n = new Node();
		Node m = new Node();
		n.setNext(m);
		m.setNext(n);

		DdnSerializeException ex = assertThrows(DdnSerializeException.class, () -> Ddn.serialize(n));
		assertTrue(ex.getMessage().contains("next/next"), ex.getMessage());
	}


	/**
	 * Shared references are serialized more than once.
	 */
	@Test
	public void sharedReferenceAllowed()
	{
		Address a = new Address("same", null);
		DdnElement ddn = Ddn.serialize(List.of(a, a));

		assertEquals("same", ddn.get("1/street").getValue());
	}


	/**
	 * Custom serializer classes are used for members and items.
	 */
	@Test
	public void customSerializerClass()
	{
		Ddn.registerSerializer(new ColorSerializer());

		Theme t = new Theme();
		t.setFore(new Color(255, 16, 1));
		t.setPalette(List.of(new Color(0, 0, 255)));

		DdnElement ddn = Ddn.serialize(t);
		assertEquals("#FF1001", ddn.get("fore").getValue());
		assertEquals("#0000FF", ddn.get("palette/0").getValue());

		Theme r = Ddn.deserialize(Theme.class, Ddn.create(ddn.toString()));
		assertEquals(255, r.getFore().getR());
		assertEquals(16, r.getFore().getG());
		assertEquals(255, r.getPalette().get(0).getB());
	}


	/**
	 * Custom serializers can be registered with functions.
	 */
	@Test
	public void customSerializerFunctions()
	{
		Ddn.registerSerializer(Size.class, (v, e, c) -> e.set(v.getWidth() + "x" + v.getHeight()),
							   (e, x, c) -> { String[] p = e.getString().split("x"); return new Size(Integer.parseInt(p[0]), Integer.parseInt(p[1])); });

		Shape s = new Shape();
		s.setSize(new Size(2, 3));
		DdnElement ddn = Ddn.serialize(s);

		assertEquals("2x3", ddn.get("size").getValue());
		assertEquals(3, Ddn.deserialize(Shape.class, ddn).getSize().getHeight());
		assertTrue(Ddn.unregisterSerializer(Size.class));
		assertEquals(2, Ddn.serialize(s).get("size/width").getInt());
	}


	/**
	 * Custom serializers can use the default member serialization.
	 */
	@Test
	public void customSerializerMembers()
	{
		Ddn.registerSerializer(Size.class, (v, e, c) -> { c.serializeMembers(v, e); e.set("area", v.getWidth() * v.getHeight()); },
							   (e, x, c) -> c.deserializeMembers(new Size(), e));

		Shape s = new Shape();
		s.setSize(new Size(2, 3));
		DdnElement ddn = Ddn.serialize(s);

		assertEquals(6, ddn.get("size/area").getInt());
		assertEquals(2, Ddn.deserialize(Shape.class, ddn).getSize().getWidth());
	}


	/**
	 * Custom serializers registered for interfaces are used for implementing classes.
	 */
	@Test
	public void customSerializerInterface()
	{
		Ddn.registerSerializer(Named.class, (v, e, c) -> e.set(v.getName()), (e, x, c) -> null);
		try
		{
			Dog d = new Dog();
			d.setName("Rex");
			assertEquals("Rex", Ddn.serialize(d).getValue());
		}
		finally { Ddn.unregisterSerializer(Named.class); }
	}


	/**
	 * Serializers are discovered by annotation.
	 */
	@Test
	public void discover()
	{
		assertEquals(1, Ddn.discover(Arrays.asList(ColorSerializer.class, Person.class, null)));
		assertEquals("#000000", Ddn.serialize(new Theme()).get("fore").getValue());
		assertEquals(0, Ddn.discover(DdnSerializerTest.class.getClassLoader()));
	}


	/**
	 * Exceptions of custom serializers are wrapped.
	 */
	@Test
	public void customSerializerExceptionWrapped()
	{
		Ddn.registerSerializer(Color.class, (v, e, c) -> e.set("bad"), (e, x, c) -> { throw new IllegalArgumentException(); });
		DdnElement ddn = Ddn.serialize(new Theme());

		DdnSerializeException ex = assertThrows(DdnSerializeException.class, () -> Ddn.deserialize(Theme.class, ddn));
		assertInstanceOf(IllegalArgumentException.class, ex.getCause());
	}


	/**
	 * Exceptions of accessors are wrapped.
	 */
	@Test
	public void accessorExceptionWrapped()
	{
		DdnSerializeException ex = assertThrows(DdnSerializeException.class, () -> Ddn.deserialize(Failing.class, Ddn.create("value = 1;")));
		assertInstanceOf(UnsupportedOperationException.class, ex.getCause());

		ex = assertThrows(DdnSerializeException.class, () -> Ddn.serialize(new Failing()));
		assertInstanceOf(UnsupportedOperationException.class, ex.getCause());
	}


	/**
	 * Annotated methods with invalid signatures throw an exception.
	 */
	@Test
	public void invalidMethodThrows()
	{
		assertThrows(DdnSerializeException.class, () -> Ddn.serialize(new InvalidMethod()));
	}


	/**
	 * Elements get and set objects.
	 */
	@Test
	public void elementGetSetComplex()
	{
		DdnElement ddn = Ddn.create();
		ddn.get("people/debbie").set(_createPerson());
		ddn.set("config/scores", Map.of("a", 1));

		assertEquals("Vienna", ddn.get("people/debbie/home/city").getValue());
		assertEquals(37, ddn.get("people/debbie").get(Person.class).getAge());
		assertEquals(Map.of("a", 1), ddn.get("config/scores").get(_type("_intValues")));
		assertEquals(Map.of("a", "1"), ddn.get("config/scores").get(Map.class));
		assertNull(ddn.get("people/nobody").get(Person.class));
		assertEquals(17, ddn.get("people/x").get(Defaults.class, new Defaults()).getA());
		assertTrue(ddn.get("people/debbie").tryGet(Address.class).isPresent());
	}


	/**
	 * Scalars and scalar lists are not affected by serialization.
	 */
	@Test
	public void elementScalarsUnchanged()
	{
		DdnElement ddn = Ddn.create("s { a = 1; }");
		ddn.get("l").set(List.of(1, 2));

		assertFalse(ddn.get("l").isSection());
		assertNull(ddn.get("s").get(Integer.class));
		assertNull(ddn.get("s").get(String.class));
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Address                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class for addresses.
	 */
	public static class Address
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Street.
		 */
		private String _street;

		/**
		 * City.
		 */
		private String _city;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// constructors                                                                                                 //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Creates a new instance of this class.
		 */
		public Address()
		{}


		/**
		 * Creates a new instance of this class.
		 * @param street Street.
		 * @param city City.
		 */
		public Address(String street, String city)
		{
			_street = street;
			_city = city;
		}



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the street.
		 * @return Returns the street.
		 */
		public String getStreet()
		{
			return _street;
		}


		/**
		 * Sets the street.
		 * @param value Street.
		 */
		public void setStreet(String value)
		{
			_street = value;
		}


		/**
		 * Gets the city.
		 * @return Returns the city.
		 */
		public String getCity()
		{
			return _city;
		}


		/**
		 * Sets the city.
		 * @param value City.
		 */
		public void setCity(String value)
		{
			_city = value;
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Person                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class with values, collections, nested objects and maps.
	 */
	public static class Person
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Name.
		 */
		private String _name;

		/**
		 * Age.
		 */
		private int _age;

		/**
		 * Salary.
		 */
		private BigDecimal _salary;

		/**
		 * Birthday.
		 */
		private LocalDateTime _birthday;

		/**
		 * Day off.
		 */
		private DayOfWeek _dayOff = DayOfWeek.SUNDAY;

		/**
		 * Tags.
		 */
		private String[] _tags = new String[0];

		/**
		 * Home address.
		 */
		private Address _home;

		/**
		 * Addresses.
		 */
		private List<Address> _addresses = new ArrayList<>();

		/**
		 * Scores.
		 */
		private Map<String, Integer> _scores = new HashMap<>();



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the name.
		 * @return Returns the name.
		 */
		public String getName()
		{
			return _name;
		}


		/**
		 * Sets the name.
		 * @param value Name.
		 */
		public void setName(String value)
		{
			_name = value;
		}


		/**
		 * Gets the age.
		 * @return Returns the age.
		 */
		public int getAge()
		{
			return _age;
		}


		/**
		 * Sets the age.
		 * @param value Age.
		 */
		public void setAge(int value)
		{
			_age = value;
		}


		/**
		 * Gets the salary.
		 * @return Returns the salary.
		 */
		public BigDecimal getSalary()
		{
			return _salary;
		}


		/**
		 * Sets the salary.
		 * @param value Salary.
		 */
		public void setSalary(BigDecimal value)
		{
			_salary = value;
		}


		/**
		 * Gets the birthday.
		 * @return Returns the birthday.
		 */
		public LocalDateTime getBirthday()
		{
			return _birthday;
		}


		/**
		 * Sets the birthday.
		 * @param value Birthday.
		 */
		public void setBirthday(LocalDateTime value)
		{
			_birthday = value;
		}


		/**
		 * Gets the day off.
		 * @return Returns the day off.
		 */
		public DayOfWeek getDayOff()
		{
			return _dayOff;
		}


		/**
		 * Sets the day off.
		 * @param value Day off.
		 */
		public void setDayOff(DayOfWeek value)
		{
			_dayOff = value;
		}


		/**
		 * Gets the tags.
		 * @return Returns the tags.
		 */
		public String[] getTags()
		{
			return _tags;
		}


		/**
		 * Sets the tags.
		 * @param value Tags.
		 */
		public void setTags(String[] value)
		{
			_tags = value;
		}


		/**
		 * Gets the home address.
		 * @return Returns the home address.
		 */
		public Address getHome()
		{
			return _home;
		}


		/**
		 * Sets the home address.
		 * @param value Home address.
		 */
		public void setHome(Address value)
		{
			_home = value;
		}


		/**
		 * Gets the addresses.
		 * @return Returns the addresses.
		 */
		public List<Address> getAddresses()
		{
			return _addresses;
		}


		/**
		 * Sets the addresses.
		 * @param value Addresses.
		 */
		public void setAddresses(List<Address> value)
		{
			_addresses = value;
		}


		/**
		 * Gets the scores.
		 * @return Returns the scores.
		 */
		public Map<String, Integer> getScores()
		{
			return _scores;
		}


		/**
		 * Sets the scores.
		 * @param value Scores.
		 */
		public void setScores(Map<String, Integer> value)
		{
			_scores = value;
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Defaults                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class with default values.
	 */
	public static class Defaults
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Value A.
		 */
		private int _a = 17;

		/**
		 * Value B.
		 */
		private String _b = "default";



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets value A.
		 * @return Returns the value.
		 */
		public int getA()
		{
			return _a;
		}


		/**
		 * Sets value A.
		 * @param value Value.
		 */
		public void setA(int value)
		{
			_a = value;
		}


		/**
		 * Gets value B.
		 * @return Returns the value.
		 */
		public String getB()
		{
			return _b;
		}


		/**
		 * Sets value B.
		 * @param value Value.
		 */
		public void setB(String value)
		{
			_b = value;
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Point                                                                                                    //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test record.
	 * @param x X coordinate.
	 * @param y Y coordinate.
	 */
	public record Point(int x, int y)
	{}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Line                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test record with nested records and an ignored component.
	 * @param from Start point.
	 * @param to End point.
	 * @param label Label; not serialized.
	 */
	public record Line(Point from, Point to, @DdnIgnore String label)
	{}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Immutable                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class with getter-only properties and a constructor.
	 */
	public static class Immutable
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Name.
		 */
		private final String _name;

		/**
		 * Count.
		 */
		private final int _count;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// constructors                                                                                                 //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Creates a new instance of this class.
		 * @param name Name.
		 * @param count Count.
		 */
		public Immutable(String name, int count)
		{
			_name = name;
			_count = count;
		}



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the name.
		 * @return Returns the name.
		 */
		@DdnSerialize
		public String getName()
		{
			return _name;
		}


		/**
		 * Gets the count.
		 * @return Returns the count.
		 */
		@DdnSerialize
		public int getCount()
		{
			return _count;
		}


		/**
		 * Gets a computed value.
		 * @return Returns the value.
		 */
		public String getComputed()
		{
			return (_name + _count);
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Accessors                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class for member selection.
	 */
	public static class Accessors
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Value with a private setter.
		 */
		private int _privateSet;

		/**
		 * List that is only filled.
		 */
		private final List<Integer> _filled = new ArrayList<>();

		/**
		 * Object that is only filled.
		 */
		private final Address _inner = new Address();

		/**
		 * Ignored value.
		 */
		@DdnIgnore
		private int _ignored = 1;

		/**
		 * Renamed value.
		 */
		private int _original;

		/**
		 * Outbound value.
		 */
		private int _writeOnly;

		/**
		 * Package-private value.
		 */
		private int _internal;

		/**
		 * Annotated private field.
		 */
		@DdnSerialize("hidden")
		private int _hidden;

		/**
		 * Value set by annotated methods.
		 */
		private String _stored = "";

		/**
		 * Boolean value.
		 */
		private boolean _active;

		/**
		 * Public field; not serialized without {@link DdnSerializable}.
		 */
		public int field = 3;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// package methods                                                                                              //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the package-private value.
		 * @return Returns the value.
		 */
		int getInternal()
		{
			return _internal;
		}


		/**
		 * Sets the package-private value.
		 * @param value Value.
		 */
		void setInternal(int value)
		{
			_internal = value;
		}



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the value with a private setter.
		 * @return Returns the value.
		 */
		public int getPrivateSet()
		{
			return _privateSet;
		}


		/**
		 * Sets the value with a private setter.
		 * @param value Value.
		 */
		@SuppressWarnings("unused")
		private void setPrivateSet(int value)
		{
			_privateSet = value;
		}


		/**
		 * Sets the value with a private setter.
		 * @param value Value.
		 */
		public void setPrivate(int value)
		{
			_privateSet = value;
		}


		/**
		 * Gets the list that is only filled.
		 * @return Returns the list.
		 */
		public List<Integer> getFilled()
		{
			return _filled;
		}


		/**
		 * Gets the object that is only filled.
		 * @return Returns the object.
		 */
		@DdnSerialize
		public Address getInner()
		{
			return _inner;
		}


		/**
		 * Gets the ignored value.
		 * @return Returns the value.
		 */
		public int getIgnored()
		{
			return _ignored;
		}


		/**
		 * Sets the ignored value.
		 * @param value Value.
		 */
		public void setIgnored(int value)
		{
			_ignored = value;
		}


		/**
		 * Gets the renamed value.
		 * @return Returns the value.
		 */
		@DdnSerialize("renamed")
		public int getOriginal()
		{
			return _original;
		}


		/**
		 * Sets the renamed value.
		 * @param value Value.
		 */
		public void setOriginal(int value)
		{
			_original = value;
		}


		/**
		 * Gets the outbound value.
		 * @return Returns the value.
		 */
		@DdnSerialize(direction = DdnSerializationDirection.OUTBOUND)
		public int getWriteOnly()
		{
			return _writeOnly;
		}


		/**
		 * Sets the outbound value.
		 * @param value Value.
		 */
		public void setWriteOnly(int value)
		{
			_writeOnly = value;
		}


		/**
		 * Gets the annotated private field.
		 * @return Returns the value.
		 */
		public int hidden()
		{
			return _hidden;
		}


		/**
		 * Sets the annotated private field.
		 * @param value Value.
		 */
		public void hide(int value)
		{
			_hidden = value;
		}


		/**
		 * Provides the stored value for serialization.
		 * @return Returns the value in upper case.
		 */
		@DdnSerialize("stored")
		public String provideStored()
		{
			return _stored.toUpperCase();
		}


		/**
		 * Receives the stored value on deserialization.
		 * @param value Value; stored in upper case.
		 */
		@DdnSerialize("stored")
		public void receiveStored(String value)
		{
			_stored = value.toUpperCase();
		}


		/**
		 * Gets the boolean value.
		 * @return Returns the value.
		 */
		public boolean isActive()
		{
			return _active;
		}


		/**
		 * Sets the boolean value.
		 * @param value Value.
		 */
		public void setActive(boolean value)
		{
			_active = value;
		}


		/**
		 * Gets a computed value.
		 * @return Returns the value.
		 */
		public int getComputed()
		{
			return (_original * 2);
		}


		/**
		 * Sets a value without getter.
		 * @param value Value.
		 */
		public void setLoose(int value)
		{}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] WithFields                                                                                               //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class that serializes fields.
	 */
	@DdnSerializable(fields = true, nonPublic = true, properties = false)
	public static class WithFields
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Private field.
		 */
		private String _b = "";

		/**
		 * Property field.
		 */
		@DdnIgnore
		private int _p;

		/**
		 * Transient field.
		 */
		@SuppressWarnings("unused")
		private transient int _skipped = 1;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public fields                                                                                                //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Public field.
		 */
		public int a;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets B.
		 * @return Returns the value.
		 */
		public String getB()
		{
			return _b;
		}


		/**
		 * Sets B.
		 * @param value Value.
		 */
		public void setB(String value)
		{
			_b = value;
		}


		/**
		 * Gets P.
		 * @return Returns the value.
		 */
		public int getP()
		{
			return _p;
		}


		/**
		 * Sets P.
		 * @param value Value.
		 */
		public void setP(int value)
		{
			_p = value;
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Animal                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Abstract test class.
	 */
	public static abstract class Animal implements Named
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Name.
		 */
		private String _name = "";



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the name.
		 * @return Returns the name.
		 */
		@Override
		public String getName()
		{
			return _name;
		}


		/**
		 * Sets the name.
		 * @param value Name.
		 */
		public void setName(String value)
		{
			_name = value;
		}

	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [interface] Named                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Interface for named objects.
	 */
	public interface Named
	{
		/**
		 * Gets the name.
		 * @return Returns the name.
		 */
		String getName();
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Dog                                                                                                      //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class derived from an abstract class.
	 */
	public static class Dog extends Animal
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Determines if the dog barks.
		 */
		private boolean _barks;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets if the dog barks.
		 * @return Returns {@code true} if the dog barks.
		 */
		public boolean isBarks()
		{
			return _barks;
		}


		/**
		 * Sets if the dog barks.
		 * @param value Value.
		 */
		public void setBarks(boolean value)
		{
			_barks = value;
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Cat                                                                                                      //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class derived from an abstract class.
	 */
	public static class Cat extends Animal
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Lives.
		 */
		private int _lives;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the lives.
		 * @return Returns the lives.
		 */
		public int getLives()
		{
			return _lives;
		}


		/**
		 * Sets the lives.
		 * @param value Lives.
		 */
		public void setLives(int value)
		{
			_lives = value;
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Zoo                                                                                                      //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class with polymorphic members.
	 */
	public static class Zoo
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Animals.
		 */
		private List<Animal> _animals = new ArrayList<>();

		/**
		 * Star.
		 */
		private Animal _star;

		/**
		 * Keepers.
		 */
		private List<Address> _keepers = new ArrayList<>();



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the animals.
		 * @return Returns the animals.
		 */
		public List<Animal> getAnimals()
		{
			return _animals;
		}


		/**
		 * Sets the animals.
		 * @param value Animals.
		 */
		public void setAnimals(List<Animal> value)
		{
			_animals = value;
		}


		/**
		 * Gets the star.
		 * @return Returns the star.
		 */
		public Animal getStar()
		{
			return _star;
		}


		/**
		 * Sets the star.
		 * @param value Star.
		 */
		public void setStar(Animal value)
		{
			_star = value;
		}


		/**
		 * Gets the keepers.
		 * @return Returns the keepers.
		 */
		public List<Address> getKeepers()
		{
			return _keepers;
		}


		/**
		 * Sets the keepers.
		 * @param value Keepers.
		 */
		public void setKeepers(List<Address> value)
		{
			_keepers = value;
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Node                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class for cycles.
	 */
	public static class Node
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Next node.
		 */
		private Node _next;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the next node.
		 * @return Returns the next node.
		 */
		public Node getNext()
		{
			return _next;
		}


		/**
		 * Sets the next node.
		 * @param value Next node.
		 */
		public void setNext(Node value)
		{
			_next = value;
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Size                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class for custom serializers.
	 */
	public static class Size
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Width.
		 */
		private int _width;

		/**
		 * Height.
		 */
		private int _height;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// constructors                                                                                                 //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Creates a new instance of this class.
		 */
		public Size()
		{}


		/**
		 * Creates a new instance of this class.
		 * @param width Width.
		 * @param height Height.
		 */
		public Size(int width, int height)
		{
			_width = width;
			_height = height;
		}



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the width.
		 * @return Returns the width.
		 */
		public int getWidth()
		{
			return _width;
		}


		/**
		 * Sets the width.
		 * @param value Width.
		 */
		public void setWidth(int value)
		{
			_width = value;
		}


		/**
		 * Gets the height.
		 * @return Returns the height.
		 */
		public int getHeight()
		{
			return _height;
		}


		/**
		 * Sets the height.
		 * @param value Height.
		 */
		public void setHeight(int value)
		{
			_height = value;
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Shape                                                                                                    //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class with a custom serialized member and an element member.
	 */
	public static class Shape
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Size.
		 */
		private Size _size = new Size();

		/**
		 * Data.
		 */
		private DdnElement _data;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the size.
		 * @return Returns the size.
		 */
		public Size getSize()
		{
			return _size;
		}


		/**
		 * Sets the size.
		 * @param value Size.
		 */
		public void setSize(Size value)
		{
			_size = value;
		}


		/**
		 * Gets the data.
		 * @return Returns the data.
		 */
		public DdnElement getData()
		{
			return _data;
		}


		/**
		 * Sets the data.
		 * @param value Data.
		 */
		public void setData(DdnElement value)
		{
			_data = value;
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Collections                                                                                              //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class with collections.
	 */
	public static class Collections
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Array.
		 */
		private int[] _array = new int[0];

		/**
		 * List with NULL values.
		 */
		private List<Integer> _nullables = new ArrayList<>();

		/**
		 * Nested lists.
		 */
		private List<List<Integer>> _nested = new ArrayList<>();

		/**
		 * Nested arrays.
		 */
		private int[][] _matrix = new int[0][];

		/**
		 * Objects.
		 */
		private List<Address> _objects = new ArrayList<>();

		/**
		 * Set.
		 */
		private Set<String> _set = new LinkedHashSet<>();

		/**
		 * Unmodifiable list.
		 */
		private List<String> _readOnly = List.of();

		/**
		 * Map with integer keys.
		 */
		private Map<Integer, Address> _byNumber = new TreeMap<>();

		/**
		 * Map.
		 */
		private Map<String, String> _map = new HashMap<>();

		/**
		 * Map of lists.
		 */
		private Map<String, List<Integer>> _lists = new HashMap<>();

		/**
		 * Linked list.
		 */
		private LinkedList<Integer> _linked = new LinkedList<>();



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the array.
		 * @return Returns the array.
		 */
		public int[] getArray()
		{
			return _array;
		}


		/**
		 * Sets the array.
		 * @param value Array.
		 */
		public void setArray(int[] value)
		{
			_array = value;
		}


		/**
		 * Gets the list with NULL values.
		 * @return Returns the list.
		 */
		public List<Integer> getNullables()
		{
			return _nullables;
		}


		/**
		 * Sets the list with NULL values.
		 * @param value List.
		 */
		public void setNullables(List<Integer> value)
		{
			_nullables = value;
		}


		/**
		 * Gets the nested lists.
		 * @return Returns the lists.
		 */
		public List<List<Integer>> getNested()
		{
			return _nested;
		}


		/**
		 * Sets the nested lists.
		 * @param value Lists.
		 */
		public void setNested(List<List<Integer>> value)
		{
			_nested = value;
		}


		/**
		 * Gets the nested arrays.
		 * @return Returns the arrays.
		 */
		public int[][] getMatrix()
		{
			return _matrix;
		}


		/**
		 * Sets the nested arrays.
		 * @param value Arrays.
		 */
		public void setMatrix(int[][] value)
		{
			_matrix = value;
		}


		/**
		 * Gets the objects.
		 * @return Returns the objects.
		 */
		public List<Address> getObjects()
		{
			return _objects;
		}


		/**
		 * Sets the objects.
		 * @param value Objects.
		 */
		public void setObjects(List<Address> value)
		{
			_objects = value;
		}


		/**
		 * Gets the set.
		 * @return Returns the set.
		 */
		public Set<String> getSet()
		{
			return _set;
		}


		/**
		 * Sets the set.
		 * @param value Set.
		 */
		public void setSet(Set<String> value)
		{
			_set = value;
		}


		/**
		 * Gets the unmodifiable list.
		 * @return Returns the list.
		 */
		public List<String> getReadOnly()
		{
			return _readOnly;
		}


		/**
		 * Sets the unmodifiable list.
		 * @param value List.
		 */
		public void setReadOnly(List<String> value)
		{
			_readOnly = List.copyOf(value);
		}


		/**
		 * Gets the map with integer keys.
		 * @return Returns the map.
		 */
		public Map<Integer, Address> getByNumber()
		{
			return _byNumber;
		}


		/**
		 * Sets the map with integer keys.
		 * @param value Map.
		 */
		public void setByNumber(Map<Integer, Address> value)
		{
			_byNumber = value;
		}


		/**
		 * Gets the map.
		 * @return Returns the map.
		 */
		public Map<String, String> getMap()
		{
			return _map;
		}


		/**
		 * Sets the map.
		 * @param value Map.
		 */
		public void setMap(Map<String, String> value)
		{
			_map = value;
		}


		/**
		 * Gets the map of lists.
		 * @return Returns the map.
		 */
		public Map<String, List<Integer>> getLists()
		{
			return _lists;
		}


		/**
		 * Sets the map of lists.
		 * @param value Map.
		 */
		public void setLists(Map<String, List<Integer>> value)
		{
			_lists = value;
		}


		/**
		 * Gets the linked list.
		 * @return Returns the list.
		 */
		public LinkedList<Integer> getLinked()
		{
			return _linked;
		}


		/**
		 * Sets the linked list.
		 * @param value List.
		 */
		public void setLinked(LinkedList<Integer> value)
		{
			_linked = value;
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Color                                                                                                    //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class with a custom serializer.
	 */
	public static class Color
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Red.
		 */
		private final int _r;

		/**
		 * Green.
		 */
		private final int _g;

		/**
		 * Blue.
		 */
		private final int _b;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// constructors                                                                                                 //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Creates a new instance of this class.
		 * @param r Red.
		 * @param g Green.
		 * @param b Blue.
		 */
		public Color(int r, int g, int b)
		{
			_r = r;
			_g = g;
			_b = b;
		}



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets red.
		 * @return Returns the value.
		 */
		public int getR()
		{
			return _r;
		}


		/**
		 * Gets green.
		 * @return Returns the value.
		 */
		public int getG()
		{
			return _g;
		}


		/**
		 * Gets blue.
		 * @return Returns the value.
		 */
		public int getB()
		{
			return _b;
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] ColorSerializer                                                                                          //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Custom serializer for colors.
	 */
	@DdnCustomSerializer
	public static class ColorSerializer implements DdnSerializer<Color>
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// [interface] DdnSerializer                                                                                    //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * {@inheritDoc}
		 */
		@Override
		public Class<Color> getType()
		{
			return Color.class;
		}


		/**
		 * {@inheritDoc}
		 */
		@Override
		public void serialize(Color value, DdnElement elm, DdnSerializationContext context)
		{
			elm.set(String.format("#%02X%02X%02X", value.getR(), value.getG(), value.getB()));
		}


		/**
		 * {@inheritDoc}
		 */
		@Override
		public Color deserialize(DdnElement elm, Color existing, DdnSerializationContext context)
		{
			String s = elm.getString().substring(1);
			return new Color(Integer.parseInt(s.substring(0, 2), 16), Integer.parseInt(s.substring(2, 4), 16), Integer.parseInt(s.substring(4, 6), 16));
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Theme                                                                                                    //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class with custom serialized members.
	 */
	public static class Theme
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Foreground color.
		 */
		private Color _fore = new Color(0, 0, 0);

		/**
		 * Palette.
		 */
		private List<Color> _palette = new ArrayList<>();



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the foreground color.
		 * @return Returns the color.
		 */
		public Color getFore()
		{
			return _fore;
		}


		/**
		 * Sets the foreground color.
		 * @param value Color.
		 */
		public void setFore(Color value)
		{
			_fore = value;
		}


		/**
		 * Gets the palette.
		 * @return Returns the palette.
		 */
		public List<Color> getPalette()
		{
			return _palette;
		}


		/**
		 * Sets the palette.
		 * @param value Palette.
		 */
		public void setPalette(List<Color> value)
		{
			_palette = value;
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Failing                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class with failing accessors.
	 */
	public static class Failing
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets the value.
		 * @return Never returns.
		 */
		public int getValue()
		{
			throw new UnsupportedOperationException();
		}


		/**
		 * Sets the value.
		 * @param value Value.
		 */
		public void setValue(int value)
		{
			throw new UnsupportedOperationException();
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] InvalidMethod                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test class with an annotated method that has an invalid signature.
	 */
	public static class InvalidMethod
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Invalid annotated method.
		 * @param a A.
		 * @param b B.
		 */
		@DdnSerialize
		public void set(int a, int b)
		{}
	}
}
