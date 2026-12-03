package org.robbiblubber.spellbook.ddn;

import java.lang.annotation.Annotation;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;



/**
 * This class implements ddn serialization.
 */
final class _DdnSerializer
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Element name for type names.
	 */
	private static final String _TYPE = "$type";

	/**
	 * Hint for members that cannot be accessed.
	 */
	private static final String _ACCESS_HINT = "Member is not accessible; open the package to module org.robbiblubber.spellbook.";

	/**
	 * Default implementations of abstract collection and map types, in the order they are tried.
	 */
	private static final List<Class<?>> _DEFAULT_IMPLEMENTATIONS = List.of(ArrayList.class, LinkedHashSet.class, TreeSet.class,
																		   ArrayDeque.class, LinkedHashMap.class, TreeMap.class);



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static fields                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Type information cache.
	 */
	private static final Map<Class<?>, _TypeInfo> _types = new ConcurrentHashMap<>();



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Prevents instances of this class.
	 */
	private _DdnSerializer()
	{}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Returns if a type is written as a ddn value (a scalar or an array or collection of scalars).
	 * @param t Type.
	 * @return Returns {@code true} if the type is a value type in ddn terms, otherwise {@code false}.
	 */
	static boolean _isValue(Type t)
	{
		if(_DdnValue._isScalar(t)) { return true; }

		Type et = _DdnValue._getElementType(t);
		return ((et != null) && _DdnValue._isScalar(et));
	}


	/**
	 * Serializes a value.
	 * @param context Serialization context.
	 * @param value Value.
	 * @param declared Declared type.
	 * @param elm Element.
	 * @throws DdnSerializeException Thrown when the value cannot be serialized.
	 */
	@SuppressWarnings("unchecked")
	static void _serialize(DdnSerializationContext context, Object value, Type declared, DdnElement elm)
	{
		if(value == null) { elm.setNull(); return; }
		if(value instanceof DdnElement d) { elm.set(d); return; }

		Class<?> t = value.getClass();
		DdnSerializer<?> custom = _getSerializer(t);

		if((custom == null) && _DdnValue._isValueInstance(value))
		{
			elm.set(value);
			return;
		}

		if(!context._stack.add(value)) { throw _error(elm, "Circular reference to an object of type " + t.getName() + ".", null); }

		try
		{
			elm._makeSection();
			if(_writeTypeName(context, t, declared)) { elm.element(_TYPE).set(t.getName()); }

			if(custom != null)
			{
				try
				{
					((DdnSerializer<Object>) custom).serialize(value, elm, context);
				}
				catch(DdnSerializeException ex) { throw ex; }
				catch(RuntimeException ex) { throw _error(elm, "Custom serializer for " + t.getName() + " failed.", ex); }
			}
			else if(value instanceof Map<?, ?> map)
			{
				_serializeMap(context, map, _getMapTypes(_assignable(declared, t))[1], elm);
			}
			else if(t.isArray() || (value instanceof Iterable<?>))
			{
				Type et = _getItemType(t, declared);
				int n = 0;
				for(Object i: _items(value)) { _serialize(context, i, et, elm.element(Integer.toString(n++))); }
			}
			else { _serializeMembers(context, value, elm); }
		}
		finally { context._stack.remove(value); }
	}


	/**
	 * Serializes the members of an object.
	 * @param context Serialization context.
	 * @param value Object.
	 * @param elm Element.
	 * @throws DdnSerializeException Thrown when the object cannot be serialized.
	 */
	static void _serializeMembers(DdnSerializationContext context, Object value, DdnElement elm)
	{
		for(_Member i: _getTypeInfo(value.getClass())._members)
		{
			if(i._getter == null) { continue; }

			Object v;
			try
			{
				v = i._getter.apply(value);
			}
			catch(RuntimeException ex) { throw _error(elm, "Cannot read member " + i._memberName + ".", _unwrap(ex)); }

			_serialize(context, v, i._type, elm.element(i._name));
		}
	}


	/**
	 * Deserializes a value.
	 * @param context Serialization context.
	 * @param t Declared type.
	 * @param elm Element.
	 * @param existing Existing value that is returned if the element does not exist or that may be filled.
	 * @return Returns the value; the existing value or the default value of the type if the element does not exist.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	@SuppressWarnings("unchecked")
	static Object _deserialize(DdnSerializationContext context, Type t, DdnElement elm, Object existing)
	{
		t = _resolve(t);
		if(!elm.exists()) { return ((existing == null) ? _default(_DdnValue._raw(t)) : existing); }

		Class<?> raw = _DdnValue._raw(t);
		if(elm.isNull()) { return _default(raw); }
		if(raw == DdnElement.class) { return elm.clone(); }

		if(elm.isRoot() && elm.isSection() && _isValue(t) && elm.element(_DdnSerializer._VALUE).exists())
		{
			elm = elm.element(_DdnSerializer._VALUE);
		}

		Type declared = t;
		if(elm.isSection() && (context.getOptions().getTypeNames() != DdnTypeNameHandling.NONE))
		{
			String name = elm.element(_TYPE).getValue();
			if((name != null) && (!name.isBlank()))
			{
				Class<?> rt = _resolveType(context, name.trim());
				if(rt == null) { throw _error(elm, "Type " + name.trim() + " not found.", null); }
				if(!raw.isAssignableFrom(rt)) { throw _error(elm, "Type " + rt.getName() + " is not assignable to " + raw.getName() + ".", null); }

				if((existing != null) && (existing.getClass() != rt)) { existing = null; }
				if(rt != raw) { t = rt; raw = rt; }
			}
		}

		DdnSerializer<?> custom = _getSerializer(raw);
		if(custom != null)
		{
			try
			{
				return ((DdnSerializer<Object>) custom).deserialize(elm, (raw.isInstance(existing) ? existing : null), context);
			}
			catch(DdnSerializeException ex) { throw ex; }
			catch(RuntimeException ex) { throw _error(elm, "Custom serializer for " + raw.getName() + " failed.", ex); }
		}

		if(_DdnValue._isScalar(t))
		{
			Object rval = (elm.isSection() ? null : elm.get(t));
			if(rval == null) { rval = existing; }
			return ((rval == null) ? _default(raw) : rval);
		}

		if(raw == Object.class) { return (elm.isSection() ? elm.clone() : elm.getValue()); }

		if(Map.class.isAssignableFrom(raw))
		{
			if(!elm.isSection()) { return existing; }

			Type[] types = _getMapTypes(t);
			if((types[0] == Object.class) && (types[1] == Object.class)) { types = _getMapTypes(declared); }

			return _deserializeMap(context, raw, types[0], types[1], elm, existing);
		}

		Type et = _DdnValue._getElementType(t);
		if(et != null)
		{
			if(et == Object.class)
			{
				Type de = _DdnValue._getElementType(declared);
				if(de != null) { et = de; }
			}
			return _deserializeCollection(context, t, raw, _resolve(et), elm, existing);
		}

		if(!elm.isSection()) { return existing; }

		return _deserializeMembers(context, existing, _getTypeInfo(raw), elm);
	}


	/**
	 * Deserializes the members of an object.
	 * @param context Serialization context.
	 * @param value Object.
	 * @param elm Element.
	 * @return Returns the object; for records a new instance.
	 * @throws DdnSerializeException Thrown when the element cannot be deserialized.
	 */
	static Object _deserializeMembers(DdnSerializationContext context, Object value, DdnElement elm)
	{
		return _deserializeMembers(context, value, _getTypeInfo(value.getClass()), elm);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the custom serializer for a class.
	 * @param t Class.
	 * @return Returns the serializer, or {@code null} if there is none.
	 */
	private static DdnSerializer<?> _getSerializer(Class<?> t)
	{
		if(_serializers.isEmpty()) { return null; }

		for(Class<?> i = t; i != null; i = i.getSuperclass())
		{
			DdnSerializer<?> rval = _serializers.get(i);
			if(rval != null) { return rval; }
		}

		List<Class<?>> pending = new ArrayList<>();
		for(Class<?> i = t; i != null; i = i.getSuperclass()) { pending.addAll(Arrays.asList(i.getInterfaces())); }

		for(int i = 0; i < pending.size(); i++)
		{
			DdnSerializer<?> rval = _serializers.get(pending.get(i));
			if(rval != null) { return rval; }

			pending.addAll(Arrays.asList(pending.get(i).getInterfaces()));
		}

		return null;
	}


	/**
	 * Gets the type information for a class.
	 * @param t Class.
	 * @return Returns the type information.
	 */
	private static _TypeInfo _getTypeInfo(Class<?> t)
	{
		_TypeInfo rval = _types.get(t);
		if(rval == null)
		{
			rval = new _TypeInfo(t);
			_types.putIfAbsent(t, rval);
		}
		return rval;
	}


	/**
	 * Creates a serialization exception.
	 * @param elm Element.
	 * @param message Message.
	 * @param cause Cause, or {@code null}.
	 * @return Returns the exception.
	 */
	private static DdnSerializeException _error(DdnElement elm, String message, Throwable cause)
	{
		return new DdnSerializeException(message + " (" + elm.getPath() + ")", cause);
	}


	/**
	 * Gets the exception that caused a reflective call to fail.
	 * @param ex Exception.
	 * @return Returns the cause of a wrapped invocation exception, otherwise the exception; access errors keep the hint.
	 */
	private static Throwable _unwrap(Throwable ex)
	{
		if((ex instanceof _InvocationError) && (!(ex.getCause() instanceof IllegalAccessException))) { ex = ex.getCause(); }
		if((ex instanceof InvocationTargetException) && (ex.getCause() != null)) { ex = ex.getCause(); }

		return ex;
	}


	/**
	 * Resolves wildcards and type variables to their upper bound.
	 * @param t Type.
	 * @return Returns the resolved type.
	 */
	private static Type _resolve(Type t)
	{
		while(true)
		{
			if(t instanceof WildcardType w)
			{
				t = w.getUpperBounds()[0];
			}
			else if(t instanceof TypeVariable<?> v)
			{
				t = v.getBounds()[0];
			}
			else { return t; }
		}
	}


	/**
	 * Gets the default value of a class.
	 * @param t Class.
	 * @return Returns the default value for primitive classes, otherwise {@code null}.
	 */
	private static Object _default(Class<?> t)
	{
		return (t.isPrimitive() ? Array.get(Array.newInstance(t, 1), 0) : null);
	}


	/**
	 * Returns the declared type if the class of a value is assignable to it.
	 * @param declared Declared type.
	 * @param t Class of the value.
	 * @return Returns the declared type, or the class if the declared type does not describe the value.
	 */
	private static Type _assignable(Type declared, Class<?> t)
	{
		return (_DdnValue._raw(declared).isAssignableFrom(t) ? declared : t);
	}


	/**
	 * Returns if a type name is written for a value.
	 * @param context Serialization context.
	 * @param t Class of the value.
	 * @param declared Declared type.
	 * @return Returns {@code true} if a type name is written, otherwise {@code false}. No type names are written for collections and
	 *         maps that cannot be created, for example unmodifiable collections.
	 */
	private static boolean _writeTypeName(DdnSerializationContext context, Class<?> t, Type declared)
	{
		if((Collection.class.isAssignableFrom(t) || Map.class.isAssignableFrom(t)) && (!_isCreatable(t))) { return false; }

		return switch(context.getOptions().getTypeNames())
		{
			case NONE -> false;
			case ALL -> true;
			case AUTO ->
			{
				Class<?> raw = _DdnValue._raw(declared);
				yield ((t != raw) && (t != _getDefaultImplementation(raw)));
			}
		};
	}


	/**
	 * Returns if a class is public, concrete and has a public parameterless constructor.
	 * @param t Class.
	 * @return Returns {@code true} if the class can be created, otherwise {@code false}.
	 */
	private static boolean _isCreatable(Class<?> t)
	{
		if((!Modifier.isPublic(t.getModifiers())) || Modifier.isAbstract(t.getModifiers()) || t.isInterface()) { return false; }

		try
		{
			t.getConstructor();
			return true;
		}
		catch(NoSuchMethodException ex) { return false; }
	}


	/**
	 * Gets the class that is created for an abstract collection or map type.
	 * @param t Class.
	 * @return Returns the default implementation, or {@code null} if there is none.
	 */
	private static Class<?> _getDefaultImplementation(Class<?> t)
	{
		if((!Collection.class.isAssignableFrom(t)) && (!Map.class.isAssignableFrom(t)) && (t != Iterable.class)) { return null; }
		if((!t.isInterface()) && (!Modifier.isAbstract(t.getModifiers()))) { return null; }

		for(Class<?> i: _DEFAULT_IMPLEMENTATIONS)
		{
			if(t.isAssignableFrom(i)) { return i; }
		}
		return null;
	}


	/**
	 * Resolves a type name.
	 * @param context Serialization context.
	 * @param name Type name.
	 * @return Returns the class, or {@code null} if the class has not been found.
	 */
	private static Class<?> _resolveType(DdnSerializationContext context, String name)
	{
		ClassLoader[] loaders = new ClassLoader[] { context.getOptions().getClassLoader(), Thread.currentThread().getContextClassLoader(),
													_DdnSerializer.class.getClassLoader() };
		for(ClassLoader i: loaders)
		{
			if(i == null) { continue; }

			try
			{
				return Class.forName(name, false, i);
			}
			catch(ClassNotFoundException | LinkageError ex) {}
		}

		return null;
	}


	/**
	 * Gets the key and value types of a map type.
	 * @param t Type.
	 * @return Returns the key and value types; {@code Object} if they cannot be determined.
	 */
	private static Type[] _getMapTypes(Type t)
	{
		Type[] rval = _findMapTypes(t);
		return ((rval == null) ? new Type[] { Object.class, Object.class } : rval);
	}


	/**
	 * Searches the key and value types of a map type.
	 * @param t Type.
	 * @return Returns the key and value types, or {@code null} if they have not been found.
	 */
	private static Type[] _findMapTypes(Type t)
	{
		Class<?> raw = _DdnValue._raw(t);
		if(!Map.class.isAssignableFrom(raw)) { return null; }

		if((t instanceof ParameterizedType p) && (p.getActualTypeArguments().length == 2))
		{
			Type[] args = p.getActualTypeArguments();
			if((args[0] instanceof TypeVariable<?>) || (args[1] instanceof TypeVariable<?>)) { return null; }
			return new Type[] { _resolve(args[0]), _resolve(args[1]) };
		}

		if((t instanceof Class<?>) && (raw != Map.class))
		{
			List<Type> supertypes = new ArrayList<>(Arrays.asList(raw.getGenericInterfaces()));
			if(raw.getGenericSuperclass() != null) { supertypes.add(0, raw.getGenericSuperclass()); }

			for(Type i: supertypes)
			{
				Type[] rval = _findMapTypes(i);
				if(rval != null) { return rval; }
			}
		}

		return null;
	}


	/**
	 * Gets the item type for the serialization of an array or iterable.
	 * @param t Class of the value.
	 * @param declared Declared type.
	 * @return Returns the item type.
	 */
	private static Type _getItemType(Class<?> t, Type declared)
	{
		if(t.isArray()) { return t.getComponentType(); }

		Type rval = (_DdnValue._raw(declared).isAssignableFrom(t) ? _DdnValue._getElementType(declared) : null);
		return ((rval == null) ? Object.class : _resolve(rval));
	}


	/**
	 * Gets the items of an array or iterable.
	 * @param value Array or iterable.
	 * @return Returns the items.
	 */
	private static List<Object> _items(Object value)
	{
		List<Object> rval = new ArrayList<>();

		if(value.getClass().isArray())
		{
			int n = Array.getLength(value);
			for(int i = 0; i < n; i++) { rval.add(Array.get(value, i)); }
		}
		else
		{
			for(Object i: (Iterable<?>) value) { rval.add(i); }
		}

		return rval;
	}


	/**
	 * Gets the child elements of a section that represent collection items, in index order.
	 * @param elm Element.
	 * @return Returns the item elements.
	 */
	private static List<DdnElement> _getItemElements(DdnElement elm)
	{
		List<DdnElement> rval = new ArrayList<>();
		for(DdnElement i: elm.getElements())
		{
			if(!i.getName().equals(_TYPE)) { rval.add(i); }
		}

		rval.sort((m, n) -> Long.compare(_index(m.getName()), _index(n.getName())));
		return rval;
	}


	/**
	 * Gets the index of an item element.
	 * @param name Element name.
	 * @return Returns the index; {@code Long.MAX_VALUE} for names that are not numbers.
	 */
	private static long _index(String name)
	{
		try
		{
			return Integer.parseInt(name.trim());
		}
		catch(NumberFormatException ex) { return Long.MAX_VALUE; }
	}


	/**
	 * Finds a child element, first with the exact name, then ignoring case.
	 * @param elm Element.
	 * @param name Name.
	 * @return Returns the child element, or {@code null} if it does not exist.
	 */
	private static DdnElement _findChild(DdnElement elm, String name)
	{
		DdnElement rval = elm.element(name);
		if(rval.exists()) { return rval; }

		for(DdnElement i: elm.getElements())
		{
			if(i.getName().equalsIgnoreCase(name)) { return i; }
		}
		return null;
	}


	/**
	 * Serializes a map.
	 * @param context Serialization context.
	 * @param map Map.
	 * @param valueType Declared value type.
	 * @param elm Element.
	 */
	private static void _serializeMap(DdnSerializationContext context, Map<?, ?> map, Type valueType, DdnElement elm)
	{
		for(Map.Entry<?, ?> i: map.entrySet())
		{
			Object key = i.getKey();
			if((key == null) || (!_DdnValue._isScalar(key.getClass()))) { throw _error(elm, "Map keys must be scalar values.", null); }

			_serialize(context, i.getValue(), valueType, elm.element(_DdnValue._format(key)));
		}
	}


	/**
	 * Deserializes a map.
	 * @param context Serialization context.
	 * @param t Map class.
	 * @param keyType Key type.
	 * @param valueType Value type.
	 * @param elm Element.
	 * @param existing Existing map that is filled, or {@code null}.
	 * @return Returns the map.
	 */
	@SuppressWarnings("unchecked")
	private static Object _deserializeMap(DdnSerializationContext context, Class<?> t, Type keyType, Type valueType, DdnElement elm, Object existing)
	{
		Map<Object, Object> rval = ((existing instanceof Map<?, ?>) ? (Map<Object, Object>) existing : null);

		if(rval != null)
		{
			try
			{
				rval.clear();
			}
			catch(UnsupportedOperationException ex) { rval = null; }
		}
		if(rval == null) { rval = (Map<Object, Object>) _createInstance(t, LinkedHashMap.class, TreeMap.class, elm, "map"); }

		Class<?> kt = _DdnValue._raw(keyType);
		for(DdnElement i: elm.getElements())
		{
			if(i.getName().equals(_TYPE)) { continue; }

			Object key = ((kt == Object.class) ? i.getName() : _DdnValue._parse(i.getName(), kt));
			if(key == null) { throw _error(i, "Invalid map key.", null); }

			rval.put(key, _deserialize(context, valueType, i, null));
		}

		return rval;
	}


	/**
	 * Creates an instance of a map or collection class.
	 * @param t Class.
	 * @param a Default implementation that is tried first for abstract classes.
	 * @param b Default implementation that is tried second for abstract classes.
	 * @param elm Element.
	 * @param kind Kind of object for error messages.
	 * @return Returns the instance.
	 */
	private static Object _createInstance(Class<?> t, Class<?> a, Class<?> b, DdnElement elm, String kind)
	{
		try
		{
			if(t.isInterface() || Modifier.isAbstract(t.getModifiers()))
			{
				if(t.isAssignableFrom(a)) { return a.getConstructor().newInstance(); }
				if(t.isAssignableFrom(b)) { return b.getConstructor().newInstance(); }
			}
			else
			{
				Constructor<?> c = t.getDeclaredConstructor();
				c.trySetAccessible();
				return c.newInstance();
			}
		}
		catch(ReflectiveOperationException | RuntimeException ex) { throw _error(elm, "Cannot create " + kind + " of type " + t.getName() + ".", _unwrap(ex)); }

		throw _error(elm, "Cannot create " + kind + " of type " + t.getName() + ".", null);
	}


	/**
	 * Deserializes a collection or array.
	 * @param context Serialization context.
	 * @param t Collection type.
	 * @param raw Collection class.
	 * @param elementType Element type.
	 * @param elm Element.
	 * @param existing Existing collection that is filled, or {@code null}.
	 * @return Returns the collection.
	 */
	@SuppressWarnings("unchecked")
	private static Object _deserializeCollection(DdnSerializationContext context, Type t, Class<?> raw, Type elementType, DdnElement elm,
												 Object existing)
	{
		List<Object> items = new ArrayList<>();

		if(elm.isSection())
		{
			for(DdnElement i: _getItemElements(elm)) { items.add(_deserialize(context, elementType, i, null)); }
		}
		else if(_DdnValue._isScalar(elementType) || (_DdnValue._raw(elementType) == Object.class))
		{
			items = elm._getItems(_DdnValue._isScalar(elementType) ? elementType : Object.class);
		}
		else
		{
			String v = elm.getValue();
			if((v != null) && (!v.isBlank())) { return existing; }
		}

		if((existing instanceof Collection<?>) && (!raw.isArray()))
		{
			Collection<Object> col = (Collection<Object>) existing;
			try
			{
				col.clear();
				col.addAll(items);
				return col;
			}
			catch(RuntimeException ex) {}
		}

		Object rval = _DdnValue._createCollection(t, elementType, items);
		if(rval == null) { throw _error(elm, "Cannot create collection of type " + t.getTypeName() + ".", null); }

		return rval;
	}


	/**
	 * Creates an object for deserialization.
	 * @param context Serialization context.
	 * @param info Type information.
	 * @param elm Element.
	 * @param existing Existing object whose values are used for records, or {@code null}.
	 * @param bound Receives the names of the members that have been passed to the constructor.
	 * @return Returns the object.
	 */
	private static Object _createInstance(DdnSerializationContext context, _TypeInfo info, DdnElement elm, Object existing, Set<String> bound)
	{
		Class<?> t = info._type;

		if(t.isInterface() || Modifier.isAbstract(t.getModifiers()))
		{
			throw _error(elm, "Cannot create an instance of the abstract type " + t.getName() + "; consider type names.", null);
		}

		try
		{
			if(info._defaultConstructor != null) { return info._defaultConstructor.newInstance(); }
			if(info._constructor == null) { throw _error(elm, "Type " + t.getName() + " has no suitable constructor.", null); }

			Class<?>[] pars = info._constructor.getParameterTypes();
			Type[] types = info._constructor.getGenericParameterTypes();
			if(types.length != pars.length) { types = pars; }

			Object[] args = new Object[pars.length];
			for(int i = 0; i < pars.length; i++)
			{
				_Member m = info._constructorMembers[i];
				DdnElement child = ((m == null) ? null : _findChild(elm, m._name));

				if(child != null)
				{
					args[i] = _deserialize(context, types[i], child, null);
				}
				else if((existing != null) && (info._components != null))
				{
					args[i] = _invoke(info._components[i].getAccessor(), existing);
				}

				if(args[i] == null) { args[i] = _default(pars[i]); }
				if(m != null) { bound.add(m._name); }
			}

			return info._constructor.newInstance(args);
		}
		catch(DdnSerializeException ex) { throw ex; }
		catch(ReflectiveOperationException | RuntimeException ex)
		{
			throw _error(elm, "Cannot create an instance of " + t.getName() + ".", _unwrap(ex));
		}
	}


	/**
	 * Deserializes the members of an object.
	 * @param context Serialization context.
	 * @param value Object, or {@code null} to create a new object.
	 * @param info Type information.
	 * @param elm Element.
	 * @return Returns the object.
	 */
	private static Object _deserializeMembers(DdnSerializationContext context, Object value, _TypeInfo info, DdnElement elm)
	{
		Set<String> bound = new HashSet<>();
		Object rval = value;

		if((rval == null) || (info._components != null)) { rval = _createInstance(context, info, elm, value, bound); }

		for(_Member i: info._members)
		{
			if((i._setter == null) && ((i._reader == null) || i._isScalar)) { continue; }
			if(bound.contains(i._name)) { continue; }

			DdnElement child = _findChild(elm, i._name);
			if(child == null) { continue; }

			try
			{
				Object cur = (((i._reader == null) || ((i._setter != null) && i._isCollection)) ? null : i._reader.apply(rval));
				Object v = _deserialize(context, i._type, child, cur);

				if(i._setter != null) { i._setter.accept(rval, v); }
			}
			catch(DdnSerializeException ex) { throw ex; }
			catch(RuntimeException ex) { throw _error(child, "Cannot set member " + i._memberName + ".", _unwrap(ex)); }
		}

		return rval;
	}


	/**
	 * Makes a member accessible if possible.
	 * @param <T> Type.
	 * @param m Member.
	 * @return Returns the member.
	 */
	private static <T extends AccessibleObject> T _accessible(T m)
	{
		try
		{
			m.trySetAccessible();
		}
		catch(SecurityException ex) {}

		return m;
	}


	/**
	 * Invokes a method.
	 * @param m Method.
	 * @param target Target object.
	 * @param args Arguments.
	 * @return Returns the result.
	 * @throws _InvocationError Thrown when the method cannot be invoked or throws an exception.
	 */
	private static Object _invoke(Method m, Object target, Object... args)
	{
		try
		{
			return m.invoke(target, args);
		}
		catch(IllegalAccessException ex) { throw new _InvocationError(_ACCESS_HINT, ex); }
		catch(InvocationTargetException ex) { throw new _InvocationError(ex.getCause().getMessage(), ex.getCause()); }
	}


	/**
	 * Gets a field value.
	 * @param f Field.
	 * @param target Target object.
	 * @return Returns the value.
	 * @throws _InvocationError Thrown when the field cannot be accessed.
	 */
	private static Object _get(Field f, Object target)
	{
		try
		{
			return f.get(target);
		}
		catch(IllegalAccessException ex) { throw new _InvocationError(_ACCESS_HINT, ex); }
	}


	/**
	 * Sets a field value.
	 * @param f Field.
	 * @param target Target object.
	 * @param value Value.
	 * @throws _InvocationError Thrown when the field cannot be accessed.
	 */
	private static void _set(Field f, Object target, Object value)
	{
		try
		{
			f.set(target, value);
		}
		catch(IllegalAccessException ex) { throw new _InvocationError(_ACCESS_HINT, ex); }
	}


	/**
	 * Gets an annotation of a group of overriding methods.
	 * @param <A> Annotation type.
	 * @param methods Methods, from the base class to the most derived class.
	 * @param a Annotation class.
	 * @return Returns the annotation of the most derived method that has one, or {@code null}.
	 */
	private static <A extends Annotation> A _annotation(List<Method> methods, Class<A> a)
	{
		if(methods == null) { return null; }

		for(int i = methods.size() - 1; i >= 0; i--)
		{
			A rval = methods.get(i).getAnnotation(a);
			if(rval != null) { return rval; }
		}
		return null;
	}


	/**
	 * Gets the property name for an accessor name.
	 * @param s Name without prefix.
	 * @return Returns the decapitalized name; names that start with two capitals are kept.
	 */
	private static String _decapitalize(String s)
	{
		if((s.length() > 1) && Character.isUpperCase(s.charAt(0)) && Character.isUpperCase(s.charAt(1))) { return s; }
		return (Character.toLowerCase(s.charAt(0)) + s.substring(1));
	}


	/**
	 * Gets the element name for a field name.
	 * @param s Field name.
	 * @return Returns the name without leading underscores.
	 */
	private static String _fieldName(String s)
	{
		int i = 0;
		while((i < s.length() - 1) && (s.charAt(i) == '_')) { i++; }

		return s.substring(i);
	}


	/**
	 * Returns if a type is a collection, an array or a map.
	 * @param t Type.
	 * @return Returns {@code true} if the type is a collection, an array or a map, otherwise {@code false}.
	 */
	private static boolean _isCollection(Type t)
	{
		return (Map.class.isAssignableFrom(_DdnValue._raw(t)) || (_DdnValue._getElementType(t) != null));
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Element name for values serialized into a root element.
	 */
	static final String _VALUE = "value";

	/**
	 * Custom serializers.
	 */
	static final Map<Class<?>, DdnSerializer<?>> _serializers = new ConcurrentHashMap<>();



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] _InvocationError                                                                                         //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * This class wraps exceptions of reflective calls.
	 */
	private static final class _InvocationError extends RuntimeException
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private constants                                                                                            //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Serial version.
		 */
		private static final long serialVersionUID = 1L;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// constructors                                                                                                 //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Creates a new instance of this class.
		 * @param message Message.
		 * @param cause Cause.
		 */
		_InvocationError(String message, Throwable cause)
		{
			super(message, cause);
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] _Member                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * This class describes a serialized member.
	 */
	private static final class _Member
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// constructors                                                                                                 //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Creates a new instance of this class.
		 * @param name Element name.
		 * @param type Member type.
		 * @param memberName Member name.
		 */
		_Member(String name, Type type, String memberName)
		{
			_name = name;
			_type = type;
			_memberName = memberName;
			_isCollection = _DdnSerializer._isCollection(type);
			_isScalar = _DdnValue._isScalar(type);
		}



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// package fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Element name.
		 */
		final String _name;

		/**
		 * Member type.
		 */
		final Type _type;

		/**
		 * Member name.
		 */
		final String _memberName;

		/**
		 * Determines if the member type is a collection, an array or a map.
		 */
		final boolean _isCollection;

		/**
		 * Determines if the member type is scalar.
		 */
		final boolean _isScalar;

		/**
		 * Function that reads the member for serialization, or {@code null}.
		 */
		Function<Object, Object> _getter;

		/**
		 * Function that writes the member on deserialization, or {@code null}.
		 */
		BiConsumer<Object, Object> _setter;

		/**
		 * Function that reads the member to fill it on deserialization, or {@code null}.
		 */
		Function<Object, Object> _reader;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] _Property                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * This class collects the accessor methods of a property.
	 */
	private static final class _Property
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// constructors                                                                                                 //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Creates a new instance of this class.
		 */
		_Property()
		{}



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// package fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Getter methods, from the base class to the most derived class.
		 */
		List<Method> _getter;

		/**
		 * Setter method groups.
		 */
		final List<List<Method>> _setters = new ArrayList<>();
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] _TypeInfo                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * This class describes the serialization of a class.
	 */
	private static final class _TypeInfo
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// constructors                                                                                                 //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Creates a new instance of this class.
		 * @param t Class.
		 * @throws DdnSerializeException Thrown when the class defines invalid members.
		 */
		_TypeInfo(Class<?> t)
		{
			_type = t;

			DdnSerializable attr = t.getAnnotation(DdnSerializable.class);
			boolean properties = ((attr == null) || attr.properties());
			boolean fields = ((attr != null) && attr.fields());
			boolean nonPublic = ((attr != null) && attr.nonPublic());

			List<Class<?>> hierarchy = new ArrayList<>();
			for(Class<?> i = t; (i != null) && (i != Object.class) && (i != Record.class); i = i.getSuperclass()) { hierarchy.add(0, i); }

			Map<String, _Member> members = new LinkedHashMap<>();
			Set<String> ignored = new HashSet<>();

			if(t.isRecord())
			{
				_addComponents(members, t);
			}
			else
			{
				for(Class<?> i: hierarchy)
				{
					for(Field k: i.getDeclaredFields())
					{
						if(k.isAnnotationPresent(DdnIgnore.class)) { ignored.add(k.getName()); }
					}
				}
			}

			_addMethods(members, hierarchy, ignored, (properties && (!t.isRecord())), nonPublic);
			if(!t.isRecord()) { _addFields(members, hierarchy, fields, nonPublic); }

			_members = List.copyOf(members.values());
			_findConstructor(t);
		}



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private static methods                                                                                       //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Adds a member.
		 * @param members Members.
		 * @param name Element name.
		 * @param type Member type.
		 * @param memberName Member name.
		 * @param getter Getter for serialization.
		 * @param setter Setter for deserialization.
		 * @param reader Reader for filling on deserialization.
		 * @param declaring Declaring class for error messages.
		 * @return Returns the member, or {@code null} if no accessor has been passed.
		 * @throws DdnSerializeException Thrown when the element name is already used.
		 */
		private static _Member _add(Map<String, _Member> members, String name, Type type, String memberName, Function<Object, Object> getter,
									BiConsumer<Object, Object> setter, Function<Object, Object> reader, Class<?> declaring)
		{
			if((getter == null) && (setter == null) && (reader == null)) { return null; }

			_Member m = members.get(name);
			if(m != null)
			{
				if((!m._type.equals(type)) || ((getter != null) && (m._getter != null)) || ((setter != null) && (m._setter != null)))
				{
					throw new DdnSerializeException("Duplicate element name " + name + " in type " + declaring.getName() + ".");
				}
			}
			else { members.put(name, (m = new _Member(name, type, memberName))); }

			if(m._getter == null) { m._getter = getter; }
			if(m._setter == null) { m._setter = setter; }
			if(m._reader == null) { m._reader = reader; }

			return m;
		}


		/**
		 * Adds a member with a direction.
		 * @param members Members.
		 * @param name Element name.
		 * @param type Member type.
		 * @param memberName Member name.
		 * @param dir Direction.
		 * @param getter Getter.
		 * @param setter Setter.
		 * @param declaring Declaring class for error messages.
		 * @return Returns the member, or {@code null} if no accessor applies.
		 */
		private static _Member _add(Map<String, _Member> members, String name, Type type, String memberName, DdnSerializationDirection dir,
									Function<Object, Object> getter, BiConsumer<Object, Object> setter, Class<?> declaring)
		{
			return _add(members, name, type, memberName, (dir._isOutbound() ? getter : null), (dir._isInbound() ? setter : null),
						(dir._isInbound() ? getter : null), declaring);
		}


		/**
		 * Gets the element name of a member.
		 * @param s Serialization annotation, or {@code null}.
		 * @param name Default name.
		 * @return Returns the element name.
		 */
		private static String _name(DdnSerialize s, String name)
		{
			return (((s == null) || s.value().isEmpty()) ? name : s.value());
		}


		/**
		 * Gets the direction of a member.
		 * @param s Serialization annotation, or {@code null}.
		 * @return Returns the direction.
		 */
		private static DdnSerializationDirection _direction(DdnSerialize s)
		{
			return ((s == null) ? DdnSerializationDirection.BIDIRECTIONAL : s.direction());
		}


		/**
		 * Creates a getter function for a method.
		 * @param m Method.
		 * @return Returns the function.
		 */
		private static Function<Object, Object> _getter(Method m)
		{
			Method g = _accessible(m);
			return (n -> _invoke(g, n));
		}


		/**
		 * Creates a setter function for a method.
		 * @param m Method.
		 * @return Returns the function.
		 */
		private static BiConsumer<Object, Object> _setter(Method m)
		{
			Method s = _accessible(m);
			return ((n, v) -> _invoke(s, n, v));
		}


		/**
		 * Adds the components of a record.
		 * @param members Members.
		 * @param t Record class.
		 */
		private static void _addComponents(Map<String, _Member> members, Class<?> t)
		{
			for(RecordComponent i: t.getRecordComponents())
			{
				if(i.isAnnotationPresent(DdnIgnore.class)) { continue; }

				DdnSerialize s = i.getAnnotation(DdnSerialize.class);
				Function<Object, Object> getter = _getter(i.getAccessor());
				DdnSerializationDirection dir = _direction(s);

				_Member m = _add(members, _name(s, i.getName()), i.getGenericType(), i.getName(), (dir._isOutbound() ? getter : null),
								 null, (dir._isInbound() ? getter : null), t);
				if((m != null) && (!dir._isInbound())) { m._reader = null; }
			}
		}


		/**
		 * Adds the properties and annotated methods of a class.
		 * @param members Members.
		 * @param hierarchy Class hierarchy, from the base class to the class.
		 * @param ignored Names of ignored fields.
		 * @param properties Determines if properties are included without annotation.
		 * @param nonPublic Determines if non-public getters are included without annotation.
		 * @throws DdnSerializeException Thrown when an annotated method has an invalid signature.
		 */
		private static void _addMethods(Map<String, _Member> members, List<Class<?>> hierarchy, Set<String> ignored, boolean properties,
										boolean nonPublic)
		{
			Class<?> t = hierarchy.getLast();
			Set<String> components = new HashSet<>();
			if(t.isRecord())
			{
				for(RecordComponent i: t.getRecordComponents()) { components.add(i.getName()); }
			}

			Map<String, List<Method>> methods = new LinkedHashMap<>();
			for(Class<?> i: hierarchy)
			{
				for(Method k: i.getDeclaredMethods())
				{
					if(Modifier.isStatic(k.getModifiers()) || k.isSynthetic() || k.isBridge()) { continue; }
					if((k.getParameterCount() == 0) && components.contains(k.getName())) { continue; }

					methods.computeIfAbsent(k.getName() + Arrays.toString(k.getParameterTypes()), m -> new ArrayList<>()).add(k);
				}
			}

			Map<String, _Property> props = new LinkedHashMap<>();
			for(List<Method> i: methods.values())
			{
				Method m = i.getLast();
				String name = m.getName();
				DdnSerialize s = _annotation(i, DdnSerialize.class);
				String prop = null;

				if((m.getParameterCount() == 0) && (m.getReturnType() != void.class))
				{
					if(name.startsWith("get") && (name.length() > 3))
					{
						prop = _decapitalize(name.substring(3));
					}
					else if(name.startsWith("is") && (name.length() > 2) && ((m.getReturnType() == boolean.class) || (m.getReturnType() == Boolean.class)))
					{
						prop = _decapitalize(name.substring(2));
					}

					if((prop == null) && (s != null)) { prop = name; }
					if(prop == null) { continue; }

					_Property p = props.computeIfAbsent(prop, n -> new _Property());
					if((p._getter == null) || name.startsWith("get")) { p._getter = i; }
				}
				else if(m.getParameterCount() == 1)
				{
					if(name.startsWith("set") && (name.length() > 3)) { prop = _decapitalize(name.substring(3)); }

					if((prop == null) && (s != null)) { prop = name; }
					if(prop == null) { continue; }

					props.computeIfAbsent(prop, n -> new _Property())._setters.add(i);
				}
				else if(s != null)
				{
					throw new DdnSerializeException("Method " + name + " of type " + t.getName() + " cannot be serialized: it must either " +
													"return a value without parameters or take one parameter.");
				}
			}

			for(Map.Entry<String, _Property> i: props.entrySet())
			{
				_addProperty(members, t, i.getKey(), i.getValue(), ignored, properties, nonPublic);
			}
		}


		/**
		 * Adds a property.
		 * @param members Members.
		 * @param t Class.
		 * @param name Property name.
		 * @param p Property methods.
		 * @param ignored Names of ignored fields.
		 * @param properties Determines if properties are included without annotation.
		 * @param nonPublic Determines if non-public getters are included without annotation.
		 */
		private static void _addProperty(Map<String, _Member> members, Class<?> t, String name, _Property p, Set<String> ignored,
										 boolean properties, boolean nonPublic)
		{
			if(ignored.contains(name) || ignored.contains("_" + name)) { return; }

			Method g = ((p._getter == null) ? null : p._getter.getLast());
			List<Method> setter = null;
			for(List<Method> i: p._setters)
			{
				if((g == null) || (i.getLast().getParameterTypes()[0] == g.getReturnType())) { setter = i; break; }
			}
			if((g == null) && (setter == null)) { return; }

			if((_annotation(p._getter, DdnIgnore.class) != null) || (_annotation(setter, DdnIgnore.class) != null)) { return; }

			DdnSerialize s = _annotation(p._getter, DdnSerialize.class);
			if(s == null) { s = _annotation(setter, DdnSerialize.class); }

			Method set = ((setter == null) ? null : setter.getLast());
			Type type = ((g != null) ? g.getGenericReturnType() : set.getGenericParameterTypes()[0]);

			if(s == null)
			{
				if((!properties) || (g == null)) { return; }
				if((!Modifier.isPublic(g.getModifiers())) && (!nonPublic)) { return; }
				if((set == null) && (!_isCollection(type))) { return; }
			}

			_add(members, _name(s, name), type, name, _direction(s), ((g == null) ? null : _getter(g)), ((set == null) ? null : _setter(set)), t);
		}


		/**
		 * Adds the fields of a class.
		 * @param members Members.
		 * @param hierarchy Class hierarchy, from the base class to the class.
		 * @param fields Determines if fields are included without annotation.
		 * @param nonPublic Determines if non-public fields are included without annotation.
		 */
		private static void _addFields(Map<String, _Member> members, List<Class<?>> hierarchy, boolean fields, boolean nonPublic)
		{
			for(Class<?> i: hierarchy)
			{
				for(Field k: i.getDeclaredFields())
				{
					int mod = k.getModifiers();
					if(Modifier.isStatic(mod) || Modifier.isTransient(mod) || k.isSynthetic()) { continue; }
					if(k.isAnnotationPresent(DdnIgnore.class)) { continue; }

					DdnSerialize s = k.getAnnotation(DdnSerialize.class);
					String name = _name(s, _fieldName(k.getName()));

					if(s == null)
					{
						if(!fields) { continue; }
						if((!Modifier.isPublic(mod)) && (!nonPublic)) { continue; }
						if(members.containsKey(name)) { continue; }
					}

					Field f = _accessible(k);
					_add(members, name, f.getGenericType(), f.getName(), _direction(s), (n -> _get(f, n)), ((n, v) -> _set(f, n, v)),
						 hierarchy.getLast());
				}
			}
		}



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private methods                                                                                              //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Finds the constructor for deserialization.
		 * @param t Class.
		 */
		private void _findConstructor(Class<?> t)
		{
			if(t.isRecord())
			{
				RecordComponent[] comps = t.getRecordComponents();
				Class<?>[] types = new Class<?>[comps.length];
				_constructorMembers = new _Member[comps.length];

				for(int i = 0; i < comps.length; i++)
				{
					types[i] = comps[i].getType();
					for(_Member k: _members)
					{
						if(k._memberName.equals(comps[i].getName())) { _constructorMembers[i] = k; }
					}
				}

				try
				{
					_constructor = _accessible(t.getDeclaredConstructor(types));
					_components = comps;
				}
				catch(NoSuchMethodException ex) {}
				return;
			}

			try
			{
				_defaultConstructor = _accessible(t.getDeclaredConstructor());
				return;
			}
			catch(NoSuchMethodException ex) {}

			if(t.isMemberClass() && (!Modifier.isStatic(t.getModifiers()))) { return; }

			List<Constructor<?>> ctors = new ArrayList<>(Arrays.asList(t.getDeclaredConstructors()));
			ctors.sort((m, n) -> Integer.compare(n.getParameterCount(), m.getParameterCount()));

			for(Constructor<?> i: ctors)
			{
				List<_Member> bound = new ArrayList<>();
				for(java.lang.reflect.Parameter k: i.getParameters())
				{
					_Member m = null;
					for(_Member n: _members)
					{
						if(n._memberName.equalsIgnoreCase(k.getName()) || n._name.equalsIgnoreCase(k.getName())) { m = n; break; }
					}

					if(m == null) { break; }

					Class<?> mt = _DdnValue._raw(m._type);
					if((!k.getType().isAssignableFrom(mt)) && (!mt.isAssignableFrom(k.getType()))) { break; }
					bound.add(m);
				}

				if(bound.size() == i.getParameterCount())
				{
					_constructor = _accessible(i);
					_constructorMembers = bound.toArray(new _Member[0]);
					return;
				}
			}
		}



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// package fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Class.
		 */
		final Class<?> _type;

		/**
		 * Serialized members.
		 */
		final List<_Member> _members;

		/**
		 * Parameterless constructor, or {@code null}.
		 */
		Constructor<?> _defaultConstructor;

		/**
		 * Constructor whose parameters correspond to members, or {@code null}.
		 */
		Constructor<?> _constructor;

		/**
		 * Members that correspond to the constructor parameters; {@code null} items for ignored record components.
		 */
		_Member[] _constructorMembers;

		/**
		 * Record components, or {@code null} if the class is not a record.
		 */
		RecordComponent[] _components;
	}
}
