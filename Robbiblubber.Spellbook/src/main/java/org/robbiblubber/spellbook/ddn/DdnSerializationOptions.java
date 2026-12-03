package org.robbiblubber.spellbook.ddn;



/**
 * This class provides options for ddn serialization.
 * <p>Instances are immutable; the {@code with} methods return modified copies.</p>
 */
public final class DdnSerializationOptions
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Type name handling.
	 */
	private final DdnTypeNameHandling _typeNames;

	/**
	 * Class loader for type names.
	 */
	private final ClassLoader _classLoader;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class with default settings.
	 */
	public DdnSerializationOptions()
	{
		this(DdnTypeNameHandling.NONE, null);
	}


	/**
	 * Creates a new instance of this class.
	 * @param typeNames Type name handling.
	 * @param classLoader Class loader for type names, or {@code null}.
	 */
	private DdnSerializationOptions(DdnTypeNameHandling typeNames, ClassLoader classLoader)
	{
		_typeNames = ((typeNames == null) ? DdnTypeNameHandling.NONE : typeNames);
		_classLoader = classLoader;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public constants                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Default options.
	 */
	public static final DdnSerializationOptions DEFAULT = new DdnSerializationOptions();



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets when type names are written and if they are read. The default is {@link DdnTypeNameHandling#NONE}.
	 * @return Returns the setting.
	 */
	public DdnTypeNameHandling getTypeNames()
	{
		return _typeNames;
	}


	/**
	 * Returns options with a different type name handling.
	 * @param value Type name handling.
	 * @return Returns the options.
	 */
	public DdnSerializationOptions withTypeNames(DdnTypeNameHandling value)
	{
		return new DdnSerializationOptions(value, _classLoader);
	}


	/**
	 * Gets the class loader that loads classes by type name.
	 * @return Returns the class loader; {@code null} uses the context class loader of the thread and the class loader of the
	 *         library.
	 */
	public ClassLoader getClassLoader()
	{
		return _classLoader;
	}


	/**
	 * Returns options with a different class loader for type names.
	 * @param value Class loader, or {@code null}.
	 * @return Returns the options.
	 */
	public DdnSerializationOptions withClassLoader(ClassLoader value)
	{
		return new DdnSerializationOptions(_typeNames, value);
	}
}
