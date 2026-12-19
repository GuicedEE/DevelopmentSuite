// SPDX-License-Identifier: Apache-2.0
package com.guicedee.acceptance.representations;

import com.guicedee.client.IGuiceContext;
import com.guicedee.client.utils.JsonRepresentation;
import com.guicedee.modules.services.jsonrepresentation.IJsonRepresentation;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import kotlinx.coroutines.DelayKt;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static com.guicedee.acceptance.representations.RepresentationResetProbe.*;

/** Native probe with both selectable JAXB providers present in the closed-world image. */
public final class NativeRepresentationResetProbe {
    public static void main(String[] args) throws Exception {
        eq("spi", args[0]);
        System.setProperty("GUICEDEE_DISCOVERY_MODE", args[0]);
        var context = IGuiceContext.instance();
        IJsonRepresentation.registerModule(serializer("caller", CallerValue.class, "caller"));
        var callerMapper = IJsonRepresentation.getObjectMapper();
        try {
            System.setProperty(JAXBContext.JAXB_CONTEXT_FACTORY, FactoryA.class.getName());
            var runtimeA = start(context);
            var codecA = JsonRepresentation.require();
            verifyCycle("A");
            verifyXml("A");
            eq(1, FactoryA.created);
            eq(0, FactoryB.created);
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

            System.setProperty(JAXBContext.JAXB_CONTEXT_FACTORY, FactoryB.class.getName());
            var runtimeB = start(context);
            check(runtimeA != runtimeB, "B reused the A coroutine runtime");
            check(codecA != JsonRepresentation.require(), "B reused the A JSON codec");
            verifyCycle("B");
            verifyXml("B");
            eq(1, FactoryA.created);
            eq(1, FactoryB.created);
            eq("B", await(runtimeB.<String>future((scope, continuation) -> "B")));
            context.destroy();
            verifyBaseline(callerMapper);
            System.out.println("KOTLIN_XML_RESET_OK mode=spi Kotlin=cancelled,restarted JAXB=1,1 JSON=A,B caller=preserved");
        } finally {
            context.destroy();
        }
    }

    private static void verifyXml(String marker) {
        var payload = new XmlPayload();
        payload.value = marker;
        eq(marker, payload.fromXml(payload.toXml(), XmlPayload.class).value);
    }

    public static class FactoryA extends org.glassfish.jaxb.runtime.v2.JAXBContextFactory {
        static int created;

        @Override
        public JAXBContext createContext(Class<?>[] classes, Map<String, ?> properties) throws JAXBException {
            created++;
            return super.createContext(classes, properties);
        }
    }

    public static class FactoryB extends org.glassfish.jaxb.runtime.v2.JAXBContextFactory {
        static int created;

        @Override
        public JAXBContext createContext(Class<?>[] classes, Map<String, ?> properties) throws JAXBException {
            created++;
            return super.createContext(classes, properties);
        }
    }

    public static class NativeConfiguration implements GuiceNativeConfiguration {
        @Override
        public void configure(GuiceNativeRegistration registration) {
            registration.reflect(FactoryA.class, FactoryB.class, Payload.class, CallerValue.class, XmlPayload.class);
        }
    }
}
