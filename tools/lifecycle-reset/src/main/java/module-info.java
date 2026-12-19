// SPDX-License-Identifier: Apache-2.0
module com.guicedee.acceptance.reset {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.nativeimage;

    opens com.guicedee.acceptance.reset to com.google.guice;

    provides com.guicedee.client.services.lifecycle.IGuiceModule with
            com.guicedee.acceptance.reset.ResetProbe.SettingsModule;
    provides com.guicedee.client.services.lifecycle.IGuicePostStartup with
            com.guicedee.acceptance.reset.ResetProbe.Readiness;
    provides com.guicedee.client.services.lifecycle.IGuicePreDestroy with
            com.guicedee.acceptance.reset.ResetProbe.Cleanup;
    provides com.guicedee.nativeimage.GuiceNativeConfiguration with
            com.guicedee.acceptance.reset.ResetProbe.NativeConfiguration;
}
