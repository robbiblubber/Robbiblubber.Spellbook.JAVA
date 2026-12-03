package org.robbiblubber.spellbook.ddn;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.robbiblubber.spellbook.util.CalendarOp;



/**
 * This class converts values to and from their ddn representation.
 * <p>Scalar values are strings, characters, Booleans, numbers ({@code byte} to {@code double}, {@link BigInteger},
 * {@link BigDecimal}), enums, {@link LocalDateTime}, {@link OffsetDateTime}, {@link ZonedDateTime}, {@link Instant},
 * {@link LocalDate}, {@link LocalTime}, {@link Duration}, {@link UUID}, {@link URI}, {@link Path} and all classes that can be
 * created from their string representation (a public static {@code valueOf(String)}, {@code parse(CharSequence)},
 * {@code parse(String)} or {@code fromString(String)} method, or a public constructor that takes a string). Arrays and
 * collections of scalar values are represented as ddn arrays.</p>
 * <p>The representations are the same as in the .NET Spellbook library.</p>
 */
final class _DdnValue
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Integer expression.
	 */
	private static final Pattern _INTEGER = Pattern.compile("^[+-]?[0-9]+$");

	/**
	 * Floating point expression.
	 */
	private static final Pattern _FLOAT = Pattern.compile("^[+-]?([0-9]+\\.?[0-9]*|\\.[0-9]+)([eE][+-]?[0-9]+)?$");

	/**
	 * Time of day expression.
	 */
	private static final Pattern _TIME = Pattern.compile("^([0-9]{1,2}):([0-9]{1,2})(?::([0-9]{1,2})(?:\\.([0-9]{1,9}))?)?$");

	/**
	 * Duration expression: {@code [-][d.]hh:mm[:ss[.fffffff]]}.
	 */
	private static final Pattern _DURATION = Pattern.compile("^(-)?(?:([0-9]+)[.:](?=[0-9]+:[0-9]+:))?([0-9]{1,2}):([0-9]{1,2})" +
															 "(?::([0-9]{1,2})(?:\\.([0-9]{1,9}))?)?$");

	/**
	 * Duration expression for days only.
	 */
	private static final Pattern _DAYS = Pattern.compile("^(-)?([0-9]+)$");

	/**
	 * UUID expression.
	 */
	private static final Pattern _UUID = Pattern.compile("^[0-9a-fA-F]{8}-?[0-9a-fA-F]{4}-?[0-9a-fA-F]{4}-?[0-9a-fA-F]{4}-?" +
														 "[0-9a-fA-F]{12}$");

	/**
	 * Nanoseconds per day.
	 */
	private static final long _NANOS_PER_DAY = 86_400_000_000_000L;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static fields                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Parser cache; an empty parser marks a type that is not scalar.
	 */
	private static final Map<Class<?>, Optional<Function<String, Object>>> _parsers = new ConcurrentHashMap<>();



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Prevents instances of this class.
	 */
	private _DdnValue()
	{}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Returns if a type is represented as a single ddn value.
	 * @param t Type.
	 * @return Returns {@code true} if the type is scalar, otherwise {@code false}.
	 */
	static boolean _isScalar(Type t)
	{
		if(t instanceof ParameterizedType) { return false; }
		return (_getParser(_raw(t)) != null);
	}


	/**
	 * Gets the item type of a type that is represented as a ddn array.
	 * @param t Type.
	 * @return Returns the item type, or {@code null} if the type is not an array or collection.
	 */
	static Type _getElementType(Type t)
	{
		if(t instanceof GenericArrayType a) { return a.getGenericComponentType(); }
		if(t instanceof WildcardType w) { return _getElementType(w.getUpperBounds()[0]); }

		Class<?> raw = _raw(t);
		if(raw.isArray()) { return raw.getComponentType(); }
		if((!Iterable.class.isAssignableFrom(raw)) || Map.class.isAssignableFrom(raw) || _isScalar(raw)) { return null; }

		if((t instanceof ParameterizedType p) && (p.getActualTypeArguments().length == 1)) { return p.getActualTypeArguments()[0]; }
		return Object.class;
	}


	/**
	 * Returns if a type is represented as a ddn value, i.e. a scalar or an array of scalars.
	 * @param t Type.
	 * @return Returns {@code true} if the type is a value type, otherwise {@code false}.
	 */
	static boolean _isValueType(Type t)
	{
		if(_isScalar(t)) { return true; }

		Type et = _getElementType(t);
		return ((et != null) && (_isScalar(et) || (_raw(et) == Object.class)));
	}


	/**
	 * Returns if an object is represented as a ddn value, i.e. a scalar or an array or collection of scalars.
	 * @param value Value.
	 * @return Returns {@code true} if the object is a value, otherwise {@code false}.
	 */
	static boolean _isValueInstance(Object value)
	{
		if((value == null) || _isScalar(value.getClass())) { return true; }
		if((!_isList(value)) || (value instanceof Map<?, ?>)) { return false; }

		for(Object i: _items(value))
		{
			if((i != null) && (!_isScalar(i.getClass()))) { return false; }
		}
		return true;
	}


	/**
	 * Formats a scalar value.
	 * @param value Value.
	 * @return Returns the plain text.
	 */
	static String _format(Object value)
	{
		return switch(value)
		{
			case String s -> s;
			case Boolean b -> (b ? "true" : "false");
			case Double d -> _formatFloat(d, false);
			case Float f -> _formatFloat(f, true);
			case BigDecimal d -> d.toPlainString();
			case Enum<?> e -> e.name();
			case LocalDateTime d -> CalendarOp.toTimestamp(d);
			case OffsetDateTime d -> CalendarOp.toTimestamp(d);
			case ZonedDateTime d -> CalendarOp.toTimestamp(d);
			case Instant d -> CalendarOp.toTimestamp(d);
			case LocalDate d -> String.format(java.util.Locale.ROOT, "%04d-%02d-%02d", d.getYear(), d.getMonthValue(), d.getDayOfMonth());
			case LocalTime t -> _formatTime(t);
			case Duration d -> _formatDuration(d);
			default -> String.valueOf(value);
		};
	}


	/**
	 * Parses a scalar value.
	 * @param s Plain text.
	 * @param t Type.
	 * @return Returns the value, or {@code null} if the text cannot be converted or the type is not scalar.
	 */
	static Object _parse(String s, Class<?> t)
	{
		Function<String, Object> p = _getParser(t);
		return ((p == null) ? null : p.apply(s));
	}


	/**
	 * Converts a value to masked ddn text.
	 * <p>Arrays and collections are converted to ddn arrays, {@code null} to the NULL mask.</p>
	 * @param value Value.
	 * @return Returns the masked text.
	 */
	static String _toText(Object value)
	{
		if(value == null) { return _DdnText._NULL; }
		if(value instanceof String s) { return _DdnText._mask(s); }

		if(_isList(value) && (!(value instanceof Map<?, ?>)))
		{
			var rval = new StringBuilder();
			for(Object i: _items(value))
			{
				if(!rval.isEmpty()) { rval.append(", "); }
				rval.append((i == null) ? _DdnText._NULL : _DdnText._mask(_format(i)));
			}
			return rval.toString();
		}

		return _DdnText._mask(_format(value));
	}


	/**
	 * Converts masked ddn text to a value.
	 * @param text Masked text.
	 * @param t Type; a scalar type or an array or collection of scalars.
	 * @return Returns the value, or {@code null} if the text is NULL or cannot be converted.
	 * @throws IllegalArgumentException Thrown when the type is neither a scalar nor an array or collection of scalars.
	 */
	static Object _fromText(String text, Type t)
	{
		if(text.equals(_DdnText._NULL)) { return null; }
		if(_isScalar(t)) { return _parse(_DdnText._unmask(text), _raw(t)); }

		Type et = _getElementType(t);
		if((et == null) || ((!_isScalar(et)) && (_raw(et) != Object.class)))
		{
			throw new IllegalArgumentException("Type " + t.getTypeName() + " cannot be converted from a ddn value.");
		}

		List<Object> items = new ArrayList<>();
		for(String i: _DdnText._splitList(text)) { items.add(_itemFromText(i, et)); }

		return _createCollection(t, et, items);
	}


	/**
	 * Converts masked ddn text of an array item to a value.
	 * @param text Masked text.
	 * @param t Item type.
	 * @return Returns the value, or {@code null} if the text is NULL or cannot be converted.
	 */
	static Object _itemFromText(String text, Type t)
	{
		if(_raw(t) == Object.class) { return (text.equals(_DdnText._NULL) ? null : _DdnText._unmask(text)); }
		return _fromText(text, t);
	}


	/**
	 * Creates an array or collection.
	 * @param t Array or collection type.
	 * @param elementType Item type.
	 * @param items Items; {@code null} items become the default value in primitive arrays.
	 * @return Returns the array or collection, or {@code null} if the type cannot be created.
	 */
	@SuppressWarnings("unchecked")
	static Object _createCollection(Type t, Type elementType, List<Object> items)
	{
		Class<?> raw = _raw(t);

		if(raw.isArray())
		{
			Class<?> ct = raw.getComponentType();
			Object rval = Array.newInstance(ct, items.size());

			for(int i = 0; i < items.size(); i++)
			{
				if(items.get(i) != null) { Array.set(rval, i, items.get(i)); }
			}
			return rval;
		}

		Collection<Object> rval;
		try
		{
			if(raw.isAssignableFrom(ArrayList.class))
			{
				rval = new ArrayList<>();
			}
			else if(raw.isAssignableFrom(LinkedHashSet.class))
			{
				rval = new LinkedHashSet<>();
			}
			else if(raw.isAssignableFrom(TreeSet.class))
			{
				rval = new TreeSet<>();
			}
			else if(raw.isAssignableFrom(ArrayDeque.class))
			{
				rval = new ArrayDeque<>();
				items = items.stream().filter(m -> (m != null)).toList();
			}
			else if(Collection.class.isAssignableFrom(raw) && (!raw.isInterface()) && (!Modifier.isAbstract(raw.getModifiers())))
			{
				rval = (Collection<Object>) raw.getConstructor().newInstance();
			}
			else { return null; }

			rval.addAll(items);
			return rval;
		}
		catch(ReflectiveOperationException | RuntimeException ex) { return null; }
	}


	/**
	 * Gets the raw class of a type.
	 * @param t Type.
	 * @return Returns the class.
	 */
	static Class<?> _raw(Type t)
	{
		if(t instanceof Class<?> c) { return c; }
		if(t instanceof ParameterizedType p) { return _raw(p.getRawType()); }
		if(t instanceof GenericArrayType a) { return Array.newInstance(_raw(a.getGenericComponentType()), 0).getClass(); }
		if(t instanceof WildcardType w) { return _raw(w.getUpperBounds()[0]); }
		if(t instanceof TypeVariable<?> v) { return _raw(v.getBounds()[0]); }

		return Object.class;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the wrapper class of a primitive class.
	 * @param c Class.
	 * @return Returns the wrapper class, or the class itself if it is not primitive.
	 */
	private static Class<?> _box(Class<?> c)
	{
		if(!c.isPrimitive()) { return c; }

		if(c == int.class) { return Integer.class; }
		if(c == long.class) { return Long.class; }
		if(c == boolean.class) { return Boolean.class; }
		if(c == double.class) { return Double.class; }
		if(c == float.class) { return Float.class; }
		if(c == short.class) { return Short.class; }
		if(c == byte.class) { return Byte.class; }
		if(c == char.class) { return Character.class; }

		return Void.class;
	}


	/**
	 * Parses a Boolean value.
	 * @param s String.
	 * @return Returns the value, or {@code null} if the string is not a Boolean value.
	 */
	private static Boolean _parseBoolean(String s)
	{
		String v = s.toLowerCase(java.util.Locale.ROOT);

		if(_INTEGER.matcher(v).matches()) { return (new BigInteger(v).signum() != 0); }
		if(v.startsWith("t") || v.startsWith("y") || v.equals("on")) { return true; }
		if(v.startsWith("f") || v.startsWith("n") || v.equals("off")) { return false; }

		return null;
	}


	/**
	 * Parses an integer value.
	 * @param s String.
	 * @param min Minimum value.
	 * @param max Maximum value.
	 * @return Returns the value, or {@code null} if the string is not an integer in the range.
	 */
	private static Long _parseInteger(String s, long min, long max)
	{
		if(!_INTEGER.matcher(s).matches()) { return null; }

		try
		{
			long rval = Long.parseLong(s);
			return (((rval < min) || (rval > max)) ? null : rval);
		}
		catch(NumberFormatException ex) { return null; }
	}


	/**
	 * Parses a floating point value.
	 * @param s String.
	 * @return Returns the value, or {@code null} if the string is not a number.
	 */
	private static Double _parseDouble(String s)
	{
		switch(s)
		{
			case "NaN": return Double.NaN;
			case "Infinity", "+Infinity", "∞", "+∞": return Double.POSITIVE_INFINITY;
			case "-Infinity", "-∞": return Double.NEGATIVE_INFINITY;
			default: break;
		}

		if(!_FLOAT.matcher(s).matches()) { return null; }
		return Double.parseDouble(s);
	}


	/**
	 * Parses a time of day.
	 * @param s String.
	 * @return Returns the value, or {@code null} if the string is not a time of day.
	 */
	private static LocalTime _parseTime(String s)
	{
		Matcher m = _TIME.matcher(s);
		if(!m.matches()) { return null; }

		int h = Integer.parseInt(m.group(1)), min = Integer.parseInt(m.group(2));
		int sec = ((m.group(3) == null) ? 0 : Integer.parseInt(m.group(3)));
		int nanos = ((m.group(4) == null) ? 0 : Integer.parseInt((m.group(4) + "000000000").substring(0, 9)));

		if((h > 23) || (min > 59) || (sec > 59)) { return null; }
		return LocalTime.of(h, min, sec, nanos);
	}


	/**
	 * Parses a duration.
	 * @param s String.
	 * @return Returns the value, or {@code null} if the string is not a duration.
	 */
	private static Duration _parseDuration(String s)
	{
		Matcher m = _DAYS.matcher(s);
		if(m.matches())
		{
			try
			{
				Duration rval = Duration.ofDays(Long.parseLong(m.group(2)));
				return ((m.group(1) == null) ? rval : rval.negated());
			}
			catch(NumberFormatException | ArithmeticException ex) { return null; }
		}

		m = _DURATION.matcher(s);
		if(!m.matches()) { return null; }

		try
		{
			long days = ((m.group(2) == null) ? 0 : Long.parseLong(m.group(2)));
			int h = Integer.parseInt(m.group(3)), min = Integer.parseInt(m.group(4));
			int sec = ((m.group(5) == null) ? 0 : Integer.parseInt(m.group(5)));
			int nanos = ((m.group(6) == null) ? 0 : Integer.parseInt((m.group(6) + "000000000").substring(0, 9)));

			if((h > 23) || (min > 59) || (sec > 59)) { return null; }

			Duration rval = Duration.ofDays(days).plusHours(h).plusMinutes(min).plusSeconds(sec).plusNanos(nanos);
			return ((m.group(1) == null) ? rval : rval.negated());
		}
		catch(NumberFormatException | ArithmeticException ex) { return null; }
	}


	/**
	 * Parses an enum value.
	 * @param c Enum class.
	 * @param s String; a name (case is ignored) or the ordinal.
	 * @return Returns the value, or {@code null} if the string does not denote a value.
	 */
	private static Object _parseEnum(Class<?> c, String s)
	{
		Object[] values = c.getEnumConstants();

		for(Object i: values)
		{
			if(((Enum<?>) i).name().equalsIgnoreCase(s)) { return i; }
		}

		Long n = _parseInteger(s, 0, values.length - 1);
		return ((n == null) ? null : values[n.intValue()]);
	}


	/**
	 * Parses a UUID.
	 * @param s String; with or without hyphens and braces.
	 * @return Returns the value, or {@code null} if the string is not a UUID.
	 */
	private static UUID _parseUuid(String s)
	{
		String v = s;
		if((v.startsWith("{") && v.endsWith("}")) || (v.startsWith("(") && v.endsWith(")"))) { v = v.substring(1, v.length() - 1); }
		if(!_UUID.matcher(v).matches()) { return null; }

		v = v.replace("-", "");
		return new UUID(Long.parseUnsignedLong(v.substring(0, 16), 16), Long.parseUnsignedLong(v.substring(16), 16));
	}


	/**
	 * Wraps a parse function so that invalid text results in {@code null}.
	 * @param f Function.
	 * @return Returns the wrapped function.
	 */
	private static Function<String, Object> _safe(Function<String, Object> f)
	{
		return m ->
		{
			try
			{
				return f.apply(m);
			}
			catch(RuntimeException ex) { return null; }
		};
	}


	/**
	 * Finds a parse function for a class that is created from its string representation.
	 * @param c Class.
	 * @return Returns the function, or {@code null} if the class is not created from strings.
	 */
	private static Function<String, Object> _findFactory(Class<?> c)
	{
		if((c == Object.class) || c.isArray() || c.isPrimitive() || c.isInterface() || Iterable.class.isAssignableFrom(c) ||
		   Map.class.isAssignableFrom(c) || (!Modifier.isPublic(c.getModifiers()))) { return null; }

		for(String i: new String[] { "valueOf", "parse", "fromString" })
		{
			for(Class<?> k: new Class<?>[] { String.class, CharSequence.class })
			{
				try
				{
					Method m = c.getMethod(i, k);
					if((!Modifier.isStatic(m.getModifiers())) || (!c.isAssignableFrom(m.getReturnType()))) { continue; }

					return _safe(n ->
					{
						try
						{
							return m.invoke(null, n);
						}
						catch(ReflectiveOperationException ex) { throw new IllegalArgumentException(ex); }
					});
				}
				catch(NoSuchMethodException | SecurityException ex) {}
			}
		}

		if(Modifier.isAbstract(c.getModifiers())) { return null; }

		try
		{
			Constructor<?> ctor = c.getConstructor(String.class);
			return _safe(n ->
			{
				try
				{
					return ctor.newInstance(n);
				}
				catch(ReflectiveOperationException ex) { throw new IllegalArgumentException(ex); }
			});
		}
		catch(NoSuchMethodException | SecurityException ex) { return null; }
	}


	/**
	 * Creates the parse function for a class.
	 * @param c Class (not primitive).
	 * @return Returns the function, or {@code null} if the class is not scalar.
	 */
	private static Function<String, Object> _createParser(Class<?> c)
	{
		if(c == String.class) { return m -> m; }
		if(c == Character.class)
		{
			return m ->
			{
				String v = ((m.length() == 1) ? m : m.strip());
				return (v.isEmpty() ? null : v.charAt(0));
			};
		}
		if(c == Boolean.class) { return m -> _parseBoolean(m.strip()); }
		if(c == Byte.class) { return m -> { Long v = _parseInteger(m.strip(), Byte.MIN_VALUE, Byte.MAX_VALUE); return ((v == null) ? null : v.byteValue()); }; }
		if(c == Short.class) { return m -> { Long v = _parseInteger(m.strip(), Short.MIN_VALUE, Short.MAX_VALUE); return ((v == null) ? null : v.shortValue()); }; }
		if(c == Integer.class) { return m -> { Long v = _parseInteger(m.strip(), Integer.MIN_VALUE, Integer.MAX_VALUE); return ((v == null) ? null : v.intValue()); }; }
		if(c == Long.class) { return m -> _parseInteger(m.strip(), Long.MIN_VALUE, Long.MAX_VALUE); }
		if(c == Double.class) { return m -> _parseDouble(m.strip()); }
		if(c == Float.class) { return m -> { Double v = _parseDouble(m.strip()); return ((v == null) ? null : v.floatValue()); }; }
		if(c == BigInteger.class) { return m -> (_INTEGER.matcher(m.strip()).matches() ? new BigInteger(m.strip()) : null); }
		if(c == BigDecimal.class) { return m -> (_FLOAT.matcher(m.strip()).matches() ? new BigDecimal(m.strip()) : null); }
		if(c.isEnum()) { return m -> _parseEnum(c, m.strip()); }
		if(c == LocalDateTime.class) { return m -> CalendarOp.tryParseTimestamp(m).map(CalendarOp::toLocal).orElse(null); }
		if(c == OffsetDateTime.class) { return m -> CalendarOp.tryParseTimestamp(m).orElse(null); }
		if(c == ZonedDateTime.class) { return m -> CalendarOp.tryParseTimestamp(m).map(OffsetDateTime::toZonedDateTime).orElse(null); }
		if(c == Instant.class) { return m -> CalendarOp.tryParseTimestamp(m).map(OffsetDateTime::toInstant).orElse(null); }
		if(c == LocalDate.class) { return m -> CalendarOp.tryParseTimestamp(m).map(OffsetDateTime::toLocalDate).orElse(null); }
		if(c == LocalTime.class) { return m -> _parseTime(m.strip()); }
		if(c == Duration.class) { return m -> _parseDuration(m.strip()); }
		if(c == UUID.class) { return m -> _parseUuid(m.strip()); }
		if(c == URI.class)
		{
			return m ->
			{
				try
				{
					return new URI(m.strip());
				}
				catch(URISyntaxException ex) { return null; }
			};
		}
		if(c == Path.class)
		{
			return m ->
			{
				try
				{
					return Path.of(m.strip());
				}
				catch(InvalidPathException ex) { return null; }
			};
		}

		Function<String, Object> f = _findFactory(c);
		return ((f == null) ? null : m -> f.apply(m.strip()));
	}


	/**
	 * Gets the parse function for a class.
	 * @param c Class.
	 * @return Returns the function, or {@code null} if the class is not scalar.
	 */
	private static Function<String, Object> _getParser(Class<?> c)
	{
		if(Path.class.isAssignableFrom(c)) { c = Path.class; }
		if(Enum.class.isAssignableFrom(c) && (!c.isEnum())) { c = c.getSuperclass(); }

		return _parsers.computeIfAbsent(_box(c), m -> Optional.ofNullable(_createParser(m))).orElse(null);
	}


	/**
	 * Formats a floating point number like the .NET round-trip format.
	 * <p>The shortest representation that reads back to the same value is written; exponents are used below 1E-04 and from
	 * 1E+15 (1E+07 for {@code float}) on.</p>
	 * @param v Value.
	 * @param single Determines if the value is a {@code float}.
	 * @return Returns the text.
	 */
	private static String _formatFloat(double v, boolean single)
	{
		if(Double.isNaN(v)) { return "NaN"; }
		if(Double.isInfinite(v)) { return ((v > 0) ? "Infinity" : "-Infinity"); }
		if(v == 0) { return (((1 / v) < 0) ? "-0" : "0"); }

		BigDecimal d = new BigDecimal(single ? Float.toString((float) v) : Double.toString(v)).stripTrailingZeros();
		int exp = (d.precision() - d.scale() - 1);

		if((exp > -5) && (exp < (single ? 7 : 15))) { return d.toPlainString(); }

		String digits = d.unscaledValue().abs().toString();
		String mantissa = ((digits.length() > 1) ? (digits.charAt(0) + "." + digits.substring(1)) : digits);
		int e = Math.abs(exp);

		return ((d.signum() < 0) ? "-" : "") + mantissa + "E" + ((exp < 0) ? "-" : "+") + ((e < 10) ? "0" : "") + e;
	}


	/**
	 * Formats a time of day.
	 * @param t Time.
	 * @return Returns the text {@code HH:mm:ss[.fffffff]} with trailing zeros of the fraction removed.
	 */
	private static String _formatTime(LocalTime t)
	{
		var rval = new StringBuilder(String.format(java.util.Locale.ROOT, "%02d:%02d:%02d", t.getHour(), t.getMinute(), t.getSecond()));
		int ticks = (t.getNano() / 100);

		if(ticks != 0)
		{
			String f = String.format(java.util.Locale.ROOT, "%07d", ticks);
			int end = f.length();
			while(f.charAt(end - 1) == '0') { end--; }
			rval.append('.').append(f, 0, end);
		}

		return rval.toString();
	}


	/**
	 * Formats a duration like the .NET constant format.
	 * @param d Duration.
	 * @return Returns the text {@code [-][d.]hh:mm:ss[.fffffff]}.
	 */
	private static String _formatDuration(Duration d)
	{
		boolean negative = d.isNegative();
		BigInteger total = BigInteger.valueOf(d.getSeconds()).multiply(BigInteger.valueOf(1_000_000_000L)).add(BigInteger.valueOf(d.getNano())).abs();
		BigInteger[] dn = total.divideAndRemainder(BigInteger.valueOf(_NANOS_PER_DAY));

		long days = dn[0].longValue();
		long nanos = dn[1].longValue();
		long secs = (nanos / 1_000_000_000L);
		long ticks = ((nanos % 1_000_000_000L) / 100);

		var rval = new StringBuilder();
		if(negative) { rval.append('-'); }
		if(days != 0) { rval.append(days).append('.'); }
		rval.append(String.format(java.util.Locale.ROOT, "%02d:%02d:%02d", (secs / 3600), ((secs / 60) % 60), (secs % 60)));
		if(ticks != 0) { rval.append('.').append(String.format(java.util.Locale.ROOT, "%07d", ticks)); }

		return rval.toString();
	}



	/**
	 * Returns if a value is an array or a collection.
	 * @param value Value.
	 * @return Returns {@code true} if the value is an array or an iterable that is not scalar, otherwise {@code false}.
	 */
	private static boolean _isList(Object value)
	{
		return (value.getClass().isArray() || ((value instanceof Iterable<?>) && (!_isScalar(value.getClass()))));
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
}
