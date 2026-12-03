package org.robbiblubber.spellbook.ddn;

import java.util.Objects;



/**
 * Custom serializers implement this interface.
 * <p>A serializer handles a class and its subclasses that have no serializer of their own. Serializers are registered with
 * {@link Ddn#registerSerializer(DdnSerializer)}, discovered by annotation ({@link DdnCustomSerializer},
 * {@link Ddn#discover(Iterable)}) or as services ({@link Ddn#discover(ClassLoader)}).</p>
 * @param <T> Type.
 */
public interface DdnSerializer<T>
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a serializer from functions.
	 * @param <T> Type.
	 * @param type Type.
	 * @param serialize Serialization function.
	 * @param deserialize Deserialization function; receives the element, the existing object or {@code null}, and the
	 *                    context.
	 * @return Returns the serializer.
	 */
	static <T> DdnSerializer<T> of(Class<T> type, SerializeFunction<T> serialize, DeserializeFunction<T> deserialize)
	{
		Objects.requireNonNull(type, "type");
		Objects.requireNonNull(serialize, "serialize");
		Objects.requireNonNull(deserialize, "deserialize");

		return new DdnSerializer<T>()
		{
			@Override
			public Class<T> getType()
			{
				return type;
			}

			@Override
			public void serialize(T value, DdnElement elm, DdnSerializationContext context)
			{
				serialize.serialize(value, elm, context);
			}

			@Override
			public T deserialize(DdnElement elm, T existing, DdnSerializationContext context)
			{
				return deserialize.deserialize(elm, existing, context);
			}
		};
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the type this serializer handles.
	 * @return Returns the type; the serializer is also used for subclasses that have no serializer of their own.
	 */
	Class<T> getType();


	/**
	 * Serializes an object.
	 * @param value Object.
	 * @param elm Element; the element is a section, which may contain a {@code $type} element.
	 * @param context Serialization context.
	 */
	void serialize(T value, DdnElement elm, DdnSerializationContext context);


	/**
	 * Deserializes an object.
	 * @param elm Element.
	 * @param existing Existing object that may be filled, or {@code null}.
	 * @param context Serialization context.
	 * @return Returns the object.
	 */
	T deserialize(DdnElement elm, T existing, DdnSerializationContext context);



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [interface] SerializeFunction                                                                                    //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * This interface represents a serialization function.
	 * @param <T> Type.
	 */
	@FunctionalInterface
	interface SerializeFunction<T>
	{
		/**
		 * Serializes an object.
		 * @param value Object.
		 * @param elm Element.
		 * @param context Serialization context.
		 */
		void serialize(T value, DdnElement elm, DdnSerializationContext context);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [interface] DeserializeFunction                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * This interface represents a deserialization function.
	 * @param <T> Type.
	 */
	@FunctionalInterface
	interface DeserializeFunction<T>
	{
		/**
		 * Deserializes an object.
		 * @param elm Element.
		 * @param existing Existing object, or {@code null}.
		 * @param context Serialization context.
		 * @return Returns the object.
		 */
		T deserialize(DdnElement elm, T existing, DdnSerializationContext context);
	}
}
