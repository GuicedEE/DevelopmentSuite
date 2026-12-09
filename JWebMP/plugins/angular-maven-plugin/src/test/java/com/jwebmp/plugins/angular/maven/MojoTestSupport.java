package com.jwebmp.plugins.angular.maven;

import org.apache.maven.plugin.logging.SystemStreamLog;
import org.apache.maven.project.MavenProject;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/** Injects mojo parameters the way Maven does (by field) and records what a mojo logs. */
final class MojoTestSupport {
    static final List<String> PROPERTIES = List.of("jwebmp", "jwebmp.outputDirectory", "jwebmp.angular.apps");

    private MojoTestSupport() {}

    /** A log that keeps the messages by level. */
    static final class CapturingLog extends SystemStreamLog {
        final List<String> info = new CopyOnWriteArrayList<>();
        final List<String> warn = new CopyOnWriteArrayList<>();

        @Override
        public void info(CharSequence content) {
            info.add(content.toString());
        }

        @Override
        public void warn(CharSequence content) {
            warn.add(content.toString());
        }

        boolean infoContains(String text) {
            return info.stream().anyMatch(line -> line.contains(text));
        }

        boolean warnContains(String text) {
            return warn.stream().anyMatch(line -> line.contains(text));
        }
    }

    /** Remembers the JVM wide properties a mojo may set, and puts them back. */
    static final class SavedProperties implements AutoCloseable {
        private final Map<String, String> saved = new java.util.HashMap<>();

        SavedProperties() {
            for (String name : PROPERTIES) {
                saved.put(name, System.getProperty(name));
                System.clearProperty(name);
            }
        }

        @Override
        public void close() {
            saved.forEach((name, value) -> {
                if (value == null) {
                    System.clearProperty(name);
                } else {
                    System.setProperty(name, value);
                }
            });
        }
    }

    static MavenProject project(Path baseDir) {
        MavenProject project = new MavenProject();
        project.setFile(baseDir.resolve("pom.xml").toFile());
        project.setGroupId("test.group");
        project.setArtifactId("demo-app");
        project.setVersion("1.2.3");
        project.getBuild().setDirectory(baseDir.resolve("target").toString());
        return project;
    }

    static void set(Object target, String field, Object value) {
        try {
            Field f = find(target.getClass(), field);
            f.setAccessible(true);
            f.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("cannot set " + field, e);
        }
    }

    private static Field find(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                // keep looking
            }
        }
        throw new NoSuchFieldException(name);
    }

    /** Sets the parameters Maven always provides (all of them are read-only parameters of the mojos). */
    static void provideProject(Object mojo, Path baseDir) {
        set(mojo, "project", project(baseDir));
        set(mojo, "projectOutputDirectory", baseDir.resolve("target/classes").toString());
        set(mojo, "testOutputDirectory", baseDir.resolve("target/test-classes").toString());
        set(mojo, "runtimeClasspathElements", new ArrayList<String>());
        set(mojo, "compileClasspathElements", new ArrayList<String>());
        set(mojo, "testClasspathElements", new ArrayList<String>());
        set(mojo, "classpathScope", "runtime");
    }

    /** Calls a private method and unwraps the exception it throws. */
    @SuppressWarnings("unchecked")
    static <T> T call(Object target, String method, Object... args) throws Exception {
        for (Method m : target.getClass().getDeclaredMethods()) {
            if (m.getName().equals(method) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                try {
                    return (T) m.invoke(target, args);
                } catch (InvocationTargetException e) {
                    if (e.getCause() instanceof Exception cause) {
                        throw cause;
                    }
                    throw e;
                }
            }
        }
        throw new NoSuchMethodException(method);
    }
}
