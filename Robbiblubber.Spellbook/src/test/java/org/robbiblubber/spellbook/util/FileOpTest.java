package org.robbiblubber.spellbook.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;



/**
 * Tests for FileOp.
 */
public class FileOpTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Temporary directory.
	 */
	@TempDir
	Path _dir;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a file that contains its name.
	 * @param parts Path parts below the temporary directory.
	 * @return Returns the file.
	 * @throws IOException Not expected.
	 */
	private Path _file(String... parts) throws IOException
	{
		Path rval = _dir;
		for(String i: parts) { rval = rval.resolve(i); }

		Files.createDirectories(rval.getParent());
		Files.writeString(rval, parts[parts.length - 1]);
		return rval;
	}


	/**
	 * Creates a directory tree.
	 * @return Returns the root of the tree.
	 * @throws IOException Not expected.
	 */
	private Path _tree() throws IOException
	{
		_file("src", "a.txt");
		_file("src", "b.log");
		_file("src", "sub", "c.txt");
		_file("src", "sub", "deep", "d.txt");

		return _dir.resolve("src");
	}


	/**
	 * Creates a wildcard pattern in a directory; {@link Path#resolve(String)} rejects wildcards on Windows.
	 * @param dir Directory.
	 * @param pattern File name pattern.
	 * @return Returns the pattern.
	 */
	private static String _pattern(Path dir, String pattern)
	{
		return (dir.toString() + dir.getFileSystem().getSeparator() + pattern);
	}


	/**
	 * Lists the names in a directory.
	 * @param dir Directory.
	 * @return Returns the sorted names.
	 * @throws IOException Not expected.
	 */
	private static List<String> _names(Path dir) throws IOException
	{
		try(Stream<Path> s = Files.list(dir))
		{
			return s.map(m -> m.getFileName().toString()).sorted().toList();
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Uses a temporary root in the test directory.
	 */
	@BeforeEach
	public void setUp()
	{
		PathOp.setTempRoot(_dir.resolve("temp"));
	}


	/**
	 * Restores the default temporary root.
	 */
	@AfterEach
	public void tearDown()
	{
		PathOp.setTempRoot(null);
	}


	/**
	 * Files are copied by pattern.
	 * @throws IOException Not expected.
	 */
	@Test
	public void copyFiles() throws IOException
	{
		Path src = _tree();
		Path dst = _dir.resolve("dst");

		FileOp.copyFiles(_pattern(src, "*.txt"), dst);
		assertTrue(Files.exists(dst.resolve("a.txt")));
		assertFalse(Files.exists(dst.resolve("b.log")));
		assertFalse(Files.exists(dst.resolve("sub")));

		FileOp.copyFiles(_pattern(src, "*.txt"), dst, true, true);
		assertEquals("d.txt", Files.readString(dst.resolve("sub").resolve("deep").resolve("d.txt")));
	}


	/**
	 * Existing files are kept without overwrite.
	 * @throws IOException Not expected.
	 */
	@Test
	public void copyFilesNoOverwrite() throws IOException
	{
		Path src = _tree();
		Path target = _file("dst", "a.txt");
		Files.writeString(target, "old");

		assertThrows(FileAlreadyExistsException.class, () -> FileOp.copyFiles(src.resolve("a.txt").toString(), _dir.resolve("dst"), false, false));
		assertEquals("old", Files.readString(target));

		FileOp.copyFiles(src.resolve("a.txt").toString(), _dir.resolve("dst"));
		assertEquals("a.txt", Files.readString(target));
	}


	/**
	 * Single files are copied.
	 * @throws IOException Not expected.
	 */
	@Test
	public void tryCopyFile() throws IOException
	{
		Path a = _file("a.txt");

		assertTrue(FileOp.tryCopyFile(a, _dir.resolve("b.txt"), true));
		assertFalse(FileOp.tryCopyFile(a, _dir.resolve("b.txt"), false));
		assertFalse(FileOp.tryCopyFile(_dir.resolve("missing.txt"), _dir.resolve("c.txt"), true));
	}


	/**
	 * Directories are copied with and without subdirectories.
	 * @throws IOException Not expected.
	 */
	@Test
	public void copyDirectory() throws IOException
	{
		Path dst = _dir.resolve("dst");
		FileOp.copyDirectory(_tree(), dst);

		assertEquals("b.log", Files.readString(dst.resolve("b.log")));
		assertEquals("d.txt", Files.readString(dst.resolve("sub").resolve("deep").resolve("d.txt")));

		Path flat = _dir.resolve("flat");
		FileOp.copyDirectory(_dir.resolve("src"), flat, false, true);
		assertTrue(Files.exists(flat.resolve("a.txt")));
		assertFalse(Files.exists(flat.resolve("sub")));
	}


	/**
	 * A directory is not copied into itself.
	 * @throws IOException Not expected.
	 */
	@Test
	public void copyDirectoryIntoItself() throws IOException
	{
		Path src = _tree();

		assertThrows(IOException.class, () -> FileOp.copyDirectory(src, src.resolve("copy")));
		assertThrows(IOException.class, () -> FileOp.copyDirectory(src, src));
		assertFalse(FileOp.tryCopyDirectory(src, src.resolve("sub").resolve("copy")));
		assertFalse(Files.exists(src.resolve("copy")));

		FileOp.copyDirectory(src, src.resolve("copy"), false, true);
		assertTrue(Files.exists(src.resolve("copy").resolve("a.txt")));
		assertDoesNotThrow(() -> FileOp.copyDirectory(src, Path.of(src + "2")));
	}


	/**
	 * A missing source directory throws.
	 */
	@Test
	public void copyDirectoryMissing()
	{
		assertThrows(NoSuchFileException.class, () -> FileOp.copyDirectory(_dir.resolve("missing"), _dir.resolve("dst")));
		assertFalse(FileOp.tryCopyDirectory(_dir.resolve("missing"), _dir.resolve("dst")));
	}


	/**
	 * Copying continues after errors.
	 * @throws IOException Not expected.
	 */
	@Test
	public void tryCopyDirectoryContinuesAfterError() throws IOException
	{
		Path src = _tree();
		_file("src", "zz", "e.txt");
		Path dst = Files.createDirectories(_dir.resolve("dst"));
		Files.writeString(dst.resolve("sub"), "blocker");

		assertFalse(FileOp.tryCopyDirectory(src, dst));
		assertTrue(Files.exists(dst.resolve("a.txt")));
		assertTrue(Files.exists(dst.resolve("zz").resolve("e.txt")));

		Files.delete(dst.resolve("sub"));
		assertTrue(FileOp.tryCopyDirectory(src, dst));
	}


	/**
	 * Files are deleted by pattern.
	 * @throws IOException Not expected.
	 */
	@Test
	public void delete() throws IOException
	{
		Path src = _tree();

		FileOp.delete(_pattern(src, "*.txt"));
		assertFalse(Files.exists(src.resolve("a.txt")));
		assertTrue(Files.exists(src.resolve("b.log")));
		assertTrue(Files.exists(src.resolve("sub").resolve("c.txt")));

		FileOp.delete(_pattern(src, "*.txt"), true, true);
		assertFalse(Files.exists(src.resolve("sub").resolve("deep").resolve("d.txt")));
		assertTrue(Files.exists(src.resolve("b.log")));
	}


	/**
	 * A missing directory throws unless errors are ignored.
	 */
	@Test
	public void deleteMissing()
	{
		assertThrows(NoSuchFileException.class, () -> FileOp.delete(_pattern(_dir.resolve("missing"), "*.txt")));
		assertDoesNotThrow(() -> FileOp.delete(_pattern(_dir.resolve("missing"), "*.txt"), false, false));
	}


	/**
	 * Directory contents are deleted except the entries to keep.
	 * @throws IOException Not expected.
	 */
	@Test
	public void purgeDirectory() throws IOException
	{
		Path src = _tree();

		assertTrue(FileOp.purgeDirectory(src, "*.LOG", "sub").isEmpty());
		assertEquals((PathOp.isWindows() || PathOp.isMacOS()) ? List.of("b.log", "sub") : List.of("sub"), _names(src));
		assertTrue(Files.exists(src.resolve("sub").resolve("deep").resolve("d.txt")));

		FileOp.purgeDirectory(src);
		assertTrue(_names(src).isEmpty());
	}


	/**
	 * A missing directory throws unless errors are ignored.
	 * @throws IOException Not expected.
	 */
	@Test
	public void purgeDirectoryMissing() throws IOException
	{
		assertTrue(FileOp.purgeDirectory(_dir.resolve("missing"), true).isEmpty());
		assertThrows(NoSuchFileException.class, () -> FileOp.purgeDirectory(_dir.resolve("missing")));
	}


	/**
	 * Temporary directories are created in the temporary root.
	 * @throws IOException Not expected.
	 */
	@Test
	public void createTempPath() throws IOException
	{
		Path a = FileOp.createTempPath();
		Path b = FileOp.createTempPath();

		assertEquals(PathOp.getTempRoot(), a.getParent());
		assertTrue(Files.isDirectory(a));
		assertNotEquals(a, b);
	}


	/**
	 * Old temporary entries are deleted.
	 * @throws IOException Not expected.
	 */
	@Test
	public void cleanupTemporaryPaths() throws IOException
	{
		FileTime old = FileTime.from(Instant.now().minus(Duration.ofHours(2)));

		Path oldDir = FileOp.createTempPath();
		Files.writeString(oldDir.resolve("x.txt"), "x");
		Files.createDirectories(oldDir.resolve("inner"));
		Files.setLastModifiedTime(oldDir, old);

		Path oldFile = PathOp.getTempFile();
		Files.writeString(oldFile, "x");
		Files.setLastModifiedTime(oldFile, old);

		Path fresh = FileOp.createTempPath();
		Files.writeString(fresh.resolve("y.txt"), "y");

		FileOp.cleanupTemporaryPaths();
		assertFalse(Files.exists(oldDir));
		assertFalse(Files.exists(oldFile));
		assertTrue(Files.exists(fresh));

		FileOp.cleanupTemporaryPaths(Duration.ZERO);
		assertFalse(Files.exists(fresh));
	}


	/**
	 * File names are validated for the platform.
	 */
	@Test
	public void validFileName()
	{
		assertTrue(FileOp.validFileName("a.txt"));
		assertTrue(FileOp.validFileName(_dir.resolve("a.txt").toString()));
		assertFalse(FileOp.validFileName(null));
		assertFalse(FileOp.validFileName(" "));
		assertFalse(FileOp.validFileName("a\0b"));
		assertFalse(FileOp.validFileName(_dir.toString() + _dir.getFileSystem().getSeparator()));

		if(PathOp.isWindows())
		{
			assertFalse(FileOp.validFileName("a<b>?*|:.txt"));
			assertFalse(FileOp.validFileName("CON"));
			assertFalse(FileOp.validFileName("nul.txt"));
			assertFalse(FileOp.validFileName("COM1 .log"));
			assertFalse(FileOp.validFileName("a."));
			assertFalse(FileOp.validFileName("a "));
			assertTrue(FileOp.validFileName("CONSOLE.txt"));
		}
		else
		{
			assertTrue(FileOp.validFileName("a<b>?*|:.txt"));
			assertTrue(FileOp.validFileName("CON"));
		}
	}
}
