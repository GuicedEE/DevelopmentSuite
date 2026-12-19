// SPDX-License-Identifier: Apache-2.0
package com.guicedee.acceptance.mail;

import com.google.inject.Injector;
import com.google.inject.Key;
import com.google.inject.name.Names;
import com.guicedee.acceptance.mailfailure.InvalidConnection;
import com.guicedee.client.IGuiceContext;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.client.services.lifecycle.IGuicePreDestroy;
import com.guicedee.mailclient.MailConnectionOptions;
import com.guicedee.mailclient.MailService;
import com.guicedee.mailclient.implementations.MailClientModule;
import com.guicedee.mailclient.implementations.MailClientPreStartup;
import com.guicedee.modules.services.jsonrepresentation.IJsonRepresentation;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.ext.mail.MailClient;
import io.vertx.ext.mail.MailConfig;
import io.vertx.ext.mail.MailMessage;
import io.vertx.ext.mail.LoginOption;
import io.vertx.ext.mail.StartTLSOptions;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

public final class MailResetProbe {
    private static final String ENABLED = "GUICEDEE_MAIL_NATIVE_RESET";
    private static final String INVALID = "GUICEDEE_MAIL_NATIVE_INVALID";
    private static final String RECIPIENT = "recipient@example.test";
    private static MailClient closing;
    private static Throwable closedClientFailure;

    public static void main(String[] args) throws Exception {
        System.setProperty("GUICEDEE_DISCOVERY_MODE", args[0]);
        System.setProperty("GUICEDEE_SCAN_PACKAGES", MailResetProbe.class.getPackageName());
        System.setProperty(ENABLED, "true");
        boolean secure = args.length > 4 && args[4].equals("tls-auth");
        var sinkA = URI.create(args[1]);
        var sinkB = URI.create(args[2]);
        int smtpPort = Integer.parseInt(args[3]);
        System.setProperty("MAIL_RESET_CONNECTION_PORT", args[3]);
        System.setProperty("MAIL_RESET_PARTIAL_PORT", "invalid-port");
        var context = IGuiceContext.instance();
        var borrowedVertx = Vertx.vertx();
        var borrowedConfig = new MailConfig().setHostname(sinkA.getHost()).setPort(smtpPort).setKeepAlive(true)
                .setStarttls(StartTLSOptions.DISABLED);
        if (secure) {
            borrowedConfig.setStarttls(StartTLSOptions.REQUIRED).setLogin(LoginOption.REQUIRED)
                    .setUsername("fixture-a").setPassword("reset-password-a").setTrustAll(true);
        }
        var borrowed = MailClient.create(borrowedVertx, borrowedConfig);
        try (var http = HttpClient.newHttpClient()) {
            await(borrowed.sendMail(borrowedMessage("borrowed-before")));
            var first = cycle(context, http, sinkA, "a", 2, secure);
            var second = cycle(context, http, sinkB, "b", 1, secure);
            check(first != second, "B reused the A injector");
            assertMessage(http, sinkA, "reset-a", "a@example.test", "message-a", 2);

            await(borrowed.sendMail(borrowedMessage("borrowed-after")));
            assertMessage(http, sinkA, "borrowed-before", "borrowed@example.test", "caller-owned", 3);
            assertMessage(http, sinkA, "borrowed-after", "borrowed@example.test", "caller-owned", 3);

            if (secure) {
                System.setProperty("MAIL_RESET_CONNECTION_PASSWORD", "invalid-fixture-password");
                var rejected = start(context);
                try {
                    await(rejected.getInstance(service()).sendText(RECIPIENT, "rejected", "discard"));
                    throw new AssertionError("Mailpit accepted invalid credentials");
                } catch (ExecutionException failed) {
                    check(failed.getCause().getMessage().contains("535"), failed.toString());
                }
                context.destroy();
                assertClean();
                assertMessage(http, sinkB, "reset-b", "b@example.test", "message-b", 1);
            }

            System.setProperty(INVALID, "true");
            System.setProperty("GUICEDEE_SCAN_PACKAGES", MailResetProbe.class.getPackageName() + ","
                    + InvalidConnection.class.getPackageName());
            try {
                start(context);
                throw new AssertionError("An invalid SMTP port was accepted");
            } catch (RuntimeException failed) {
                check(String.valueOf(failed.getCause()).contains("invalid-port"), failed.toString());
            }
            check(context.existingInjector().isEmpty(), "Failed startup retained an injector");
            assertClean();

            System.setProperty(ENABLED, "false");
            System.setProperty("GUICEDEE_SCAN_PACKAGES", "com.guicedee.acceptance.disabled");
            check(start(context).getExistingBinding(service()) == null, "Disabled startup bound a mail service");
            assertClean();
            System.out.println("MAIL_RESET_OK mode=" + args[0]
                    + " A=1 B=1 poolsClosed=2 borrowed=usable failedStart=clean disabled=0"
                    + (secure ? " A=STARTTLS B=implicitTLS auth=accepted,rejected" : ""));
        } finally {
            try {
                context.destroy();
            } finally {
                try {
                    await(borrowed.close());
                } finally {
                    await(borrowedVertx.close());
                }
            }
        }
    }

    private static MailMessage borrowedMessage(String subject) {
        return new MailMessage().setFrom("borrowed@example.test").setTo(RECIPIENT)
                .setSubject(subject).setText("caller-owned");
    }

    private static Injector cycle(IGuiceContext context, HttpClient http, URI sink, String marker, int count,
                                  boolean secure)
            throws Exception {
        String from = marker + "@example.test";
        String subject = "reset-" + marker;
        String body = "message-" + marker;
        System.setProperty("MAIL_RESET_CONNECTION_HOSTNAME", sink.getHost());
        System.setProperty("MAIL_RESET_CONNECTION_DEFAULT_FROM", from);
        if (secure) {
            boolean startTls = marker.equals("a");
            System.setProperty("MAIL_RESET_CONNECTION_START_TLS", startTls ? "REQUIRED" : "DISABLED");
            System.setProperty("MAIL_RESET_CONNECTION_SSL", Boolean.toString(!startTls));
            System.setProperty("MAIL_RESET_CONNECTION_TRUST_ALL", "true");
            System.setProperty("MAIL_RESET_CONNECTION_LOGIN", "REQUIRED");
            System.setProperty("MAIL_RESET_CONNECTION_USERNAME", "fixture-" + marker);
            System.setProperty("MAIL_RESET_CONNECTION_PASSWORD", "reset-password-" + marker);
        }
        var injector = start(context);
        await(injector.getInstance(service()).sendText(RECIPIENT, subject, body));
        assertMessage(http, sink, subject, from, body, count);
        closing = injector.getInstance(Key.get(MailClient.class, Names.named("reset-connection")));
        closedClientFailure = null;
        context.destroy();
        check(closedClientFailure != null, "The old SMTP pool accepted mail during teardown");
        check(closedClientFailure.getMessage().toLowerCase(Locale.ROOT).contains("closed"),
                closedClientFailure.toString());
        assertClean();
        return injector;
    }

    private static void assertMessage(HttpClient http, URI sink, String subject, String from, String body, int count)
            throws Exception {
        var messages = get(http, sink.resolve("/api/v1/messages")).path("messages");
        check(messages.size() == count, "Unexpected mail count at " + sink + ": " + messages.size());
        var matches = messages.valueStream().filter(message -> subject.equals(message.path("Subject").asString())).toList();
        check(matches.size() == 1, "Expected exactly one delivery for " + subject);
        var message = get(http, sink.resolve("/api/v1/message/" + matches.getFirst().path("ID").asString()));
        check(from.equals(message.path("From").path("Address").asString()), "Unexpected sender for " + subject);
        check(RECIPIENT.equals(message.path("To").get(0).path("Address").asString()), "Unexpected recipient for " + subject);
        check(body.equals(message.path("Text").asString().strip()), "Unexpected body for " + subject);
    }

    private static JsonNode get(HttpClient http, URI uri) throws Exception {
        var response = http.send(HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10)).build(),
                HttpResponse.BodyHandlers.ofString());
        check(response.statusCode() == 200, "Mailpit returned HTTP " + response.statusCode());
        return IJsonRepresentation.getObjectMapper().readTree(response.body());
    }

    private static Injector start(IGuiceContext context) throws Exception {
        IGuiceContext.registerModule(MailResetProbe.class);
        var injector = context.inject();
        await(context.getLoadingFinished());
        return injector;
    }

    private static Key<MailService> service() {
        return Key.get(MailService.class, Names.named("reset-connection"));
    }

    private static void assertClean() {
        check(MailClientModule.getMailClients().isEmpty() && MailClientPreStartup.getPackageMailConnections().isEmpty()
                && MailClientPreStartup.getConnectionsByName().isEmpty(), "Mail retained client or discovery state");
    }

    private static <T> T await(Future<T> future) throws Exception {
        return future.toCompletionStage().toCompletableFuture().get(20, TimeUnit.SECONDS);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @MailConnectionOptions(value = "reset-connection", keepAlive = true,
            startTls = MailConnectionOptions.StartTLSMode.DISABLED)
    public static class Connection {}

    public static class Index implements IGuiceDiscovery<Index> {
        @Override
        public List<Class<?>> classes() {
            if (!Boolean.getBoolean(ENABLED)) return List.of();
            return Boolean.getBoolean(INVALID) ? List.of(Connection.class, InvalidConnection.class) : List.of(Connection.class);
        }
    }

    public static class ClosureCheck implements IGuicePreDestroy<ClosureCheck> {
        @Override
        public void onDestroy() {
            if (closing == null) return;
            try {
                await(closing.sendMail(new MailMessage().setFrom("stale@example.test").setTo(RECIPIENT)
                        .setSubject("stale").setText("discard")));
            } catch (ExecutionException failed) {
                closedClientFailure = failed.getCause();
            } catch (Exception failed) {
                throw new IllegalStateException(failed);
            } finally {
                closing = null;
            }
        }

        @Override
        public Integer shutdownSortOrder() {
            return Integer.MAX_VALUE - 900;
        }
    }

    public static class NativeConfiguration implements GuiceNativeConfiguration {
        @Override
        public void configure(GuiceNativeRegistration registration) {
            registration.reflect(Connection.class, InvalidConnection.class);
        }
    }
}
