package org.minimalj.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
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
		public List<Item> items = new ArrayList<>(List.of(new Item()));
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
		public List<Item> empty = List.of();
		public List<Item> filled = List.of(new Item());
		public List<String> emptyCollection = java.util.Collections.emptyList();
	}

	@Test
	public void testImmutableListIsReplaced() throws IOException {
		WithImmutableLists original = new WithImmutableLists();
		Item item = new Item();
		item.text = "written";
		original.empty = new ArrayList<>(List.of(item));
		original.filled = new ArrayList<>();
		original.emptyCollection = new ArrayList<>(List.of("a", "b"));

		WithImmutableLists copy = (WithImmutableLists) roundTrip(original);
		Assert.assertEquals(1, copy.empty.size());
		Assert.assertEquals("written", copy.empty.get(0).text);
		Assert.assertTrue(copy.filled.isEmpty());
		Assert.assertEquals(List.of("a", "b"), copy.emptyCollection);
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
