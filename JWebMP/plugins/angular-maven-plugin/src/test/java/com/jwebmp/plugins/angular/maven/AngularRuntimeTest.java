package com.jwebmp.plugins.angular.maven;

import com.jwebmp.plugins.angular.maven.MojoTestSupport.CapturingLog;
import org.apache.maven.plugin.MojoExecutionException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.io.File;
import java.io.IOException;
import java.lang.module.ModuleReference;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * GuicedEE 2.7 only scans named JPMS modules, so the goals run the compiler in a module layer built from the project and
 * the framework jars. The compiler itself cannot run inside a unit test (it starts the whole GuicedEE context), but the
 * layer, what it contains and the system properties it has to adjust can be checked here; the real run is the
 * invoker integration test.
 */
class AngularRuntimeTest {
    private static final String GUICE_CLASS_LOADING = "guice_custom_class_loading";
    private static final String LOG4J_SHUTDOWN_HOOK = "log4j2.shutdownHookEnabled";
    private static final List<String> NOT_FRAMEWORK = List.of(
            "/org/apache/maven/", "/org/codehaus/plexus/", "/org/eclipse/sisu/", "/org/junit/", "/org/opentest4j/",
            "/org/apiguardian/", "/org/sonatype/", "/javax/inject/", "/org/eclipse/aether/", "/org/slf4j/slf4j-simple/");

    @TempDir
    Path base;

    private CapturingLog log;
    private String guiceClassLoading;
    private String log4jShutdownHook;

    @BeforeEach
    void rememberProperties() {
        log = new CapturingLog();
        guiceClassLoading = System.getProperty(GUICE_CLASS_LOADING);
        log4jShutdownHook = System.getProperty(LOG4J_SHUTDOWN_HOOK);
        System.clearProperty(GUICE_CLASS_LOADING);
        System.clearProperty(LOG4J_SHUTDOWN_HOOK);
    }

    @AfterEach
    void restoreProperties() {
        restore(GUICE_CLASS_LOADING, guiceClassLoading);
        restore(LOG4J_SHUTDOWN_HOOK, log4jShutdownHook);
    }

    private static void restore(String name, String value) {
        if (value == null) {
            System.clearProperty(name);
        } else {
            System.setProperty(name, value);
        }
    }

    // ---- a project that is not a named module -----------------------------------------------------------------

    @Test
    void withoutAProjectEntryThereIsNoLayer() throws Exception {
        assertTrue(AngularRuntime.layered(log, null, List.of(), getClass().getClassLoader()).isEmpty());
    }

    @Test
    void aDirectoryOfPlainClassesIsNotAModuleAndTheUserIsToldWhatToDo() throws Exception {
        Path classes = Files.createDirectories(base.resolve("classes"));
        compile(classes, List.of(), "plain/Plain.java", "package plain; public class Plain {}");

        Optional<AngularRuntime> runtime = AngularRuntime.layered(log, classes, List.of(), getClass().getClassLoader());

        assertTrue(runtime.isEmpty());
        assertTrue(log.warnContains("has no module-info.class"), log.warn.toString());
        assertTrue(log.warnContains("add a module-info.java"), log.warn.toString());
    }

    @Test
    void aMissingOutputDirectoryIsSilentlyNotAModule() throws Exception {
        assertTrue(AngularRuntime.layered(log, base.resolve("nothing"), List.of(), getClass().getClassLoader()).isEmpty());
        assertTrue(log.warn.isEmpty(), log.warn.toString());
    }

    @Test
    void aPackagedJarWithoutAModuleDescriptorIsOnlyAnAutomaticModule() throws Exception {
        Path classes = Files.createDirectories(base.resolve("classes"));
        compile(classes, List.of(), "plain/Plain.java", "package plain; public class Plain {}");
        Path jar = base.resolve("plain-1.0.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry("plain/Plain.class"));
            out.write(Files.readAllBytes(classes.resolve("plain/Plain.class")));
            out.closeEntry();
        }

        assertTrue(AngularRuntime.layered(log, jar, List.of(), getClass().getClassLoader()).isEmpty());
        assertTrue(log.warnContains("automatic module"), log.warn.toString());
    }

    @Test
    void anEmptyJarIsNotAModuleEither() throws Exception {
        Path jar = Files.write(base.resolve("empty.jar"), new byte[0]);

        assertTrue(AngularRuntime.layered(log, jar, List.of(), getClass().getClassLoader()).isEmpty());
    }

    // ---- a named project module ----------------------------------------------------------------------------------

    @Test
    void aNamedProjectIsResolvedTogetherWithTheFrameworkIntoARealModuleLayer() throws Exception {
        List<Path> classpath = testClasspath();
        Path classes = projectModule(classpath, "demo.layered", "requires com.jwebmp.core.angular;");

        try (AngularRuntime runtime = AngularRuntime.layered(log, classes, classpath, getClass().getClassLoader())
                .orElseThrow(() -> new AssertionError(log.warn.toString()))) {
            assertTrue(runtime.isLayered());
            ModuleLayer layer = runtime.layer();
            assertTrue(layer.findModule("demo.layered").isPresent(), "the project module is in the layer");
            assertTrue(layer.findModule(AngularRuntime.FRAMEWORK_MODULE).isPresent(), "the compiler is in the layer");
            assertTrue(layer.findModule("com.guicedee.guicedinjection").isPresent(), "so is the framework it scans with");
            assertSame(layer.findLoader("demo.layered"), runtime.loader());
            assertNotSame(getClass().getClassLoader(), runtime.loader());
            assertEquals(ModuleLayer.boot(), layer.parents().getFirst());
            assertTrue(log.infoContains("Using JPMS module layer"), log.info.toString());

            Class<?> app = Class.forName("demo.layered.Marker", false, runtime.loader());
            assertEquals("demo.layered", app.getModule().getName());
            assertSame(layer, app.getModule().getLayer());
            assertFalse(runtime.isApp(new Object()));
        }
    }

    @Test
    void theClassesOfTheLayerAreNotTheClassesOfThePlugin() throws Exception {
        List<Path> classpath = testClasspath();
        Path classes = projectModule(classpath, "demo.distinct", "requires com.jwebmp.core.angular;");

        try (AngularRuntime runtime = AngularRuntime.layered(log, classes, classpath, getClass().getClassLoader())
                .orElseThrow(() -> new AssertionError(log.warn.toString()))) {
            Class<?> ngApp = Class.forName(
                    "com.jwebmp.core.base.angular.client.services.interfaces.INgApp", false, runtime.loader());
            Class<?> pluginNgApp = Class.forName(
                    "com.jwebmp.core.base.angular.client.services.interfaces.INgApp",
                    false,
                    getClass().getClassLoader());

            assertNotSame(pluginNgApp, ngApp, "the compiler of the layer must be called reflectively");
            assertTrue(ngApp.getModule().isNamed());
            assertFalse(pluginNgApp.getModule().isNamed());
        }
    }

    @Test
    void aProjectModuleWhoseDependenciesAreMissingFailsWithTheModuleThatIsMissing() throws Exception {
        List<Path> classpath = testClasspath();
        Path classes = projectModule(classpath, "demo.broken", "requires com.jwebmp.core.angular;");

        MojoExecutionException failure = assertThrows(
                MojoExecutionException.class,
                () -> AngularRuntime.layered(log, classes, List.of(), getClass().getClassLoader()));

        assertTrue(failure.getMessage().contains("Unable to resolve the JPMS module layer for project module 'demo.broken'"),
                failure.getMessage());
        assertTrue(failure.getMessage().contains("com.jwebmp.core.angular"), failure.getMessage());
    }

    @Test
    void aProjectWithoutTheCompilerGetsAClearErrorAndTheSystemPropertiesComeBack() throws Exception {
        List<Path> classpath = testClasspath();
        Path classes = projectModule(classpath, "demo.nocompiler", "");
        System.setProperty(GUICE_CLASS_LOADING, "CHILD");

        MojoExecutionException failure = assertThrows(
                MojoExecutionException.class,
                () -> AngularRuntime.layered(log, classes, List.of(), getClass().getClassLoader()));

        assertTrue(failure.getMessage().contains("does not contain a usable Angular compiler"), failure.getMessage());
        assertTrue(log.warnContains(AngularRuntime.FRAMEWORK_MODULE), log.warn.toString());
        assertEquals("CHILD", System.getProperty(GUICE_CLASS_LOADING), "restored after the failure");
        assertNull(System.getProperty(LOG4J_SHUTDOWN_HOOK), "restored after the failure");
    }

    // ---- the JVM wide properties Maven gets wrong for the framework -------------------------------------------

    @Test
    void mavensChildClassLoadingForGuiceIsClearedWhileTheLayerIsInUseAndPutBack() throws Exception {
        List<Path> classpath = testClasspath();
        Path classes = projectModule(classpath, "demo.guice", "requires com.jwebmp.core.angular;");
        System.setProperty(GUICE_CLASS_LOADING, "CHILD");

        try (AngularRuntime runtime = AngularRuntime.layered(log, classes, classpath, getClass().getClassLoader())
                .orElseThrow(() -> new AssertionError(log.warn.toString()))) {
            assertNull(System.getProperty(GUICE_CLASS_LOADING), "Guice of the layer must define its classes in the module");
            assertNotNull(runtime);
        }

        assertEquals("CHILD", System.getProperty(GUICE_CLASS_LOADING));
    }

    @Test
    void aGuiceClassLoadingChoiceThatIsNotMavensDefaultIsLeftAlone() throws Exception {
        List<Path> classpath = testClasspath();
        Path classes = projectModule(classpath, "demo.guiceoff", "requires com.jwebmp.core.angular;");
        System.setProperty(GUICE_CLASS_LOADING, "OFF");

        try (AngularRuntime runtime = AngularRuntime.layered(log, classes, classpath, getClass().getClassLoader())
                .orElseThrow(() -> new AssertionError(log.warn.toString()))) {
            assertEquals("OFF", System.getProperty(GUICE_CLASS_LOADING));
            assertNotNull(runtime);
        }

        assertEquals("OFF", System.getProperty(GUICE_CLASS_LOADING));
    }

    @Test
    void theLog4jShutdownHookIsSwitchedOffForTheLayerAndRemovedAgain() throws Exception {
        List<Path> classpath = testClasspath();
        Path classes = projectModule(classpath, "demo.log4j", "requires com.jwebmp.core.angular;");

        try (AngularRuntime runtime = AngularRuntime.layered(log, classes, classpath, getClass().getClassLoader())
                .orElseThrow(() -> new AssertionError(log.warn.toString()))) {
            assertEquals("false", System.getProperty(LOG4J_SHUTDOWN_HOOK));
            assertNotNull(runtime);
        }

        assertNull(System.getProperty(LOG4J_SHUTDOWN_HOOK));
    }

    @Test
    void aLog4jShutdownHookTheUserConfiguredIsNeverChanged() throws Exception {
        List<Path> classpath = testClasspath();
        Path classes = projectModule(classpath, "demo.log4jset", "requires com.jwebmp.core.angular;");
        System.setProperty(LOG4J_SHUTDOWN_HOOK, "true");

        try (AngularRuntime runtime = AngularRuntime.layered(log, classes, classpath, getClass().getClassLoader())
                .orElseThrow(() -> new AssertionError(log.warn.toString()))) {
            assertEquals("true", System.getProperty(LOG4J_SHUTDOWN_HOOK));
            assertNotNull(runtime);
        }

        assertEquals("true", System.getProperty(LOG4J_SHUTDOWN_HOOK));
    }

    // ---- which modules are found ------------------------------------------------------------------------------------

    @Test
    void theFirstPathThatProvidesAModuleNameWins() throws Exception {
        Path first = Files.createDirectories(base.resolve("first"));
        Path second = Files.createDirectories(base.resolve("second"));
        compile(first, List.of(), "module-info.java", "module dup { exports one; }", "one/One.java", "package one; public class One {}");
        compile(second, List.of(), "module-info.java", "module dup { exports two; }", "two/Two.java", "package two; public class Two {}");

        Map<String, ModuleReference> modules = AngularRuntime.findModules(log, List.of(first, second));

        assertEquals(Set.of("dup"), modules.keySet());
        assertTrue(modules.get("dup").descriptor().exports().stream().anyMatch(e -> e.source().equals("one")));
        assertFalse(modules.get("dup").descriptor().exports().stream().anyMatch(e -> e.source().equals("two")));
    }

    @Test
    void onlyJarsAndExplodedModulesAreModuleSources() throws Exception {
        Path plain = Files.createDirectories(base.resolve("plain"));
        compile(plain, List.of(), "plain/Plain.java", "package plain; public class Plain {}");
        Path text = Files.writeString(base.resolve("notes.txt"), "not a jar");
        Path exploded = Files.createDirectories(base.resolve("exploded"));
        compile(exploded, List.of(), "module-info.java", "module exploded.mod {}");

        Map<String, ModuleReference> modules =
                AngularRuntime.findModules(log, List.of(plain, text, base.resolve("absent"), exploded));

        assertEquals(Set.of("exploded.mod"), modules.keySet());
    }

    @Test
    void aBrokenJarIsSkippedInsteadOfFailingTheBuild() throws Exception {
        Path broken = Files.write(base.resolve("broken.jar"), new byte[] {1, 2, 3});
        Path exploded = Files.createDirectories(base.resolve("exploded"));
        compile(exploded, List.of(), "module-info.java", "module still.found {}");

        Map<String, ModuleReference> modules = AngularRuntime.findModules(log, List.of(broken, exploded));

        assertEquals(Set.of("still.found"), modules.keySet());
    }

    // ---- the jars the plugin brings along --------------------------------------------------------------------------

    @Test
    void theFrameworkEntriesAreTheUrlsOfTheClassRealmChain() throws Exception {
        Path jar = Files.write(base.resolve("lib.jar"), new byte[0]);
        Path dir = Files.createDirectories(base.resolve("dir"));
        try (URLClassLoader parent = new URLClassLoader(new URL[] {jar.toUri().toURL()}, null);
                URLClassLoader child = new URLClassLoader(new URL[] {dir.toUri().toURL()}, parent)) {
            List<Path> entries = AngularRuntime.frameworkEntries(child);

            assertEquals(List.of(dir.toAbsolutePath().normalize(), jar.toAbsolutePath().normalize()), entries);
        }
    }

    @Test
    void thePluginsOwnCodeIsNotPartOfTheFramework() throws Exception {
        Path own = Path.of(AngularRuntime.class.getProtectionDomain().getCodeSource().getLocation().toURI()).normalize();
        try (URLClassLoader loader = new URLClassLoader(new URL[] {own.toUri().toURL()}, null)) {
            assertEquals(List.of(), AngularRuntime.frameworkEntries(loader));
        }
    }

    // ---- recognising the failure of a project that GuicedEE cannot scan --------------------------------------------

    @Test
    void theScanScopeFailureIsRecognisedAnywhereInTheCauseChain() {
        IllegalArgumentException scan = new IllegalArgumentException("No scan sources matched module names [a, b]");

        assertTrue(AngularRuntime.isMissingScanSource(scan));
        assertTrue(AngularRuntime.isMissingScanSource(new RuntimeException("wrapped", new RuntimeException(scan))));
        assertFalse(AngularRuntime.isMissingScanSource(new IllegalArgumentException("something else")));
        assertFalse(AngularRuntime.isMissingScanSource(new IllegalStateException("No scan sources matched")));
        assertFalse(AngularRuntime.isMissingScanSource(new RuntimeException()));
    }

    // ---- fixtures -----------------------------------------------------------------------------------------------------

    /** A compiled named module (exploded) with one class {@code <name>.Marker}. */
    private Path projectModule(List<Path> modulePath, String name, String requires) throws Exception {
        Path classes = Files.createDirectories(base.resolve("project-" + name));
        String pkg = name;
        compile(
                classes,
                modulePath,
                "module-info.java",
                "module " + name + " { " + requires + " exports " + pkg + "; }",
                pkg.replace('.', '/') + "/Marker.java",
                "package " + pkg + "; public class Marker {}");
        return classes;
    }

    /** Compiles source files (pairs of relative path and content) into the directory; {@code modulePath} may be empty. */
    private static void compile(Path out, List<Path> modulePath, String... pathsAndSources) throws Exception {
        Path src = Files.createTempDirectory("amp-src");
        List<String> arguments = new ArrayList<>(List.of("-d", out.toString()));
        if (!modulePath.isEmpty()) {
            arguments.add("--module-path");
            arguments.add(modulePath.stream().map(Path::toString).collect(Collectors.joining(File.pathSeparator)));
        }
        for (int i = 0; i < pathsAndSources.length; i += 2) {
            Path file = src.resolve(pathsAndSources[i]);
            Files.createDirectories(file.getParent());
            Files.writeString(file, pathsAndSources[i + 1]);
            arguments.add(file.toString());
        }
        int result = ToolProvider.getSystemJavaCompiler().run(null, null, null, arguments.toArray(String[]::new));
        assertEquals(0, result, "fixture must compile");
    }

    /**
     * The jars of the test class path. Surefire starts the tests from a jar that only lists the real entries in its
     * manifest, so that manifest is expanded.
     */
    static List<Path> testClasspath() throws Exception {
        Set<Path> entries = new LinkedHashSet<>();
        for (String element : System.getProperty("java.class.path").split(File.pathSeparator)) {
            Path path = Path.of(element);
            if (Files.isRegularFile(path) && element.endsWith(".jar")) {
                try (JarFile jar = new JarFile(path.toFile())) {
                    String classPath = jar.getManifest() == null
                            ? null
                            : jar.getManifest().getMainAttributes().getValue("Class-Path");
                    if (classPath != null) {
                        for (String entry : classPath.trim().split("\\s+")) {
                            URI uri = URI.create(entry);
                            entries.add(uri.isAbsolute() ? Path.of(uri) : path.getParent().resolve(entry));
                        }
                        continue;
                    }
                } catch (IOException e) {
                    throw new AssertionError(e);
                }
            }
            entries.add(path);
        }
        // only the jars are modules; the plugin's own classes are not. Maven itself (provided to the plugin, never part
        // of the framework) and the test tooling are no business of the layer and split packages with each other.
        // in a reactor build the sibling modules are exploded class directories, not jars; those that are named modules
        // (have a module-info.class) count the same as jars. The plugin's own directories never do.
        return entries.stream()
                .filter(p -> p.toString().endsWith(".jar")
                        || (Files.isDirectory(p) && Files.exists(p.resolve("module-info.class"))))
                .filter(p -> NOT_FRAMEWORK.stream().noneMatch(part -> p.toString().replace('\\', '/').contains(part)))
                .toList();
    }
}
