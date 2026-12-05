package org.minimalj.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

/**
 * Round-trip tests for {@link EntityWriter} and {@link EntityReader}.
 */
public class EntityReaderWriterTest {

	public enum Color { RED, GREEN, BLUE }

	public static class Address {
		public String street;
		public Integer number;
	}

	public static class Simple {
		public String name;
		public Integer integer;
		public int primitiveInt;
		public Long longBoxed;
		public long primitiveLong;
		public Boolean flag;
		public boolean primitiveFlag;
		public LocalDate date;
		public LocalTime time;
		public LocalDateTime dateTime;
		public Color color;
		public Object id;
		public Address address;
		public BigDecimal amount;
	}

	public static class Base {
		public String baseName;
	}

	public static class Derived extends Base {
		public String derivedName;
	}

	public static class Item {
		public String text;
		public int quantity;
	}

	public static class WithList {
		public String title;
		public List<Item> items;
	}

	public static class WithBasicLists {
		public List<Integer> numbers;
		public List<Color> colors;
		public List<LocalDate> dates;
	}

	public static class WithNullList {
		public List<Item> items;
	}

	public static class WithDecimals {
		public List<BigDecimal> amounts;
	}

	public static class WithStringList {
		public List<String> strings;
	}

	public static class WithSet {
		public Set<Color> colors = new HashSet<>();
	}

	public static class WithBytes {
		public byte[] data;
	}

	public static class WithArrays {
		public int[] ints;
		public String[] strings;
		public Item[] items;
	}

	public static class WithDefaults {
		public String name = "default";
		public Color color = Color.BLUE;
	}

	// ---------- helpers ----------

	private static byte[] write(Object object) throws IOException {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		EntityWriter writer = new EntityWriter(baos);
		writer.write(object);
		return baos.toByteArray();
	}

	private static Object read(byte[] bytes) throws IOException {
		return new EntityReader(new ByteArrayInputStream(bytes)).read();
	}

	private static Object roundTrip(Object object) throws IOException {
		return read(write(object));
	}

	private static Simple filledSimple() {
		Simple s = new Simple();
		s.name = "Minimal-J";
		s.integer = 42;
		s.primitiveInt = -7;
		s.longBoxed = 1234567890123L;
		s.primitiveLong = Long.MIN_VALUE;
		s.flag = Boolean.TRUE;
		s.primitiveFlag = true;
		s.date = LocalDate.of(2024, 2, 29);
		s.time = LocalTime.of(13, 45, 10, 123456789);
		s.dateTime = LocalDateTime.of(1999, 12, 31, 23, 59, 59);
		s.color = Color.GREEN;
		s.id = "entity-id-1";
		s.address = new Address();
		s.address.street = "Main Street";
		s.address.number = 7;
		s.amount = new BigDecimal("1234.50");
		return s;
	}

	// ---------- simple values ----------

	@Test
	public void testSimpleEntityRoundTrip() throws IOException {
		Simple original = filledSimple();
		Simple copy = (Simple) roundTrip(original);

		Assert.assertEquals(original.name, copy.name);
		Assert.assertEquals(original.integer, copy.integer);
		Assert.assertEquals(original.primitiveInt, copy.primitiveInt);
		Assert.assertEquals(original.longBoxed, copy.longBoxed);
		Assert.assertEquals(original.primitiveLong, copy.primitiveLong);
		Assert.assertEquals(original.flag, copy.flag);
		Assert.assertEquals(original.primitiveFlag, copy.primitiveFlag);
		Assert.assertEquals(original.date, copy.date);
		Assert.assertEquals(original.time, copy.time);
		Assert.assertEquals(original.dateTime, copy.dateTime);
		Assert.assertEquals(original.color, copy.color);
		Assert.assertEquals(original.id, copy.id);
		Assert.assertEquals(original.address.street, copy.address.street);
		Assert.assertEquals(original.address.number, copy.address.number);
		Assert.assertEquals(original.amount, copy.amount);
	}

	@Test
	public void testNullValues() throws IOException {
		Simple copy = (Simple) roundTrip(new Simple());

		Assert.assertNull(copy.name);
		Assert.assertNull(copy.integer);
		Assert.assertEquals(0, copy.primitiveInt);
		Assert.assertNull(copy.longBoxed);
		Assert.assertEquals(0L, copy.primitiveLong);
		Assert.assertNull(copy.flag);
		Assert.assertFalse(copy.primitiveFlag);
		Assert.assertNull(copy.date);
		Assert.assertNull(copy.time);
		Assert.assertNull(copy.dateTime);
		Assert.assertNull(copy.color);
		Assert.assertNull(copy.id);
		Assert.assertNull(copy.address);
		Assert.assertNull(copy.amount);
	}

	@Test
	public void testBigDecimalVariants() throws IOException {
		BigDecimal[] values = {
				BigDecimal.ZERO,
				new BigDecimal("0.00"),
				new BigDecimal("-12.345"),
				new BigDecimal("1E+3"),
				new BigDecimal("123456789012345678901234567890.123456789"),
		};
		for (BigDecimal value : values) {
			Simple s = new Simple();
			s.amount = value;
			// equals also compares the scale
			Assert.assertEquals("amount " + value, value, ((Simple) roundTrip(s)).amount);
		}
	}

	@Test
	public void testListOfBigDecimals() throws IOException {
		WithDecimals original = new WithDecimals();
		original.amounts = new ArrayList<>();
		original.amounts.add(new BigDecimal("1.10"));
		original.amounts.add(null);
		WithDecimals copy = (WithDecimals) roundTrip(original);
		Assert.assertEquals(original.amounts, copy.amounts);
	}

	@Test
	public void testNullTopLevel() throws IOException {
		Assert.assertNull(roundTrip(null));
	}

	@Test
	public void testEnumValues() throws IOException {
		for (Color color : Color.values()) {
			Simple s = new Simple();
			s.color = color;
			Assert.assertEquals(color, ((Simple) roundTrip(s)).color);
		}
	}

	@Test
	public void testLocalTimeVariants() throws IOException {
		LocalTime[] times = {
				LocalTime.MIDNIGHT,
				LocalTime.of(0, 0, 1),
				LocalTime.of(0, 30, 0),
				LocalTime.of(10, 0, 0),
				LocalTime.of(10, 30, 0),
				LocalTime.of(10, 0, 15),
				LocalTime.of(10, 30, 15),
				LocalTime.of(10, 30, 15, 500),
				LocalTime.of(23, 59, 59, 999_999_999),
		};
		for (LocalTime time : times) {
			Simple s = new Simple();
			s.time = time;
			Assert.assertEquals("time " + time, time, ((Simple) roundTrip(s)).time);
		}
	}

	@Test
	public void testLocalDateTimeVariants() throws IOException {
		LocalDateTime[] dateTimes = {
				LocalDateTime.of(2000, 1, 1, 0, 0),
				LocalDateTime.of(2000, 1, 1, 0, 0, 0, 1),
				LocalDateTime.of(1970, 6, 15, 12, 30, 45, 1000),
		};
		for (LocalDateTime dateTime : dateTimes) {
			Simple s = new Simple();
			s.dateTime = dateTime;
			Assert.assertEquals("dateTime " + dateTime, dateTime, ((Simple) roundTrip(s)).dateTime);
		}
	}

	@Test
	public void testNegativeAndExtremeNumbers() throws IOException {
		Simple s = new Simple();
		s.integer = Integer.MIN_VALUE;
		s.primitiveInt = Integer.MAX_VALUE;
		s.longBoxed = Long.MAX_VALUE;
		Simple copy = (Simple) roundTrip(s);
		Assert.assertEquals(s.integer, copy.integer);
		Assert.assertEquals(s.primitiveInt, copy.primitiveInt);
		Assert.assertEquals(s.longBoxed, copy.longBoxed);
	}

	@Test
	public void testEmptyAndLongStrings() throws IOException {
		Simple s = new Simple();
		s.name = "";
		Assert.assertEquals("", ((Simple) roundTrip(s)).name);

		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 45_000; i++) {
			sb.append((char) ('a' + i % 26));
		}
		s.name = sb.toString();
		Assert.assertEquals(s.name, ((Simple) roundTrip(s)).name);
	}

	@Test
	public void testUnicodeString() throws IOException {
		Simple s = new Simple();
		s.name = "Grüße – 日本語 🙂";
		Assert.assertEquals(s.name, ((Simple) roundTrip(s)).name);
	}

	@Test
	public void testIdIsReadAsString() throws IOException {
		Simple s = new Simple();
		s.id = 4711;
		// id is written as String, so an Integer id comes back as String
		Assert.assertEquals("4711", ((Simple) roundTrip(s)).id);
	}

	// ---------- inheritance ----------

	@Test
	public void testSuperclassFieldsAreWritten() throws IOException {
		Derived d = new Derived();
		d.baseName = "base";
		d.derivedName = "derived";
		Derived copy = (Derived) roundTrip(d);
		Assert.assertEquals("base", copy.baseName);
		Assert.assertEquals("derived", copy.derivedName);
	}

	// ---------- lists ----------

	@Test
	public void testListOfEntities() throws IOException {
		WithList original = new WithList();
		original.title = "order";
		original.items = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			Item item = new Item();
			item.text = "item " + i;
			item.quantity = i * 10;
			original.items.add(item);
		}

		WithList copy = (WithList) roundTrip(original);
		Assert.assertEquals("order", copy.title);
		Assert.assertEquals(3, copy.items.size());
		for (int i = 0; i < 3; i++) {
			Assert.assertEquals("item " + i, copy.items.get(i).text);
			Assert.assertEquals(i * 10, copy.items.get(i).quantity);
		}
	}

	@Test
	public void testEmptyListOfEntities() throws IOException {
		WithList original = new WithList();
		original.title = "empty";
		original.items = new ArrayList<>();
		WithList copy = (WithList) roundTrip(original);
		Assert.assertEquals(0, copy.items.size());
	}

	@Test
	public void testNullListOfEntities() throws IOException {
		// writer writes a single 0 byte for null, reader expects an int size
		WithNullList copy = (WithNullList) roundTrip(new WithNullList());
		Assert.assertNull(copy.items);
	}

	@Test
	public void testListOfStrings() throws IOException {
		WithStringList original = new WithStringList();
		original.strings = new ArrayList<>();
		original.strings.add("a");
		original.strings.add(null);
		original.strings.add("c");
		WithStringList copy = (WithStringList) roundTrip(original);
		Assert.assertEquals(original.strings, copy.strings);
	}

	// ---------- sets and arrays ----------

	@Test
	public void testSetOfEnums() throws IOException {
		WithSet original = new WithSet();
		original.colors.add(Color.RED);
		original.colors.add(Color.BLUE);
		WithSet copy = (WithSet) roundTrip(original);
		Assert.assertEquals(original.colors, copy.colors);
	}

	@Test
	public void testEmptySetOfEnums() throws IOException {
		WithSet copy = (WithSet) roundTrip(new WithSet());
		Assert.assertTrue(copy.colors.isEmpty());
	}

	@Test
	public void testListOfBasicTypes() throws IOException {
		WithBasicLists original = new WithBasicLists();
		original.numbers = new ArrayList<>();
		original.numbers.add(1);
		original.numbers.add(null);
		original.numbers.add(-3);
		original.colors = new ArrayList<>();
		original.colors.add(Color.BLUE);
		original.colors.add(null);
		original.dates = new ArrayList<>();
		original.dates.add(LocalDate.of(2020, 5, 17));
		original.dates.add(null);

		WithBasicLists copy = (WithBasicLists) roundTrip(original);
		Assert.assertEquals(original.numbers, copy.numbers);
		Assert.assertEquals(original.colors, copy.colors);
		Assert.assertEquals(original.dates, copy.dates);
	}

	@Test
	public void testNullSetOfEnums() throws IOException {
		WithSet original = new WithSet();
		original.colors = null;
		WithSet copy = (WithSet) roundTrip(original);
		Assert.assertNull(copy.colors);
	}

	@Test
	public void testByteArray() throws IOException {
		WithBytes original = new WithBytes();
		original.data = new byte[] { 1, 2, 3, -4, 127, -128 };
		WithBytes copy = (WithBytes) roundTrip(original);
		Assert.assertArrayEquals(original.data, copy.data);
	}

	@Test
	public void testArraysOfOtherTypes() throws IOException {
		WithArrays original = new WithArrays();
		original.ints = new int[] { 1, -2, Integer.MAX_VALUE };
		original.strings = new String[] { "a", null, "" };
		Item item = new Item();
		item.text = "in array";
		item.quantity = 5;
		original.items = new Item[] { item, null };

		WithArrays copy = (WithArrays) roundTrip(original);
		Assert.assertArrayEquals(original.ints, copy.ints);
		Assert.assertArrayEquals(original.strings, copy.strings);
		Assert.assertEquals(2, copy.items.length);
		Assert.assertEquals("in array", copy.items[0].text);
		Assert.assertEquals(5, copy.items[0].quantity);
		Assert.assertNull(copy.items[1]);
	}

	@Test
	public void testEmptyAndNullArrays() throws IOException {
		WithArrays original = new WithArrays();
		original.ints = new int[0];
		WithArrays copy = (WithArrays) roundTrip(original);
		Assert.assertEquals(0, copy.ints.length);
		Assert.assertNull(copy.strings);
		Assert.assertNull(copy.items);
	}

	@Test
	public void testNullByteArray() throws IOException {
		WithBytes copy = (WithBytes) roundTrip(new WithBytes());
		Assert.assertNull(copy.data);
	}

	// ---------- reading into pre-initialized fields ----------

	@Test
	public void testDefaultValuesAreOverwritten() throws IOException {
		// fields with initial values in the class must take the written value
		WithDefaults original = new WithDefaults();
		original.name = "changed";
		original.color = Color.RED;
		WithDefaults copy = (WithDefaults) roundTrip(original);
		Assert.assertEquals("changed", copy.name);
		Assert.assertEquals(Color.RED, copy.color);
	}

	@Test
	public void testNullOverDefaultIsRead() throws IOException {
		WithDefaults original = new WithDefaults();
		original.name = null;
		original.color = null;
		WithDefaults copy = (WithDefaults) roundTrip(original);
		Assert.assertNull(copy.name);
		Assert.assertNull(copy.color);
	}

	public static class WithInitializedList {
		public List<Item> items = new ArrayList<>(Collections.singletonList(new Item()));
	}

	@Test
	public void testInitializedListIsReplaced() throws IOException {
		// elements added by the constructor must not remain in the read list
		WithInitializedList original = new WithInitializedList();
		original.items.get(0).text = "written";
		WithInitializedList copy = (WithInitializedList) roundTrip(original);
		Assert.assertEquals(1, copy.items.size());
		Assert.assertEquals("written", copy.items.get(0).text);

		original.items.clear();
		copy = (WithInitializedList) roundTrip(original);
		Assert.assertTrue(copy.items.isEmpty());
	}

	public static class WithImmutableLists {
		public List<Item> empty = Collections.emptyList();
		public List<Item> filled = Collections.singletonList(new Item());
		public List<String> emptyCollection = java.util.Collections.emptyList();
	}

	@Test
	public void testImmutableListIsReplaced() throws IOException {
		WithImmutableLists original = new WithImmutableLists();
		Item item = new Item();
		item.text = "written";
		original.empty = new ArrayList<>(Collections.singletonList(item));
		original.filled = new ArrayList<>();
		List<String> abList = new ArrayList<>();
		abList.add("a");
		abList.add("b");
		original.emptyCollection = new ArrayList<>(abList);

		WithImmutableLists copy = (WithImmutableLists) roundTrip(original);
		Assert.assertEquals(1, copy.empty.size());
		Assert.assertEquals("written", copy.empty.get(0).text);
		Assert.assertTrue(copy.filled.isEmpty());
		Assert.assertEquals(abList, copy.emptyCollection);
	}

	public enum Enum32 { A0, A1, A2, A3, A4, A5, A6, A7, A8, A9, A10, A11, A12, A13, A14, A15, A16, A17, A18, A19, A20, A21, A22, A23, A24, A25, A26, A27, A28, A29, A30, A31 }

	public enum Enum300 { B0, B1, B2, B3, B4, B5, B6, B7, B8, B9, B10, B11, B12, B13, B14, B15, B16, B17, B18, B19, B20, B21, B22, B23, B24, B25, B26, B27, B28, B29, B30, B31, B32, B33, B34, B35, B36, B37, B38, B39, B40, B41, B42, B43, B44, B45, B46, B47, B48, B49, B50, B51, B52, B53, B54, B55, B56, B57, B58, B59, B60, B61, B62, B63, B64, B65, B66, B67, B68, B69, B70, B71, B72, B73, B74, B75, B76, B77, B78, B79, B80, B81, B82, B83, B84, B85, B86, B87, B88, B89, B90, B91, B92, B93, B94, B95, B96, B97, B98, B99, B100, B101, B102, B103, B104, B105, B106, B107, B108, B109, B110, B111, B112, B113, B114, B115, B116, B117, B118, B119, B120, B121, B122, B123, B124, B125, B126, B127, B128, B129, B130, B131, B132, B133, B134, B135, B136, B137, B138, B139, B140, B141, B142, B143, B144, B145, B146, B147, B148, B149, B150, B151, B152, B153, B154, B155, B156, B157, B158, B159, B160, B161, B162, B163, B164, B165, B166, B167, B168, B169, B170, B171, B172, B173, B174, B175, B176, B177, B178, B179, B180, B181, B182, B183, B184, B185, B186, B187, B188, B189, B190, B191, B192, B193, B194, B195, B196, B197, B198, B199, B200, B201, B202, B203, B204, B205, B206, B207, B208, B209, B210, B211, B212, B213, B214, B215, B216, B217, B218, B219, B220, B221, B222, B223, B224, B225, B226, B227, B228, B229, B230, B231, B232, B233, B234, B235, B236, B237, B238, B239, B240, B241, B242, B243, B244, B245, B246, B247, B248, B249, B250, B251, B252, B253, B254, B255, B256, B257, B258, B259, B260, B261, B262, B263, B264, B265, B266, B267, B268, B269, B270, B271, B272, B273, B274, B275, B276, B277, B278, B279, B280, B281, B282, B283, B284, B285, B286, B287, B288, B289, B290, B291, B292, B293, B294, B295, B296, B297, B298, B299 }

	public static class WithEnum32 {
		public Set<Enum32> set = new HashSet<>();
	}

	public static class WithEnum300 {
		public Enum300 value;
		public List<Enum300> values;
	}

	@Test
	public void testSetWithLastOf32Values() throws IOException {
		WithEnum32 original = new WithEnum32();
		original.set.add(Enum32.A31);
		Assert.assertEquals(original.set, ((WithEnum32) roundTrip(original)).set);
	}

	@Test
	public void testSetWithAll32Values() throws IOException {
		WithEnum32 original = new WithEnum32();
		Arrays.stream(Enum32.values()).forEach(e -> original.set.add(e));
		// bit mask is -1
		Assert.assertEquals(original.set, ((WithEnum32) roundTrip(original)).set);
	}

	@Test
	public void testNullSetOf32Values() throws IOException {
		WithEnum32 original = new WithEnum32();
		original.set = null;
		Assert.assertNull(((WithEnum32) roundTrip(original)).set);
	}

	@Test
	public void testEnumWithManyValues() throws IOException {
		for (int ordinal : new int[] { 0, 126, 127, 128, 252, 253, 254, 255, 299 }) {
			WithEnum300 original = new WithEnum300();
			original.value = Enum300.values()[ordinal];
			original.values = new ArrayList<>(Collections.singletonList(Enum300.values()[ordinal]));
			original.values.add(null);
			WithEnum300 copy = (WithEnum300) roundTrip(original);
			Assert.assertEquals(original.value, copy.value);
			Assert.assertEquals(original.values, copy.values);
		}
	}

	// ---------- writer / reader stream symmetry ----------

	@Test
	public void testMultipleObjectsInOneStream() throws IOException {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		EntityWriter writer = new EntityWriter(baos);
		Simple first = filledSimple();
		Item second = new Item();
		second.text = "second";
		second.quantity = 2;
		writer.write(first);
		writer.write(second);
		writer.write(null);

		EntityReader reader = new EntityReader(new ByteArrayInputStream(baos.toByteArray()));
		Simple copyFirst = (Simple) reader.read();
		Item copySecond = (Item) reader.read();
		Assert.assertNull(reader.read());
		Assert.assertEquals(first.name, copyFirst.name);
		Assert.assertEquals("second", copySecond.text);
		Assert.assertEquals(2, copySecond.quantity);
	}
}
