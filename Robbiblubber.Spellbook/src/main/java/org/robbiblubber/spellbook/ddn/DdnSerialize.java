package org.robbiblubber.spellbook.ddn;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;



/**
 * This annotation includes a field, a property or a method in ddn serialization and can set the element name.
 * <p>On a getter or setter it includes the property, also if it is not public. On another method, a method without parameters
 * that returns a value provides the value for serialization and a method with one parameter receives the value on
 * deserialization; two methods with the same element name form one member. Non-public members need the package to be open to
 * the module {@code org.robbiblubber.spellbook}.</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.FIELD, ElementType.METHOD, ElementType.RECORD_COMPONENT })
public @interface DdnSerialize
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the element name.
	 * @return Returns the element name; empty for the member name.
	 */
	String value() default "";


	/**
	 * Gets the serialization direction.
	 * @return Returns the direction.
	 */
	DdnSerializationDirection direction() default DdnSerializationDirection.BIDIRECTIONAL;
}
