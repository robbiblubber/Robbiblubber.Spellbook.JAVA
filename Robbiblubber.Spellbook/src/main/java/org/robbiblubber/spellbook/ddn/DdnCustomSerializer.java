package org.robbiblubber.spellbook.ddn;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;



/**
 * This annotation marks a custom serializer class for discovery with {@link Ddn#discover(Iterable)}.
 * <p>The class must implement {@link DdnSerializer} and have a public parameterless constructor.</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface DdnCustomSerializer
{}
