// SPDX-License-Identifier: Apache-2.0
package com.guicedee.acceptance.reset;

import com.google.inject.AbstractModule;
import com.google.inject.Injector;
import com.guicedee.client.Environment;
import com.guicedee.client.IGuiceContext;
import com.guicedee.client.services.lifecycle.IGuiceModule;
import com.guicedee.client.services.lifecycle.IGuicePostStartup;
import com.guicedee.client.services.lifecycle.IGuicePreDestroy;
import com.guicedee.client.scopes.CallScoper;
import com.guicedee.client.utils.Discovery;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;
import com.guicedee.vertx.spi.VertXPreStartup;
import io.smallrye.mutiny.Uni;
import io.vertx.core.Future;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.Context;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class ResetProbe {
    private static final String MODE = "GUICEDEE_DISCOVERY_MODE";
    private static final String SETTING = "GUICEDEE_RESET_FIXTURE_VALUE";
    private static final String FAILURE = "deliberate-post-startup-failure";
    private static final String ADDRESS = "lifecycle-reset.fixture";
    private static int cleanupCalls;

    private ResetProbe() {}

    public static void main(String[] args) throws Exception {
        String mode = args[0];
        System.setProperty(MODE, mode);
        System.setProperty("VERTX_EVENT_LOOP_POOL_SIZE", "2");
        IGuiceContext context = IGuiceContext.instance();
        Vertx callerOwned = Vertx.vertx();
        Context callerContext = callerOwned.getOrCreateContext();
        try {
            useCallerRuntime(callerContext);
            long baseline = eventLoops();
            checkStopped(context, baseline, 0);
            Injector first = start(context, mode, "A");
            Vertx firstVertx = operation("A");
            var firstWorkload = deploy(firstVertx, "A");
            context.destroy();
            checkStopped(context, baseline, 1);
            require(firstWorkload.stops.get() == 1, "First verticle was not stopped exactly once");
            int ticksAfterClose = firstWorkload.ticks.get();
            useCallerRuntime(callerContext);
            context.destroy();
            checkStopped(context, baseline, 1);

            start(context, mode, FAILURE);
            try {
                await(context.getLoadingFinished());
                throw new AssertionError("Post-startup failure was accepted");
            } catch (java.util.concurrent.ExecutionException expected) {
                require(FAILURE.equals(expected.getCause().getMessage()), "Unexpected startup failure: " + expected);
            }
            context.destroy();
            checkStopped(context, baseline, 2);

            Injector second = start(context, mode, "B");
            require(first != second, "Injector was reused");
            Vertx secondVertx = operation("B");
            require(firstVertx != secondVertx, "Vert.x was reused");
            var secondWorkload = deploy(secondVertx, "B");
            context.destroy();
            checkStopped(context, baseline, 3);
            require(firstWorkload.ticks.get() == ticksAfterClose, "First timer fired after destroy");
            require(secondWorkload.stops.get() == 1, "Second verticle was not stopped exactly once");
            useCallerRuntime(callerContext);
            System.out.println("RESET_VERTX_OK verticles=2 timers=2 workers=2 callerOwned=usable");
            System.out.println("RESET_OK mode=" + mode + " operation=A,B failure=post-startup cleanup=3");
        } finally {
            try {
                context.destroy();
            } finally {
                await(callerOwned.close());
                System.clearProperty(SETTING);
            }
        }
    }

    private static Injector start(IGuiceContext context, String mode, String value) {
        System.setProperty(SETTING, value);
        IGuiceContext.registerModule(ResetProbe.class);
        require(Discovery.mode().equals(mode), "Unexpected discovery mode");
        return context.inject();
    }

    private static Vertx operation(String expected) throws Exception {
        await(IGuiceContext.instance().getLoadingFinished());
        Vertx vertx = VertXPreStartup.getVertx();
        var reply = await(vertx.eventBus().<String>request(ADDRESS, "read"));
        require(expected.equals(reply.body()), "Wrong event bus response: " + reply.body());
        require(eventLoops() > 0, "Event loop did not start");
        return vertx;
    }

    private static void useCallerRuntime(Context context) throws Exception {
        var usable = Promise.<Boolean>promise();
        context.runOnContext(ignored -> usable.complete(true));
        await(usable.future());
    }

    private static Workload deploy(Vertx vertx, String generation) throws Exception {
        var workload = new Workload(generation);
        await(vertx.deployVerticle(workload));
        await(workload.ticked.future());
        return workload;
    }

    private static final class Workload extends AbstractVerticle {
        private final String generation;
        private final AtomicInteger stops = new AtomicInteger();
        private final AtomicInteger ticks = new AtomicInteger();
        private final Promise<Void> ticked = Promise.promise();

        private Workload(String generation) {
            this.generation = generation;
        }

        @Override
        public void start(Promise<Void> start) {
            var scope = new CallScoper();
            require(!scope.isStartedScope(), "Scope leaked across generations");
            scope.enterQuietly();
            scope.seed(String.class, generation);
            vertx.executeBlocking(() -> {
                require(Context.isOnWorkerThread(), "Operation missed the worker pool");
                require(generation.equals(scope.getValues().get(com.google.inject.Key.get(String.class))),
                        "Worker lost its call scope");
                return generation;
            }).onComplete(result -> {
                scope.exitQuietly();
                if (result.failed()) {
                    start.fail(result.cause());
                    return;
                }
                vertx.setPeriodic(10, timer -> {
                    ticks.incrementAndGet();
                    ticked.tryComplete();
                });
                start.complete();
            });
        }

        @Override
        public void stop() {
            stops.incrementAndGet();
        }
    }

    private static void checkStopped(IGuiceContext context, long baseline, int cleanups) throws Exception {
        require(context.existingInjector().isEmpty(), "Injector retained after destroy");
        require(!VertXPreStartup.ready(), "Vert.x still ready after destroy");
        require(cleanupCalls == cleanups, "Wrong number of cleanup calls: " + cleanupCalls);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (eventLoops() > baseline && System.nanoTime() < deadline) {
            Thread.sleep(20);
        }
        long remaining = eventLoops();
        require(remaining == baseline, "Event loop thread count: " + remaining + ", baseline: " + baseline);
        System.out.println("RESET_RESOURCES cleanup=" + cleanups + " eventLoops=" + remaining);
    }

    private static long eventLoops() {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(thread -> thread.getName().startsWith("vert.x-eventloop-thread-"))
                .count();
    }

    private static <T> T await(Future<T> future) throws Exception {
        return future.toCompletionStage().toCompletableFuture().get(15, TimeUnit.SECONDS);
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    public static final class SettingsModule extends AbstractModule implements IGuiceModule<SettingsModule> {
        @Override
        protected void configure() {
            bind(String.class).toInstance(Environment.getSystemPropertyOrEnvironment(SETTING, ""));
        }
    }

    public static final class Readiness implements IGuicePostStartup<Readiness> {
        @Override
        public List<Uni<Boolean>> postLoad() {
            String value = IGuiceContext.get(String.class);
            var consumer = VertXPreStartup.getVertx().eventBus()
                    .consumer(ADDRESS, message -> message.reply(value));
            return List.of(Uni.createFrom().completionStage(consumer.completion().toCompletionStage())
                    .map(ignored -> {
                        if (FAILURE.equals(value)) throw new IllegalStateException(FAILURE);
                        return true;
                    }));
        }
    }

    public static final class Cleanup implements IGuicePreDestroy<Cleanup> {
        @Override
        public void onDestroy() {
            cleanupCalls++;
        }
    }

    public static final class NativeConfiguration implements GuiceNativeConfiguration {
        @Override
        public void configure(GuiceNativeRegistration registration) {
            registration.reflect(Readiness.class);
        }
    }
}
