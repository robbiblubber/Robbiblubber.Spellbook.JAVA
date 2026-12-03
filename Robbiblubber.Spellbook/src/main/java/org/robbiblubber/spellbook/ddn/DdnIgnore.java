package org.robbiblubber.spellbook.ddn;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;



/**
 * This annotation excludes a field, a property or a record component from ddn serialization.
 * <p>On a getter, a setter or the field of a property ({@code name} or {@code _name}) it excludes the property.</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.FIELD, ElementType.METHOD, ElementType.RECORD_COMPONENT })
public @interface DdnIgnore
{}
