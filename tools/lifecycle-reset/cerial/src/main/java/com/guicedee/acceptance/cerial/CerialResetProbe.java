// SPDX-License-Identifier: Apache-2.0
package com.guicedee.acceptance.cerial;

import com.fazecast.jSerialComm.SerialPort;
import com.google.inject.Key;
import com.google.inject.name.Names;
import com.guicedee.cerial.CerialConnectionRegistry;
import com.guicedee.cerial.CerialPortConnection;
import com.guicedee.client.IGuiceContext;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class CerialResetProbe {
    private static final String DEVICE = "CERIAL_PORT_421_DEVICE";
    private static final Key<CerialPortConnection> PORT = Key.get(CerialPortConnection.class, Names.named("421"));

    public static void main(String[] args) throws Exception {
        System.setProperty("GUICEDEE_DISCOVERY_MODE", args[0]);
        System.setProperty("CERIAL_RAW_LOGGING_ENABLED", "false");
        System.setProperty("HTTP_ENABLED", "false");
        System.setProperty("HTTPS_ENABLED", "false");
        var context = IGuiceContext.instance();
        var inboundA = new LinkedBlockingQueue<String>();
        var inboundB = new LinkedBlockingQueue<String>();
        var borrowed = SerialPort.getCommPort(args[1]);
        try {
            System.setProperty(DEVICE, args[1]);
            var first = connect(context, inboundA);
            exchange(first, inboundA, "A");
            context.destroy();
            assertClosed(first);

            // A stale application reference must stay detached and leave the injector stopped.
            first.connect();
            assertClosed(first);
            check(context.existingInjector().isEmpty(), "The old connection restarted Guice");
            check(borrowed.openPort(), "The caller could not reopen the released A port");

            var blocked = start(context).getInstance(PORT);
            blocked.setInitialReconnectDelaySeconds(1);
            blocked.connect();
            check(!blocked.getConnectionPort().isOpen(), "An exclusive caller-owned port also opened in Cerial");
            check(blocked.getReconnectTimerId() >= 0, "The failed open did not schedule a retry");
            context.destroy();
            assertClosed(blocked);
            check(borrowed.isOpen(), "Destroy closed the caller-owned port");

            System.setProperty(DEVICE, args[2]);
            var second = connect(context, inboundB);
            check(first != second, "B reused the A port binding");
            exchange(second, inboundB, "B");
            check(inboundA.poll(300, TimeUnit.MILLISECONDS) == null, "The A listener received B traffic");
            context.destroy();
            assertClosed(second);
            check(borrowed.isOpen(), "B destroy closed the caller-owned port");
            check(blocked.getReconnectAttempts() == 1, "The failed generation retried after destroy");

            start(context);
            check(CerialConnectionRegistry.getActiveConnections().isEmpty(), "An unused port binding opened a device");
            context.destroy();
            System.out.println("CERIAL_RESET_OK mode=" + args[0]
                    + " A=1 B=1 nativeClosed=2 staleHandle=closed retry=cancelled borrowed=open unused=0");
        } finally {
            context.destroy();
            if (borrowed.isOpen()) borrowed.closePort();
        }
    }

    private static com.google.inject.Injector start(IGuiceContext context) throws Exception {
        IGuiceContext.registerModule(CerialResetProbe.class);
        var injector = context.inject();
        context.getLoadingFinished().toCompletionStage().toCompletableFuture().get(20, TimeUnit.SECONDS);
        return injector;
    }

    private static CerialPortConnection<?> connect(IGuiceContext context, LinkedBlockingQueue<String> inbound)
            throws Exception {
        CerialPortConnection<?> connection = start(context).getInstance(PORT);
        connection.setComPortRead((data, port) -> inbound.offer(new String(data, StandardCharsets.UTF_8).strip()));
        connection.connect();
        check(connection.getConnectionPort().isOpen(), "Native serial open did not succeed");
        check(connection.getMonitor().getTimerId() >= 0, "Idle monitor did not start");
        check(CerialConnectionRegistry.getActiveConnections().equals(Set.of(connection)), "Unexpected serial connections");
        return connection;
    }

    private static void exchange(CerialPortConnection<?> connection, LinkedBlockingQueue<String> inbound, String marker)
            throws InterruptedException {
        connection.write("tx-" + marker);
        check(("rx-" + marker).equals(inbound.poll(10, TimeUnit.SECONDS)), "The " + marker + " response was missing");
        check(inbound.poll(300, TimeUnit.MILLISECONDS) == null, "Duplicate callback for " + marker);
    }

    private static void assertClosed(CerialPortConnection<?> connection) {
        check(!connection.getConnectionPort().isOpen(), "Native port remained open");
        check(connection.getReconnectTimerId() == -1, "Reconnect timer remained scheduled");
        check(connection.getMonitor().getTimerId() == -1, "Idle monitor remained scheduled");
        check(CerialConnectionRegistry.getActiveConnections().isEmpty(), "The registry retained a serial connection");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
