package org.robbiblubber.spellbook.ddn;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;



/**
 * This annotation defines which members of a class are serialized.
 * <p>Without this annotation, properties with a public getter and a setter of any accessibility are serialized, as well as
 * properties with a public getter and no setter whose type is not a ddn value (collections, maps and objects are filled in
 * place). Members marked with {@link DdnSerialize} are always serialized, members marked with {@link DdnIgnore} never. Records
 * are always serialized by their components.</p>
 */
@Documented
@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface DdnSerializable
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets if properties (getters and setters) are serialized. The default is {@code true}.
	 * @return Returns the setting.
	 */
	boolean properties() default true;


	/**
	 * Gets if fields are serialized. The default is {@code false}; transient fields are never serialized.
	 * @return Returns the setting.
	 */
	boolean fields() default false;


	/**
	 * Gets if non-public properties and fields are serialized. The default is {@code false}.
	 * @return Returns the setting.
	 */
	boolean nonPublic() default false;
}
