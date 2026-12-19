// SPDX-License-Identifier: Apache-2.0
package com.guicedee.acceptance.rabbit;

import com.google.inject.Key;
import com.google.inject.name.Names;
import com.guicedee.client.IGuiceContext;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;
import com.guicedee.rabbit.QueueConsumer;
import com.guicedee.rabbit.QueueDefinition;
import com.guicedee.rabbit.QueueExchange;
import com.guicedee.rabbit.QueueOptions;
import com.guicedee.rabbit.QueuePublisher;
import com.guicedee.rabbit.RabbitConnectionOptions;
import com.guicedee.rabbit.implementations.RabbitMQModule;
import com.guicedee.rabbit.implementations.RabbitMQPreStartup;
import com.guicedee.rabbit.implementations.RabbitPostStartup;
import com.rabbitmq.client.ConnectionFactory;
import io.vertx.rabbitmq.RabbitMQMessage;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class RabbitResetProbe {
    private static final String ENABLED = "GUICEDEE_RABBIT_RESET_FIXTURE";
    private static final String QUEUE = "RABBITMQ_RESET_QUEUE_QUEUE_NAME";
    private static final String EXCHANGE = "RABBITMQ_RESET_EXCHANGE_EXCHANGE_NAME";
    private static final String PASSWORD = "RABBITMQ_RESET_CONNECTION_PASSWORD";
    private static final LinkedBlockingQueue<String> RECEIVED = new LinkedBlockingQueue<>();

    public static void main(String[] args) throws Exception {
        if (args.length != 4) {
            throw new IllegalArgumentException("Expected discovery mode, disposable broker host, port and fixture password");
        }
        System.setProperty("GUICEDEE_DISCOVERY_MODE", args[0]);
        System.setProperty("GUICEDEE_SCAN_PACKAGES", RabbitResetProbe.class.getPackageName());
        System.setProperty(ENABLED, "true");
        var context = IGuiceContext.instance();
        System.setProperty(QUEUE, "reset-a");
        System.setProperty(EXCHANGE, "reset-exchange-a");
        System.setProperty("RABBITMQ_RESET_CONNECTION_HOST", args[1]);
        System.setProperty("RABBITMQ_RESET_CONNECTION_PORT", args[2]);
        System.setProperty("RABBITMQ_RESET_CONNECTION_USER", "fixture");
        System.setProperty(PASSWORD, args[3]);

        var factory = new ConnectionFactory();
        factory.setHost(args[1]);
        factory.setPort(Integer.parseInt(args[2]));
        factory.setUsername("fixture");
        factory.setPassword(args[3]);
        try (var observer = factory.newConnection(); var channel = observer.createChannel()) {
            var first = start(context);
            awaitReady(context);
            equal(1, channel.queueDeclarePassive("reset-a").getConsumerCount());
            publish(first.getInstance(publisher("reset-a")), "message-a");
            var firstClient = RabbitMQModule.getPackageClients().values().iterator().next();
            context.destroy();
            check(!firstClient.isConnected(), "First Rabbit client is still connected");
            equal(0, channel.queueDeclarePassive("reset-a").getConsumerCount());
            assertClean();

            System.setProperty(QUEUE, "reset-b");
            System.setProperty(EXCHANGE, "reset-exchange-b");
            var second = start(context);
            awaitReady(context);
            check(first != second, "Reused the first injector");
            absent(second.getExistingBinding(publisher("reset-a")));
            equal(0, channel.queueDeclarePassive("reset-a").getConsumerCount());
            equal(1, channel.queueDeclarePassive("reset-b").getConsumerCount());
            publish(second.getInstance(publisher("reset-b")), "message-b");
            context.destroy();
            equal(0, channel.queueDeclarePassive("reset-b").getConsumerCount());
            assertClean();

            System.setProperty(PASSWORD, "invalid-fixture-password");
            start(context);
            try {
                awaitReady(context);
                throw new AssertionError("Startup unexpectedly succeeded");
            } catch (ExecutionException failure) {
                check(failure.toString().contains("ACCESS_REFUSED"), failure.toString());
            }
            context.destroy();
            assertClean();
            equal(0, channel.queueDeclarePassive("reset-b").getConsumerCount());

            System.setProperty(ENABLED, "false");
            System.setProperty("GUICEDEE_SCAN_PACKAGES", "com.guicedee.acceptance.disabled");
            var disabled = start(context);
            awaitReady(context);
            absent(disabled.getExistingBinding(publisher("reset-b")));
            assertClean();
            System.out.println("RABBIT_RESET_OK mode=" + args[0]
                    + " A=1 B=1 afterDestroy=0 failedStart=clean disabled=0");
        } finally {
            context.destroy();
        }
    }

    private static com.google.inject.Injector start(IGuiceContext context) {
        IGuiceContext.registerModule(RabbitResetProbe.class);
        return context.inject();
    }

    private static void awaitReady(IGuiceContext context) throws Exception {
        context.getLoadingFinished().toCompletionStage().toCompletableFuture().get(20, TimeUnit.SECONDS);
    }

    private static void publish(QueuePublisher publisher, String message) throws Exception {
        publisher.publish(message);
        equal(message, RECEIVED.poll(15, TimeUnit.SECONDS));
        absent(RECEIVED.poll(500, TimeUnit.MILLISECONDS), "Unexpected duplicate delivery");
    }

    private static void assertClean() {
        check(RabbitMQModule.getPackageClients().isEmpty(), "RabbitMQModule.getPackageClients() retained state");
        check(RabbitMQModule.getExchangeClients().isEmpty(), "RabbitMQModule.getExchangeClients() retained state");
        check(RabbitMQModule.getPackageConnectionFutures().isEmpty(), "RabbitMQModule.getPackageConnectionFutures() retained state");
        check(RabbitMQPreStartup.getPackageRabbitMqConnections().isEmpty(), "RabbitMQPreStartup.getPackageRabbitMqConnections() retained state");
        check(RabbitMQPreStartup.getQueueConsumerDefinitions().isEmpty(), "RabbitMQPreStartup.getQueueConsumerDefinitions() retained state");
        check(RabbitPostStartup.getQueueConsumerFutures().isEmpty(), "RabbitPostStartup.getQueueConsumerFutures() retained state");
    }

    private static Key<QueuePublisher> publisher(String queue) {
        return Key.get(QueuePublisher.class, Names.named(queue));
    }

    private static void equal(Object expected, Object actual) {
        check(java.util.Objects.equals(expected, actual), "Expected " + expected + ", got " + actual);
    }

    private static void absent(Object actual) {
        absent(actual, "Unexpected binding");
    }

    private static void absent(Object actual, String message) {
        check(actual == null, message + ": " + actual);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @RabbitConnectionOptions(value = "reset-connection", connectionTimeout = 3000)
    @QueueExchange(value = "reset-exchange", exchangeType = QueueExchange.ExchangeType.Direct, durable = true)
    public static class Connection {}

    @QueueDefinition(value = "reset-queue", options = @QueueOptions(durable = true, autoAck = true,
            transacted = false, fetchCount = 10))
    public static class Handler implements QueueConsumer {
        @Override
        public void consume(RabbitMQMessage message) {
            RECEIVED.offer(message.body().toString());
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
            registration.reflect(Connection.class, Handler.class, RabbitPostStartup.class);
        }
    }
}
