package com.jwebmp.plugins.angular.maven;

import com.jwebmp.plugins.angular.maven.MojoTestSupport.CapturingLog;
import com.jwebmp.plugins.angular.maven.MojoTestSupport.SavedProperties;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static com.jwebmp.plugins.angular.maven.MojoTestSupport.provideProject;
import static com.jwebmp.plugins.angular.maven.MojoTestSupport.set;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Runs the real {@code execute()} of the build goal. Everything that needs the TypeScript compiler (which scans named
 * JPMS modules) or node is out of reach of a unit test; the goal logic in front of it is covered here.
 */
class AngularTypeScriptMojoTest {
    /** A class with a public default constructor that is not an {@code INgApp}. */
    private static final String NOT_AN_APP = java.util.ArrayList.class.getName();

    @TempDir
    Path base;

    private SavedProperties properties;
    private AngularTypeScriptMojo mojo;
    private CapturingLog log;

    @BeforeEach
    void newMojo() {
        properties = new SavedProperties();
        mojo = new AngularTypeScriptMojo();
        log = new CapturingLog();
        mojo.setLog(log);
        provideProject(mojo, base);
    }

    @AfterEach
    void restoreProperties() {
        properties.close();
    }

    @Test
    void skipReturnsBeforeTouchingAnything() throws Exception {
        set(mojo, "skip", true);
        set(mojo, "appClasses", List.of("does.not.Exist"));

        mojo.execute();

        assertTrue(log.infoContains("Skipping JWebMP Angular TypeScript build"), log.info.toString());
        assertNull(System.getProperty("jwebmp.outputDirectory"), "a skipped build must not configure the JVM");
    }

    @Test
    void theOutputDirectoryDefaultsToTheProjectBuildDirectory() throws Exception {
        set(mojo, "appClasses", List.of(NOT_AN_APP));

        mojo.execute();

        assertEquals(base.resolve("target").toFile().getAbsolutePath(), System.getProperty("jwebmp.outputDirectory"));
        assertEquals(System.getProperty("jwebmp.outputDirectory"), System.getProperty("jwebmp"));
        assertTrue(log.infoContains("output directory defaulted to"), log.info.toString());
    }

    @Test
    void aRelativeConfiguredOutputDirectoryIsResolvedAgainstTheProjectBaseDirectory() throws Exception {
        set(mojo, "appClasses", List.of(NOT_AN_APP));
        set(mojo, "outputDirectory", "build/angular");

        mojo.execute();

        assertEquals(base.resolve("build/angular").toFile().getAbsolutePath(), System.getProperty("jwebmp.outputDirectory"));
        assertTrue(log.infoContains("output directory configured to"));
    }

    @Test
    void anAbsoluteConfiguredOutputDirectoryIsKeptAsItIs() throws Exception {
        Path elsewhere = Files.createTempDirectory("angular-out");
        try {
            set(mojo, "appClasses", List.of(NOT_AN_APP));
            set(mojo, "outputDirectory", elsewhere.toString());

            mojo.execute();

            assertEquals(elsewhere.toFile().getAbsolutePath(), System.getProperty("jwebmp.outputDirectory"));
        } finally {
            Files.deleteIfExists(elsewhere);
        }
    }

    @Test
    void anOutputDirectoryTheUserAlreadySetIsNotOverriddenByTheDefault() throws Exception {
        System.setProperty("jwebmp.outputDirectory", "/preset/output");
        set(mojo, "appClasses", List.of(NOT_AN_APP));

        mojo.execute();

        assertEquals("/preset/output", System.getProperty("jwebmp.outputDirectory"));
        assertTrue(log.infoContains("from system property: /preset/output"), log.info.toString());
    }

    @Test
    void aConfiguredOutputDirectoryDoesNotReplaceAnAlreadyDefinedBaseDirectory() throws Exception {
        System.setProperty("jwebmp", "/preset/base");
        set(mojo, "appClasses", List.of(NOT_AN_APP));
        set(mojo, "outputDirectory", "out");

        mojo.execute();

        assertEquals("/preset/base", System.getProperty("jwebmp"));
        assertEquals(base.resolve("out").toFile().getAbsolutePath(), System.getProperty("jwebmp.outputDirectory"));
    }

    @Test
    void configuredClassesThatAreNotAppsAreWarnedAboutAndNothingIsBuilt() throws Exception {
        set(mojo, "appClasses", List.of(NOT_AN_APP));

        mojo.execute();

        assertTrue(log.warnContains("does not implement INgApp: " + NOT_AN_APP), log.warn.toString());
        assertTrue(log.infoContains("No @NgApp implementations found; skipping TypeScript build."), log.info.toString());
    }

    @Test
    void appClassesCanComeFromTheCommandLineProperty() throws Exception {
        System.setProperty("jwebmp.angular.apps", " " + NOT_AN_APP + " , ,");

        mojo.execute();

        assertTrue(log.warnContains("does not implement INgApp: " + NOT_AN_APP), log.warn.toString());
    }

    @Test
    void anUnknownAppClassFailsTheBuildAndNamesTheClass() {
        set(mojo, "appClasses", List.of("com.example.MissingApp"));

        MojoFailureException failure = assertThrows(MojoFailureException.class, mojo::execute);

        assertInstanceOf(ClassNotFoundException.class, failure.getCause());
        assertTrue(failure.getCause().getMessage().contains("com.example.MissingApp"));
    }

    @Test
    void anAppClassThatCannotBeInstantiatedFailsTheBuild() {
        set(mojo, "appClasses", List.of(Integer.class.getName()));

        MojoFailureException failure = assertThrows(MojoFailureException.class, mojo::execute);

        assertInstanceOf(NoSuchMethodException.class, failure.getCause(), "no public default constructor");
    }

    @Test
    void classesOfTheProjectAreLoadedFromItsOutputDirectoryNotJustThePluginClasspath() throws Exception {
        Path classes = Files.createDirectories(base.resolve("target/classes"));
        compile(classes, "com.example.ProjectOnly", "package com.example; public class ProjectOnly {}");
        set(mojo, "appClasses", List.of("com.example.ProjectOnly"));

        mojo.execute();

        assertTrue(log.warnContains("does not implement INgApp: com.example.ProjectOnly"), log.warn.toString());
    }

    @Test
    void classesOfTheRuntimeClasspathElementsAreVisibleToTheScopeThatIsSelected() throws Exception {
        Path extra = Files.createDirectories(base.resolve("extra"));
        compile(extra, "com.example.Runtime", "package com.example; public class Runtime {}");
        compile(extra, "com.example.CompileOnly", "package com.example; public class CompileOnly {}");
        set(mojo, "runtimeClasspathElements", List.of(extra.toString()));
        set(mojo, "compileClasspathElements", List.of(base.resolve("nothing").toString()));
        set(mojo, "appClasses", List.of("com.example.Runtime"));

        mojo.execute();
        assertTrue(log.warnContains("com.example.Runtime"), "runtime scope sees runtime elements");

        set(mojo, "classpathScope", "compile");
        MojoFailureException failure = assertThrows(MojoFailureException.class, mojo::execute);
        assertInstanceOf(ClassNotFoundException.class, failure.getCause(), "compile scope must not see runtime-only elements");
    }

    @Test
    void anUnknownClasspathScopeWarnsAndFallsBackToRuntime() throws Exception {
        set(mojo, "classpathScope", "everything");
        set(mojo, "appClasses", List.of(NOT_AN_APP));

        mojo.execute();

        assertTrue(log.warnContains("Unknown classpathScope 'everything', defaulting to runtime."), log.warn.toString());
    }

    @Test
    void thePackagedScopeNeedsAnExistingPackagedArtifact() {
        set(mojo, "classpathScope", "packaged");
        set(mojo, "appClasses", List.of(NOT_AN_APP));

        MojoExecutionException failure = assertThrows(MojoExecutionException.class, mojo::execute);

        assertTrue(failure.getMessage().contains("Packaged artifact not found"), failure.getMessage());
    }

    @Test
    void thePackagedScopeUsesTheJarThatWasBuilt() throws Exception {
        Files.createDirectories(base.resolve("target"));
        Path jar = base.resolve("target/demo-app-1.2.3.jar");
        Files.write(jar, new byte[0]);
        mojo = new AngularTypeScriptMojo();
        mojo.setLog(log);
        provideProject(mojo, base);
        ((org.apache.maven.project.MavenProject) field(mojo, "project")).getBuild().setFinalName("demo-app-1.2.3");
        set(mojo, "classpathScope", "package");
        set(mojo, "appClasses", List.of(NOT_AN_APP));

        assertDoesNotThrow(mojo::execute);
        assertTrue(log.infoContains("1 project-only entries"), log.info.toString());
    }

    private static Object field(Object target, String name) throws Exception {
        var f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

    private static void compile(Path outputDir, String className, String source) throws Exception {
        Path src = Files.createTempDirectory("src").resolve(className.replace('.', File.separatorChar) + ".java");
        Files.createDirectories(src.getParent());
        Files.writeString(src, source);
        int result = ToolProvider.getSystemJavaCompiler().run(null, null, null, "-d", outputDir.toString(), src.toString());
        assertEquals(0, result, "fixture class must compile");
    }
}
