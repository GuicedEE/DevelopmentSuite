// SPDX-License-Identifier: Apache-2.0
package com.guicedee.acceptance.kafka;

import com.google.inject.Injector;
import com.google.inject.Key;
import com.google.inject.name.Names;
import com.guicedee.client.IGuiceContext;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.kafka.KafkaConnectionOptions;
import com.guicedee.kafka.KafkaTopicConsumer;
import com.guicedee.kafka.KafkaTopicDefinition;
import com.guicedee.kafka.KafkaTopicPublisher;
import com.guicedee.kafka.implementations.KafkaModule;
import com.guicedee.kafka.implementations.KafkaPostStartup;
import com.guicedee.kafka.implementations.KafkaPreStartup;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.kafka.admin.KafkaAdminClient;
import io.vertx.kafka.admin.NewTopic;
import io.vertx.kafka.client.consumer.KafkaConsumerRecord;
import org.apache.kafka.clients.consumer.CooperativeStickyAssignor;
import org.apache.kafka.clients.consumer.RangeAssignor;
import org.apache.kafka.common.errors.GroupIdNotFoundException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class KafkaResetProbe {
    private static final String ENABLED = "GUICEDEE_KAFKA_NATIVE_RESET";
    private static final LinkedBlockingQueue<String> RECEIVED = new LinkedBlockingQueue<>();

    public static void main(String[] args) throws Exception {
        System.setProperty("GUICEDEE_DISCOVERY_MODE", args[0]);
        System.setProperty("GUICEDEE_SCAN_PACKAGES", KafkaResetProbe.class.getPackageName());
        System.setProperty("KAFKA_RESET_CONNECTION_BOOTSTRAP_SERVERS", args[1]);
        System.setProperty(ENABLED, "true");
        var context = IGuiceContext.instance();
        var observer = Vertx.vertx();
        var admin = KafkaAdminClient.create(observer, Map.of("bootstrap.servers", args[1]));
        try {
            await(admin.createTopics(List.of(new NewTopic("reset-a", 1, (short) 1),
                    new NewTopic("reset-b", 1, (short) 1))));
            var first = cycle(context, admin, "a");
            var second = cycle(context, admin, "b");
            check(first != second, "B reused A's injector");

            System.setProperty("KAFKA_RESET_CONNECTION_KEY_DESERIALIZER", "invalid.fixture.Deserializer");
            try {
                start(context);
                throw new AssertionError("An invalid deserializer was accepted");
            } catch (RuntimeException failed) {
                Throwable cause = failed;
                while (cause.getCause() != null) cause = cause.getCause();
                check(String.valueOf(cause.getMessage()).contains("invalid.fixture.Deserializer"), failed.toString());
            }
            check(context.existingInjector().isEmpty(), "Failed startup left an injector");
            assertClean();

            System.setProperty(ENABLED, "false");
            System.setProperty("GUICEDEE_SCAN_PACKAGES", "com.guicedee.acceptance.disabled");
            var disabled = start(context);
            check(disabled.getExistingBinding(publisher("reset-b")) == null, "Disabled startup bound a publisher");
            assertClean();
            System.out.println("KAFKA_RESET_OK mode=" + args[0] + " A=1 B=1 afterDestroy=0 failedStart=clean disabled=0");
        } finally {
            try {
                context.destroy();
            } finally {
                try {
                    await(admin.close());
                } finally {
                    await(observer.close());
                }
            }
        }
    }

    private static Injector cycle(IGuiceContext context, KafkaAdminClient admin, String marker) throws Exception {
        String topic = "reset-" + marker;
        String group = "reset-group-" + marker;
        System.setProperty("KAFKA_RESET_TOPIC_TOPIC_NAME", topic);
        System.setProperty("KAFKA_RESET_CONNECTION_GROUP_ID", group);
        var injector = start(context);
        waitForMembers(admin, group, 1);
        check(KafkaPostStartup.getTopicConsumers().keySet().equals(Set.of(topic)), "Unexpected registered topics");
        if (marker.equals("b")) {
            check(injector.getExistingBinding(publisher("reset-a")) == null, "B retained A's publisher");
        }
        await(injector.getInstance(publisher(topic)).send("key", "message-" + marker));
        check((topic + ":message-" + marker).equals(RECEIVED.poll(15, TimeUnit.SECONDS)), "Message missing on " + topic);
        check(RECEIVED.poll(500, TimeUnit.MILLISECONDS) == null, "Unexpected duplicate delivery");
        context.destroy();
        waitForMembers(admin, group, 0);
        assertClean();
        return injector;
    }

    private static void waitForMembers(KafkaAdminClient admin, String group, int expected) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        int count;
        do {
            try {
                count = await(admin.describeConsumerGroups(List.of(group))).get(group).getMembers().size();
            } catch (ExecutionException failed) {
                if (!(failed.getCause() instanceof GroupIdNotFoundException)) throw failed;
                count = 0;
            }
            if (count == expected) return;
            Thread.sleep(100);
        } while (System.nanoTime() < deadline);
        throw new AssertionError("Group " + group + " had " + count + " members, expected " + expected);
    }

    private static void assertClean() {
        check(KafkaPostStartup.getTopicConsumers().isEmpty() && KafkaPostStartup.getAdminClients().isEmpty()
                && KafkaModule.getPackageConsumers().isEmpty() && KafkaModule.getPackageProducers().isEmpty()
                && KafkaModule.getAdminClients().isEmpty(), "Kafka retained client state");
        check(KafkaPreStartup.getPackageKafkaConnections().isEmpty()
                && KafkaPreStartup.getTopicConnectionNames().isEmpty(), "Kafka retained discovery metadata");
    }

    private static Key<KafkaTopicPublisher> publisher(String topic) {
        return Key.get(KafkaTopicPublisher.class, Names.named(topic));
    }

    private static Injector start(IGuiceContext context) throws Exception {
        IGuiceContext.registerModule(KafkaResetProbe.class);
        var injector = context.inject();
        await(context.getLoadingFinished());
        return injector;
    }

    private static <T> T await(Future<T> future) throws Exception {
        return future.toCompletionStage().toCompletableFuture().get(25, TimeUnit.SECONDS);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @KafkaConnectionOptions(value = "reset-connection", requestTimeoutMs = 5000)
    public static class Connection {}

    @KafkaTopicDefinition("reset-topic")
    public static class Handler implements KafkaTopicConsumer<String, String> {
        @Override
        public void consume(KafkaConsumerRecord<String, String> record) {
            RECEIVED.offer(record.topic() + ":" + record.value());
        }
    }

    public static class Index implements IGuiceDiscovery<Index> {
        @Override
        public List<Class<?>> classes() {
            return Boolean.getBoolean(ENABLED) ? List.of(Connection.class, Handler.class) : List.of();
        }
    }

    public static class NativeConfiguration implements GuiceNativeConfiguration {
        @Override
        public void configure(GuiceNativeRegistration registration) {
            registration.reflect(Connection.class, Handler.class, KafkaPostStartup.class, StringSerializer.class, StringDeserializer.class,
                    RangeAssignor.class, CooperativeStickyAssignor.class);
            var kafka = StringDeserializer.class.getModule();
            for (String type : List.of("org.apache.kafka.common.metrics.JmxReporter",
                    "org.apache.kafka.common.security.oauthbearer.DefaultJwtRetriever",
                    "org.apache.kafka.common.security.oauthbearer.DefaultJwtValidator")) {
                registration.reflect(Objects.requireNonNull(Class.forName(kafka, type), type));
            }
        }
    }
}
