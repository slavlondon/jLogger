package com.github.hadasbro.jlogger.classes;

import java.lang.reflect.Field;

/**
 * Utils
 */
@SuppressWarnings("unused")
public abstract class Utils {

    /**
     * getField
     *
     * get object/class field via Reflection
     *
     * @param cls -
     * @param fieldName -
     * @return Field
     */
    public static Field getField(Class<?> cls, String fieldName) {

        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {

            try {

                final Field field = c.getDeclaredField(fieldName);
                field.setAccessible(true);
                return field;

            } catch (NoSuchFieldException ignored) {
            }
        }

        throw new IllegalArgumentException("Missing field " + fieldName + " on " + cls.getName());

    }

    public static String readFieldValue(Field field, Object obj) throws IllegalAccessException {

        if (field == null) {
            return null;
        }

        Object value = field.get(obj);
        if (value == null) {
            return null;
        }

        return value.toString().trim();

    }


    /**
     * trim
     *
     * @param string -
     * @param trimStr -
     * @return String
     */
    public static String trim(String string, String trimStr) {

        String str = string;

        while( str.startsWith( trimStr ) )
        {
            str = str.substring( trimStr.length() );
        }

        while( str.endsWith( trimStr ) )
        {
            str = str.substring( 0, str.length() - trimStr.length() );
        }

        return str;

    }

}
