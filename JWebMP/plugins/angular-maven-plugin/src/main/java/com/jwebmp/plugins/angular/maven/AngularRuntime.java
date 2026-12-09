package com.jwebmp.plugins.angular.maven;

import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.logging.Log;

import java.io.File;
import java.lang.LayerInstantiationException;
import java.lang.module.Configuration;
import java.lang.module.FindException;
import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleFinder;
import java.lang.module.ModuleReference;
import java.lang.module.ResolutionException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The world the TypeScript compiler runs in, and the (reflective) way to reach it.
 *
 * <p>GuicedEE 2.7 only scans <em>named JPMS modules</em> ({@code ScanScope}); a flat classpath class loader has none,
 * so the scan fails with "No scan sources matched module names ...". When the project is itself a named module the
 * goals therefore resolve the project and the framework jars into a real {@link ModuleLayer}, register the project
 * module for scanning and run the compiler <em>inside</em> that layer. The compiler classes of the layer are different
 * classes from the ones in the plugin class realm, which is why every call into the framework goes through reflection
 * here and never through a compile-time reference.</p>
 *
 * <p>A project without a {@code module-info.class} cannot be scanned by GuicedEE 2.7 at all; for it (and for unit
 * tests) the runtime is the former flat {@link URLClassLoader} on top of the plugin class loader.</p>
 */
final class AngularRuntime implements AutoCloseable {
    /** The module the compiler lives in; it must be part of the layer for the compiler to run. */
    static final String FRAMEWORK_MODULE = "com.jwebmp.core.angular";

    private static final String COMPILER = "com.jwebmp.core.base.angular.services.compiler.TypeScriptCompiler";
    private static final String APP_UTILS = "com.jwebmp.core.base.angular.client.AppUtils";
    private static final String NG_APP = "com.jwebmp.core.base.angular.client.services.interfaces.INgApp";
    private static final String GUICE_CONTEXT = "com.guicedee.client.IGuiceContext";
    private static final String GUICE_CLASS_LOADING = "guice_custom_class_loading";
    private static final String LOG4J_SHUTDOWN_HOOK = "log4j2.shutdownHookEnabled";

    private final ClassLoader loader;
    private final ModuleLayer layer;
    private final String projectModule;
    private final Class<?> ngAppType;
    private final Class<?> compilerType;
    private final Class<?> appUtilsType;
    private Runnable onClose = () -> {};
    private final AtomicBoolean closed = new AtomicBoolean();
    private volatile boolean contextUsed;

    private AngularRuntime(ClassLoader loader, ModuleLayer layer, String projectModule) throws ClassNotFoundException {
        this.loader = loader;
        this.layer = layer;
        this.projectModule = projectModule;
        this.ngAppType = Class.forName(NG_APP, false, loader);
        this.compilerType = Class.forName(COMPILER, false, loader);
        this.appUtilsType = Class.forName(APP_UTILS, false, loader);
    }

    /** A runtime that loads the project through a flat class loader (no module layer). */
    static AngularRuntime flat(ClassLoader loader) throws ClassNotFoundException {
        return new AngularRuntime(loader, null, null);
    }

    /**
     * Resolves the project and the framework into a module layer.
     *
     * @param projectRoot  the project's own entry: its output directory or its packaged jar (may be absent)
     * @param dependencies the remaining project classpath entries, in classpath order
     * @param pluginLoader the plugin class loader, whose jars supply the framework modules the project does not bring
     * @return the layered runtime, or empty when the project is not a named module (callers fall back to the flat loader)
     * @throws MojoExecutionException when the project is a named module but its layer cannot be resolved
     */
    static Optional<AngularRuntime> layered(Log log, Path projectRoot, List<Path> dependencies, ClassLoader pluginLoader)
            throws MojoExecutionException {
        if (projectRoot == null) {
            return Optional.empty();
        }
        ModuleDescriptor project = describe(log, projectRoot).orElse(null);
        if (project == null) {
            if (Files.isDirectory(projectRoot)) {
                log.warn("Project output " + projectRoot + " has no module-info.class. GuicedEE 2.7 only scans named JPMS"
                        + " modules: add a module-info.java to the project, otherwise no @NgApp can be discovered.");
            }
            return Optional.empty();
        }
        if (project.isAutomatic()) {
            log.warn("Project " + projectRoot + " is only an automatic module; GuicedEE 2.7 needs a module-info.");
            return Optional.empty();
        }

        // First one wins: the project, then what the project depends on, then whatever the plugin brings.
        List<Path> ordered = new ArrayList<>();
        ordered.add(projectRoot);
        ordered.addAll(dependencies);
        ordered.addAll(frameworkEntries(pluginLoader));
        Map<String, ModuleReference> modules = findModules(log, ordered);

        List<String> roots = new ArrayList<>();
        roots.add(project.name());
        if (modules.containsKey(FRAMEWORK_MODULE)) {
            roots.add(FRAMEWORK_MODULE);
        } else {
            log.warn("Module " + FRAMEWORK_MODULE + " is neither on the project classpath nor in the plugin; "
                    + "the TypeScript compiler will not be found.");
        }

        ModuleLayer layer;
        try {
            Configuration configuration = Configuration.resolveAndBind(
                    asFinder(modules), List.of(ModuleLayer.boot().configuration()), ModuleFinder.of(), roots);
            layer = ModuleLayer.defineModulesWithOneLoader(
                            configuration, List.of(ModuleLayer.boot()), ClassLoader.getPlatformClassLoader())
                    .layer();
        } catch (FindException | ResolutionException | LayerInstantiationException e) {
            throw new MojoExecutionException(
                    "Unable to resolve the JPMS module layer for project module '" + project.name() + "': "
                            + e.getMessage(),
                    e);
        }
        ClassLoader layerLoader = layer.findLoader(project.name());
        log.info("Using JPMS module layer for the Angular TypeScript build (project module '" + project.name() + "', "
                + layer.modules().size() + " modules, " + roots.size() + " roots)");
        AngularRuntime runtime = null;
        Runnable restore = prepareSystemProperties(log);
        try {
            runtime = new AngularRuntime(layerLoader, layer, project.name());
            runtime.onClose = restore;
            runtime.registerProjectModuleForScanning();
            return Optional.of(runtime);
        } catch (ReflectiveOperationException e) {
            restore.run();
            throw new MojoExecutionException(
                    "The module layer for '" + project.name() + "' does not contain a usable Angular compiler ("
                            + e + ")",
                    e);
        }
    }

    /**
     * Two JVM wide properties need to be right for the framework in the module layer, and Maven's JVM has other ideas:
     * <ul>
     *   <li>Maven sets {@code guice_custom_class_loading=CHILD} for its own (classpath) Guice. The Guice of the
     *   framework reads the same property, and with {@code CHILD} it defines its generated classes in an unnamed
     *   child loader, which cannot reach packages that are only <em>opened</em> to Guice ({@code IllegalAccessError
     *   ... FastClassByGuice ... does not export ...}). Guice's own default, {@code BRIDGE}, defines them inside
     *   the owning module, so the property is cleared.</li>
     *   <li>Log4j would close its appenders from its own JVM shutdown hook before the shutdown hook of GuicedEE has
     *   logged, which prints {@code Unable to write to stream logs/system.log} when Maven exits. The hook of Log4j
     *   is switched off ({@code log4j2.shutdownHookEnabled=false}) unless the user decided otherwise.</li>
     * </ul>
     * Both are put back by {@link #close()}.
     */
    private static Runnable prepareSystemProperties(Log log) {
        List<Runnable> restore = new ArrayList<>();
        String classLoading = System.getProperty(GUICE_CLASS_LOADING);
        if ("CHILD".equalsIgnoreCase(classLoading)) {
            System.clearProperty(GUICE_CLASS_LOADING);
            restore.add(() -> System.setProperty(GUICE_CLASS_LOADING, classLoading));
            log.debug("Cleared " + GUICE_CLASS_LOADING + "=" + classLoading + " (set by Maven) while the module layer is in use");
        }
        if (System.getProperty(LOG4J_SHUTDOWN_HOOK) == null) {
            System.setProperty(LOG4J_SHUTDOWN_HOOK, "false");
            restore.add(() -> System.clearProperty(LOG4J_SHUTDOWN_HOOK));
        }
        return () -> restore.forEach(Runnable::run);
    }

    /**
     * Ends what the run started and puts back the JVM wide settings changed for this runtime. The GuicedEE context the
     * compiler boots also starts the application's web server and opens {@code logs/system.log}; none of that may
     * outlive the goal (the watch goal runs the compiler over and over, each time in a new layer). Safe to call twice.
     */
    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        try {
            if (layer != null && contextUsed) {
                stopFramework();
            }
        } finally {
            onClose.run();
            onClose = () -> {};
        }
    }

    /** Best effort: a failure to clean up must not fail a build that has already produced its output. */
    private void stopFramework() {
        ClassLoader previous = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(loader);
        try {
            Class<?> context = Class.forName(GUICE_CONTEXT, false, loader);
            Object instance = context.getMethod("instance").invoke(null);
            context.getMethod("destroy").invoke(instance);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            // nothing sensible left to do for this layer
            Thread.currentThread().setContextClassLoader(previous);
            return;
        }
        try {
            Class<?> logManager = Class.forName("org.apache.logging.log4j.LogManager", false, loader);
            Object logContext = logManager.getMethod("getContext", ClassLoader.class, boolean.class)
                    .invoke(null, loader, false);
            logContext.getClass().getMethod("stop").invoke(logContext);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            // Log4j is not there, or not the one that can be stopped
        } finally {
            Thread.currentThread().setContextClassLoader(previous);
        }
    }

    /** GuicedEE selects the modules it scans by registration; the project module must be one of them. */
    private void registerProjectModuleForScanning() throws ReflectiveOperationException {
        Module module = layer.findModule(projectModule).orElseThrow();
        Class<?> context = Class.forName(GUICE_CONTEXT, false, loader);
        Method register = context.getMethod("registerModule", Module.class);
        register.invoke(null, module);
    }

    // ---- module path discovery ---------------------------------------------------------------------------------

    /** Every module of the given paths; the first path that provides a module name wins. */
    static Map<String, ModuleReference> findModules(Log log, List<Path> paths) {
        Map<String, ModuleReference> modules = new LinkedHashMap<>();
        for (Path path : paths) {
            if (!isModuleSource(path)) {
                continue;
            }
            try {
                for (ModuleReference reference : ModuleFinder.of(path).findAll()) {
                    modules.putIfAbsent(reference.descriptor().name(), reference);
                }
            } catch (FindException e) {
                log.debug("Not a module, skipped: " + path + " (" + e.getMessage() + ")");
            }
        }
        return modules;
    }

    private static Optional<ModuleDescriptor> describe(Log log, Path entry) {
        if (!isModuleSource(entry)) {
            return Optional.empty();
        }
        try {
            return ModuleFinder.of(entry).findAll().stream().map(ModuleReference::descriptor).findFirst();
        } catch (FindException e) {
            log.debug("Not a module, skipped: " + entry + " (" + e.getMessage() + ")");
            return Optional.empty();
        }
    }

    /** Jars, and directories that are an exploded module; a plain directory of classes is not a module. */
    private static boolean isModuleSource(Path path) {
        if (Files.isRegularFile(path)) {
            return path.getFileName().toString().toLowerCase().endsWith(".jar");
        }
        return Files.isRegularFile(path.resolve("module-info.class"));
    }

    private static ModuleFinder asFinder(Map<String, ModuleReference> modules) {
        return new ModuleFinder() {
            @Override
            public Optional<ModuleReference> find(String name) {
                return Optional.ofNullable(modules.get(name));
            }

            @Override
            public Set<ModuleReference> findAll() {
                return new LinkedHashSet<>(modules.values());
            }
        };
    }

    /** The jars the plugin brings along (its class realm), minus the plugin's own code. */
    static List<Path> frameworkEntries(ClassLoader pluginLoader) {
        Path own = codeSource(AngularRuntime.class);
        Set<Path> entries = new LinkedHashSet<>();
        for (ClassLoader cl = pluginLoader; cl != null; cl = cl.getParent()) {
            if (cl instanceof URLClassLoader ucl) {
                for (URL url : ucl.getURLs()) {
                    try {
                        Path path = Path.of(url.toURI()).normalize();
                        if (!path.equals(own)) {
                            entries.add(path);
                        }
                    } catch (URISyntaxException | RuntimeException e) {
                        // not a file URL
                    }
                }
            }
        }
        return new ArrayList<>(entries);
    }

    private static Path codeSource(Class<?> type) {
        try {
            return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).normalize();
        } catch (Exception e) {
            return null;
        }
    }

    // ---- what the goals do with it -----------------------------------------------------------------------------

    ClassLoader loader() {
        return loader;
    }

    boolean isLayered() {
        return layer != null;
    }

    ModuleLayer layer() {
        return layer;
    }

    /** Whether the object is an {@code INgApp} of this runtime. */
    boolean isApp(Object candidate) {
        return ngAppType.isInstance(candidate);
    }

    /** The apps the compiler discovers by scanning. */
    Set<Object> discoverApps() throws Exception {
        contextUsed = true;
        Object result = call(compilerType.getMethod("getAllApps"), null);
        return new LinkedHashSet<>((java.util.Collection<?>) result);
    }

    /**
     * Creates the app of a configured class, or returns an object that is not an app (a class that is not an
     * {@code INgApp} is reported by the caller).
     */
    Object createApp(String className) throws Exception {
        contextUsed = true;
        Class<?> appClass = Class.forName(className, true, loader);
        if (layer == null) {
            return appClass.getDeclaredConstructor().newInstance();
        }
        if (!ngAppType.isAssignableFrom(appClass)) {
            return appClass;
        }
        // The same wiring the compiler's own discovery uses; also works for classes in a module that does not export the package.
        Class<?> context = Class.forName(GUICE_CONTEXT, false, loader);
        return call(context.getMethod("get", Class.class), null, appClass);
    }

    Compiler compilerFor(Object app) throws Exception {
        contextUsed = true;
        try {
            return new Compiler(compilerType.getConstructor(ngAppType).newInstance(app));
        } catch (InvocationTargetException e) {
            throw unwrap(e);
        }
    }

    /** Where the generated Angular application of the app lives. */
    File appPath(Object app) throws Exception {
        return (File) call(appUtilsType.getMethod("getAppPath", Class.class), null, app.getClass());
    }

    String appName(Object app) throws Exception {
        return (String) call(ngAppType.getMethod("name"), app);
    }

    /** A {@code TypeScriptCompiler} of this runtime. */
    final class Compiler {
        private final Object target;

        private Compiler(Object target) {
            this.target = target;
        }

        void compileApp() throws Exception {
            call(compilerType.getMethod("compileApp"), target);
        }

        void ensureToolchain(boolean downloadNpm, String nodeVersion, String angularCliVersion, boolean force)
                throws Exception {
            call(
                    compilerType.getMethod("ensureToolchain", boolean.class, String.class, String.class, boolean.class),
                    target,
                    downloadNpm,
                    nodeVersion,
                    angularCliVersion,
                    force);
        }

        void installDependencies(boolean force) throws Exception {
            call(compilerType.getMethod("installDependencies", boolean.class), target, force);
        }

        void buildAngularApp() throws Exception {
            call(compilerType.getMethod("buildAngularApp"), target);
        }
    }

    private static Object call(Method method, Object target, Object... args) throws Exception {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw unwrap(e);
        }
    }

    /** Rethrows what the framework threw, not the reflection wrapper around it. */
    private static Exception unwrap(InvocationTargetException e) {
        Throwable cause = e.getCause();
        if (cause instanceof Error error) {
            throw error;
        }
        return cause instanceof Exception exception ? exception : e;
    }

    /** A guiding message when the scan failed because no named module could be found. */
    static boolean isMissingScanSource(Throwable failure) {
        for (Throwable t = failure; t != null; t = t.getCause()) {
            if (t instanceof IllegalArgumentException && t.getMessage() != null
                    && t.getMessage().startsWith("No scan sources matched")) {
                return true;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return false;
    }
}
