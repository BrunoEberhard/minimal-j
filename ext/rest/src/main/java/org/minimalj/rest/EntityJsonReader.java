package org.minimalj.rest;

import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.minimalj.frontend.impl.json.JsonReader;
import org.minimalj.model.properties.FieldProperty;
import org.minimalj.model.properties.Properties;
import org.minimalj.model.properties.Property;
import org.minimalj.util.CloneHelper;
import org.minimalj.util.FieldUtils;
import org.minimalj.util.GenericUtils;
import org.minimalj.util.IdUtils;
import org.minimalj.util.StringUtils;

@SuppressWarnings({ "rawtypes", "unchecked" })
public class EntityJsonReader {

	public static <T> T read(Class<T> clazz, String input) {
		if (StringUtils.isEmpty(input)) {
			return null;
		}
		Map<String, Object> values = (Map<String, Object>) JsonReader.read(input);
		return convert(clazz, values);
	}

	public static <T> T read(Class<T> clazz, InputStream inputStream) {
		Map<String, Object> values = (Map<String, Object>) JsonReader.read(inputStream);
		return convert(clazz, values);
	}

	public static <T> T read(T entity, String input) {
		if (StringUtils.isEmpty(input)) {
			return entity;
		}
		Map<String, Object> values = (Map<String, Object>) JsonReader.read(input);
		return convert(entity, values);
	}

	public static <T> T read(T entity, InputStream inputStream) {
		Map<String, Object> values = (Map<String, Object>) JsonReader.read(inputStream);
		return convert(entity, values);
	}

	private static <T> List<T> convertList(Class<T> clazz, List list) {
		List convertedList = new ArrayList<>();
		for (Object item : list) {
			convertedList.add(convert(clazz, item));
		}
		return convertedList;
	}

	// only works with eclipse compiler
	// private static <T extends Enum> void convertEnumSet(Set<T> set, Class<T>
	// clazz, List list) {
	private static void convertEnumSet(Set set, Class clazz, List list) {
		set.clear();
		for (Object item : list) {
			set.add(Enum.valueOf(clazz, (String) item));
		}
	}

	private static <T> T convert(Class<T> clazz, Object values) {
		if (clazz == String.class) {
			return (T) values;
		} else {
			return convert(clazz, (Map<String, Object>) values);
		}
	}

	private static <T> T convert(Class<T> clazz, Map<String, Object> values) {
		if (clazz.isRecord()) {
			return convertRecord(clazz, values);
		}
		T entity = clazz == Map.class ? (T) new LinkedHashMap() : CloneHelper.newInstance(clazz);
		return convert(entity, values);
	}

	/**
	 * Records (e.g. transactions) are created with their canonical constructor. Components missing in the input are
	 * null (or the default of a primitive type).
	 */
	private static <T> T convertRecord(Class<T> clazz, Map<String, Object> values) {
		RecordComponent[] components = clazz.getRecordComponents();
		Set<String> names = Arrays.stream(components).map(RecordComponent::getName).collect(Collectors.toSet());
		for (String key : values.keySet()) {
			if (!names.contains(key)) {
				throw unknownField(clazz, key, names);
			}
		}
		Object[] arguments = new Object[components.length];
		Class<?>[] types = new Class<?>[components.length];
		for (int i = 0; i < components.length; i++) {
			RecordComponent component = components[i];
			types[i] = component.getType();
			arguments[i] = convertValue(component.getType(), component.getGenericType(), values.get(component.getName()));
		}
		try {
			Constructor<T> constructor = clazz.getDeclaredConstructor(types);
			constructor.setAccessible(true);
			return constructor.newInstance(arguments);
		} catch (InvocationTargetException x) {
			if (x.getCause() instanceof RuntimeException runtimeException) {
				throw runtimeException;
			}
			throw new RuntimeException(x.getCause());
		} catch (ReflectiveOperationException x) {
			throw new RuntimeException(x);
		}
	}

	private static Object convertValue(Class<?> clazz, Type genericType, Object value) {
		if (value == null) {
			if (clazz == Boolean.TYPE) {
				return false;
			} else if (clazz.isPrimitive()) {
				return convertValue(clazz, genericType, 0L);
			}
			return null;
		} else if (clazz == List.class || clazz == Set.class) {
			if (!(value instanceof List)) {
				throw new IllegalArgumentException("List expected, not " + value);
			}
			Type elementType = genericType instanceof ParameterizedType parameterized ? parameterized.getActualTypeArguments()[0] : Object.class;
			Class<?> elementClass = elementType instanceof Class<?> c ? c : (Class<?>) ((ParameterizedType) elementType).getRawType();
			List<Object> list = new ArrayList<>();
			for (Object element : (List<?>) value) {
				list.add(convertValue(elementClass, elementType, element));
			}
			return clazz == Set.class ? new java.util.LinkedHashSet<>(list) : list;
		} else if (IdUtils.hasId(clazz) && !(value instanceof Map)) {
			Object idOnly = CloneHelper.newInstance(clazz);
			IdUtils.setId(idOnly, convertId(clazz, value));
			return idOnly;
		} else if (value instanceof Map map) {
			return convert(clazz, map);
		} else if (value instanceof String s) {
			return clazz == String.class ? s : parse(s, clazz);
		} else if (value instanceof Number number) {
			if (clazz == BigDecimal.class) {
				return value instanceof Double d ? BigDecimal.valueOf(d) : BigDecimal.valueOf(number.longValue());
			} else if (clazz == Integer.class || clazz == Integer.TYPE) {
				return number.intValue();
			} else if (clazz == Long.class || clazz == Long.TYPE) {
				return number.longValue();
			} else if (clazz == Double.class || clazz == Double.TYPE) {
				return number.doubleValue();
			}
			throw new IllegalArgumentException("Number not allowed for " + clazz.getSimpleName() + ": " + value);
		} else if (value instanceof Boolean && (clazz == Boolean.class || clazz == Boolean.TYPE)) {
			return value;
		}
		throw new IllegalArgumentException("Value not allowed for " + clazz.getSimpleName() + ": " + value);
	}

	private static IllegalArgumentException unknownField(Class<?> clazz, String key, Collection<String> allowed) {
		return new IllegalArgumentException("Unknown field " + key + " in " + clazz.getSimpleName() + ", allowed: " + String.join(", ", allowed));
	}

	private static Map convertMap(List<Object> genericClasses, Map input) {
		if (genericClasses.get(1) instanceof List innerGenericClasses) {
			return ((Map<String, Map>) input).entrySet().stream() //
					.collect(Collectors.toMap(e -> (String) e.getKey(), e -> convertMap(innerGenericClasses, e.getValue())));
		} else if (genericClasses.get(1) instanceof Class clazz) {
			return ((Map<String, Map<String, Map>>) input).entrySet().stream() //
					.collect(Collectors.toMap(e -> (String) e.getKey(), e -> convert(clazz, e.getValue())));
		} else {
			throw new IllegalArgumentException("" + genericClasses);
		}
	}

	// FieldUtils returns null for an unknown enum value, the caller should know about it
	private static Object parse(String s, Class<?> clazz) {
		Object value = FieldUtils.parse(s, clazz);
		if (value == null && clazz.isEnum() && !StringUtils.isEmpty(s)) {
			String allowed = Arrays.stream(clazz.getEnumConstants()).map(e -> ((Enum<?>) e).name()).collect(Collectors.joining(", "));
			throw new IllegalArgumentException("Unknown value '" + s + "' for " + clazz.getSimpleName() + ", allowed: " + allowed);
		}
		return value;
	}

	// JSON numbers are read as Long or Double, ids can also be given as String
	private static Object convertId(Class<?> clazz, Object value) {
		return value instanceof String s ? IdUtils.parseId(clazz, s) : IdUtils.convertId(clazz, value);
	}

	private static List<String> writableFields(Map<String, Property> properties) {
		return properties.entrySet().stream()
				.filter(e -> !(e.getValue() instanceof FieldProperty fieldProperty && fieldProperty.isTransient()))
				.map(Map.Entry::getKey).collect(Collectors.toList());
	}

	private static <T> T convert(T entity, Map<String, Object> values) {
		Map<String, Property> properties = Properties.getProperties(entity.getClass());
		for (Map.Entry<String, Object> entry : values.entrySet()) {
			String key = entry.getKey();
			Object value = entry.getValue();
			if (key.equals("enum")) {
				key = "eNum";
			} else if (key.equals("id")) {
				IdUtils.setId(entity, convertId(entity.getClass(), value));
				continue;
			}
			Property property = properties.get(key);
			if (property == null) {
				// getter / setter pairs
				property = Properties.getMethodProperty(entity.getClass(), key);
				if (property == null) {
					throw unknownField(entity.getClass(), key, writableFields(properties));
				}
			} else if (property instanceof FieldProperty fieldProperty && fieldProperty.isTransient()) {
				throw new IllegalArgumentException("Field " + key + " of " + entity.getClass().getSimpleName() + " is transient and cannot be set");
			}
			var propertyClazz = property.getClazz();
			if (IdUtils.hasId(propertyClazz)) {
				if (value instanceof Map map) {
					value = convert(propertyClazz, map);
					property.setValue(entity, value);
				} else {
					var idOnly = CloneHelper.newInstance(propertyClazz);
					IdUtils.setId(idOnly, convertId(propertyClazz, value));
					property.setValue(entity, idOnly);
				}
			} else if (propertyClazz == List.class) {
				if (!(value instanceof List)) {
					System.out.println(property.getDeclaringClass().getSimpleName() + "." + property.getName() + " must be list, but is " + value);
				}
				List list = (List) value;
				value = convertList(property.getGenericClass(), list);
				property.setValue(entity, value);
			} else if (propertyClazz == Set.class) {
				Set set = (Set) property.getValue(entity);
				convertEnumSet(set, property.getGenericClass(), (List) value);
			} else if (value instanceof String s) {
				value = parse(s, propertyClazz);
				property.setValue(entity, value);
			} else if (value instanceof Double d) {
				if (propertyClazz == BigDecimal.class) {
					property.setValue(entity, BigDecimal.valueOf(d));
				} else if (propertyClazz == Long.class) {
					property.setValue(entity, d.longValue());
				} else if (propertyClazz == Integer.class) {
					property.setValue(entity, d.intValue());
				}
			} else if (value instanceof Long l) {
				if (propertyClazz == Integer.class || propertyClazz == Integer.TYPE) {
					property.setValue(entity, l.intValue());
				} else if (propertyClazz == Long.class) {
					property.setValue(entity, value);
				} else if (propertyClazz == BigDecimal.class) {
					property.setValue(entity, BigDecimal.valueOf(l));
				}
			} else if (value instanceof Boolean) {
				property.setValue(entity, value);
			} else if (value instanceof Map map) {
				if (property instanceof FieldProperty fieldProperty) {
					List<Object> genericClasses = GenericUtils.getGenericClasses(fieldProperty.getDeclaringClass(), fieldProperty.getField());
					Object existing = property.getValue(entity);
					if (genericClasses != null) {
						// with this Map<String, Map<String, CLAZZ>> works
						value = convertMap(genericClasses, map);
					} else if (existing != null && !(existing instanceof Map)) {
						// embedded object: only the given fields change
						convert(existing, map);
						continue;
					} else {
						Class c2 = propertyClazz;
						value = convert(c2, map);
					}
				}
				property.setValue(entity, value);
			}
		}
		return entity;
	}

}
