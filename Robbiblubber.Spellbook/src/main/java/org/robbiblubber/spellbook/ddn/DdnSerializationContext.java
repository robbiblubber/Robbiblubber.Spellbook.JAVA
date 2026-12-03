package org.robbiblubber.spellbook.ddn;

import java.lang.reflect.Type;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Objects;
import java.util.Set;



/**
 * This class provides the state of a serialization or deserialization.
 * <p>Custom serializers use the context to serialize nested values and to apply the default member serialization.</p>
 */
public final class DdnSerializationContext
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Options.
	 */
	private final DdnSerializationOptions _options;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class.
	 * @param options Options; {@code null} for the default options.
	 */
	DdnSerializationContext(DdnSerializationOptions options)
	{
		_options = ((options == null) ? DdnSerializationOptions.DEFAULT : options);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Objects that are being serialized.
	 */
	final Set<Object> _stack = Collections.newSetFromMap(new IdentityHashMap<>());



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the options.
	 * @return Returns the options.
	 */
	public DdnSerializationOptions getOptions()
	{
		return _options;
	}


	/**
	 * Serializes a value.
	 * @param value Value.
	 * @param elm Element; existing contents are replaced.
	 * @throws DdnSerializeException Thrown when the value cannot be serialized.
	 */
	public void serialize(Object value, DdnElement elm)
	{
		serialize(value, ((value == null) ? Object.class : value.getClass()), elm);
	}


	/**
	 * Serializes a value.
	 * @param value Value.
	 * @param declaredType Declared type; type names are written when the class of the value differs.
	 * @param elm Element; existing contents are replaced.
	 * @throws DdnSerializeException Thrown when the value cannot be serialized.
	 */
	public void serialize(Object value, Type declaredType, DdnElement elm)
	{
		Objects.requireNonNull(declaredType, "declaredType");
		Objects.requireNonNull(elm, "elm");

		_DdnSerializer._serialize(this, value, declaredType, elm);
	}


	/**
	 * Serializes the members of an object as the default serializer does.
	 * @param value Object.
	 * @param elm Element.
	 * @throws DdnSerializeException Thrown when the object cannot be serialized.
	 */
	public void serializeMembers(Object value, DdnElement elm)
	{
		Objects.requireNonNull(value, "value");
		Objects.requireNonNull(elm, "elm");

		_DdnSerializer._serializeMembers(this, value, elm);
	}


	/**
	 * Deserializes a value.
	 * @param <T> Type.
	 * @param t Type.
	 * @param elm Element.
	 * @return Returns the value, or {@code null} if the element does not exist.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	public <T> T deserialize(Class<T> t, DdnElement elm)
	{
		return deserialize(t, elm, null);
	}


	/**
	 * Deserializes a value.
	 * @param <T> Type.
	 * @param t Type.
	 * @param elm Element.
	 * @param existing Existing object that is filled, or {@code null}.
	 * @return Returns the value; the existing object if the element does not exist.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	@SuppressWarnings("unchecked")
	public <T> T deserialize(Class<T> t, DdnElement elm, T existing)
	{
		return (T) deserialize((Type) t, elm, existing);
	}


	/**
	 * Deserializes a value.
	 * @param t Type, for example a generic type obtained from a field.
	 * @param elm Element.
	 * @param existing Existing object that is filled, or {@code null}.
	 * @return Returns the value; the existing object if the element does not exist.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	public Object deserialize(Type t, DdnElement elm, Object existing)
	{
		Objects.requireNonNull(t, "t");
		Objects.requireNonNull(elm, "elm");

		return _DdnSerializer._deserialize(this, t, elm, existing);
	}


	/**
	 * Deserializes the members of an object as the default serializer does.
	 * @param <T> Type.
	 * @param value Object.
	 * @param elm Element.
	 * @return Returns the object; for records a new instance.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	@SuppressWarnings("unchecked")
	public <T> T deserializeMembers(T value, DdnElement elm)
	{
		Objects.requireNonNull(value, "value");
		Objects.requireNonNull(elm, "elm");

		return (T) _DdnSerializer._deserializeMembers(this, value, elm);
	}
}
