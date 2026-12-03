# robbiblubber.org Spellbook Core Library for Java

The robbiblubber.org Spellbook Core Library for Java provides support for the
Diabolic Data Notation (ddn), encoding, hashing and encryption algorithms and
a number of utility classes that are widely used in robbiblubber.org software
products. It is the Java counterpart of the .NET Spellbook Core Library: ddn
files, encoded values, hashes and encrypted data can be exchanged between both.

The library targets Java 21 and has no dependencies beyond the JDK. It is a
named module (`org.robbiblubber.spellbook`) and works on the class path as well.

The repository can be found at https://github.com/robbiblubber/Robbiblubber.Spellbook.JAVA.
For general information see http://robbiblubber.org/.

The robbiblubber.org Spellbook Core Library is provided under the MIT license
and may be used without restrictions under the conditions of this license
agreement.


## ddn

ddn is a hierarchical key-value format. It is easy to read and write for
humans and is used for configuration files as well as for data interchange:

```
// application settings
title = Spellbook Sample;
started = 2026-10-19 08:15:30.000+02:00;
recent = c:\\data\\a.txt, c:\\data\\b.txt;

window
{
    size = 800, 600;
}

backup
{
    day = FRIDAY;
}
```

Values are terminated by a semicolon, sections enclose their elements in curly
brackets. Special characters are masked with a backslash (`\;`, `\,`, `\=`,
`\{`, `\}`, `\\`, `\/`), `\n` and `\t` stand for line breaks and tabs, `\_`
for spaces at the beginning or end of a value and `\0` for NULL. Comments
start with `//` or are enclosed in `/* */`.
The complete format is described in the [ddn specification](ddn.md).


### Reading and writing

A document is opened with `Ddn.open()` or created from text with
`Ddn.create()`. Elements are addressed by paths; `get(path)` returns an
element, its typed getters return the value:

```java
import org.robbiblubber.spellbook.ddn.Ddn;
import org.robbiblubber.spellbook.ddn.DdnElement;

DdnElement cfg = Ddn.openOrEmpty(Path.of("settings.ddn"));    // empty document if the file is missing

String title = cfg.get("title").getString();                   // "" if missing
int[] size = cfg.get("window/size").getIntArray();             // empty array if missing
List<String> recent = cfg.get("recent").getStringList();
DayOfWeek day = cfg.get("backup/day").getEnum(DayOfWeek.class, DayOfWeek.SUNDAY);
LocalDateTime started = cfg.get("started").get(LocalDateTime.class);   // local time
Integer retries = cfg.get("network/retries").get(Integer.class);       // null if missing or invalid

cfg.get("window").get("size").set(new int[] { 1024, 768 });    // creates missing sections
cfg.set("backup/day", DayOfWeek.MONDAY);                       // written as name, read from name or number
cfg.set("recent", List.of("c:\\data\\c.txt"));
cfg.save(Path.of("settings.ddn"));
```

Reading a path that does not exist never changes the document: the returned
element is added, together with its missing parent sections, only when a value
or a child element is written. `exists()` and `contains()` tell whether an
element is part of the document.

Paths are relative to the element (`a/b`), absolute paths start at the root
(`/a/b`), `.` is the element itself and `..` its parent. `element()` gets a
child by its plain name, for names that contain a slash.


### Values

Values are converted independently of the locale. Supported types are
strings, characters, Booleans, all numeric types including `BigInteger` and
`BigDecimal`, enums, `LocalDateTime`, `OffsetDateTime`, `ZonedDateTime`,
`Instant`, `LocalDate`, `LocalTime`, `Duration`, `UUID`, `URI`, `Path` and
classes with `valueOf(String)`, `parse(...)`, `fromString(String)` or a
`String` constructor. Arrays, lists, sets and other collections of these types
are written as comma-separated ddn arrays.

- Timestamps are written as `yyyy-MM-dd HH:mm:ss.SSS+hh:mm`; all parts except
  the date may be omitted when reading. A `LocalDateTime` is a time of the
  system time zone; timestamps with a time zone are converted to it.
- `Duration` uses the .NET `TimeSpan` format (`[-][d.]hh:mm:ss[.fffffff]`),
  floating point numbers the shortest round-trip form of .NET (`1E+15`).
- Booleans are written as `true` and `false`; `yes`, `no`, `on`, `off` and
  numbers are read as well.
- Enums are written as names; names regardless of case and ordinals are read.
- `getString()`, `getInt()`, `getLong()`, `getDouble()` and `getBoolean()`
  return `""`, 0 or `false` for NULL, missing and invalid values, the
  overloads with a parameter return the given default. The array getters and
  `getStringList()` return empty arrays and lists.
- `get(Class)` returns `null`, `get(Class, default)` the given default and
  `tryGet(Class)` an `Optional`. `getList(Class)` reads a list of any scalar
  type, and `get(Type)` accepts generic types such as `List<Integer>` taken
  from a field or parameter.


### Working with elements

```java
DdnElement doc = Ddn.create("a = 1; s { x = 1; t { } }");

for(DdnElement i: doc.get("s").getSections()) { System.out.println(i.getPath()); }   // /s/t
for(DdnElement i: doc.getValues()) { System.out.println(i.getName() + " = " + i.getValue()); }

doc.get("s/x").setName("y");                    // rename
doc.get("s/y").moveTo(doc.get("other"));        // move, creating the target section
doc.get("s").copyTo(doc.get("backup"));         // deep copy
doc.remove("a");
doc.merge(Ddn.open(Path.of("defaults.ddn")));   // values of the defaults replace existing values

DdnElement copy = doc.clone();
```

Child elements keep the order in which they have been added or read. When
parsing, a value that is defined twice replaces the earlier value and a section
that is defined twice is merged; `getParsedDuplicates()` lists these elements.


### Formatting and encoding

`Ddn.Options` controls the output: multi-line output, section spacing,
ordering (alphabetical with numeric comparison of numbers, values before
sections), NULL elements, indentation and line breaks. Options are immutable;
the `with` methods return modified copies. `Ddn.Options.SINGLE_LINE` writes a
document in one line, which is useful for data interchange.

With an `Encoder` the whole document is encoded, compressed or encrypted:

```java
Ddn.Options secret = new Ddn.Options(new AESGCM("my secret"));

cfg.save(Path.of("settings.dat"), secret);
DdnElement read = Ddn.open(Path.of("settings.dat"), secret);

String compact = cfg.toString(GZip.BASE64);
doc.save(file, Ddn.Options.DEFAULT.withOrdered(false).withNewLine("\n"));
```

Files are written as UTF-8 with byte order mark, like the .NET library, and
replaced atomically. Byte order marks are removed when reading.


### Serialization

`Ddn.serialize()` writes an object into a section, `Ddn.deserialize()`
creates an object from a section and `Ddn.deserializeInto()` fills an
existing one. Bean properties with a getter (`getX()`, `isX()` for Booleans)
and a setter of any accessibility are serialized, getter-only collections and
maps are filled, and records are written with all their components; nested
objects become sections, lists use the item index as the element name and
maps use the key. Lists of scalar values are written as ddn arrays.

```java
public record Size(int width, int height) {}

public class Connection
{
    private String _host = "localhost";
    private int _port = 1521;
    private String _password;

    public String getHost() { return _host; }
    public void setHost(String value) { _host = value; }
    public int getPort() { return _port; }
    public void setPort(int value) { _port = value; }
    @DdnIgnore public String getPassword() { return _password; }
    public void setPassword(String value) { _password = value; }
}

Ddn.serialize(settings).save(Path.of("settings.ddn"));
Settings copy = Ddn.deserialize(Settings.class, Ddn.open(Path.of("settings.ddn")));
```

Elements that are missing keep the values the object already has, so default
values survive and old files keep working when new properties are added.
Element names are matched exactly first, then ignoring case. Classes need a
parameterless constructor (of any accessibility) or a constructor whose
parameter names match the members (compile with `-parameters`); records are
created through their canonical constructor.

`DdnElement.set()` and `get(Class)` serialize complex types as well:

```java
DdnElement cfg = Ddn.create();
cfg.set("app/settings", settings);

Connection c = cfg.get("app/settings/connections/main").get(Connection.class);
```

Annotations control what is serialized:

- `@DdnIgnore` excludes a property (on the getter, the setter or its field `x`
  or `_x`), a field or a record component.
- `@DdnSerialize` includes a field, a non-public property or a method, and can
  set the element name and the direction (`INBOUND`, `OUTBOUND`). A method
  without parameters provides a value, a method with one parameter receives it.
- `@DdnSerializable` on a class selects fields (`fields = true`) and
  non-public members (`nonPublic = true`) for the whole class. Leading
  underscores are removed from field names (`_name` becomes `name`).

Type names are not written by default. For polymorphic members they can be
enabled with `DdnSerializationOptions`; `AUTO` writes a `$type` element only
where the object type differs from the declared type, `ALL` writes it for
every object. Type names are read unless the handling is `NONE`, and the type
must be assignable to the declared type. Keep `NONE` for untrusted input.

```java
DdnSerializationOptions options = DdnSerializationOptions.DEFAULT.withTypeNames(DdnTypeNameHandling.AUTO);

DdnElement data = Ddn.serialize(zoo, options);
Zoo copy = Ddn.deserialize(Zoo.class, data, options);
```

Custom serializers handle types that need a special format, including their
subclasses. They implement `DdnSerializer` or are registered with lambdas;
serializers annotated with `@DdnCustomSerializer` are registered by
`Ddn.discover(classes)`, and serializers provided as services
(`provides org.robbiblubber.spellbook.ddn.DdnSerializer with ...`) by
`Ddn.discover(ClassLoader)` or `Ddn.discover(ModuleLayer)`. The
`DdnSerializationContext` passed to a serializer serializes nested values and
applies the default member serialization (`serializeMembers()`,
`deserializeMembers()`).

```java
Ddn.registerSerializer(Color.class, (v, elm, ctx) -> elm.setValue(v.toHex()),
                                    (elm, existing, ctx) -> Color.fromHex(elm.getString()));
```

In named modules, open the packages of serialized classes to the library, for
example `opens com.example.model to org.robbiblubber.spellbook;`. Public
members of public classes in exported packages work without it.


## Encoding

Encoders implement `Encoder` and convert bytes, strings and numbers to text
and back. They produce the same output as the .NET library; numbers are
converted to bytes in little-endian order, like `BitConverter`.

- `Base62` and `InvertedBase62` use digits and letters only, so the result can
  be used in file names, URLs and identifiers. `BaseN` encodes to any base from
  2 to 256 with a custom alphabet.
- `Base64` writes standard Base64 without padding by default; `Base64.URL`
  writes the URL-safe alphabet. Both alphabets are read.
- `Hex` writes lower case hexadecimal digits, `Hex.UPPER` upper case.
- `PlainText` leaves text unchanged and writes numbers as decimal text.
- `GZip` compresses data and encodes it with another encoder.

Each encoder has a default instance (`DEFAULT`) and static shortcuts:

```java
String id = Base62.fromString("Hello");           // "5TP3P3v"
String text = Base62.decode(id);                  // "Hello"
String n = Base62.fromInt(123456789);             // "Okm0t"
int i = Base62.toInt(n);

byte[] key = Hex.toBytes("00ff10");
String url = Base64.URL.encodeBytes(key);         // "AP8Q"
String s = Base64.fromString("Hello", true);      // "SGVsbG8="
String packed = GZip.BASE62.encodeString(longText);
String small = GZip.compress(longText);           // Base64
```

Invalid input throws an `IllegalArgumentException`. Leading zero bytes are
kept, so binary data such as hashes or encrypted data survives a round trip;
`BaseN.encodeNumber()` writes a byte array as a number without them.

Own encoders implement `Encoder` with `getCharset()`, `encode(byte[])` and
`decode(byte[])`, or extend `EncoderBase`; all other methods have default
implementations.


## Hashing

`MD5`, `SHA1`, `SHA256`, `SHA384` and `SHA512` implement `Hash`. Each has
instances for hexadecimal (default), Base64, Base62 and inverted Base62
output:

```java
String h = SHA256.getHash("abc");                     // "ba7816bf…"
String b = SHA256.BASE62.hashString("abc");           // "iDUK5mbj…"
boolean ok = SHA256.BASE62.verify("abc", b);          // constant-time comparison

String file = SHA256.getFileHash(Path.of("setup.exe"));       // file contents
String text = MD5.getFileHash(Path.of("readme.md"), true);    // text with LF line breaks
String data = SHA512.HEX.hashStream(stream);
```

These hashes are fast, which makes them unsuitable for passwords. `Pbkdf2`
hashes passwords with a random salt and many iterations (OWASP defaults) and
stores everything needed for verification in one string:

```java
String stored = Pbkdf2.DEFAULT.hash(password);        // "$pbkdf2-sha256$i=600000$…$…"

if(Pbkdf2.DEFAULT.verify(password, stored))
{
    if(Pbkdf2.DEFAULT.needsRehash(stored)) { stored = Pbkdf2.DEFAULT.hash(password); }
}
```

`Argon2` (RFC 9106) is the modern alternative: it is memory-hard, which makes
attacks with GPUs or special hardware expensive. It implements
`PasswordHasher` as well and writes the PHC format used by the reference
implementation, so hashes can be exchanged with other libraries (e.g.
libsodium, argon2-cffi, Spellbook.NET). The defaults are the OWASP
recommendation (Argon2id, 19 MiB, 2 iterations):

```java
String stored = Argon2.DEFAULT.hash(password);        // "$argon2id$v=19$m=19456,t=2,p=1$…$…"
boolean ok = Argon2.DEFAULT.verify(password, stored);

Argon2 strong = new Argon2(Argon2Type.ARGON2ID, 65536, 3, 4);
Argon2 peppered = new Argon2(Argon2Type.ARGON2ID, 19456, 2, 1, 16, 32, pepper);   // secret key, not stored with the hash

byte[] key = Argon2.deriveKey(Argon2Type.ARGON2ID, pw, salt, 65536, 3, 4, 32);
```

Existing SHA-256 password hashes can be migrated on the next login:

```java
if(SHA256.BASE62.verify(password, stored)) { stored = Argon2.DEFAULT.hash(password); }
```


## Encryption

`AESGCM` encrypts data with AES-GCM. Every message gets a random nonce and
an authentication tag, so modified data or a wrong key is detected. The key is
given directly or derived from a password (PBKDF2-SHA256, 600,000 iterations):

```java
byte[] key = AESGCM.generateKey();                 // 32 random bytes
byte[] enc = AESGCM.encrypt(data, key);
byte[] dec = AESGCM.decrypt(enc, key);             // CryptographicException if modified

String s = AESGCM.encrypt("text", password);       // Base64
String t = AESGCM.decrypt(s, password);

AESGCM cipher = new AESGCM(password, Base62.DEFAULT);     // derives the key once
String a = cipher.encodeString("text");
cfg.save(Path.of("settings.dat"), new Ddn.Options(cipher));    // encrypted ddn file
```

The format is the same as in Spellbook.NET, documented on the class and can
be read with any AES-GCM implementation (WebCrypto, OpenSSL, Python).
`CryptographicException` is an `IllegalArgumentException`.

`FunnelCake` obfuscates data with a secret by XOR with a key stream. It is
simple and easy to port, but it is not secure encryption: the key stream is
the same for every message, and modifications are not detected. Use it to
keep casual readers out of configuration files; its output is identical to
Spellbook.NET and earlier versions.

```java
String o = FunnelCake.BASE62.encodeString("text");
String p = FunnelCake.encrypt("text", "secret", Base64.DEFAULT);
```

Both implement `Encrypter`, which is an `Encoder` with raw `encrypt()` and
`decrypt()` methods.


## String Reader

`StringRdr` reads a string character by character, which is handy for small
parsers. `getPosition()` is the index of the current character (-1 before the
first `read()`):

```java
StringRdr re = new StringRdr("sum(12, x)");

String name = re.readWhile(Character::isLetter);     // "sum"
if(re.tryRead("("))
{
    String arg = re.readTo(",", ")");                // "12", delimiter ","
    re.skipWhiteSpace();
    char c = re.peek();                              // 'x', not read yet
}
```


## String Operations

`StringOp` provides static string methods. Text is compared ordinally,
independent of the locale; numbers in other bases use the alphabet
`0-9a-zA-Z`, so base 62 is compatible with Spellbook.NET.

```java
String pw = StringOp.random(16, StringOp.PASSWORD_ALPHABET);    // cryptographically secure
String id = StringOp.unique();                                  // 24 random alphanumeric characters

String hex = StringOp.toString(255L, 16);            // "ff"
long n = StringOp.parseLong("FF", 16);               // 255; NumberFormatException for invalid digits
String alpha = StringOp.toAlpha(123456789L);         // "8m0Kx"

boolean b = StringOp.toBoolean("Yes");               // true, t, yes, y, on, numbers != 0
boolean m = StringOp.matches("file.txt", false, "*.TXT", "*.doc");
String ext = StringOp.afterFirst("archive.tar.gz", ".");        // "tar.gz"
String r = StringOp.replaceAll("Hello hello", "HELLO", "bye", false);   // "bye bye", no regular expressions
```


## Utility Classes

- `CalendarOp` reads and writes timestamps in the ddn format
  (`2024-05-01 12:00:00.500+02:00`):

  ```java
  String ts = CalendarOp.toTimestamp(LocalDateTime.now());
  LocalDateTime t = CalendarOp.parseLocalTimestamp("2024-05-01T12:00:00.123Z");   // local time
  Optional<OffsetDateTime> o = CalendarOp.tryParseTimestamp("2024-05-01");
  ```
- `PathOp` provides standard paths for configuration and temporary files, and
  `FileOp` copies, deletes and purges files and directories with wildcards.
  The configuration paths are the same as in Spellbook.NET, so Java and .NET
  applications find the same files:

  ```java
  PathOp.initialize("robbiblubber.org/MyApp");
  Path cfg = PathOp.getUserConfigurationPath();       // e.g. %LOCALAPPDATA%\robbiblubber.org\MyApp
  Path tmp = FileOp.createTempPath();                 // below java.io.tmpdir/robbiblubber.org
  FileOp.copyDirectory(source, target);               // IOException if target is inside source
  FileOp.delete("logs/*.log");
  FileOp.cleanupTemporaryPaths();                     // removes temporary entries older than one hour
  ```
