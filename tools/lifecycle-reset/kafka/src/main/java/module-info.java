// SPDX-License-Identifier: Apache-2.0
module com.guicedee.acceptance.kafka {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.kafka;
    requires com.guicedee.nativeimage;
    requires io.vertx.client.kafka;
    requires org.apache.kafka.client;

    opens com.guicedee.acceptance.kafka to com.google.guice;

    provides com.guicedee.client.services.IGuiceDiscovery with
            com.guicedee.acceptance.kafka.KafkaResetProbe.Index;
    provides com.guicedee.nativeimage.GuiceNativeConfiguration with
            com.guicedee.acceptance.kafka.KafkaResetProbe.NativeConfiguration;

}
