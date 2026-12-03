package org.robbiblubber.spellbook.util;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.Arrays;



/**
 * This class provides application, configuration and temporary paths.
 * <p>The local configuration path is shared by all users of the machine, the user configuration path belongs to the current
 * user. Both are extended by the application part. Their directories are created on first access. The system paths are the
 * same as in Spellbook.NET, so Java and .NET applications find the same files:</p>
 * <ul>
 *   <li>Windows: {@code %ProgramData%} and {@code %LOCALAPPDATA%}.</li>
 *   <li>macOS: {@code /usr/share} and {@code ~/Library/Application Support}.</li>
 *   <li>Linux and other systems: {@code /usr/share} and {@code $XDG_DATA_HOME} or {@code ~/.local/share}.</li>
 * </ul>
 */
public final class PathOp
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static fields                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Application part segments.
	 */
	private static volatile String[] _applicationPart = new String[0];

	/**
	 * Temporary files root directory; {@code null} for the default.
	 */
	private static volatile Path _tempRoot = null;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Prevents instantiation.
	 */
	private PathOp()
	{}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a directory if it does not exist.
	 * @param path Path.
	 * @return Returns the path.
	 * @throws UncheckedIOException Thrown when the directory cannot be created.
	 */
	private static Path _ensure(Path path)
	{
		try
		{
			Files.createDirectories(path);
		}
		catch(IOException ex) { throw new UncheckedIOException(ex); }

		return path;
	}


	/**
	 * Gets an environment variable.
	 * @param name Name.
	 * @return Returns the value or {@code null} if it is not set or empty.
	 */
	private static String _env(String name)
	{
		String rval = System.getenv(name);
		return (((rval == null) || rval.isBlank()) ? null : rval);
	}


	/**
	 * Gets the user home directory.
	 * @return Returns the directory.
	 */
	private static Path _home()
	{
		return Path.of(System.getProperty("user.home"));
	}


	/**
	 * Appends the application part to a path.
	 * @param path Path.
	 * @return Returns the path.
	 */
	private static Path _withApplicationPart(Path path)
	{
		Path rval = path;
		for(String i: _applicationPart) { rval = rval.resolve(i); }

		return rval;
	}


	/**
	 * Gets the directory of a code source.
	 * @param src Code source.
	 * @return Returns the directory or {@code null} if it is unknown.
	 */
	private static Path _directoryOf(CodeSource src)
	{
		try
		{
			if((src == null) || (src.getLocation() == null)) { return null; }

			Path rval = Path.of(src.getLocation().toURI());
			return (Files.isDirectory(rval) ? rval : rval.getParent());
		}
		catch(URISyntaxException | IllegalArgumentException ex) { return null; }
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Returns if the operating system is Windows.
	 * @return Returns TRUE on Windows, otherwise returns FALSE.
	 */
	public static boolean isWindows()
	{
		return System.getProperty("os.name", "").toLowerCase().startsWith("windows");
	}


	/**
	 * Returns if the operating system is macOS.
	 * @return Returns TRUE on macOS, otherwise returns FALSE.
	 */
	public static boolean isMacOS()
	{
		String os = System.getProperty("os.name", "").toLowerCase();
		return (os.startsWith("mac") || os.startsWith("darwin"));
	}


	/**
	 * Gets the system local (machine-wide) configuration path.
	 * @return Returns the path.
	 */
	public static Path getSystemLocalConfigurationPath()
	{
		if(isWindows())
		{
			String rval = _env("ProgramData");
			return Path.of((rval == null) ? "C:\\ProgramData" : rval);
		}
		return Path.of("/usr/share");
	}


	/**
	 * Gets the system user configuration path.
	 * @return Returns the path.
	 */
	public static Path getSystemUserConfigurationPath()
	{
		if(isWindows())
		{
			String rval = _env("LOCALAPPDATA");
			return ((rval == null) ? _home().resolve("AppData").resolve("Local") : Path.of(rval));
		}
		if(isMacOS()) { return _home().resolve("Library").resolve("Application Support"); }

		String rval = _env("XDG_DATA_HOME");
		return ((rval == null) ? _home().resolve(".local").resolve("share") : Path.of(rval));
	}


	/**
	 * Gets the application-specific local (machine-wide) configuration path; the directory is created if it does not exist.
	 * @return Returns the path.
	 * @throws UncheckedIOException Thrown when the directory cannot be created, for example due to missing permissions.
	 */
	public static Path getLocalConfigurationPath()
	{
		return _ensure(_withApplicationPart(getSystemLocalConfigurationPath()));
	}


	/**
	 * Gets the application-specific user configuration path; the directory is created if it does not exist.
	 * @return Returns the path.
	 * @throws UncheckedIOException Thrown when the directory cannot be created.
	 */
	public static Path getUserConfigurationPath()
	{
		return _ensure(_withApplicationPart(getSystemUserConfigurationPath()));
	}


	/**
	 * Gets the application part of the configuration paths.
	 * @return Returns the application part, e.g. "robbiblubber.org/MyApp", or {@code null} if none is set.
	 */
	public static String getApplicationPart()
	{
		String[] p = _applicationPart;
		return ((p.length == 0) ? null : String.join("/", p));
	}


	/**
	 * Sets the application part of the configuration paths.
	 * @param value Application part, e.g. "robbiblubber.org/MyApp"; both '/' and '\' separate directories. {@code null} or an
	 *              empty string use the system paths directly.
	 */
	public static void setApplicationPart(String value)
	{
		_applicationPart = Arrays.stream(((value == null) ? "" : value).split("[/\\\\]")).map(String::strip).filter(m -> (!m.isEmpty())).toArray(String[]::new);
	}


	/**
	 * Sets the application part of the configuration paths.
	 * @param applicationPart Application part, e.g. "robbiblubber.org/MyApp".
	 */
	public static void initialize(String applicationPart)
	{
		setApplicationPart(applicationPart);
	}


	/**
	 * Gets the application directory.
	 * <p>This is the directory of the JAR or class folder that contains the main class: the first entry of the module path
	 * when the application is started as a module, otherwise the first entry of the class path. If neither is known, the
	 * working directory is returned.</p>
	 * @return Returns the directory.
	 */
	public static Path getApplicationDirectory()
	{
		String path = System.getProperty("jdk.module.path");
		if((path == null) || path.isBlank()) { path = System.getProperty("java.class.path", ""); }

		String first = path.split(File.pathSeparator)[0];
		if(!first.isBlank())
		{
			Path rval = Path.of(first).toAbsolutePath();
			return (Files.isDirectory(rval) ? rval : rval.getParent());
		}
		return Path.of("").toAbsolutePath();
	}


	/**
	 * Gets the path of the executable of this process (the Java launcher, or the application launcher of a packaged
	 * application).
	 * @return Returns the path or {@code null} if it is unknown.
	 */
	public static Path getApplicationExecutable()
	{
		return ProcessHandle.current().info().command().map(Path::of).orElse(null);
	}


	/**
	 * Gets the directory of the Spellbook library.
	 * @return Returns the directory; the application directory if it is unknown.
	 */
	public static Path getLibraryDirectory()
	{
		Path rval = _directoryOf(PathOp.class.getProtectionDomain().getCodeSource());
		return ((rval == null) ? getApplicationDirectory() : rval);
	}


	/**
	 * Gets the user settings file ({@code application.settings} in the user configuration path).
	 * @return Returns the file.
	 */
	public static Path getUserSettingsFile()
	{
		return getUserConfigurationPath().resolve("application.settings");
	}


	/**
	 * Gets the temporary files root directory; the directory is created if it does not exist.
	 * @return Returns the directory; the default is "robbiblubber.org" in the system temporary directory.
	 * @throws UncheckedIOException Thrown when the directory cannot be created.
	 */
	public static Path getTempRoot()
	{
		Path rval = _tempRoot;
		return _ensure((rval == null) ? Path.of(System.getProperty("java.io.tmpdir"), "robbiblubber.org") : rval);
	}


	/**
	 * Sets the temporary files root directory.
	 * @param value Directory; {@code null} restores the default.
	 */
	public static void setTempRoot(Path value)
	{
		_tempRoot = value;
	}


	/**
	 * Gets a unique temporary file name with the extension ".tmp" in the temporary files root; the file is not created.
	 * @return Returns the file name.
	 */
	public static Path getTempFile()
	{
		return getTempFile(null);
	}


	/**
	 * Gets a unique temporary file name in the temporary files root; the file is not created.
	 * @param extension File extension, with or without dot; {@code null} for ".tmp".
	 * @return Returns the file name.
	 */
	public static Path getTempFile(String extension)
	{
		String ext = ((extension == null) ? "tmp" : extension.strip());
		while(ext.startsWith(".")) { ext = ext.substring(1); }

		return getTempRoot().resolve(StringOp.unique() + "." + ext);
	}
}
