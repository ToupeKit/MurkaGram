/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.utils;

import android.util.Log;

import androidx.annotation.Keep;

import com.google.gson.ExclusionStrategy;
import com.google.gson.FieldAttributes;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;

// MurkaGram: cut down for the plugin engine, only what the engine, its screens and the Python SDK use
public class AppUtils {

    private static Gson gson;

    public static Gson getGson() {
        if (gson == null) {
            gson = new GsonBuilder()
                    .setPrettyPrinting()
                    .serializeSpecialFloatingPointValues()
                    .addSerializationExclusionStrategy(new ExclusionStrategy() {
                        @Override
                        public boolean shouldSkipField(FieldAttributes f) {
                            if (f.getDeclaringClass().getPackage() == null) {
                                return false;
                            }
                            String packageName = f.getDeclaringClass().getPackage().getName();
                            return packageName.startsWith("android.") ||
                                    packageName.startsWith("androidx.");
                        }

                        @Override
                        public boolean shouldSkipClass(Class<?> clazz) {
                            if (clazz.getPackage() == null) {
                                return false;
                            }
                            String packageName = clazz.getPackage().getName();
                            return packageName.startsWith("android.") ||
                                    packageName.startsWith("androidx.");
                        }
                    })
                    .create();
        }
        return gson;
    }

    @Keep
    public static void log(final String msg) {
        logInternal(msg, null, 5);
    }

    @Keep
    public static void log(final Throwable throwable) {
        logInternal("", throwable, 5);
    }

    @Keep
    public static void log(final String msg, final Throwable throwable) {
        logInternal(msg, throwable, 5);
    }

    private static void logInternal(final String msg, final Throwable throwable, final int stackDepth) {
        var stackTrace = Thread.currentThread().getStackTrace();
        int index = Math.min(stackDepth, stackTrace.length - 1);
        index = Math.max(3, index);

        StackTraceElement stackTraceElement = stackTrace[index];
        String className = stackTraceElement.getClassName();
        if (className.contains(".")) {
            className = className.substring(className.lastIndexOf('.') + 1);
        }
        if (className.contains("$")) {
            className = className.substring(className.lastIndexOf('$') + 1);
        }

        String methodName = stackTraceElement.getMethodName();
        String tag = "[" + className + "]";
        String logMessage = String.format("[%s] %s", methodName, msg);
        if (throwable != null) {
            Log.e(tag, logMessage, throwable);
        } else {
            Log.d(tag, logMessage);
        }
    }

    @Keep
    public static void printObjectDetails(Object obj) {
        if (obj == null) {
            return;
        }
        try {
            logInternal(obj.getClass().getName() + ": " + getGson().toJson(obj), null, 6);
        } catch (Exception e) {
            logInternal(obj.getClass().getName(), e, 6);
        }
    }

    @Keep
    public static Object getPrivateField(Object obj, String fieldName) {
        try {
            Class<?> clazz = obj.getClass();
            Field field = null;
            Class<?> currentClass = clazz;
            while (currentClass != null) {
                try {
                    field = currentClass.getDeclaredField(fieldName);
                    break;
                } catch (NoSuchFieldException e) {
                    currentClass = currentClass.getSuperclass();
                }
            }
            if (field != null) {
                field.setAccessible(true);
                return field.get(obj);
            }
        } catch (Exception e) {
            logInternal(obj.getClass().getName(), e, 6);
        }
        return null;
    }

    @Keep
    public static void setPrivateField(Object obj, String fieldName, Object value) {
        try {
            Class<?> clazz = obj.getClass();
            Field field = null;
            Class<?> currentClass = clazz;
            while (currentClass != null) {
                try {
                    field = currentClass.getDeclaredField(fieldName);
                    break;
                } catch (NoSuchFieldException e) {
                    currentClass = currentClass.getSuperclass();
                }
            }
            if (field != null) {
                field.setAccessible(true);
                field.set(obj, value);
            }
        } catch (Exception e) {
            logInternal(obj.getClass().getName(), e, 6);
        }
    }

    @Keep
    public static Object getPrivateStaticField(Class<?> clazz, String fieldName) {
        try {
            Field field = null;
            Class<?> currentClass = clazz;
            while (currentClass != null) {
                try {
                    field = currentClass.getDeclaredField(fieldName);
                    break;
                } catch (NoSuchFieldException e) {
                    currentClass = currentClass.getSuperclass();
                }
            }
            if (field != null) {
                field.setAccessible(true);
                return field.get(null);
            }
        } catch (Exception e) {
            logInternal(clazz.getName(), e, 6);
        }
        return null;
    }

    @Keep
    public static void setPrivateStaticField(Class<?> clazz, String fieldName, Object value) {
        try {
            Field field = null;
            Class<?> currentClass = clazz;
            while (currentClass != null) {
                try {
                    field = currentClass.getDeclaredField(fieldName);
                    break;
                } catch (NoSuchFieldException e) {
                    currentClass = currentClass.getSuperclass();
                }
            }
            if (field != null) {
                field.setAccessible(true);
                field.set(null, value);
            }
        } catch (Exception e) {
            logInternal(clazz.getName(), e, 6);
        }
    }

    public static String stackTraceToString(Throwable t) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        t.printStackTrace(pw);
        return sw.toString();
    }

    public static boolean compareVersions(String operator, String version1, String version2) {
        int cmp = compareVersionValues(version1, version2);

        return switch (operator) {
            case "==" -> cmp == 0;
            case ">"  -> cmp > 0;
            case "<"  -> cmp < 0;
            case ">=" -> cmp >= 0;
            case "<=" -> cmp <= 0;
            default -> throw new IllegalArgumentException("Unsupported operator: " + operator);
        };
    }

    public static boolean compareVersions(String operator, int version1, int version2) {
        int cmp = Integer.compare(version1, version2);

        return switch (operator) {
            case "==" -> cmp == 0;
            case ">"  -> cmp > 0;
            case "<"  -> cmp < 0;
            case ">=" -> cmp >= 0;
            case "<=" -> cmp <= 0;
            default -> throw new IllegalArgumentException("Unsupported operator: " + operator);
        };
    }

    public static int compareVersionValues(String version1, String version2) {
        String[] parts1 = version1.split("\\.");
        String[] parts2 = version2.split("\\.");

        int maxLength = Math.max(parts1.length, parts2.length);

        for (int i = 0; i < maxLength; i++) {
            int v1 = i < parts1.length ? Integer.parseInt(parts1[i]) : 0;
            int v2 = i < parts2.length ? Integer.parseInt(parts2[i]) : 0;

            if (v1 != v2) {
                return Integer.compare(v1, v2);
            }
        }

        return 0;
    }
}