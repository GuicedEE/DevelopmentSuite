// SPDX-License-Identifier: Apache-2.0
module com.guicedee.acceptance.jcache {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.guicedhazelcast;
    requires com.guicedee.nativeimage;
    requires com.ehcache;

    opens com.guicedee.acceptance.jcache to com.google.guice;

    provides com.guicedee.client.services.IGuiceDiscovery with
            com.guicedee.acceptance.jcache.JCacheResetProbe.Index;
    provides com.guicedee.nativeimage.GuiceNativeConfiguration with
            com.guicedee.acceptance.jcache.JCacheResetProbe.NativeConfiguration;
}
