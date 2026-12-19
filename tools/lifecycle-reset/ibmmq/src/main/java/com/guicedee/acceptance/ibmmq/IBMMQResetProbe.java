// SPDX-License-Identifier: Apache-2.0
package com.guicedee.acceptance.ibmmq;

import com.google.inject.Key;
import com.google.inject.name.Names;
import com.guicedee.client.IGuiceContext;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;
import com.guicedee.ibmmq.IBMMQConnectionOptions;
import com.guicedee.ibmmq.IBMMQConsumer;
import com.guicedee.ibmmq.IBMMQPublisher;
import com.guicedee.ibmmq.IBMMQQueueDefinition;
import com.guicedee.ibmmq.IBMMQQueueOptions;
import com.guicedee.ibmmq.implementations.IBMMQModule;
import com.guicedee.ibmmq.implementations.IBMMQPostStartup;
import com.guicedee.ibmmq.implementations.IBMMQPreStartup;
import com.ibm.msg.client.jakarta.jms.JmsFactoryFactory;
import com.ibm.msg.client.jakarta.wmq.WMQConstants;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSContext;
import jakarta.jms.JMSException;
import jakarta.jms.Message;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class IBMMQResetProbe {
    private static final String ENABLED = "GUICEDEE_IBMMQ_RESET_FIXTURE";
    private static final String QUEUE = "IBMMQ_RESET_QUEUE_QUEUE_NAME";
    private static final String A = "DEV.QUEUE.1";
    private static final String B = "DEV.QUEUE.2";
    private static final LinkedBlockingQueue<String> RECEIVED = new LinkedBlockingQueue<>();

    public static void main(String[] args) throws Exception {
        if (args.length < 4 || args.length > 5) {
            throw new IllegalArgumentException("Expected discovery mode, disposable broker host, port and fixture password");
        }
        System.setProperty("GUICEDEE_DISCOVERY_MODE", args[0]);
        System.setProperty("GUICEDEE_SCAN_PACKAGES", IBMMQResetProbe.class.getPackageName());
        System.setProperty(ENABLED, "true");
        var context = IGuiceContext.instance();
        System.setProperty(QUEUE, A);
        System.setProperty("IBMMQ_RESET_CONNECTION_HOST", args[1]);
        System.setProperty("IBMMQ_RESET_CONNECTION_PORT", args[2]);
        System.setProperty("IBMMQ_RESET_CONNECTION_PASSWORD", args[3]);

        if (args.length == 5 && args[4].equals("durable-topic")) {
            durableTopics(context, args);
            return;
        }

        var observer = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        long idlePollers = pollerCount();
        try {
            var first = start(context);
            awaitReady(context);
            assertQueueHandles(observer, A, 1);
            equal(idlePollers + 1, pollerCount());
            var oldPublisher = first.getInstance(publisher(A));
            publish(oldPublisher, "message-a");
            context.destroy();
            assertQueueHandles(observer, A, 0);
            assertClean(idlePollers);

            System.setProperty(QUEUE, B);
            var second = start(context);
            awaitReady(context);
            check(first != second, "Reused the first injector");
            absent(second.getExistingBinding(publisher(A)));
            assertQueueHandles(observer, A, 0);
            assertQueueHandles(observer, B, 1);
            equal(idlePollers + 1, pollerCount());
            publish(second.getInstance(publisher(B)), "message-b");
            context.destroy();
            assertQueueHandles(observer, B, 0);
            assertClean(idlePollers);
            oldPublisher.publish("stale-publisher");
            assertQueueHandles(observer, A, 0);

            System.setProperty(QUEUE, "DEV.LIFECYCLE.MISSING");
            start(context);
            try {
                awaitReady(context);
                throw new AssertionError("Startup unexpectedly succeeded");
            } catch (ExecutionException failure) {
                check(failure.toString().contains("DEV.LIFECYCLE.MISSING"), failure.toString());
            }
            check(!IBMMQPostStartup.getConsumerContexts().isEmpty(), "Expected a partial JMS context");
            context.destroy();
            assertClean(idlePollers);

            System.setProperty(ENABLED, "false");
            System.setProperty("GUICEDEE_SCAN_PACKAGES", "com.guicedee.acceptance.disabled");
            var disabled = start(context);
            awaitReady(context);
            absent(disabled.getExistingBinding(publisher(B)));
            assertClean(idlePollers);
            System.out.println("IBMMQ_RESET_OK mode=" + args[0]
                    + " A=1 B=1 afterDestroy=0 pollers=0 failedStart=clean disabled=0");
        } finally {
            context.destroy();
        }
    }

    private static void durableTopics(IGuiceContext context, String[] args) throws Exception {
        String topicA = "dev/lifecycle/reset/a";
        String topicB = "dev/lifecycle/reset/b";
        long idlePollers = pollerCount();
        System.setProperty("IBMMQ_RESET_QUEUE_QUEUE_TOPIC", "true");
        System.setProperty("IBMMQ_RESET_CONNECTION_CLIENT_ID", "guicedee-lifecycle");
        try (var caller = callerFactory(args).createContext("app", args[3])) {
            var first = startDurable(context, topicA, "durable-a", idlePollers);
            sendAndReceive(caller, topicA, "live-a");
            var durableFactory = IBMMQModule.getConnectionFactories().get("reset-connection");
            context.destroy();
            assertClean(idlePollers);
            caller.createProducer().send(caller.createTopic(topicA), "offline-a");
            absent(RECEIVED.poll(500, TimeUnit.MILLISECONDS), "A still received after destroy");

            var second = startDurable(context, topicB, "durable-b", idlePollers);
            check(first != second, "Reused the first injector");
            absent(second.getExistingBinding(publisher(topicA)));
            sendAndReceive(caller, topicB, "live-b");
            context.destroy();
            assertClean(idlePollers);

            startDurable(context, topicA, "durable-a", idlePollers);
            equal("offline-a", RECEIVED.poll(15, TimeUnit.SECONDS));
            absent(RECEIVED.poll(500, TimeUnit.MILLISECONDS), "Unexpected duplicate durable delivery");
            context.destroy();
            assertClean(idlePollers);

            // Removal is caller-owned. The reset closes consumers and retains broker-side subscriptions.
            try (var cleanup = durableFactory.createContext(JMSContext.AUTO_ACKNOWLEDGE)) {
                cleanup.unsubscribe("durable-a_0");
                cleanup.unsubscribe("durable-b_0");
            }
            System.out.println("IBMMQ_RESET_OK mode=" + args[0]
                    + " profile=durable-topic A=1 B=1 offlineA=replayed-once pollers=0");
        } finally {
            context.destroy();
        }
    }

    private static com.google.inject.Injector startDurable(IGuiceContext context, String topic, String subscription,
                                                          long idlePollers) throws Exception {
        System.setProperty(QUEUE, topic);
        System.setProperty("IBMMQ_RESET_QUEUE_QUEUE_DURABLE_SUBSCRIPTION", subscription);
        var injector = start(context);
        awaitReady(context);
        equal(1, IBMMQPostStartup.getJmsConsumers().size());
        equal(idlePollers + 1, pollerCount());
        check(injector.getExistingBinding(publisher(topic)) != null, "New topic publisher was not bound");
        return injector;
    }

    private static ConnectionFactory callerFactory(String[] args) throws JMSException {
        var factory = JmsFactoryFactory.getInstance(WMQConstants.JAKARTA_WMQ_PROVIDER).createConnectionFactory();
        factory.setStringProperty(WMQConstants.WMQ_HOST_NAME, args[1]);
        factory.setIntProperty(WMQConstants.WMQ_PORT, Integer.parseInt(args[2]));
        factory.setStringProperty(WMQConstants.WMQ_QUEUE_MANAGER, "QM1");
        factory.setStringProperty(WMQConstants.WMQ_CHANNEL, "DEV.APP.SVRCONN");
        factory.setIntProperty(WMQConstants.WMQ_CONNECTION_MODE, WMQConstants.WMQ_CM_CLIENT);
        factory.setBooleanProperty(WMQConstants.USER_AUTHENTICATION_MQCSP, true);
        return factory;
    }

    private static void sendAndReceive(JMSContext caller, String topic, String message) throws Exception {
        caller.createProducer().send(caller.createTopic(topic), message);
        equal(message, RECEIVED.poll(15, TimeUnit.SECONDS));
        absent(RECEIVED.poll(500, TimeUnit.MILLISECONDS), "Unexpected duplicate durable delivery");
    }

    private static void assertQueueHandles(BufferedReader observer, String queue, int expected) throws Exception {
        System.out.println("IBM_MQ_HANDLES " + queue + " " + expected);
        System.out.flush();
        equal("OK", observer.readLine());
    }

    private static long pollerCount() {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(thread -> thread.isAlive() && thread.getName().equals("ibmmq-consumer-poller")).count();
    }

    private static void assertClean(long idlePollers) {
        check(IBMMQPostStartup.getJmsConsumers().isEmpty(), "IBMMQPostStartup.getJmsConsumers() retained state");
        check(IBMMQPostStartup.getConsumerContexts().isEmpty(), "IBMMQPostStartup.getConsumerContexts() retained state");
        check(IBMMQModule.getConnectionFactories().isEmpty(), "IBMMQModule.getConnectionFactories() retained state");
        check(IBMMQPreStartup.getPackageConnections().isEmpty(), "IBMMQPreStartup.getPackageConnections() retained state");
        check(IBMMQPreStartup.getQueueConsumerDefinitions().isEmpty(), "IBMMQPreStartup.getQueueConsumerDefinitions() retained state");
        equal(idlePollers, pollerCount());
    }

    private static com.google.inject.Injector start(IGuiceContext context) {
        IGuiceContext.registerModule(IBMMQResetProbe.class);
        return context.inject();
    }

    private static void awaitReady(IGuiceContext context) throws Exception {
        context.getLoadingFinished().toCompletionStage().toCompletableFuture().get(25, TimeUnit.SECONDS);
    }

    private static void publish(IBMMQPublisher publisher, String message) throws Exception {
        publisher.publish(message);
        equal(message, RECEIVED.poll(15, TimeUnit.SECONDS));
        absent(RECEIVED.poll(500, TimeUnit.MILLISECONDS), "Unexpected duplicate delivery");
    }

    private static Key<IBMMQPublisher> publisher(String queue) {
        return Key.get(IBMMQPublisher.class, Names.named(queue));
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

    @IBMMQConnectionOptions(value = "reset-connection", queueManager = "QM1", user = "app")
    public static class Connection {}

    @IBMMQQueueDefinition(value = "reset-queue",
            options = @IBMMQQueueOptions(worker = true, transacted = true, receiveTimeoutMs = 200))
    public static class Handler implements IBMMQConsumer {
        @Override
        public void consume(Message message) {
            try {
                RECEIVED.offer(message.getBody(String.class));
            } catch (JMSException error) {
                throw new IllegalStateException(error);
            }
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
            registration.reflect(Connection.class, Handler.class, IBMMQPostStartup.class);
        }
    }
}
