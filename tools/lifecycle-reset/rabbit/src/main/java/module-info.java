// SPDX-License-Identifier: Apache-2.0
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.acceptance.rabbit.RabbitResetProbe;

module com.guicedee.acceptance.rabbit {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.rabbit;
    requires com.rabbitmq.client;
    requires com.guicedee.nativeimage;

    opens com.guicedee.acceptance.rabbit to com.google.guice;

    provides IGuiceDiscovery with RabbitResetProbe.Index;
    provides GuiceNativeConfiguration with RabbitResetProbe.NativeConfiguration;
}
