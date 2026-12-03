package org.robbiblubber.spellbook.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;



/**
 * Tests for PathOp.
 */
public class PathOpTest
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
	 * Restores the defaults.
	 */
	@AfterEach
	public void tearDown()
	{
		PathOp.setTempRoot(null);
		PathOp.setApplicationPart(null);
	}


	/**
	 * The default temporary root is "robbiblubber.org" in the system temporary directory.
	 */
	@Test
	public void tempRootDefault()
	{
		PathOp.setTempRoot(null);

		assertEquals(Path.of(System.getProperty("java.io.tmpdir"), "robbiblubber.org"), PathOp.getTempRoot());
		assertTrue(Files.isDirectory(PathOp.getTempRoot()));
	}


	/**
	 * A custom temporary root is created on first access.
	 */
	@Test
	public void tempRootCustom()
	{
		assertFalse(Files.exists(_dir.resolve("temp")));
		assertEquals(_dir.resolve("temp"), PathOp.getTempRoot());
		assertTrue(Files.isDirectory(_dir.resolve("temp")));
	}


	/**
	 * Temporary file names are unique and not created.
	 */
	@Test
	public void getTempFile()
	{
		Path a = PathOp.getTempFile();
		Path b = PathOp.getTempFile(".log");
		Path c = PathOp.getTempFile("txt");

		assertEquals(PathOp.getTempRoot(), a.getParent());
		assertTrue(a.toString().endsWith(".tmp"));
		assertTrue(b.toString().endsWith(".log") && (!b.toString().endsWith("..log")));
		assertTrue(c.toString().endsWith(".txt"));
		assertNotEquals(a, PathOp.getTempFile());
		assertFalse(Files.exists(a));
	}


	/**
	 * The application part extends the configuration paths.
	 * @throws IOException Not expected.
	 */
	@Test
	public void applicationPart() throws IOException
	{
		String part = "spellbook-test-" + UUID.randomUUID();
		PathOp.initialize(part + "\\Tests/ Spellbook /");

		assertEquals(part + "/Tests/Spellbook", PathOp.getApplicationPart());
		Path expected = PathOp.getSystemUserConfigurationPath().resolve(part).resolve("Tests").resolve("Spellbook");
		try
		{
			assertEquals(expected, PathOp.getUserConfigurationPath());
			assertTrue(Files.isDirectory(expected));
			assertEquals(expected.resolve("application.settings"), PathOp.getUserSettingsFile());
		}
		finally
		{
			Files.deleteIfExists(expected);
			Files.deleteIfExists(expected.getParent());
			Files.deleteIfExists(expected.getParent().getParent());
		}

		PathOp.setApplicationPart("");
		assertNull(PathOp.getApplicationPart());
	}


	/**
	 * Setting the application part creates no directories.
	 */
	@Test
	public void applicationPartCreatesNothing()
	{
		String part = "spellbook-test-" + UUID.randomUUID();
		PathOp.setApplicationPart(part);

		assertFalse(Files.exists(PathOp.getSystemUserConfigurationPath().resolve(part)));
		assertFalse(Files.exists(PathOp.getSystemLocalConfigurationPath().resolve(part)));
	}


	/**
	 * Application and library directories exist.
	 */
	@Test
	public void applicationDirectory()
	{
		assertTrue(Files.isDirectory(PathOp.getApplicationDirectory()));
		assertTrue(Files.isDirectory(PathOp.getLibraryDirectory()));
		assertNotNull(PathOp.getApplicationExecutable());
	}
}
