package org.robbiblubber.spellbook.ddn;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.robbiblubber.spellbook.encoding.Encoder;
import org.robbiblubber.spellbook.encoding.PlainText;



/**
 * This class represents a ddn element.
 * <p>An element is either a value or a section that contains other elements. Elements are addressed by paths
 * ({@code section/subsection/value}); absolute paths start with a slash, {@code .} denotes the current element and {@code ..}
 * the parent element.</p>
 * <p>Reading a path that does not exist returns an element that is not part of the document yet ({@link #exists()} is
 * {@code false}). The element and its missing parents are added to the document when a value or a child element is written.
 * Therefore {@code cfg.get("a").get("b").set(5)} creates the section {@code a}, while {@code cfg.get("x/y").getInt()} leaves
 * the document unchanged.</p>
 * <p>Child elements keep their order. The class is not thread-safe.</p>
 */
public final class DdnElement implements Iterable<DdnElement>
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * UTF-8 byte order mark.
	 */
	private static final byte[] _BOM = new byte[] { (byte) 0xEF, (byte) 0xBB, (byte) 0xBF };



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Element name.
	 */
	private String _name;

	/**
	 * Parent element.
	 */
	private DdnElement _parent;

	/**
	 * Masked value text.
	 */
	private String _text = _DdnText._NULL;

	/**
	 * Child elements in order.
	 */
	private List<DdnElement> _items = null;

	/**
	 * Child elements by name.
	 */
	private Map<String, DdnElement> _index = null;

	/**
	 * Determines if the element is a section.
	 */
	private boolean _section = false;

	/**
	 * Determines if the element has not been added to its parent yet.
	 */
	private boolean _detached = false;

	/**
	 * Elements that have been defined more than once in parsed text.
	 */
	private List<DdnElement> _duplicates = null;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class.
	 */
	public DdnElement()
	{
		_name = "";
	}


	/**
	 * Creates a new instance of this class.
	 * @param text ddn text.
	 */
	public DdnElement(String text)
	{
		this();
		setText(text);
	}


	/**
	 * Creates a new instance of this class.
	 * @param parent Parent element.
	 * @param name Name.
	 * @param detached Determines if the element has not been added to its parent yet.
	 */
	private DdnElement(DdnElement parent, String name, boolean detached)
	{
		_parent = parent;
		_name = name;
		_detached = detached;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Compares element names, comparing digit sequences numerically.
	 * @param a Name.
	 * @param b Name.
	 * @return Returns a negative value if a precedes b, 0 if they are equal and a positive value if b precedes a.
	 */
	private static int _compareNames(String a, String b)
	{
		int i = 0, k = 0;

		while((i < a.length()) && (k < b.length()))
		{
			if(_isDigit(a.charAt(i)) && _isDigit(b.charAt(k)))
			{
				int si = i, sk = k;
				while((i < a.length()) && _isDigit(a.charAt(i))) { i++; }
				while((k < b.length()) && _isDigit(b.charAt(k))) { k++; }

				String na = _trimZeros(a.substring(si, i)), nb = _trimZeros(b.substring(sk, k));
				int rval = ((na.length() != nb.length()) ? Integer.compare(na.length(), nb.length()) : na.compareTo(nb));
				if(rval != 0) { return rval; }
			}
			else
			{
				int rval = Character.compare(a.charAt(i), b.charAt(k));
				if(rval != 0) { return rval; }
				i++; k++;
			}
		}

		int rest = Integer.compare(a.length() - i, b.length() - k);
		return ((rest != 0) ? rest : a.compareTo(b));
	}


	/**
	 * Returns if a character is an ASCII digit.
	 * @param c Character.
	 * @return Returns {@code true} if the character is a digit, otherwise {@code false}.
	 */
	private static boolean _isDigit(char c)
	{
		return ((c >= '0') && (c <= '9'));
	}


	/**
	 * Removes leading zeros.
	 * @param s String.
	 * @return Returns the string without leading zeros.
	 */
	private static String _trimZeros(String s)
	{
		int i = 0;
		while((i < s.length()) && (s.charAt(i) == '0')) { i++; }

		return s.substring(i);
	}


	/**
	 * Removes trailing white space.
	 * @param s String.
	 * @return Returns the trimmed string.
	 */
	private static String _trimEnd(String s)
	{
		int end = s.length();
		while((end > 0) && _DdnText._isWhiteSpace(s.charAt(end - 1))) { end--; }

		return s.substring(0, end);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the existing element this element represents.
	 * @param create Determines if the element is added to the document if it does not exist.
	 * @return Returns the element, or {@code null} if it does not exist and has not been created.
	 */
	private DdnElement _getExisting(boolean create)
	{
		if(!_detached) { return this; }

		DdnElement parent = _parent._getExisting(create);
		if(parent == null) { return null; }

		if(parent._index != null)
		{
			DdnElement rval = parent._index.get(_name);
			if(rval != null) { return rval; }
		}
		if(!create) { return null; }

		_parent = parent;
		_detached = false;
		parent._add(this);

		return this;
	}


	/**
	 * Gets the existing element this element represents.
	 * @return Returns the element itself if it is part of the document, the element with the same path if this element has not
	 *         been added yet but the path exists, or {@code null}.
	 */
	private DdnElement _getExisting()
	{
		return _getExisting(false);
	}


	/**
	 * Gets the existing element this element represents, adding it to the document if necessary.
	 * @return Returns the element.
	 */
	private DdnElement _getTarget()
	{
		return _getExisting(true);
	}


	/**
	 * Gets the element that provides the contents of this element.
	 * @return Returns the existing element, or this element if it does not exist.
	 */
	private DdnElement _getSource()
	{
		DdnElement rval = _getExisting(false);
		return ((rval == null) ? this : rval);
	}


	/**
	 * Adds a child element.
	 * <p>An existing element with the same name is replaced.</p>
	 * @param child Element.
	 */
	private void _add(DdnElement child)
	{
		if(_items == null) { _items = new ArrayList<>(); }
		if(_index == null) { _index = new HashMap<>(); }

		DdnElement existing = _index.get(child._name);
		if(existing != null)
		{
			_items.set(_items.indexOf(existing), child);
			existing._parent = null;
		}
		else { _items.add(child); }

		_index.put(child._name, child);
		child._parent = this;
		child._detached = false;
		_section = true;
	}


	/**
	 * Removes all child elements.
	 */
	private void _clearItems()
	{
		if(_items != null)
		{
			for(DdnElement i: _items) { i._parent = null; }
		}

		_items = null;
		_index = null;
	}


	/**
	 * Gets a child element by name.
	 * @param name Name.
	 * @return Returns the child element; if it does not exist, a detached element is returned.
	 */
	private DdnElement _getChild(String name)
	{
		DdnElement src = _getSource();
		if(src._index != null)
		{
			DdnElement rval = src._index.get(name);
			if(rval != null) { return rval; }
		}

		return new DdnElement(this, name, true);
	}


	/**
	 * Copies the contents of an element to this element.
	 * @param source Source element.
	 */
	private void _assign(DdnElement source)
	{
		DdnElement copy = source.clone();

		_clearItems();
		_text = copy._text;
		_section = copy._section;

		if(copy._items != null)
		{
			for(DdnElement i: new ArrayList<>(copy._items)) { _add(i); }
		}
	}


	/**
	 * Writes the element.
	 * @param wr Writer.
	 * @param indent Indentation level; -1 for the root element.
	 * @param options Options.
	 */
	private void _write(StringBuilder wr, int indent, Ddn.Options options)
	{
		String ind = (options.isMultiLine() ? options.getIndent().repeat(Math.max(indent, 0)) : "");
		String nl = (options.isMultiLine() ? options.getNewLine() : " ");

		if(indent >= 0)
		{
			if(!isSection())
			{
				if(_name.isEmpty()) { return; }
				if(_text.equals(_DdnText._NULL) && options.isIgnoreNullElements()) { return; }

				wr.append(ind).append(_DdnText._mask(_name)).append(" = ").append(_text).append(';').append(nl);
				return;
			}

			wr.append(ind).append(_DdnText._mask(_name));
			wr.append(options.isMultiLine() ? (nl + ind + "{" + nl) : " { ");
		}

		List<DdnElement> items = new ArrayList<>();
		if(_items != null)
		{
			for(DdnElement i: _items)
			{
				if(!i._name.isEmpty()) { items.add(i); }
			}
		}
		if(options.isOrdered()) { items.sort((m, n) -> _compareNames(m._name, n._name)); }

		boolean written = false;
		for(DdnElement i: items)
		{
			if(i.isSection()) { continue; }

			i._write(wr, indent + 1, options);
			written = true;
		}

		for(DdnElement i: items)
		{
			if(!i.isSection()) { continue; }

			if(written && options.isMultiLine() && options.isSectionSpacing()) { wr.append(nl); }
			i._write(wr, indent + 1, options);
			written = true;
		}

		if(indent >= 0) { wr.append(ind).append('}').append(nl); }
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Returns if the element has a child element with the given name.
	 * @param name Name.
	 * @return Returns {@code true} if the child exists, otherwise {@code false}.
	 */
	boolean _hasChild(String name)
	{
		return ((_index != null) && _index.containsKey(name));
	}


	/**
	 * Gets a child element for the parser, creating it if necessary.
	 * <p>A section that has been defined before is reused and receives the new elements; a value replaces an existing element
	 * of the same name.</p>
	 * @param name Name.
	 * @param section Determines if the child is a section.
	 * @return Returns the element.
	 */
	DdnElement _parseChild(String name, boolean section)
	{
		DdnElement rval = ((_index == null) ? null : _index.get(name));

		if(rval == null)
		{
			rval = new DdnElement(this, name, false);
			_add(rval);
		}

		if(section)
		{
			if(!rval.isSection()) { rval._text = _DdnText._NULL; }
			rval._section = true;
		}
		else
		{
			rval._clearItems();
			rval._section = false;
		}

		return rval;
	}


	/**
	 * Sets the masked value text of a value element.
	 * @param text Masked text.
	 */
	void _setText(String text)
	{
		_text = text;
	}


	/**
	 * Turns the element into an empty section.
	 * <p>A value and all child elements are removed.</p>
	 */
	void _makeSection()
	{
		DdnElement tar = _getTarget();

		tar._clearItems();
		tar._text = _DdnText._NULL;
		tar._section = true;
	}


	/**
	 * Gets the array items of the element.
	 * @param t Item type.
	 * @return Returns the items; an empty list if the element is NULL, a section or does not exist.
	 */
	List<Object> _getItems(Type t)
	{
		List<Object> rval = new ArrayList<>();

		DdnElement src = _getSource();
		if(src.isNull() || src.isSection()) { return rval; }

		if((!_DdnValue._isScalar(t)) && (t != Object.class))
		{
			throw new IllegalArgumentException("Type " + t.getTypeName() + " cannot be converted from a ddn value.");
		}

		for(String i: _DdnText._splitList(src._text)) { rval.add(_DdnValue._itemFromText(i, t)); }
		return rval;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the element name.
	 * @return Returns the name; the root element has an empty name.
	 */
	public String getName()
	{
		return _name;
	}


	/**
	 * Sets the element name.
	 * @param value Name; {@code null} is an empty name.
	 * @throws IllegalArgumentException Thrown when the parent element already contains an element with this name.
	 */
	public void setName(String value)
	{
		if(value == null) { value = ""; }
		if(value.equals(_name)) { return; }

		DdnElement existing = _getExisting();
		if((existing != null) && (existing != this)) { existing.setName(value); }

		if((!_detached) && (_parent != null) && (_parent._index != null))
		{
			if(_parent._index.containsKey(value)) { throw new IllegalArgumentException("An element named \"" + value + "\" already exists."); }

			_parent._index.remove(_name);
			_parent._index.put(value, this);
		}

		_name = value;
	}


	/**
	 * Gets the parent element.
	 * @return Returns the parent element, or {@code null} for a root element.
	 */
	public DdnElement getParent()
	{
		return _parent;
	}


	/**
	 * Gets the root element.
	 * @return Returns the root element.
	 */
	public DdnElement getRoot()
	{
		DdnElement rval = this;
		while(rval._parent != null) { rval = rval._parent; }

		return rval;
	}


	/**
	 * Gets the absolute path of the element.
	 * @return Returns the path; names are masked, so the path can be used with {@link #get(String)}.
	 */
	public String getPath()
	{
		List<String> rval = new ArrayList<>();
		for(DdnElement i = this; ((i != null) && (i._parent != null)); i = i._parent) { rval.add(0, _DdnText._mask(i._name)); }

		return ("/" + String.join("/", rval));
	}


	/**
	 * Gets if the element is a root element.
	 * @return Returns {@code true} if the element has no parent, otherwise {@code false}.
	 */
	public boolean isRoot()
	{
		return (_parent == null);
	}


	/**
	 * Gets if the element is part of the document.
	 * <p>Elements returned for paths that do not exist are added to the document when a value or child is written.</p>
	 * @return Returns {@code true} if the element exists, otherwise {@code false}.
	 */
	public boolean exists()
	{
		return (_getExisting() != null);
	}


	/**
	 * Gets if the element is a section.
	 * <p>An element is a section if it contains elements or has been declared as a section in parsed text.</p>
	 * @return Returns {@code true} if the element is a section, otherwise {@code false}.
	 */
	public boolean isSection()
	{
		DdnElement src = _getSource();
		return (src._section || ((src._items != null) && (!src._items.isEmpty())));
	}


	/**
	 * Gets if the element has child elements.
	 * @return Returns {@code true} if the element has child elements, otherwise {@code false}.
	 */
	public boolean hasElements()
	{
		DdnElement src = _getSource();
		return ((src._items != null) && (!src._items.isEmpty()));
	}


	/**
	 * Gets the number of child elements.
	 * @return Returns the number of child elements.
	 */
	public int getElementCount()
	{
		DdnElement src = _getSource();
		return ((src._items == null) ? 0 : src._items.size());
	}


	/**
	 * Gets the child elements.
	 * @return Returns a copy of the list of child elements, so elements can be removed while iterating.
	 */
	public List<DdnElement> getElements()
	{
		DdnElement src = _getSource();
		return ((src._items == null) ? new ArrayList<>() : new ArrayList<>(src._items));
	}


	/**
	 * Gets the child elements that are sections.
	 * @return Returns the sections.
	 */
	public List<DdnElement> getSections()
	{
		return getElements().stream().filter(DdnElement::isSection).toList();
	}


	/**
	 * Gets the child elements that are values.
	 * @return Returns the values.
	 */
	public List<DdnElement> getValues()
	{
		return getElements().stream().filter(m -> (!m.isSection())).toList();
	}


	/**
	 * Gets the child elements as a stream.
	 * @return Returns the stream.
	 */
	public Stream<DdnElement> stream()
	{
		return getElements().stream();
	}


	/**
	 * Gets if the element is NULL.
	 * <p>Sections and elements that do not exist are NULL.</p>
	 * @return Returns {@code true} if the element is NULL, otherwise {@code false}.
	 */
	public boolean isNull()
	{
		DdnElement src = _getSource();
		return (src._text.equals(_DdnText._NULL) && (!src.isSection()));
	}


	/**
	 * Gets the element value as a plain string.
	 * <p>Arrays are returned as they are written, with comma-separated items.</p>
	 * @return Returns the value; {@code null} for NULL values, sections and elements that do not exist.
	 */
	public String getValue()
	{
		DdnElement src = _getSource();
		return ((src.isNull() || src.isSection()) ? null : _DdnText._unmask(src._text));
	}


	/**
	 * Sets the element value as a plain string.
	 * @param value Value; {@code null} sets the element to NULL.
	 */
	public void setValue(String value)
	{
		set(value);
	}


	/**
	 * Gets the ddn text of the element.
	 * @return Returns the text; for sections the child elements, for values the value statement ({@code name = value;}).
	 */
	public String getText()
	{
		return toString();
	}


	/**
	 * Sets the ddn text of the element.
	 * <p>The contents of the element are replaced by the parsed elements.</p>
	 * @param value ddn text.
	 */
	public void setText(String value)
	{
		DdnElement tar = _getTarget();

		tar._clearItems();
		tar._text = _DdnText._NULL;
		tar._section = false;
		tar._duplicates = new ArrayList<>();

		_DdnParser._parse(((value == null) ? "" : value), tar, tar._duplicates);
	}


	/**
	 * Gets an element by its path.
	 * @param path Path; absolute paths start with a slash, {@code .} is the element itself and {@code ..} its parent.
	 * @return Returns the element; if the path does not exist, an element that is not part of the document yet.
	 */
	public DdnElement get(String path)
	{
		var p = _DdnText._parsePath((path == null) ? "" : path);
		DdnElement rval = (p.absolute() ? getRoot() : this);

		for(String i: p.names())
		{
			if(i.equals(".")) { continue; }
			if(i.equals("..")) { rval = ((rval._parent == null) ? rval : rval._parent); continue; }

			rval = rval._getChild(i);
		}

		return rval;
	}


	/**
	 * Gets a child element by name.
	 * @param name Name; the name is not interpreted as a path.
	 * @return Returns the element; if it does not exist, an element that is not part of the document yet.
	 */
	public DdnElement element(String name)
	{
		return _getChild((name == null) ? "" : name);
	}


	/**
	 * Gets the elements that have been defined more than once in the parsed text.
	 * <p>Duplicate values replace the earlier value, duplicate sections are merged.</p>
	 * @return Returns the elements.
	 */
	public List<DdnElement> getParsedDuplicates()
	{
		DdnElement src = _getSource();
		return ((src._duplicates == null) ? new ArrayList<>() : new ArrayList<>(src._duplicates));
	}


	/**
	 * Gets the element value.
	 * <p>Scalars and arrays or collections of scalars are converted from the element value. Other types are deserialized
	 * with the default serialization options, see {@link Ddn#deserialize(Type, DdnElement, DdnSerializationOptions)}.</p>
	 * @param t Type, for example {@code List<Integer>} as obtained from a field or parameter.
	 * @return Returns the value, or {@code null} if the element is NULL, does not exist or cannot be converted.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	public Object get(Type t)
	{
		Objects.requireNonNull(t, "t");

		DdnElement src = _getSource();
		if(_DdnValue._isScalar(t) || ((!src.isSection()) && _DdnValue._isValueType(t)))
		{
			return (src.isSection() ? null : _DdnValue._fromText(src._text, t));
		}

		return _DdnSerializer._deserialize(new DdnSerializationContext(null), t, src, null);
	}


	/**
	 * Gets the element value.
	 * @param <T> Type.
	 * @param t Type, see {@link #get(Type)}. Primitive types return the boxed value.
	 * @return Returns the value, or {@code null} if the element is NULL, does not exist or cannot be converted.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	@SuppressWarnings("unchecked")
	public <T> T get(Class<T> t)
	{
		return (T) get((Type) t);
	}


	/**
	 * Gets the element value.
	 * @param <T> Type.
	 * @param t Type, see {@link #get(Type)}.
	 * @param defaultValue Default value.
	 * @return Returns the value, or the default value if the element has no value of the type.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	public <T> T get(Class<T> t, T defaultValue)
	{
		T rval = get(t);
		return ((rval == null) ? defaultValue : rval);
	}


	/**
	 * Tries to get the element value.
	 * @param <T> Type.
	 * @param t Type, see {@link #get(Type)}.
	 * @return Returns the value; empty if the element is NULL, does not exist or cannot be converted.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	public <T> Optional<T> tryGet(Class<T> t)
	{
		return Optional.ofNullable(get(t));
	}


	/**
	 * Gets the element value as a list.
	 * @param <T> Item type.
	 * @param itemType Item type; a scalar type. Use {@code Object.class} to get the plain strings.
	 * @return Returns a modifiable list; items that cannot be converted are {@code null}. Returns an empty list if the element
	 *         is NULL, a section or does not exist.
	 * @throws IllegalArgumentException Thrown when the item type is not a scalar type.
	 */
	@SuppressWarnings("unchecked")
	public <T> List<T> getList(Class<T> itemType)
	{
		Objects.requireNonNull(itemType, "itemType");
		return (List<T>) _getItems(itemType);
	}


	/**
	 * Gets the element value as a string.
	 * @return Returns the value, or an empty string if the element is NULL, a section or does not exist.
	 */
	public String getString()
	{
		return get(String.class, "");
	}


	/**
	 * Gets the element value as a string.
	 * @param defaultValue Default value.
	 * @return Returns the value, or the default value if the element is NULL, a section or does not exist.
	 */
	public String getString(String defaultValue)
	{
		return get(String.class, defaultValue);
	}


	/**
	 * Gets the element value as a Boolean value.
	 * <p>{@code true}, {@code yes}, {@code on} and numbers other than 0 are {@code true}, regardless of case.</p>
	 * @return Returns the value, or {@code false} if the element has no Boolean value.
	 */
	public boolean getBoolean()
	{
		return getBoolean(false);
	}


	/**
	 * Gets the element value as a Boolean value.
	 * @param defaultValue Default value.
	 * @return Returns the value, or the default value if the element has no Boolean value.
	 */
	public boolean getBoolean(boolean defaultValue)
	{
		return get(Boolean.class, defaultValue);
	}


	/**
	 * Gets the element value as an integer.
	 * @return Returns the value, or 0 if the element has no integer value.
	 */
	public int getInt()
	{
		return getInt(0);
	}


	/**
	 * Gets the element value as an integer.
	 * @param defaultValue Default value.
	 * @return Returns the value, or the default value if the element has no integer value.
	 */
	public int getInt(int defaultValue)
	{
		return get(Integer.class, defaultValue);
	}


	/**
	 * Gets the element value as a long integer.
	 * @return Returns the value, or 0 if the element has no integer value.
	 */
	public long getLong()
	{
		return getLong(0);
	}


	/**
	 * Gets the element value as a long integer.
	 * @param defaultValue Default value.
	 * @return Returns the value, or the default value if the element has no integer value.
	 */
	public long getLong(long defaultValue)
	{
		return get(Long.class, defaultValue);
	}


	/**
	 * Gets the element value as a floating point number.
	 * @return Returns the value, or 0 if the element has no numeric value.
	 */
	public double getDouble()
	{
		return getDouble(0);
	}


	/**
	 * Gets the element value as a floating point number.
	 * @param defaultValue Default value.
	 * @return Returns the value, or the default value if the element has no numeric value.
	 */
	public double getDouble(double defaultValue)
	{
		return get(Double.class, defaultValue);
	}


	/**
	 * Gets the element value as an enum value.
	 * <p>Names are compared regardless of case; numbers are read as ordinals.</p>
	 * @param <E> Enum type.
	 * @param t Enum type.
	 * @param defaultValue Default value.
	 * @return Returns the value, or the default value if the element has no value of the enum.
	 */
	public <E extends Enum<E>> E getEnum(Class<E> t, E defaultValue)
	{
		return get(t, defaultValue);
	}


	/**
	 * Gets the element value as a string array.
	 * @return Returns the items; NULL items are {@code null}. Returns an empty array if the element is NULL, a section or does
	 *         not exist.
	 */
	public String[] getStringArray()
	{
		return get(String[].class, new String[0]);
	}


	/**
	 * Gets the element value as a string list.
	 * @return Returns a modifiable list; NULL items are {@code null}. Returns an empty list if the element is NULL, a section or
	 *         does not exist.
	 */
	public List<String> getStringList()
	{
		return getList(String.class);
	}


	/**
	 * Gets the element value as an integer array.
	 * @return Returns the items; items that cannot be converted are 0. Returns an empty array if the element is NULL, a section
	 *         or does not exist.
	 */
	public int[] getIntArray()
	{
		return get(int[].class, new int[0]);
	}


	/**
	 * Gets the element value as a long integer array.
	 * @return Returns the items; items that cannot be converted are 0. Returns an empty array if the element is NULL, a section
	 *         or does not exist.
	 */
	public long[] getLongArray()
	{
		return get(long[].class, new long[0]);
	}


	/**
	 * Gets the element value as an array of floating point numbers.
	 * @return Returns the items; items that cannot be converted are 0. Returns an empty array if the element is NULL, a section
	 *         or does not exist.
	 */
	public double[] getDoubleArray()
	{
		return get(double[].class, new double[0]);
	}


	/**
	 * Gets the element value as a Boolean array.
	 * @return Returns the items; items that cannot be converted are {@code false}. Returns an empty array if the element is
	 *         NULL, a section or does not exist.
	 */
	public boolean[] getBooleanArray()
	{
		return get(boolean[].class, new boolean[0]);
	}


	/**
	 * Sets the element value.
	 * @param value Value: a scalar, an array or collection of scalars (written as a ddn array), an element (its contents are
	 *              copied) or {@code null}. Other objects are serialized with the default serialization options, see
	 *              {@link Ddn#serialize(Object, DdnElement, DdnSerializationOptions)}.
	 * @return Returns this element.
	 * @throws DdnSerializeException Thrown when the value cannot be serialized.
	 */
	public DdnElement set(Object value)
	{
		if((value != null) && (!(value instanceof DdnElement)) && (!_DdnValue._isValueInstance(value)))
		{
			_DdnSerializer._serialize(new DdnSerializationContext(null), value, value.getClass(), this);
			return this;
		}

		DdnElement tar = _getTarget();

		if(value instanceof DdnElement elm)
		{
			if(elm._getSource() != tar) { tar._assign(elm._getSource()); }
			return this;
		}

		tar._clearItems();
		tar._section = false;
		tar._text = _DdnValue._toText(value);

		return this;
	}


	/**
	 * Sets the value of an element.
	 * @param path Path.
	 * @param value Value, see {@link #set(Object)}.
	 * @return Returns this element.
	 * @throws DdnSerializeException Thrown when the value cannot be serialized.
	 */
	public DdnElement set(String path, Object value)
	{
		get(path).set(value);
		return this;
	}


	/**
	 * Sets the element value to NULL.
	 * @return Returns this element.
	 */
	public DdnElement setNull()
	{
		return set(null);
	}


	/**
	 * Turns the element into a section.
	 * <p>A value is removed, the child elements of a section are kept.</p>
	 * @return Returns this element.
	 */
	public DdnElement setSection()
	{
		DdnElement tar = _getTarget();

		if(!tar.isSection()) { tar._text = _DdnText._NULL; }
		tar._section = true;

		return this;
	}


	/**
	 * Returns if an element exists.
	 * @param path Path.
	 * @return Returns {@code true} if the element exists, otherwise {@code false}.
	 */
	public boolean contains(String path)
	{
		return get(path).exists();
	}


	/**
	 * Removes the element from its parent.
	 * <p>The removed element becomes a root element.</p>
	 * @return Returns {@code true} if the element has been removed, {@code false} if it was not part of a document.
	 */
	public boolean remove()
	{
		DdnElement src = _getExisting();
		if((src == null) || (src._parent == null)) { return false; }

		DdnElement parent = src._parent;
		parent._items.remove(src);
		parent._index.remove(src._name);
		src._parent = null;

		if(src != this)
		{
			_parent = null;
			_detached = false;
		}
		return true;
	}


	/**
	 * Removes an element.
	 * @param path Path.
	 * @return Returns {@code true} if the element has been removed, {@code false} if it did not exist.
	 */
	public boolean remove(String path)
	{
		return get(path).remove();
	}


	/**
	 * Removes all child elements and sets the value to NULL.
	 */
	public void clear()
	{
		DdnElement src = _getExisting();
		if(src == null) { return; }

		src._clearItems();
		src._section = false;
		src._text = _DdnText._NULL;
	}


	/**
	 * Moves the element to another element.
	 * @param target Target element; an existing element with the same name is replaced.
	 * @throws IllegalArgumentException Thrown when the target is the element itself or one of its descendants.
	 */
	public void moveTo(DdnElement target)
	{
		Objects.requireNonNull(target, "target");

		DdnElement src = _getSource();
		DdnElement tar = target._getTarget();

		for(DdnElement i = tar; i != null; i = i._parent)
		{
			if(i == src) { throw new IllegalArgumentException("An element cannot be moved into itself."); }
		}

		src.remove();
		tar._add(src);
	}


	/**
	 * Copies the element to another element.
	 * @param target Target element; an existing element with the same name is replaced.
	 * @return Returns the copy.
	 */
	public DdnElement copyTo(DdnElement target)
	{
		Objects.requireNonNull(target, "target");

		DdnElement rval = clone();
		target._getTarget()._add(rval);

		return rval;
	}


	/**
	 * Merges the contents of another element into this element.
	 * <p>Values of the source replace values of this element, sections are merged recursively. Elements that only exist in this
	 * element are kept.</p>
	 * @param source Source element.
	 */
	public void merge(DdnElement source)
	{
		Objects.requireNonNull(source, "source");

		DdnElement src = source._getSource().clone();
		DdnElement tar = _getTarget();

		if(!src.isSection())
		{
			tar.set(src);
			return;
		}

		if(!tar.isSection()) { tar._text = _DdnText._NULL; }
		tar._section = true;

		for(DdnElement i: src.getElements())
		{
			DdnElement existing = ((tar._index == null) ? null : tar._index.get(i._name));

			if(i.isSection() && (existing != null))
			{
				existing.merge(i);
			}
			else { tar._add(i); }
		}
	}


	/**
	 * Returns the ddn text of the element.
	 * @param encoder Encoder that encodes the text.
	 * @return Returns the encoded text.
	 */
	public String toString(Encoder encoder)
	{
		return toString(new Ddn.Options(encoder));
	}


	/**
	 * Returns the ddn text of the element.
	 * <p>For sections the text contains the child elements, for values the value statement ({@code name = value;}).</p>
	 * @param options Options.
	 * @return Returns the text.
	 */
	public String toString(Ddn.Options options)
	{
		Objects.requireNonNull(options, "options");

		var rval = new StringBuilder();
		_getSource()._write(rval, (isSection() ? -1 : 0), options);

		String text = rval.toString();
		if(!options.isMultiLine()) { text = _trimEnd(text); }

		Encoder enc = options.getEncoder();
		return (((enc == null) || (enc instanceof PlainText)) ? text : enc.encodeString(text));
	}


	/**
	 * Saves the element to a file.
	 * @param file File.
	 * @throws IOException Thrown when the file cannot be written.
	 */
	public void save(Path file) throws IOException
	{
		save(file, Ddn.Options.DEFAULT);
	}


	/**
	 * Saves the element to a file.
	 * <p>The file is written as UTF-8 with byte order mark, as by the .NET library; missing directories are created. Unless
	 * {@link Ddn.Options#isAppend()} is set, the element is written to a temporary file that replaces the target file when
	 * complete, so an interrupted write does not leave a truncated file.</p>
	 * @param file File.
	 * @param options Options.
	 * @throws IOException Thrown when the file cannot be written.
	 */
	public void save(Path file, Ddn.Options options) throws IOException
	{
		Objects.requireNonNull(file, "file");
		if(options == null) { options = Ddn.Options.DEFAULT; }

		Path path = file.toAbsolutePath();
		Path dir = path.getParent();
		Files.createDirectories(dir);

		byte[] data = toString(options).getBytes(StandardCharsets.UTF_8);

		if(options.isAppend())
		{
			try(OutputStream out = Files.newOutputStream(path, StandardOpenOption.CREATE, StandardOpenOption.APPEND))
			{
				if(Files.size(path) == 0) { out.write(_BOM); }
				out.write(data);
			}
			return;
		}

		Path temp = dir.resolve("~" + UUID.randomUUID().toString().replace("-", "") + ".tmp");
		try
		{
			try(OutputStream out = Files.newOutputStream(temp))
			{
				out.write(_BOM);
				out.write(data);
			}

			try
			{
				Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			}
			catch(AtomicMoveNotSupportedException ex) { Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING); }
		}
		finally { Files.deleteIfExists(temp); }
	}


	/**
	 * Saves the element to a stream.
	 * @param stream Stream; the stream is not closed.
	 * @throws IOException Thrown when the stream cannot be written.
	 */
	public void save(OutputStream stream) throws IOException
	{
		save(stream, Ddn.Options.DEFAULT);
	}


	/**
	 * Saves the element to a stream.
	 * <p>The text is written as UTF-8 without byte order mark, because the stream may already contain data.</p>
	 * @param stream Stream; the stream is not closed.
	 * @param options Options.
	 * @throws IOException Thrown when the stream cannot be written.
	 */
	public void save(OutputStream stream, Ddn.Options options) throws IOException
	{
		Objects.requireNonNull(stream, "stream");

		stream.write(toString((options == null) ? Ddn.Options.DEFAULT : options).getBytes(StandardCharsets.UTF_8));
		stream.flush();
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [interface] Iterable                                                                                             //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Returns an iterator over a copy of the child elements, so elements can be removed while iterating.
	 * @return Returns the iterator.
	 */
	@Override
	public Iterator<DdnElement> iterator()
	{
		return Collections.unmodifiableList(getElements()).iterator();
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [override] Object                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a deep copy of the element.
	 * @return Returns the copy; the copy is a root element.
	 */
	@Override
	public DdnElement clone()
	{
		DdnElement src = _getSource();
		var rval = new DdnElement(null, src._name, false);
		rval._text = src._text;
		rval._section = src._section;

		if(src._items != null)
		{
			for(DdnElement i: src._items) { rval._add(i.clone()); }
		}
		rval._section = src.isSection();

		return rval;
	}


	/**
	 * Returns the ddn text of the element.
	 * @return Returns the text.
	 */
	@Override
	public String toString()
	{
		return toString(Ddn.Options.DEFAULT);
	}
}
