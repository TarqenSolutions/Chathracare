package com.example.Nurse.util;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class FieldDiffUtil {

    // Fields that must never be logged
    private static final Set<String> BLOCKED_FIELDS = Set.of(
            "password", "secret", "token", "pin");

    // Health-sensitive fields — logged as masked value
    private static final Set<String> HEALTH_FIELDS = Set.of(
            "bloodPressure", "bloodGroup", "temperature", "heartRate");

    // Fields that produce noisy diffs and should be skipped
    private static final Set<String> SKIP_FIELDS = Set.of(
            "responses",           // JSONB — tracked at screening level
            "createdAt", "updatedAt", "createdDate", "lastModifiedDate",
            "createdBy", "lastModifiedBy",
            "healthRecord",        // lazy-loaded relation
            "student", "nurse", "schools",
            "serialVersionUID");

    private static final String HEALTH_MASK     = "[HEALTH-DATA]";
    private static final String SCREENING_MASK  = "[SCREENING-DATA]";

    /**
     * Compares two objects of the same type using reflection and returns a map
     * of only the fields whose values differ.
     *
     * Shape: { "fieldName": { "old": "oldValue", "new": "newValue" } }
     */
    public static Map<String, Map<String, String>> diff(Object oldObj, Object newObj) {
        Map<String, Map<String, String>> result = new HashMap<>();

        if (oldObj == null || newObj == null) {
            return result;
        }

        Class<?> clazz = oldObj.getClass();

        while (clazz != null && clazz != Object.class) {
            for (Field field : clazz.getDeclaredFields()) {
                field.setAccessible(true);
                String fieldName = field.getName();

                if (BLOCKED_FIELDS.contains(fieldName) || SKIP_FIELDS.contains(fieldName)) {
                    continue;
                }

                try {
                    Object oldVal = field.get(oldObj);
                    Object newVal = field.get(newObj);

                    String oldStr = valueToString(fieldName, oldVal);
                    String newStr = valueToString(fieldName, newVal);

                    if (!oldStr.equals(newStr)) {
                        Map<String, String> change = new HashMap<>();
                        change.put("old", oldStr);
                        change.put("new", newStr);
                        result.put(fieldName, change);
                    }
                } catch (IllegalAccessException ignored) {
                    // skip inaccessible field
                }
            }
            clazz = clazz.getSuperclass();
        }

        return result;
    }

    /**
     * Builds a simple snapshot map for a CREATE or DELETE action (no diff needed).
     * Shape: { "fieldName": { "old": "null", "new": "value" } } for CREATE
     */
    public static Map<String, Map<String, String>> snapshot(Object obj, boolean isCreate) {
        Map<String, Map<String, String>> result = new HashMap<>();
        if (obj == null) return result;

        Class<?> clazz = obj.getClass();
        while (clazz != null && clazz != Object.class) {
            for (Field field : clazz.getDeclaredFields()) {
                field.setAccessible(true);
                String fieldName = field.getName();
                if (BLOCKED_FIELDS.contains(fieldName) || SKIP_FIELDS.contains(fieldName)) continue;
                try {
                    String val = valueToString(fieldName, field.get(obj));
                    Map<String, String> entry = new HashMap<>();
                    if (isCreate) {
                        entry.put("old", "null");
                        entry.put("new", val);
                    } else {
                        entry.put("old", val);
                        entry.put("new", "null");
                    }
                    result.put(fieldName, entry);
                } catch (IllegalAccessException ignored) {}
            }
            clazz = clazz.getSuperclass();
        }
        return result;
    }

    private static String valueToString(String fieldName, Object value) {
        if (value == null) return "null";
        if (HEALTH_FIELDS.contains(fieldName)) return HEALTH_MASK;
        if (fieldName.equals("responses")) return SCREENING_MASK;
        return value.toString();
    }
}
