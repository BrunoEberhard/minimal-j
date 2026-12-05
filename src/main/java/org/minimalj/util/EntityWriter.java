package org.minimalj.util;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.minimalj.model.EnumUtils;
import org.minimalj.model.properties.FlatProperties;


public class EntityWriter {

	private final DataOutputStream dos;
	
	public EntityWriter(OutputStream outputStream) {
		dos = new DataOutputStream(outputStream);
	}
	
	private void writeObject(Object object) throws IOException {
		Class<?> clazz = object.getClass();
		while (clazz != null) {
			Field[] fields = clazz.getDeclaredFields();
			Arrays.sort(fields, new FlatProperties.FieldComparator());
			for (Field field : fields) {
				if (FieldUtils.isTransient(field) || FieldUtils.isStatic(field)) continue;
				Object value = null;
				try {
					field.setAccessible(true);
					value = field.get(object);
				} catch (IllegalArgumentException | IllegalAccessException e) {
					e.printStackTrace();
				}
				Class<?> fieldClass = field.getType();
				if (fieldClass == Object.class && "id".equals(field.getName())) {
					// id values are serialized as String
					fieldClass = String.class;
					value = value != null ? value.toString() : null;
				}
				if (value == null && (List.class.isAssignableFrom(fieldClass) || fieldClass.isArray())) {
					// -1 marks a null list or array (an empty one is written as 0)
					dos.writeInt(-1);
					continue;
				}
				if (!writeValue(value, fieldClass)) {
					writeIfNotNull(value);	
				}
			}
			clazz = clazz.getSuperclass();
		}
	}

	private void writeIfNotNull(Object value) throws IOException {
		if (value == null) {
			dos.write(0);
		} else if (!writeValue(value, value.getClass())) {
			// entity: marker 1 followed by its fields. Basic values write their own marker.
			dos.write(1);
			writeObject(value);
		}
	}

	public boolean writeValue(Object value, Class<?> clazz) throws IOException {
		if (value == null) {
    		dos.write(0);
    		return true;
		}

		if (clazz == String.class) {
			writeString((String) value);
		} else if (clazz == BigDecimal.class) {
			// as String, keeps the scale. The chunk count of the String is the marker
			writeString(value.toString());
		} else  if (clazz == Byte.TYPE) {
			dos.write((Byte) value);
		} else if (clazz == Short.TYPE) {
			dos.writeShort((Short) value);
		} else if (clazz == Integer.TYPE) {
			dos.writeInt((Integer) value);
		} else if (clazz == Long.TYPE) {
			dos.writeLong((Long) value);
		} else if (clazz == Boolean.TYPE) {
			dos.write(((boolean) value) ? 1 : 0);
		} else if (clazz == Byte.class) {
			dos.write(1);
			dos.write((Byte) value);
		} else if (clazz == Short.class) {
			dos.write(1);
			dos.writeShort((Short) value);
		} else if (clazz == Integer.class) {
			dos.write(1);
			dos.writeInt((Integer) value);
		} else if (clazz == Long.class) {
			dos.write(1);
			dos.writeLong((Long) value);
		} else if (clazz == Boolean.class) {
			dos.write(1);
			dos.write((Boolean) value ? 1 : 0);
		} else if (clazz == List.class) {
			@SuppressWarnings("rawtypes")
			List list = (List) value;
			dos.writeInt(list.size());
			for (Object o : list) {
				writeIfNotNull(o);
			}
		} else if (clazz.isArray()) {
			int arrayLength = Array.getLength(value);
			dos.writeInt(arrayLength);
			for (int i = 0; i<arrayLength; i++) {
				writeIfNotNull(Array.get(value, i));
			}
		} else if (value instanceof Set<?>) {
			// marker needed: with an enum of 32 values every int is a valid bit mask
			dos.write(1);
			dos.writeInt(EnumUtils.getInt((Set<?>) value));
		} else if (value instanceof LocalDate) {
			dos.write(1); // ok, year is probably not 0 but still
			write((LocalDate) value);
		} else if (value instanceof LocalTime) {
			dos.write(1);
			write((LocalTime) value);
		} else if (value instanceof LocalDateTime) {
			dos.write(1);
			write((LocalDateTime) value);
		} else if (Enum.class.isAssignableFrom(clazz)) {
			writeEnum((Enum<?>) value);
		} else {
			return false;
		}
		return true;
	}

	/**
	 * ordinal + 1 as unsigned byte (0 is null). Larger ordinals as 255 followed by the ordinal as int.
	 */
	private void writeEnum(Enum<?> value) throws IOException {
		int ordinal = value.ordinal();
		if (ordinal < 254) {
			dos.write(ordinal + 1);
		} else {
			dos.write(255);
			dos.writeInt(ordinal);
		}
	}

    private void write(LocalDate value) throws IOException {
    	dos.writeInt(value.getYear());
    	dos.writeByte(value.getMonthValue());
    	dos.writeByte(value.getDayOfMonth());
	}
    
    private void write(LocalTime value) throws IOException {
    	int nano = value.getNano();
    	int second = value.getSecond();
    	int minute = value.getMinute();
    	int hour = value.getHour();
        if (nano == 0) {
            if (second == 0) {
                if (minute == 0) {
                    dos.writeByte(~hour);
                } else {
                    dos.writeByte(hour);
                    dos.writeByte(~minute);
                }
            } else {
                dos.writeByte(hour);
                dos.writeByte(minute);
                dos.writeByte(~second);
            }
        } else {
            dos.writeByte(hour);
            dos.writeByte(minute);
            dos.writeByte(second);
            dos.writeInt(nano);
        }
	}
    
    private void write(LocalDateTime value) throws IOException {
    	write(value.toLocalDate());
    	write(value.toLocalTime());
	}

    private void writeString(String value) throws IOException {
		int chunkSize = 20000;
		int chunks = (value.length() - 1) / chunkSize + 1;
		dos.write(chunks);
		for (int i = 0; i<chunks; i++) {
    		dos.writeUTF(value.substring(chunkSize * i, Math.min(chunkSize * (i + 1), value.length())));
		}
    }

	public void write(Object object) throws IOException {
		if (object != null) {
			writeString(object.getClass().getName());
			writeIfNotNull(object);
		} else {
			dos.write(0);
		}
	}
}
