package org.robbiblubber.spellbook.ddn;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.ServiceLoader;

import org.robbiblubber.spellbook.encoding.Encoder;
import org.robbiblubber.spellbook.encoding.PlainText;



/**
 * This class provides ddn support.
 * <p>ddn (Diabolic Data Notation) is a hierarchical key-value format, see {@code ddn.md}. Documents are opened with
 * {@link #open(Path)} or created from text with {@link #create(String)}; their elements are read and written through
 * {@link DdnElement}.</p>
 */
public final class Ddn
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Prevents instances of this class.
	 */
	private Ddn()
	{}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Decodes text bytes, removing a byte order mark.
	 * @param data Bytes.
	 * @return Returns the text; UTF-8 unless the data starts with a UTF-16 byte order mark.
	 */
	private static String _decode(byte[] data)
	{
		if((data.length >= 3) && ((data[0] & 0xFF) == 0xEF) && ((data[1] & 0xFF) == 0xBB) && ((data[2] & 0xFF) == 0xBF))
		{
			return new String(data, 3, data.length - 3, StandardCharsets.UTF_8);
		}

		if(data.length >= 2)
		{
			Charset cs = null;
			if(((data[0] & 0xFF) == 0xFF) && ((data[1] & 0xFF) == 0xFE)) { cs = StandardCharsets.UTF_16LE; }
			if(((data[0] & 0xFF) == 0xFE) && ((data[1] & 0xFF) == 0xFF)) { cs = StandardCharsets.UTF_16BE; }

			if(cs != null) { return new String(data, 2, data.length - 2, cs); }
		}

		return new String(data, StandardCharsets.UTF_8);
	}


	/**
	 * Parses ddn text into a new element.
	 * @param text Text.
	 * @param options Options.
	 * @return Returns the root element.
	 * @throws IllegalArgumentException Thrown when the encoder cannot decode the text.
	 */
	private static DdnElement _parse(String text, Options options)
	{
		Encoder enc = options.getEncoder();
		if((enc != null) && (!(enc instanceof PlainText))) { text = enc.decodeToString(text.strip()); }

		return new DdnElement(text);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Opens a ddn file.
	 * @param file File.
	 * @return Returns the root element.
	 * @throws IOException Thrown when the file cannot be read.
	 */
	public static DdnElement open(Path file) throws IOException
	{
		return open(file, Options.DEFAULT);
	}


	/**
	 * Opens a ddn file.
	 * <p>The file is read as UTF-8; a byte order mark is removed.</p>
	 * @param file File.
	 * @param options Options; only {@link Options#getEncoder()} is used when reading.
	 * @return Returns the root element.
	 * @throws IOException Thrown when the file cannot be read.
	 * @throws IllegalArgumentException Thrown when the encoder cannot decode the file.
	 */
	public static DdnElement open(Path file, Options options) throws IOException
	{
		Objects.requireNonNull(file, "file");
		return _parse(_decode(Files.readAllBytes(file)), ((options == null) ? Options.DEFAULT : options));
	}


	/**
	 * Opens a ddn file, returning an empty document if the file does not exist or cannot be read.
	 * @param file File.
	 * @return Returns the root element.
	 */
	public static DdnElement openOrEmpty(Path file)
	{
		return openOrEmpty(file, Options.DEFAULT);
	}


	/**
	 * Opens a ddn file, returning an empty document if the file does not exist or cannot be read or decoded.
	 * @param file File.
	 * @param options Options; only {@link Options#getEncoder()} is used when reading.
	 * @return Returns the root element.
	 */
	public static DdnElement openOrEmpty(Path file, Options options)
	{
		try
		{
			return open(file, options);
		}
		catch(IOException | RuntimeException ex) { return new DdnElement(); }
	}


	/**
	 * Opens ddn data from a stream.
	 * @param stream Stream; the stream is read to its end and not closed.
	 * @return Returns the root element.
	 * @throws IOException Thrown when the stream cannot be read.
	 */
	public static DdnElement open(InputStream stream) throws IOException
	{
		return open(stream, Options.DEFAULT);
	}


	/**
	 * Opens ddn data from a stream.
	 * @param stream Stream; the stream is read to its end and not closed.
	 * @param options Options; only {@link Options#getEncoder()} is used when reading.
	 * @return Returns the root element.
	 * @throws IOException Thrown when the stream cannot be read.
	 * @throws IllegalArgumentException Thrown when the encoder cannot decode the data.
	 */
	public static DdnElement open(InputStream stream, Options options) throws IOException
	{
		Objects.requireNonNull(stream, "stream");
		return _parse(_decode(stream.readAllBytes()), ((options == null) ? Options.DEFAULT : options));
	}


	/**
	 * Creates an empty ddn root element.
	 * @return Returns the element.
	 */
	public static DdnElement create()
	{
		return new DdnElement();
	}


	/**
	 * Creates a ddn root element from text.
	 * @param text ddn text.
	 * @return Returns the element.
	 */
	public static DdnElement create(String text)
	{
		return new DdnElement(text);
	}


	/**
	 * Serializes an object.
	 * @param obj Object; scalars and arrays or collections of scalars are written to the element {@code value}.
	 * @return Returns the root element.
	 * @throws DdnSerializeException Thrown when the object cannot be serialized.
	 */
	public static DdnElement serialize(Object obj)
	{
		return serialize(obj, (DdnSerializationOptions) null);
	}


	/**
	 * Serializes an object.
	 * @param obj Object; scalars and arrays or collections of scalars are written to the element {@code value}.
	 * @param options Options; {@code null} for the default options.
	 * @return Returns the root element.
	 * @throws DdnSerializeException Thrown when the object cannot be serialized.
	 */
	public static DdnElement serialize(Object obj, DdnSerializationOptions options)
	{
		DdnElement rval = create();
		serialize(obj, rval, options);

		return rval;
	}


	/**
	 * Serializes an object into an element.
	 * @param obj Object.
	 * @param elm Element; existing contents are replaced. Scalars and arrays or collections of scalars are written to the
	 *            element {@code value} if the element is a root element.
	 * @throws DdnSerializeException Thrown when the object cannot be serialized.
	 */
	public static void serialize(Object obj, DdnElement elm)
	{
		serialize(obj, elm, null);
	}


	/**
	 * Serializes an object into an element.
	 * @param obj Object.
	 * @param elm Element; existing contents are replaced. Scalars and arrays or collections of scalars are written to the
	 *            element {@code value} if the element is a root element.
	 * @param options Options; {@code null} for the default options.
	 * @throws DdnSerializeException Thrown when the object cannot be serialized.
	 */
	public static void serialize(Object obj, DdnElement elm, DdnSerializationOptions options)
	{
		Objects.requireNonNull(elm, "elm");

		DdnSerializationContext context = new DdnSerializationContext(options);
		Class<?> t = ((obj == null) ? Object.class : obj.getClass());

		if(elm.isRoot() && ((obj == null) || ((!(obj instanceof DdnElement)) && _DdnValue._isValueInstance(obj))))
		{
			elm.clear();
			_DdnSerializer._serialize(context, obj, t, elm.element(_DdnSerializer._VALUE));
		}
		else { _DdnSerializer._serialize(context, obj, t, elm); }
	}


	/**
	 * Deserializes an object.
	 * @param <T> Type.
	 * @param t Class.
	 * @param elm Element.
	 * @return Returns the object, or {@code null} if the element does not exist or is NULL.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	public static <T> T deserialize(Class<T> t, DdnElement elm)
	{
		return deserialize(t, elm, null);
	}


	/**
	 * Deserializes an object.
	 * @param <T> Type.
	 * @param t Class.
	 * @param elm Element.
	 * @param options Options; {@code null} for the default options.
	 * @return Returns the object, or {@code null} if the element does not exist or is NULL.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	@SuppressWarnings("unchecked")
	public static <T> T deserialize(Class<T> t, DdnElement elm, DdnSerializationOptions options)
	{
		return (T) deserialize((Type) t, elm, options);
	}


	/**
	 * Deserializes an object.
	 * @param t Type, for example a generic type obtained from a field.
	 * @param elm Element.
	 * @param options Options; {@code null} for the default options.
	 * @return Returns the object, or {@code null} if the element does not exist or is NULL.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	public static Object deserialize(Type t, DdnElement elm, DdnSerializationOptions options)
	{
		Objects.requireNonNull(t, "t");
		Objects.requireNonNull(elm, "elm");

		return _DdnSerializer._deserialize(new DdnSerializationContext(options), t, elm, null);
	}


	/**
	 * Deserializes an element into an existing object.
	 * <p>Members that have no element keep their values. Records cannot be changed: a new instance is returned that takes
	 * missing values from the existing record.</p>
	 * @param <T> Type.
	 * @param obj Existing object.
	 * @param elm Element.
	 * @return Returns the object; a new instance for records and if a type name selects another class.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	public static <T> T deserializeInto(T obj, DdnElement elm)
	{
		return deserializeInto(obj, elm, null);
	}


	/**
	 * Deserializes an element into an existing object.
	 * <p>Members that have no element keep their values. Records cannot be changed: a new instance is returned that takes
	 * missing values from the existing record.</p>
	 * @param <T> Type.
	 * @param obj Existing object.
	 * @param elm Element.
	 * @param options Options; {@code null} for the default options.
	 * @return Returns the object; a new instance for records and if a type name selects another class.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	@SuppressWarnings("unchecked")
	public static <T> T deserializeInto(T obj, DdnElement elm, DdnSerializationOptions options)
	{
		Objects.requireNonNull(obj, "obj");
		Objects.requireNonNull(elm, "elm");

		return (T) _DdnSerializer._deserialize(new DdnSerializationContext(options), obj.getClass(), elm, obj);
	}


	/**
	 * Registers a custom serializer.
	 * @param serializer Serializer; replaces a serializer registered for the same type.
	 */
	public static void registerSerializer(DdnSerializer<?> serializer)
	{
		Objects.requireNonNull(serializer, "serializer");
		Objects.requireNonNull(serializer.getType(), "serializer.getType()");

		_DdnSerializer._serializers.put(serializer.getType(), serializer);
	}


	/**
	 * Registers a custom serializer.
	 * @param <T> Type.
	 * @param t Type.
	 * @param serialize Serialization function.
	 * @param deserialize Deserialization function.
	 */
	public static <T> void registerSerializer(Class<T> t, DdnSerializer.SerializeFunction<T> serialize,
											  DdnSerializer.DeserializeFunction<T> deserialize)
	{
		registerSerializer(DdnSerializer.of(t, serialize, deserialize));
	}


	/**
	 * Removes the custom serializer for a type.
	 * @param t Type.
	 * @return Returns {@code true} if a serializer has been removed, otherwise {@code false}.
	 */
	public static boolean unregisterSerializer(Class<?> t)
	{
		return (_DdnSerializer._serializers.remove(t) != null);
	}


	/**
	 * Registers custom serializers.
	 * <p>Classes marked with {@link DdnCustomSerializer} that implement {@link DdnSerializer} and have a public parameterless
	 * constructor are instantiated and registered; other classes are ignored.</p>
	 * @param types Classes.
	 * @return Returns the number of registered serializers.
	 * @throws DdnSerializeException Thrown when a serializer cannot be created.
	 */
	public static int discover(Iterable<Class<?>> types)
	{
		Objects.requireNonNull(types, "types");

		int rval = 0;
		for(Class<?> i: types)
		{
			if((i == null) || (!i.isAnnotationPresent(DdnCustomSerializer.class)) || (!DdnSerializer.class.isAssignableFrom(i))) { continue; }

			try
			{
				registerSerializer((DdnSerializer<?>) i.getConstructor().newInstance());
				rval++;
			}
			catch(ReflectiveOperationException ex)
			{
				throw new DdnSerializeException("Cannot create serializer " + i.getName() + ".", ex);
			}
		}

		return rval;
	}


	/**
	 * Registers the custom serializers that are provided as services ({@code provides DdnSerializer with ...} in a module or
	 * {@code META-INF/services}).
	 * @param loader Class loader; {@code null} for the system class loader.
	 * @return Returns the number of registered serializers.
	 */
	@SuppressWarnings("rawtypes")
	public static int discover(ClassLoader loader)
	{
		int rval = 0;
		for(DdnSerializer i: ServiceLoader.load(DdnSerializer.class, loader))
		{
			registerSerializer(i);
			rval++;
		}

		return rval;
	}


	/**
	 * Registers the custom serializers that the modules of a layer provide as services.
	 * @param layer Module layer.
	 * @return Returns the number of registered serializers.
	 */
	@SuppressWarnings("rawtypes")
	public static int discover(ModuleLayer layer)
	{
		Objects.requireNonNull(layer, "layer");

		int rval = 0;
		for(DdnSerializer i: ServiceLoader.load(layer, DdnSerializer.class))
		{
			registerSerializer(i);
			rval++;
		}

		return rval;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] Options                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * This class provides options for reading and writing ddn text.
	 * <p>Instances are immutable; the {@code with} methods return modified copies:
	 * {@code Ddn.Options.DEFAULT.withOrdered(false).withEncoder(enc)}.</p>
	 */
	public static final class Options
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Multi-line flag.
		 */
		private final boolean _multiLine;

		/**
		 * Section spacing flag.
		 */
		private final boolean _sectionSpacing;

		/**
		 * Ignore NULL flag.
		 */
		private final boolean _ignoreNullElements;

		/**
		 * Ordered flag.
		 */
		private final boolean _ordered;

		/**
		 * Append flag.
		 */
		private final boolean _append;

		/**
		 * Encoder.
		 */
		private final Encoder _encoder;

		/**
		 * Indentation.
		 */
		private final String _indent;

		/**
		 * Line break.
		 */
		private final String _newLine;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// constructors                                                                                                 //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Creates a new instance of this class with default settings.
		 */
		public Options()
		{
			this(null);
		}


		/**
		 * Creates a new instance of this class with default settings.
		 * @param encoder Encoder that encodes the whole text, or {@code null} for plain text.
		 */
		public Options(Encoder encoder)
		{
			this(true, true, false, true, false, encoder, "    ", "\r\n");
		}


		/**
		 * Creates a new instance of this class.
		 * @param multiLine Multi-line flag.
		 * @param sectionSpacing Section spacing flag.
		 * @param ignoreNullElements Ignore NULL flag.
		 * @param ordered Ordered flag.
		 * @param append Append flag.
		 * @param encoder Encoder.
		 * @param indent Indentation.
		 * @param newLine Line break.
		 */
		private Options(boolean multiLine, boolean sectionSpacing, boolean ignoreNullElements, boolean ordered, boolean append,
						Encoder encoder, String indent, String newLine)
		{
			_multiLine = multiLine;
			_sectionSpacing = sectionSpacing;
			_ignoreNullElements = ignoreNullElements;
			_ordered = ordered;
			_append = append;
			_encoder = encoder;
			_indent = indent;
			_newLine = newLine;
		}



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public constants                                                                                             //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Default options.
		 */
		public static final Options DEFAULT = new Options();

		/**
		 * Options for single-line text.
		 */
		public static final Options SINGLE_LINE = DEFAULT.withMultiLine(false).withSectionSpacing(false);



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// public methods                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Gets if the text is written in multiple lines. The default is {@code true}.
		 * @return Returns the setting.
		 */
		public boolean isMultiLine()
		{
			return _multiLine;
		}


		/**
		 * Returns options with a different multi-line setting.
		 * @param value Determines if the text is written in multiple lines.
		 * @return Returns the options.
		 */
		public Options withMultiLine(boolean value)
		{
			return new Options(value, _sectionSpacing, _ignoreNullElements, _ordered, _append, _encoder, _indent, _newLine);
		}


		/**
		 * Gets if an empty line is written before sections. The default is {@code true}.
		 * @return Returns the setting.
		 */
		public boolean isSectionSpacing()
		{
			return _sectionSpacing;
		}


		/**
		 * Returns options with a different section spacing setting.
		 * @param value Determines if an empty line is written before sections.
		 * @return Returns the options.
		 */
		public Options withSectionSpacing(boolean value)
		{
			return new Options(_multiLine, value, _ignoreNullElements, _ordered, _append, _encoder, _indent, _newLine);
		}


		/**
		 * Gets if NULL values are omitted. The default is {@code false}.
		 * @return Returns the setting.
		 */
		public boolean isIgnoreNullElements()
		{
			return _ignoreNullElements;
		}


		/**
		 * Returns options with a different setting for NULL values.
		 * @param value Determines if NULL values are omitted.
		 * @return Returns the options.
		 */
		public Options withIgnoreNullElements(boolean value)
		{
			return new Options(_multiLine, _sectionSpacing, value, _ordered, _append, _encoder, _indent, _newLine);
		}


		/**
		 * Gets if elements are written in alphabetical order. The default is {@code true}.
		 * <p>Values are always written before sections. Numbers in names are compared numerically, so {@code [2]} precedes
		 * {@code [10]}. If {@code false}, elements are written in the order they have been added.</p>
		 * @return Returns the setting.
		 */
		public boolean isOrdered()
		{
			return _ordered;
		}


		/**
		 * Returns options with a different order setting.
		 * @param value Determines if elements are written in alphabetical order.
		 * @return Returns the options.
		 */
		public Options withOrdered(boolean value)
		{
			return new Options(_multiLine, _sectionSpacing, _ignoreNullElements, value, _append, _encoder, _indent, _newLine);
		}


		/**
		 * Gets if text is appended to an existing file. The default is {@code false}.
		 * @return Returns the setting.
		 */
		public boolean isAppend()
		{
			return _append;
		}


		/**
		 * Returns options with a different append setting.
		 * @param value Determines if text is appended to an existing file.
		 * @return Returns the options.
		 */
		public Options withAppend(boolean value)
		{
			return new Options(_multiLine, _sectionSpacing, _ignoreNullElements, _ordered, value, _encoder, _indent, _newLine);
		}


		/**
		 * Gets the encoder that encodes the whole text.
		 * @return Returns the encoder, or {@code null} for plain text.
		 */
		public Encoder getEncoder()
		{
			return _encoder;
		}


		/**
		 * Returns options with a different encoder.
		 * @param value Encoder that encodes the whole text, or {@code null} for plain text.
		 * @return Returns the options.
		 */
		public Options withEncoder(Encoder value)
		{
			return new Options(_multiLine, _sectionSpacing, _ignoreNullElements, _ordered, _append, value, _indent, _newLine);
		}


		/**
		 * Gets the indentation for one level. The default is four spaces.
		 * @return Returns the indentation.
		 */
		public String getIndent()
		{
			return _indent;
		}


		/**
		 * Returns options with a different indentation.
		 * @param value Indentation for one level.
		 * @return Returns the options.
		 */
		public Options withIndent(String value)
		{
			Objects.requireNonNull(value, "value");
			return new Options(_multiLine, _sectionSpacing, _ignoreNullElements, _ordered, _append, _encoder, value, _newLine);
		}


		/**
		 * Gets the line break. The default is CR LF, as in the .NET library.
		 * @return Returns the line break.
		 */
		public String getNewLine()
		{
			return _newLine;
		}


		/**
		 * Returns options with a different line break.
		 * @param value Line break.
		 * @return Returns the options.
		 */
		public Options withNewLine(String value)
		{
			Objects.requireNonNull(value, "value");
			return new Options(_multiLine, _sectionSpacing, _ignoreNullElements, _ordered, _append, _encoder, _indent, value);
		}
	}
}
