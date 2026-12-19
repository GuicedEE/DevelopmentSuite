// SPDX-License-Identifier: Apache-2.0
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.acceptance.ibmmq.IBMMQResetProbe;

module com.guicedee.acceptance.ibmmq {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.ibmmq;
    requires com.guicedee.nativeimage;

    opens com.guicedee.acceptance.ibmmq to com.google.guice;

    provides IGuiceDiscovery with IBMMQResetProbe.Index;
    provides GuiceNativeConfiguration with IBMMQResetProbe.NativeConfiguration;
}
