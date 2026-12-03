package org.robbiblubber.spellbook.util;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;



/**
 * This class provides file and directory operations.
 * <p>Wildcards are '*' and '?'. File names are compared without regard to case on Windows and macOS and with regard to case on
 * other platforms. Relative paths are resolved against the working directory.</p>
 */
public final class FileOp
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Names that are reserved on Windows.
	 */
	private static final Set<String> _RESERVED = Set.of("CON", "PRN", "AUX", "NUL", "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8",
														"COM9", "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9");

	/**
	 * Characters that are invalid in Windows file names, besides control characters.
	 */
	private static final String _WINDOWS_INVALID = "\"<>|:*?\\/";



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static fields                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Determines if file names are case-sensitive on this platform.
	 */
	private static final boolean _caseSensitive = (!(PathOp.isWindows() || PathOp.isMacOS()));



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Prevents instantiation.
	 */
	private FileOp()
	{}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the file name of a path as string.
	 * @param path Path.
	 * @return Returns the file name.
	 */
	private static String _name(Path path)
	{
		Path rval = path.getFileName();
		return ((rval == null) ? "" : rval.toString());
	}


	/**
	 * Splits a path with wildcards into directory and pattern.
	 * @param path Path; the file name part may contain wildcards.
	 * @return Returns the directory (the working directory if the path has none) and the pattern.
	 */
	private static String[] _split(String path)
	{
		int i = Math.max(path.lastIndexOf('/'), (PathOp.isWindows() ? path.lastIndexOf('\\') : -1));
		if(i < 0) { return new String[] { "", path }; }

		String dir = (((i == 0) || path.substring(0, i).endsWith(":")) ? path.substring(0, i + 1) : path.substring(0, i));
		return new String[] { dir, path.substring(i + 1) };
	}


	/**
	 * Lists matching files.
	 * @param directory Directory.
	 * @param pattern Pattern.
	 * @param recursive Determines if subdirectories are searched.
	 * @return Returns the files.
	 * @throws IOException Thrown when the directory cannot be read.
	 */
	private static List<Path> _files(Path directory, String pattern, boolean recursive) throws IOException
	{
		if(!Files.isDirectory(directory)) { throw new NoSuchFileException(directory.toString(), null, "Directory not found."); }

		try(Stream<Path> s = (recursive ? Files.walk(directory) : Files.list(directory)))
		{
			return s.filter(m -> Files.isRegularFile(m) && StringOp.matches(_name(m), _caseSensitive, pattern)).toList();
		}
	}


	/**
	 * Returns if a path is the same as or inside another path.
	 * @param path Path.
	 * @param parent Parent path.
	 * @return Returns TRUE if the path is inside the parent path, otherwise returns FALSE.
	 */
	private static boolean _isInside(Path path, Path parent)
	{
		String p = path.toAbsolutePath().normalize().toString();
		String q = parent.toAbsolutePath().normalize().toString();
		if(!p.endsWith(path.getFileSystem().getSeparator())) { p += path.getFileSystem().getSeparator(); }
		if(!q.endsWith(path.getFileSystem().getSeparator())) { q += path.getFileSystem().getSeparator(); }

		return (_caseSensitive ? p.startsWith(q) : p.regionMatches(true, 0, q, 0, q.length()));
	}


	/**
	 * Copies a directory.
	 * @param source Source directory.
	 * @param destination Destination directory.
	 * @param recursive Determines if subdirectories are copied.
	 * @param overwrite Determines if existing files are overwritten.
	 * @param errors List that receives errors; {@code null} to throw on the first error.
	 * @throws IOException Thrown when a file cannot be copied and no error list is given.
	 */
	private static void _copyDirectory(Path source, Path destination, boolean recursive, boolean overwrite, List<IOException> errors) throws IOException
	{
		try
		{
			Files.createDirectories(destination);
		}
		catch(IOException ex)
		{
			if(errors == null) { throw ex; }
			errors.add(ex);
			return;
		}

		List<Path> dirs = new ArrayList<>();
		try(DirectoryStream<Path> s = Files.newDirectoryStream(source))
		{
			for(Path i: s)
			{
				if(Files.isDirectory(i, LinkOption.NOFOLLOW_LINKS))
				{
					dirs.add(i);
					continue;
				}

				Path target = destination.resolve(_name(i));
				if((!overwrite) && Files.exists(target)) { continue; }

				try
				{
					Files.copy(i, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
				}
				catch(IOException ex)
				{
					if(errors == null) { throw ex; }
					errors.add(ex);
				}
			}
		}

		if(!recursive) { return; }
		for(Path i: dirs) { _copyDirectory(i, destination.resolve(_name(i)), true, overwrite, errors); }
	}


	/**
	 * Deletes a file or a directory with its contents.
	 * @param path Path.
	 * @throws IOException Thrown when the path cannot be deleted.
	 */
	private static void _deleteTree(Path path) throws IOException
	{
		if(!Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS))
		{
			Files.deleteIfExists(path);
			return;
		}

		Files.walkFileTree(path, new SimpleFileVisitor<Path>()
		{
			@Override
			public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException
			{
				Files.delete(file);
				return FileVisitResult.CONTINUE;
			}


			@Override
			public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException
			{
				if(exc != null) { throw exc; }
				Files.delete(dir);
				return FileVisitResult.CONTINUE;
			}
		});
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Copies files and overwrites existing files.
	 * @param source Source files; the file name may contain wildcards. Without directory the working directory is used.
	 * @param destination Destination directory; it is created if necessary.
	 * @throws IOException Thrown when the source directory does not exist or a file cannot be copied.
	 */
	public static void copyFiles(String source, Path destination) throws IOException
	{
		copyFiles(source, destination, false, true);
	}


	/**
	 * Copies files.
	 * @param source Source files; the file name may contain wildcards. Without directory the working directory is used.
	 * @param destination Destination directory; it is created if necessary.
	 * @param recursive Determines if matching files in subdirectories are copied (into the same subdirectories of the
	 *                  destination).
	 * @param overwrite Determines if existing files are overwritten.
	 * @throws IOException Thrown when the source directory does not exist or a file cannot be copied; with overwrite
	 *                     {@code false}, an existing destination file throws a
	 *                     {@link java.nio.file.FileAlreadyExistsException}.
	 */
	public static void copyFiles(String source, Path destination, boolean recursive, boolean overwrite) throws IOException
	{
		String[] p = _split(source);
		Path dir = Path.of(p[0]);

		for(Path i: _files(dir, p[1], recursive))
		{
			Path target = destination.resolve(dir.relativize(i).toString());
			Files.createDirectories(target.getParent());

			if(overwrite)
			{
				Files.copy(i, target, StandardCopyOption.REPLACE_EXISTING);
			}
			else { Files.copy(i, target); }
		}
	}


	/**
	 * Tries to copy a file.
	 * @param source Source file.
	 * @param destination Destination file.
	 * @param overwrite Determines if an existing file is overwritten.
	 * @return Returns TRUE if the file has been copied, otherwise returns FALSE.
	 */
	public static boolean tryCopyFile(Path source, Path destination, boolean overwrite)
	{
		try
		{
			if(overwrite)
			{
				Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
			}
			else { Files.copy(source, destination); }
			return true;
		}
		catch(IOException | RuntimeException ex) { return false; }
	}


	/**
	 * Deletes one or more files in a directory.
	 * @param fileName File name; the file name part may contain wildcards. Without directory the working directory is used.
	 * @throws IOException Thrown when the directory does not exist or a file could not be deleted.
	 */
	public static void delete(String fileName) throws IOException
	{
		delete(fileName, false, true);
	}


	/**
	 * Deletes one or more files.
	 * @param fileName File name; the file name part may contain wildcards. Without directory the working directory is used.
	 * @param recursive Determines if matching files in subdirectories are deleted.
	 * @param throwException Determines if errors throw an exception; if {@code false}, files that cannot be deleted are
	 *                       skipped.
	 * @throws IOException Thrown when the directory does not exist or a file could not be deleted.
	 */
	public static void delete(String fileName, boolean recursive, boolean throwException) throws IOException
	{
		String[] p = _split(fileName);
		List<Path> files;

		try
		{
			files = _files(Path.of(p[0]), p[1], recursive);
		}
		catch(IOException ex)
		{
			if(throwException) { throw ex; }
			return;
		}

		for(Path i: files)
		{
			try
			{
				Files.deleteIfExists(i);
			}
			catch(IOException ex) { if(throwException) { throw ex; } }
		}
	}


	/**
	 * Copies a directory with its subdirectories and overwrites existing files.
	 * @param source Source directory.
	 * @param destination Destination directory; it is created if necessary.
	 * @throws IOException Thrown when the source directory does not exist, the destination is inside the source or a file
	 *                     cannot be copied.
	 */
	public static void copyDirectory(Path source, Path destination) throws IOException
	{
		copyDirectory(source, destination, true, true);
	}


	/**
	 * Copies a directory.
	 * @param source Source directory.
	 * @param destination Destination directory; it is created if necessary.
	 * @param recursive Determines if subdirectories are copied.
	 * @param overwrite Determines if existing files are overwritten; if {@code false}, they are skipped.
	 * @throws NoSuchFileException Thrown when the source directory does not exist.
	 * @throws IOException Thrown when the destination is inside the source and the copy is recursive, or a file cannot be
	 *                     copied.
	 */
	public static void copyDirectory(Path source, Path destination, boolean recursive, boolean overwrite) throws IOException
	{
		if(!Files.isDirectory(source)) { throw new NoSuchFileException(source.toString(), null, "Source directory not found."); }
		if(recursive && _isInside(destination, source)) { throw new IOException("The destination directory is inside the source directory."); }

		_copyDirectory(source, destination, recursive, overwrite, null);
	}


	/**
	 * Copies a directory with its subdirectories as far as possible and overwrites existing files.
	 * @param source Source directory.
	 * @param destination Destination directory; it is created if necessary.
	 * @return Returns TRUE if everything has been copied, otherwise returns FALSE. All files that can be copied are copied.
	 */
	public static boolean tryCopyDirectory(Path source, Path destination)
	{
		return tryCopyDirectory(source, destination, true, true);
	}


	/**
	 * Copies a directory as far as possible.
	 * @param source Source directory.
	 * @param destination Destination directory; it is created if necessary.
	 * @param recursive Determines if subdirectories are copied.
	 * @param overwrite Determines if existing files are overwritten; if {@code false}, they are skipped.
	 * @return Returns TRUE if everything has been copied, otherwise returns FALSE. All files that can be copied are copied.
	 */
	public static boolean tryCopyDirectory(Path source, Path destination, boolean recursive, boolean overwrite)
	{
		if((!Files.isDirectory(source)) || (recursive && _isInside(destination, source))) { return false; }

		List<IOException> errors = new ArrayList<>();
		try
		{
			_copyDirectory(source, destination, recursive, overwrite, errors);
		}
		catch(IOException | RuntimeException ex) { return false; }

		return errors.isEmpty();
	}


	/**
	 * Deletes the contents of a directory.
	 * @param directory Directory.
	 * @param keep Names of files or directories to keep; wildcards are allowed.
	 * @return Returns an empty list.
	 * @throws IOException Thrown when the directory does not exist or files or directories could not be deleted.
	 */
	public static List<Path> purgeDirectory(Path directory, String... keep) throws IOException
	{
		return purgeDirectory(directory, false, keep);
	}


	/**
	 * Deletes the contents of a directory.
	 * @param directory Directory.
	 * @param ignoreErrors Determines if errors are ignored.
	 * @param keep Names of files or directories to keep; wildcards are allowed.
	 * @return Returns the files and directories that could not be deleted.
	 * @throws IOException Thrown when the directory does not exist or files or directories could not be deleted, unless
	 *                     errors are ignored.
	 */
	public static List<Path> purgeDirectory(Path directory, boolean ignoreErrors, String... keep) throws IOException
	{
		List<Path> faulty = new ArrayList<>();
		if(!Files.isDirectory(directory))
		{
			if(ignoreErrors) { return faulty; }
			throw new NoSuchFileException(directory.toString(), null, "Directory not found.");
		}

		List<Path> entries;
		try(Stream<Path> s = Files.list(directory))
		{
			entries = s.toList();
		}

		for(Path i: entries)
		{
			if(StringOp.matches(_name(i), _caseSensitive, keep)) { continue; }

			try
			{
				_deleteTree(i);
			}
			catch(IOException ex) { faulty.add(i); }
		}

		if(ignoreErrors || faulty.isEmpty()) { return faulty; }
		throw new IOException("Failed to delete " + String.join(", ", faulty.stream().map(Path::toString).toList()) + ".");
	}


	/**
	 * Creates a new temporary directory in the temporary files root ({@link PathOp#getTempRoot()}).
	 * @return Returns the directory.
	 * @throws IOException Thrown when the directory cannot be created.
	 */
	public static Path createTempPath() throws IOException
	{
		Path rval;
		do { rval = PathOp.getTempRoot().resolve(StringOp.random(32)); }
		while(Files.exists(rval, LinkOption.NOFOLLOW_LINKS));

		return Files.createDirectories(rval);
	}


	/**
	 * Deletes temporary directories and files in the temporary files root that are older than one hour.
	 */
	public static void cleanupTemporaryPaths()
	{
		cleanupTemporaryPaths(Duration.ofHours(1));
	}


	/**
	 * Deletes old temporary directories and files in the temporary files root.
	 * <p>Entries that cannot be deleted (e.g. because they are in use) are skipped.</p>
	 * @param maxAge Age from which entries are deleted; {@code null} for one hour. The age is measured from the last
	 *               modification time.
	 */
	public static void cleanupTemporaryPaths(Duration maxAge)
	{
		FileTime limit = FileTime.from(Instant.now().minus((maxAge == null) ? Duration.ofHours(1) : maxAge));

		List<Path> entries;
		try(Stream<Path> s = Files.list(PathOp.getTempRoot()))
		{
			entries = s.toList();
		}
		catch(IOException ex) { return; }

		for(Path i: entries)
		{
			try
			{
				if(Files.getLastModifiedTime(i, LinkOption.NOFOLLOW_LINKS).compareTo(limit) <= 0) { _deleteTree(i); }
			}
			catch(IOException ex) {}
		}
	}


	/**
	 * Returns if a file name is valid on this platform.
	 * <p>The file name must not be empty and must not contain NUL characters. On Windows, control characters and
	 * {@code " < > | : * ? \ /} are invalid in the name, and reserved device names (CON, NUL, COM1, ...) and names that end
	 * with a dot or a space are invalid as well. The method does not check if the directory exists or can be written.</p>
	 * @param fileName File name; may include a directory.
	 * @return Returns TRUE if the name is valid, otherwise returns FALSE.
	 */
	public static boolean validFileName(String fileName)
	{
		if((fileName == null) || fileName.isBlank() || (fileName.indexOf('\0') >= 0)) { return false; }

		boolean win = PathOp.isWindows();
		int sep = Math.max(fileName.lastIndexOf('/'), (win ? fileName.lastIndexOf('\\') : -1));

		String dir = ((sep < 0) ? "" : fileName.substring(0, sep));
		String name = fileName.substring(sep + 1);
		if(name.isEmpty()) { return false; }

		if(win)
		{
			if(dir.chars().anyMatch(m -> ((m < 32) || (m == '|') || (m == '"') || (m == '<') || (m == '>')))) { return false; }
			if(name.chars().anyMatch(m -> ((m < 32) || (_WINDOWS_INVALID.indexOf(m) >= 0)))) { return false; }
			if(name.endsWith(".") || name.endsWith(" ")) { return false; }
			if(_RESERVED.contains(name.split("\\.")[0].stripTrailing().toUpperCase())) { return false; }
		}
		return true;
	}
}
