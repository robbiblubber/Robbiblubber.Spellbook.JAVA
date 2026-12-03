package org.robbiblubber.spellbook.util;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;



/**
 * This class reads and writes timestamps in the ddn format.
 * <p>Timestamps are written as {@code yyyy-MM-dd HH:mm:ss.SSS+hh:mm}. When reading, the date may stand alone, the time may be
 * separated by a space or 'T', seconds may have any number of decimal places (nanoseconds are kept), and the time zone may be
 * 'Z', {@code ±hh:mm}, {@code ±hhmm} or {@code ±hh}. Timestamps without time zone are local times of the system time zone.</p>
 * <p>The format is the same as in the .NET Spellbook library.</p>
 */
public final class CalendarOp
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Timestamp expression.
	 */
	private static final Pattern _TIMESTAMP = Pattern.compile("^(\\d{1,4})-(\\d{1,2})-(\\d{1,2})" +
															  "(?:[ T]+(\\d{1,2})(?::(\\d{1,2})(?::(\\d{1,2})(?:\\.(\\d+))?)?)?)?" +
															  "\\s*(?:(Z)|([+-])(\\d{1,2})(?::?(\\d{2}))?)?$");



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Prevents instances of this class.
	 */
	private CalendarOp()
	{}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets an integer group of a match.
	 * @param m Match.
	 * @param group Group.
	 * @return Returns the value, or 0 if the group did not match.
	 */
	private static int _int(Matcher m, int group)
	{
		String v = m.group(group);
		return ((v == null) ? 0 : Integer.parseInt(v));
	}


	/**
	 * Formats a date and time with an offset.
	 * @param value Date and time.
	 * @param offset Offset.
	 * @return Returns the timestamp.
	 */
	private static String _format(LocalDateTime value, ZoneOffset offset)
	{
		int seconds = offset.getTotalSeconds();
		int abs = Math.abs(seconds);

		return String.format(Locale.ROOT, "%04d-%02d-%02d %02d:%02d:%02d.%03d%s%02d:%02d", value.getYear(),
							 value.getMonthValue(), value.getDayOfMonth(), value.getHour(), value.getMinute(), value.getSecond(),
							 (value.getNano() / 1_000_000), ((seconds < 0) ? "-" : "+"), (abs / 3600), ((abs / 60) % 60));
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the offset of the system time zone for a local date and time.
	 * @param value Local date and time.
	 * @return Returns the offset.
	 */
	public static ZoneOffset getLocalOffset(LocalDateTime value)
	{
		return ZoneId.systemDefault().getRules().getOffset(value);
	}


	/**
	 * Converts a local date and time of the system time zone to a timestamp string.
	 * @param value Date and time.
	 * @return Returns the timestamp.
	 */
	public static String toTimestamp(LocalDateTime value)
	{
		return _format(value, getLocalOffset(value));
	}


	/**
	 * Converts a date and time with offset to a timestamp string.
	 * @param value Date and time.
	 * @return Returns the timestamp.
	 */
	public static String toTimestamp(OffsetDateTime value)
	{
		return _format(value.toLocalDateTime(), value.getOffset());
	}


	/**
	 * Converts a date and time with time zone to a timestamp string.
	 * @param value Date and time.
	 * @return Returns the timestamp with the offset of the time zone at that time.
	 */
	public static String toTimestamp(ZonedDateTime value)
	{
		return _format(value.toLocalDateTime(), value.getOffset());
	}


	/**
	 * Converts an instant to a timestamp string in UTC.
	 * @param value Instant.
	 * @return Returns the timestamp.
	 */
	public static String toTimestamp(Instant value)
	{
		return _format(LocalDateTime.ofInstant(value, ZoneOffset.UTC), ZoneOffset.UTC);
	}


	/**
	 * Parses a timestamp string.
	 * @param s String.
	 * @return Returns the date and time; a timestamp without time zone gets the offset of the system time zone. Returns an
	 *         empty result if the string is {@code null} or not a valid timestamp.
	 */
	public static Optional<OffsetDateTime> tryParseTimestamp(String s)
	{
		if(s == null) { return Optional.empty(); }

		Matcher m = _TIMESTAMP.matcher(s.strip());
		if(!m.matches()) { return Optional.empty(); }

		try
		{
			int nanos = 0;
			if(m.group(7) != null) { nanos = Integer.parseInt((m.group(7) + "000000000").substring(0, 9)); }

			LocalDateTime t = LocalDateTime.of(LocalDate.of(_int(m, 1), _int(m, 2), _int(m, 3)),
											   LocalTime.of(_int(m, 4), _int(m, 5), _int(m, 6), nanos));
			ZoneOffset offset;

			if(m.group(8) != null)
			{
				offset = ZoneOffset.UTC;
			}
			else if(m.group(9) != null)
			{
				int sign = (m.group(9).equals("-") ? -1 : 1);
				offset = ZoneOffset.ofHoursMinutes(sign * _int(m, 10), sign * _int(m, 11));
			}
			else { offset = getLocalOffset(t); }

			return Optional.of(OffsetDateTime.of(t, offset));
		}
		catch(DateTimeException ex) { return Optional.empty(); }
	}


	/**
	 * Parses a timestamp string.
	 * @param s String.
	 * @return Returns the date and time; a timestamp without time zone gets the offset of the system time zone.
	 * @throws DateTimeParseException Thrown when the string is not a valid timestamp.
	 */
	public static OffsetDateTime parseTimestamp(String s)
	{
		return tryParseTimestamp(s).orElseThrow(() -> new DateTimeParseException("Invalid timestamp \"" + s + "\".",
																				 ((s == null) ? "" : s), 0));
	}


	/**
	 * Parses a timestamp string into a local date and time of the system time zone.
	 * @param s String.
	 * @return Returns the local date and time; timestamps with time zone are converted to the system time zone.
	 * @throws DateTimeParseException Thrown when the string is not a valid timestamp.
	 */
	public static LocalDateTime parseLocalTimestamp(String s)
	{
		return toLocal(parseTimestamp(s));
	}


	/**
	 * Parses a timestamp string into a local date and time of the system time zone.
	 * @param s String.
	 * @param defaultValue Default value.
	 * @return Returns the local date and time, or the default value if the string is not a valid timestamp.
	 */
	public static LocalDateTime parseLocalTimestamp(String s, LocalDateTime defaultValue)
	{
		return tryParseTimestamp(s).map(CalendarOp::toLocal).orElse(defaultValue);
	}


	/**
	 * Converts a date and time with offset to a local date and time of the system time zone.
	 * @param value Date and time.
	 * @return Returns the local date and time.
	 */
	public static LocalDateTime toLocal(OffsetDateTime value)
	{
		return value.atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
	}


	/**
	 * Parses a string formatted {@code yyyyMMdd} or {@code yyyyMMddHHmmss}.
	 * @param s String.
	 * @return Returns the date and time.
	 * @throws DateTimeParseException Thrown when the string does not have one of the formats.
	 */
	public static LocalDateTime parseYYYYMMDD(String s)
	{
		String v = ((s == null) ? "" : s.strip());

		try
		{
			if((v.length() == 8) || (v.length() == 14))
			{
				for(int i = 0; i < v.length(); i++)
				{
					if((v.charAt(i) < '0') || (v.charAt(i) > '9')) { throw new DateTimeParseException("Invalid date.", v, i); }
				}

				LocalDate d = LocalDate.of(Integer.parseInt(v.substring(0, 4)), Integer.parseInt(v.substring(4, 6)),
										   Integer.parseInt(v.substring(6, 8)));
				if(v.length() == 8) { return d.atStartOfDay(); }

				return d.atTime(Integer.parseInt(v.substring(8, 10)), Integer.parseInt(v.substring(10, 12)),
								Integer.parseInt(v.substring(12, 14)));
			}
		}
		catch(DateTimeParseException ex) { throw ex; }
		catch(DateTimeException ex) { throw new DateTimeParseException(ex.getMessage(), v, 0, ex); }

		throw new DateTimeParseException("Invalid date \"" + v + "\".", v, 0);
	}
}
