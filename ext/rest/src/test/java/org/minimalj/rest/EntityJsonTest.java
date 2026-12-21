package org.minimalj.rest;

import java.math.BigDecimal;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import org.junit.Assert;
import org.junit.Test;
import org.minimalj.model.annotation.Size;
import org.minimalj.model.annotation.TechnicalField;
import org.minimalj.model.annotation.TechnicalField.TechnicalFieldType;

public class EntityJsonTest {

	@Test
	public void test() {
		TestClass input = new TestClass();
		input.id = UUID.randomUUID().toString();
		input.s = "test";
		input.integer = 42;
		input.i = 4711;
		input.l = 424242424242L;
		input.b = true;
		input.b2 = null;
		input.primitivBoolean = false;
		input.bigDecimal = new BigDecimal("47.11");
		input.testEnum = TestEnum.B;
		input.testEnums.add(TestEnum.A);
		input.testEnums.add(TestEnum.D);
		input.createUser = "test";
		String json = EntityJsonWriter.write(input, false);
		
		TestClass output = EntityJsonReader.read(TestClass.class, json);
		Assert.assertEquals(input.id, output.id);
		Assert.assertEquals(input.s, output.s);
		Assert.assertEquals(input.integer, output.integer);
		Assert.assertEquals(input.i, output.i);
		Assert.assertEquals(input.l, output.l);
		Assert.assertEquals(input.b, output.b);
		Assert.assertEquals(input.b2, output.b2);
		Assert.assertEquals(input.primitivBoolean, output.primitivBoolean);
		Assert.assertTrue(input.bigDecimal.compareTo(output.bigDecimal) == 0);
		Assert.assertEquals(input.testEnum, output.testEnum);
		Assert.assertEquals(input.testEnums, output.testEnums);
		Assert.assertNull(output.createUser);
		
		json = EntityJsonWriter.write(input, true);
		output = EntityJsonReader.read(TestClass.class, json);
		Assert.assertEquals(input.createUser, output.createUser);
	}
	
	@Test
	public void record() {
		TestRecord output = EntityJsonReader.read(TestRecord.class, "{\"text\": \"a\", \"amount\": 2.5, \"count\": 3, \"entity\": {\"s\": \"b\"}, \"list\": [{\"s\": \"c\"}]}");
		Assert.assertEquals("a", output.text());
		Assert.assertTrue(new BigDecimal("2.5").compareTo(output.amount()) == 0);
		Assert.assertEquals(3, output.count());
		Assert.assertEquals("b", output.entity().s);
		Assert.assertEquals("c", output.list().get(0).s);
		Assert.assertNull(output.missing());
	}

	@Test(expected = IllegalArgumentException.class)
	public void unknownFieldInRecord() {
		EntityJsonReader.read(TestRecord.class, "{\"txt\": \"a\"}");
	}

	@Test(expected = IllegalArgumentException.class)
	public void unknownField() {
		EntityJsonReader.read(TestClass.class, "{\"unknown\": \"a\"}");
	}

	@Test
	public void integerId() {
		IntegerIdEntity output = EntityJsonReader.read(IntegerIdEntity.class, "{\"id\": 7, \"parent\": 8}");
		Assert.assertEquals(Integer.valueOf(7), output.id);
		Assert.assertEquals(Integer.valueOf(8), output.parent.id);
		output = EntityJsonReader.read(IntegerIdEntity.class, "{\"id\": \"9\", \"parent\": {\"id\": \"10\"}}");
		Assert.assertEquals(Integer.valueOf(9), output.id);
		Assert.assertEquals(Integer.valueOf(10), output.parent.id);
	}

	@Test(expected = IllegalArgumentException.class)
	public void unknownEnumValue() {
		EntityJsonReader.read(TestClass.class, "{\"testEnum\": \"X\"}");
	}

	@Test
	public void mergeEmbedded() {
		EmbeddingEntity entity = new EmbeddingEntity();
		entity.embedded.a = "a";
		entity.embedded.b = "b";
		EntityJsonReader.read(entity, "{\"embedded\": {\"b\": \"c\"}}");
		Assert.assertEquals("a", entity.embedded.a);
		Assert.assertEquals("c", entity.embedded.b);
	}

	public static class EmbeddingEntity {
		public Integer id;
		public final Embedded embedded = new Embedded();
	}

	public static class Embedded {
		@Size(10)
		public String a, b;
	}

	public static class IntegerIdEntity {
		public Integer id;
		public IntegerIdEntity parent;
	}

	public record TestRecord(String text, BigDecimal amount, int count, TestClass entity, java.util.List<TestClass> list, String missing) {
	}

	public static class TestClass {
		
		public Object id;
		public String s;
		public Integer integer;
		public int i;
		public Long l;
		public Boolean b;
		public Boolean b2;
		public boolean primitivBoolean;
		public BigDecimal bigDecimal;
		public TestEnum testEnum;
		public Set<TestEnum> testEnums = new TreeSet<>();
		@TechnicalField(TechnicalFieldType.CREATE_USER)
		public String createUser;
	}
	
	public static enum TestEnum {
		A, B, C, D;
	}
}
