package com.jwebmp.plugins.angular.maven;

import com.jwebmp.plugins.angular.maven.MojoTestSupport.CapturingLog;
import com.jwebmp.plugins.angular.maven.MojoTestSupport.SavedProperties;
import org.apache.maven.model.Resource;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.project.MavenProject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static com.jwebmp.plugins.angular.maven.MojoTestSupport.call;
import static com.jwebmp.plugins.angular.maven.MojoTestSupport.provideProject;
import static com.jwebmp.plugins.angular.maven.MojoTestSupport.set;
import static org.junit.jupiter.api.Assertions.*;

/** The watch goal blocks until interrupted, so only its start-up decisions and its file filters can run in a test. */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class AngularWatchMojoTest {
    @TempDir
    Path base;

    private SavedProperties properties;
    private AngularWatchMojo mojo;
    private CapturingLog log;

    @BeforeEach
    void newMojo() {
        properties = new SavedProperties();
        mojo = new AngularWatchMojo();
        log = new CapturingLog();
        mojo.setLog(log);
        provideProject(mojo, base);
    }

    @AfterEach
    void restoreProperties() {
        properties.close();
    }

    // ---- execute() -------------------------------------------------------------------------------------------

    @Test
    void skipReturnsImmediately() throws Exception {
        set(mojo, "skip", true);

        mojo.execute();

        assertTrue(log.infoContains("Skipping JWebMP Angular watch"), log.info.toString());
        assertNull(System.getProperty("jwebmp.outputDirectory"));
    }

    @Test
    void withoutAnyAppItWarnsAndReturnsInsteadOfWaitingForever() throws Exception {
        set(mojo, "appClasses", List.of(java.util.ArrayList.class.getName()));

        mojo.execute();

        assertTrue(log.warnContains("No @NgApp implementations found; nothing to watch."), log.warn.toString());
        assertEquals(base.resolve("target").toFile().getAbsolutePath(), System.getProperty("jwebmp.outputDirectory"));
    }

    @Test
    void aConfiguredOutputDirectoryIsResolvedAgainstTheBaseDirectory() throws Exception {
        set(mojo, "appClasses", List.of(java.util.ArrayList.class.getName()));
        set(mojo, "outputDirectory", "ng");

        mojo.execute();

        assertEquals(base.resolve("ng").toFile().getAbsolutePath(), System.getProperty("jwebmp.outputDirectory"));
    }

    @Test
    void anUnknownAppClassFailsWatchModeWithTheCause() {
        set(mojo, "appClasses", List.of("com.example.MissingApp"));

        MojoExecutionException failure = assertThrows(MojoExecutionException.class, mojo::execute);

        assertEquals("Error during watch mode", failure.getMessage());
        assertInstanceOf(ClassNotFoundException.class, failure.getCause());
    }

    // ---- which file changes trigger a rebuild ----------------------------------------------------------------

    @Test
    void javaIsTheOnlyWatchedExtensionByDefault() throws Exception {
        assertEquals(Set.of("java"), call(mojo, "getWatchedSourceExtensions"));
    }

    @Test
    void configuredExtensionsAreNormalisedAndBlanksIgnored() throws Exception {
        set(mojo, "sourceExtensions", Arrays.asList(" Java ", "KT", " ", null));

        assertEquals(Set.of("java", "kt"), call(mojo, "getWatchedSourceExtensions"));
    }

    @Test
    void fileNamesAreMatchedByExtensionCaseInsensitively() throws Exception {
        Set<String> java = Set.of("java");
        assertTrue((boolean) call(mojo, "isWatchedSourceFile", "Foo.java", java));
        assertTrue((boolean) call(mojo, "isWatchedSourceFile", "Foo.JAVA", java));
        assertTrue((boolean) call(mojo, "isWatchedSourceFile", "a.b.java", java));
        assertFalse((boolean) call(mojo, "isWatchedSourceFile", "Foo.class", java));
        assertFalse((boolean) call(mojo, "isWatchedSourceFile", "Foo.java.bak", java));
        assertFalse((boolean) call(mojo, "isWatchedSourceFile", "Foo", java), "no extension");
        assertFalse((boolean) call(mojo, "isWatchedSourceFile", "Foo.", java), "trailing dot");
        assertFalse((boolean) call(mojo, "isWatchedSourceFile", ".java", Set.of()), "nothing is watched when no extension is");
    }

    // ---- which directories are watched -----------------------------------------------------------------------

    private MavenProject project() throws Exception {
        return (MavenProject) field("project");
    }

    private Object field(String name) throws Exception {
        var f = AngularWatchMojo.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(mojo);
    }

    @Test
    void sourceRootsResourceDirectoriesAndAdditionalDirectoriesAreWatchedWhenTheyExist() throws Exception {
        Path sources = Files.createDirectories(base.resolve("src/main/java"));
        Path resources = Files.createDirectories(base.resolve("src/main/resources"));
        Path extra = Files.createDirectories(base.resolve("generated"));
        project().addCompileSourceRoot(sources.toString());
        project().addCompileSourceRoot(base.resolve("src/missing").toString());
        Resource resource = new Resource();
        resource.setDirectory(resources.toString());
        project().getBuild().addResource(resource);
        set(mojo, "additionalSourceDirectories", Arrays.asList("generated", "absent", " ", null));

        List<Path> dirs = call(mojo, "resolveSourceDirectories");

        assertEquals(List.of(sources, resources, extra.toFile().toPath()), dirs);
        assertTrue(log.warnContains("additional source directory does not exist"), log.warn.toString());
    }

    @Test
    void anyFileUnderAResourceDirectoryIsARebuildTriggerButSourceRootsAreNot() throws Exception {
        Path sources = Files.createDirectories(base.resolve("src/main/java/com/acme"));
        Path resources = Files.createDirectories(base.resolve("src/main/resources/static"));
        project().addCompileSourceRoot(base.resolve("src/main/java").toString());
        Resource resource = new Resource();
        resource.setDirectory(base.resolve("src/main/resources").toString());
        project().getBuild().addResource(resource);
        call(mojo, "resolveSourceDirectories");

        assertTrue((boolean) call(mojo, "isUnderResourceDirectory", resources));
        assertTrue((boolean) call(mojo, "isUnderResourceDirectory", base.resolve("src/main/resources")));
        assertFalse((boolean) call(mojo, "isUnderResourceDirectory", sources));
        assertFalse((boolean) call(mojo, "isUnderResourceDirectory", base.resolve("src/main/resources-other")));
    }

    // ---- the maven command used for recompiling --------------------------------------------------------------

    @Test
    void theMavenCommandIsFoundInAnEnclosingDirectoryOrFallsBackToThePath() throws Exception {
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        String name = windows ? "mvn.cmd" : "mvn";
        File nested = Files.createDirectories(base.resolve("a/b/c")).toFile();

        String fallback = call(mojo, "resolveMavenCommand", nested);
        // the lookup would find a launcher in a parent of the temp directory before it falls back
        org.junit.jupiter.api.Assumptions.assumeTrue(fallback.equals(name), "a mvn launcher exists above " + base);

        Path launcher = Files.writeString(base.resolve("a/" + name), "");
        assertEquals(launcher.toFile().getAbsolutePath(), call(mojo, "resolveMavenCommand", nested));
    }

    @Test
    void theWrapperOfTheProjectIsPreferredOverAMavenLauncherInTheSameDirectory() throws Exception {
        File dir = Files.createDirectories(base.resolve("project")).toFile();
        Files.writeString(base.resolve("project/mvn.cmd"), "");
        Path wrapper = Files.writeString(base.resolve("project/mvnw.cmd"), "");

        assertEquals(wrapper.toFile().getAbsolutePath(), AngularWatchMojo.resolveMavenCommand(dir, true));
    }

    @Test
    void theWrapperIsFoundInAParentDirectoryAndBeatsAMavenLauncherThatIsCloser() throws Exception {
        File nested = Files.createDirectories(base.resolve("repo/module/deeper")).toFile();
        Files.writeString(base.resolve("repo/module/mvn.cmd"), "");
        Path wrapper = Files.writeString(base.resolve("repo/mvnw.cmd"), "");

        assertEquals(wrapper.toFile().getAbsolutePath(), AngularWatchMojo.resolveMavenCommand(nested, true));
    }

    @Test
    void withoutAWrapperAMavenLauncherInAnEnclosingDirectoryIsUsed() throws Exception {
        File nested = Files.createDirectories(base.resolve("a/b")).toFile();
        Path launcher = Files.writeString(base.resolve("a/mvn.cmd"), "");

        assertEquals(launcher.toFile().getAbsolutePath(), AngularWatchMojo.resolveMavenCommand(nested, true));
    }

    @Test
    void withNeitherTheBareLauncherNameIsLeftToThePath() throws Exception {
        File nested = Files.createDirectories(base.resolve("lonely/dir")).toFile();
        // the lookup would find a launcher in a parent of the temp directory before it falls back
        org.junit.jupiter.api.Assumptions.assumeTrue(
                AngularWatchMojo.resolveMavenCommand(nested, true).equals("mvn.cmd")
                        && AngularWatchMojo.resolveMavenCommand(nested, false).equals("mvn"),
                "a Maven launcher exists above " + base);

        assertEquals("mvn.cmd", AngularWatchMojo.resolveMavenCommand(nested, true));
        assertEquals("mvn", AngularWatchMojo.resolveMavenCommand(nested, false));
    }

    @Test
    void theNamesOfTheWrapperAndTheLauncherFollowThePlatform() throws Exception {
        File dir = Files.createDirectories(base.resolve("names")).toFile();
        Path windowsWrapper = Files.writeString(base.resolve("names/mvnw.cmd"), "");
        Path posixWrapper = Files.writeString(base.resolve("names/mvnw"), "");
        posixWrapper.toFile().setExecutable(true);

        assertEquals(windowsWrapper.toFile().getAbsolutePath(), AngularWatchMojo.resolveMavenCommand(dir, true));
        org.junit.jupiter.api.Assumptions.assumeTrue(posixWrapper.toFile().canExecute(), "no execute bit on this file system");
        assertEquals(posixWrapper.toFile().getAbsolutePath(), AngularWatchMojo.resolveMavenCommand(dir, false));
    }

    @Test
    void aWrapperThatCannotBeExecutedOnAPosixSystemIsSkipped() throws Exception {
        File dir = Files.createDirectories(base.resolve("noexec")).toFile();
        Path wrapper = Files.writeString(base.resolve("noexec/mvnw"), "");
        wrapper.toFile().setExecutable(false);
        org.junit.jupiter.api.Assumptions.assumeFalse(wrapper.toFile().canExecute(), "this file system has no execute bit");

        String resolved = AngularWatchMojo.resolveMavenCommand(dir, false);

        assertNotEquals(wrapper.toFile().getAbsolutePath(), resolved);
    }
}
