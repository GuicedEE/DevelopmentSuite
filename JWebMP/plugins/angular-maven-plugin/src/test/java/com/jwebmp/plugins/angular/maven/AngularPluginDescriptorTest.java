package com.jwebmp.plugins.angular.maven;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Reads the {@code plugin.xml} that maven-plugin-plugin generated from the mojo annotations during
 * {@code process-classes} - the descriptor Maven itself reads - and checks the goal contract users rely on.
 */
class AngularPluginDescriptorTest {
    private static final List<String> LIFECYCLE = List.of(
            "validate", "initialize", "generate-sources", "process-sources", "generate-resources", "process-resources",
            "compile", "process-classes", "generate-test-sources", "process-test-sources", "generate-test-resources",
            "process-test-resources", "test-compile", "process-test-classes", "test", "prepare-package", "package",
            "pre-integration-test", "integration-test", "post-integration-test", "verify", "install", "deploy");

    private static Element plugin;
    private static final Map<String, Element> MOJOS = new LinkedHashMap<>();

    @BeforeAll
    static void readDescriptor() throws Exception {
        try (InputStream in = AngularPluginDescriptorTest.class.getResourceAsStream("/META-INF/maven/plugin.xml")) {
            assertNotNull(in, "the plugin descriptor is generated before tests run");
            plugin = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(in).getDocumentElement();
        }
        NodeList mojos = plugin.getElementsByTagName("mojo");
        for (int i = 0; i < mojos.getLength(); i++) {
            Element mojo = (Element) mojos.item(i);
            MOJOS.put(text(mojo, "goal"), mojo);
        }
    }

    private static String text(Element parent, String tag) {
        NodeList nodes = parent.getElementsByTagName(tag);
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i).getParentNode() == parent) {
                return nodes.item(i).getTextContent();
            }
        }
        return null;
    }

    private static Map<String, String> defaults(Element mojo) {
        Element configuration = (Element) mojo.getElementsByTagName("configuration").item(0);
        Map<String, String> result = new HashMap<>();
        NodeList parameters = configuration.getChildNodes();
        for (int i = 0; i < parameters.getLength(); i++) {
            if (parameters.item(i) instanceof Element parameter && parameter.hasAttribute("default-value")) {
                result.put(parameter.getTagName(), parameter.getAttribute("default-value"));
            }
        }
        return result;
    }

    private static Map<String, String> expressions(Element mojo) {
        Element configuration = (Element) mojo.getElementsByTagName("configuration").item(0);
        Map<String, String> result = new HashMap<>();
        NodeList parameters = configuration.getChildNodes();
        for (int i = 0; i < parameters.getLength(); i++) {
            if (parameters.item(i) instanceof Element parameter
                    && !parameter.getAttribute("default-value").startsWith("${project")) {
                // read-only parameters that Maven fills from the project model are not user properties
                result.put(parameter.getTagName(), parameter.getTextContent());
            }
        }
        return result;
    }

    @Test
    void theGoalPrefixAndCoordinatesAreWhatTheReadmeTellsUsersToUse() {
        assertEquals("jwebmp-angular", text(plugin, "goalPrefix"));
        assertEquals("com.jwebmp.plugins", text(plugin, "groupId"));
        assertEquals("angular-maven-plugin", text(plugin, "artifactId"));
        assertEquals("25", text(plugin, "requiredJavaVersion"));
    }

    @Test
    void exposesTheBuildAndWatchGoalsAndTheGeneratedHelpGoal() {
        assertEquals(java.util.Set.of("build", "watch", "help"), MOJOS.keySet());
        assertEquals(AngularTypeScriptMojo.class.getName(), text(MOJOS.get("build"), "implementation"));
        assertEquals(AngularWatchMojo.class.getName(), text(MOJOS.get("watch"), "implementation"));
    }

    @Test
    void theBuildGoalRunsAfterTheClassesItScansHaveBeenCompiled() {
        String phase = text(MOJOS.get("build"), "phase");
        assertNotNull(phase, "the build goal must be bound by default");
        assertTrue(LIFECYCLE.indexOf(phase) >= LIFECYCLE.indexOf("process-classes"), "bound too early: " + phase);
    }

    @Test
    void theWatchGoalIsNeverBoundToTheLifecycleBecauseItBlocksUntilInterrupted() {
        assertNull(text(MOJOS.get("watch"), "phase"));
    }

    @Test
    void bothGoalsNeedAProjectAndTheFullTestClasspathAndAreThreadSafe() {
        for (String goal : List.of("build", "watch")) {
            Element mojo = MOJOS.get(goal);
            assertEquals("true", text(mojo, "requiresProject"), goal);
            assertEquals("test", text(mojo, "requiresDependencyResolution"), goal);
            assertEquals("true", text(mojo, "threadSafe"), goal);
            assertDoesNotThrow(() -> Class.forName(text(mojo, "implementation")), goal);
        }
    }

    @Test
    void noStepThatInstallsDownloadsOrBuildsIsOnByDefault() {
        Map<String, String> defaults = defaults(MOJOS.get("build"));
        for (String parameter : List.of(
                "skip", "installDependencies", "installForce", "ensureToolchain", "downloadNpm", "buildAngular",
                "buildDockerImage", "nginxHttps", "nginxLetsEncrypt", "nginxLetsEncryptStaging")) {
            assertEquals("false", defaults.get(parameter), parameter + " must be opt-in");
        }
    }

    @Test
    void buildDefaultsAreTheDocumentedOnes() {
        Map<String, String> defaults = defaults(MOJOS.get("build"));
        assertEquals("runtime", defaults.get("classpathScope"));
        assertEquals("nginx:alpine", defaults.get("dockerBaseImage"));
        assertEquals("80", defaults.get("nginxHttpPort"));
        assertEquals("true", defaults.get("nginxHttpRedirect"));
        assertEquals("localhost", defaults.get("nginxServerName"));
        assertEquals("/etc/nginx/ssl/server.crt", defaults.get("nginxSslCertificate"));
        assertEquals("/etc/nginx/ssl/server.key", defaults.get("nginxSslCertificateKey"));
    }

    @Test
    void watchDefaults() {
        Map<String, String> defaults = defaults(MOJOS.get("watch"));
        assertEquals("true", defaults.get("watchSources"));
        assertEquals("watch", defaults.get("npmWatchScript"));
        assertEquals("compile", defaults.get("compileGoals"));
        assertEquals("2000", defaults.get("pollIntervalMs"));
    }

    @Test
    void everyUserParameterIsBoundToAJwebmpAngularPropertyAndSharedOnesAgreeBetweenGoals() {
        Map<String, String> build = expressions(MOJOS.get("build"));
        Map<String, String> watch = expressions(MOJOS.get("watch"));
        for (Map<String, String> goal : List.of(build, watch)) {
            goal.forEach((parameter, expression) ->
                    assertTrue(expression.startsWith("${jwebmp.angular."), parameter + " -> " + expression));
        }
        for (String shared : List.of("skip", "appClasses", "outputDirectory", "classpathScope")) {
            assertEquals(build.get(shared), watch.get(shared), shared + " must be one property for both goals");
        }
    }
}
