// SPDX-License-Identifier: Apache-2.0
package com.guicedee.acceptance.representations;

import com.guicedee.client.IGuiceContext;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.client.services.IJsonCodec;
import com.guicedee.client.utils.Discovery;
import com.guicedee.client.utils.JsonRepresentation;
import com.guicedee.kotlin.GuicedCoroutines;
import com.guicedee.modules.services.jsonrepresentation.IJsonRepresentation;
import com.guicedee.modules.services.xmlrepresentation.IXmlRepresentation;
import io.vertx.core.Future;
import io.vertx.core.json.Json;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import kotlinx.coroutines.DelayKt;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;

import java.io.IOException;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.lang.reflect.Type;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

public final class RepresentationResetProbe {
    private static final Set<String> PROVIDERS = Set.of(LocalIndex.class.getName(), LocalCodec.class.getName(),
            LocalJaxbFactory.class.getName());

    public static void main(String[] args) throws Exception {
        String mode = args[0];
        var retired = new ReferenceQueue<ClassLoader>();
        var loaders = runCycles(mode, Path.of(args[1]), retired);
        System.out.println("REPRESENTATION_RESET_OK mode=" + mode
                + " discovery=A,B codec=A,B JSON=A,B JAXB=1,1 caller=preserved Kotlin=cancelled,restarted");
        if (args.length > 2 && args[2].equals("reclaim")) {
            awaitReclamation(loaders, retired);
            System.out.println("REPRESENTATION_LOADERS_RECLAIMED mode=" + mode + " collected=2");
        }
    }

    private static List<WeakReference<ClassLoader>> runCycles(String mode, Path loaders,
                                                              ReferenceQueue<ClassLoader> retired) throws Exception {
        System.setProperty("GUICEDEE_DISCOVERY_MODE", mode);
        System.setProperty(JAXBContext.JAXB_CONTEXT_FACTORY, LocalJaxbFactory.class.getName());
        var context = IGuiceContext.instance();
        var thread = Thread.currentThread();
        var originalLoader = thread.getContextClassLoader();
        IJsonRepresentation.registerModule(serializer("caller", CallerValue.class, "caller"));
        var callerMapper = IJsonRepresentation.getObjectMapper();
        try (var loaderA = providerLoader(loaders.resolve("a")); var loaderB = providerLoader(loaders.resolve("b"))) {
            thread.setContextClassLoader(loaderA);
            var runtimeA = start(context);
            var indexA = loaderA.loadClass(LocalIndex.class.getName());
            check(Discovery.registeredClasses().contains(indexA), "A discovery entry missing");
            check(JsonRepresentation.require().getClass().getClassLoader() == loaderA, "A codec was not selected");
            verifyCycle("A");
            verifyXml("A", loaderA);
            eq("A", await(runtimeA.<String>future((scope, continuation) -> "A")));
            var entered = new CompletableFuture<Void>();
            var suspended = runtimeA.<String>future((scope, continuation) -> {
                entered.complete(null);
                return DelayKt.awaitCancellation(continuation);
            }).toCompletionStage().toCompletableFuture();
            entered.get(15, TimeUnit.SECONDS);
            context.destroy();
            cancelled(suspended);
            verifyBaseline(callerMapper);

            thread.setContextClassLoader(loaderB);
            var runtimeB = start(context);
            check(runtimeA != runtimeB, "B reused the A Kotlin runtime");
            var indexB = loaderB.loadClass(LocalIndex.class.getName());
            check(indexA != indexB && Discovery.registeredClasses().contains(indexB), "B discovery entry missing");
            check(!Discovery.registeredClasses().contains(indexA), "A discovery entry survived into B");
            check(JsonRepresentation.require().getClass().getClassLoader() == loaderB, "B codec was not selected");
            verifyCycle("B");
            verifyXml("B", loaderB);
            eq("B", await(runtimeB.<String>future((scope, continuation) -> "B")));
            context.destroy();
            verifyBaseline(callerMapper);
            return List.of(new WeakReference<>(loaderA, retired), new WeakReference<>(loaderB, retired));
        } finally {
            context.destroy();
            thread.setContextClassLoader(originalLoader);
        }
    }

    private static void awaitReclamation(List<WeakReference<ClassLoader>> loaders,
                                        ReferenceQueue<ClassLoader> retired) throws InterruptedException {
        var awaiting = new java.util.HashSet<>(loaders);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(12);
        while (!awaiting.isEmpty() && System.nanoTime() < deadline) {
            System.gc();
            awaiting.remove(retired.remove(200));
        }
        for (var reference : awaiting) {
            var retained = reference.get();
            if (retained != null) {
                var threads = Thread.getAllStackTraces().keySet().stream()
                        .filter(thread -> thread.getContextClassLoader() == retained).map(Thread::getName).toList();
                System.err.println("Retired loader " + retained.getName() + " retained. Context-loader threads " + threads);
            }
        }
        check(awaiting.isEmpty(), "Provider classloaders still reachable after reset: " + awaiting.size());
    }

    static GuicedCoroutines start(IGuiceContext context) throws Exception {
        IGuiceContext.registerModule(RepresentationResetProbe.class);
        var injector = context.inject();
        await(context.getLoadingFinished());
        return injector.getInstance(GuicedCoroutines.class);
    }

    static void verifyCycle(String marker) {
        check(hasKotlinModule(), "Kotlin Jackson module missing during " + marker);
        eq("{\"value\":\"payload\"}", Json.encode(new Payload("payload")));
        IJsonRepresentation.registerModule(serializer("cycle-" + marker, Payload.class, marker));
        var payload = new Payload("payload");
        eq('"' + marker + '"', JsonRepresentation.require().write(payload));
        eq('"' + marker + '"', Json.encode(payload));
        eq("\"caller\"", Json.encode(new CallerValue()));
    }

    static void verifyBaseline(Object callerMapper) {
        check(IJsonRepresentation.getObjectMapper() == callerMapper, "Caller mapper not restored");
        check(!hasKotlinModule(), "Kotlin Jackson module survived teardown");
        eq("{\"value\":\"payload\"}", Json.encode(new Payload("payload")));
        eq("\"caller\"", Json.encode(new CallerValue()));
    }

    private static boolean hasKotlinModule() {
        return IJsonRepresentation.getObjectMapper().registeredModules().stream()
                .anyMatch(module -> module.getClass().getName().equals("tools.jackson.module.kotlin.KotlinModule"));
    }

    private static void verifyXml(String marker, ClassLoader loader) throws Exception {
        var payload = new XmlPayload();
        payload.value = marker;
        eq(marker, payload.fromXml(payload.toXml(), XmlPayload.class).value);
        eq(1, loader.loadClass(LocalJaxbFactory.class.getName()).getField("created").getInt(null));
    }

    static <T> SimpleModule serializer(String name, Class<T> type, String marker) {
        return new SimpleModule(name).addSerializer(type, new ValueSerializer<T>() {
            @Override
            public void serialize(T value, JsonGenerator generator, SerializationContext context) {
                generator.writeString(marker);
            }
        });
    }

    private static URLClassLoader providerLoader(Path root) throws IOException {
        installProvider(root, IGuiceDiscovery.class, LocalIndex.class);
        installProvider(root, IJsonCodec.class, LocalCodec.class);
        copyProvider(root, LocalJaxbFactory.class);
        // Each loader defines the providers itself. The framework and contracts remain in the boot layer.
        return new URLClassLoader("provider-" + root.getFileName(), new URL[]{root.toUri().toURL()},
                RepresentationResetProbe.class.getClassLoader()) {
            @Override
            protected synchronized Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (!PROVIDERS.contains(name)) {
                    return super.loadClass(name, resolve);
                }
                var type = findLoadedClass(name);
                if (type == null) type = findClass(name);
                if (resolve) resolveClass(type);
                return type;
            }
        };
    }

    private static void installProvider(Path root, Class<?> contract, Class<?> provider) throws IOException {
        copyProvider(root, provider);
        var registration = root.resolve("META-INF/services").resolve(contract.getName());
        Files.createDirectories(registration.getParent());
        Files.writeString(registration, provider.getName() + "\n");
    }

    private static void copyProvider(Path root, Class<?> provider) throws IOException {
        String name = provider.getName().replace('.', '/') + ".class";
        var destination = root.resolve(name);
        Files.createDirectories(destination.getParent());
        try (var bytes = provider.getResourceAsStream("/" + name)) {
            Files.write(destination, Objects.requireNonNull(bytes, name).readAllBytes());
        }
    }

    static void cancelled(CompletableFuture<?> future) throws Exception {
        try {
            future.get(15, TimeUnit.SECONDS);
            throw new AssertionError("Suspended call completed normally during teardown");
        } catch (CancellationException expected) {
            // The bridge can report cancellation directly or wrap it as an exceptional completion.
        } catch (ExecutionException wrapped) {
            check(wrapped.getCause() instanceof CancellationException, "Suspended call failed without cancellation");
        }
    }

    static <T> T await(Future<T> future) throws Exception {
        return future.toCompletionStage().toCompletableFuture().get(15, TimeUnit.SECONDS);
    }

    static void eq(Object expected, Object actual) {
        check(Objects.equals(expected, actual), "Expected " + expected + " but got " + actual);
    }

    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public record Payload(String value) {}

    public record CallerValue() {}

    @XmlRootElement
    @XmlAccessorType(XmlAccessType.FIELD)
    public static final class XmlPayload implements IXmlRepresentation<XmlPayload> {
        public String value;
    }

    public static final class LocalJaxbFactory extends org.glassfish.jaxb.runtime.v2.JAXBContextFactory {
        public static int created;

        @Override
        public JAXBContext createContext(Class<?>[] classes, Map<String, ?> properties) throws JAXBException {
            created++;
            return super.createContext(classes, properties);
        }
    }

    public static final class LocalIndex implements IGuiceDiscovery<LocalIndex> {
        @Override
        public List<Class<?>> classes() {
            return List.of(getClass());
        }
    }

    public static final class LocalCodec implements IJsonCodec {
        @Override
        public Integer sortOrder() {
            return 1;
        }

        @Override
        public String write(Object value) {
            return IJsonRepresentation.getObjectMapper().writeValueAsString(value);
        }

        @Override
        public <T> T read(String json, Type type) {
            var mapper = IJsonRepresentation.getObjectMapper();
            return mapper.readValue(json, mapper.getTypeFactory().constructType(type));
        }

        @Override
        public <T> T convert(Object value, Type type) {
            var mapper = IJsonRepresentation.getObjectMapper();
            return mapper.convertValue(value, mapper.getTypeFactory().constructType(type));
        }

        @Override
        public void update(Object target, Object source) {
            var mapper = IJsonRepresentation.getObjectMapper();
            mapper.readerForUpdating(target).readValue(mapper.writeValueAsString(source));
        }
    }
}
