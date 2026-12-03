package org.robbiblubber.spellbook.ddn;



/**
 * This enumeration defines when type names are written.
 * <p>Type names are the Java class names, stored in the element {@code $type} of a section. They are read unless the handling
 * is {@link #NONE}; the type must be assignable to the declared type. Java and .NET type names are not interchangeable.</p>
 */
public enum DdnTypeNameHandling
{
	/**
	 * Type names are neither written nor read.
	 */
	NONE,

	/**
	 * Type names are written when the class of an object differs from the declared type.
	 */
	AUTO,

	/**
	 * Type names are written for all objects.
	 */
	ALL
}
