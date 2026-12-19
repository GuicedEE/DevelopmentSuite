// SPDX-License-Identifier: Apache-2.0
module com.guicedee.acceptance.mail {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.mailclient;
    requires com.guicedee.nativeimage;
    requires java.net.http;
    requires com.guicedee.jsonrepresentation;

    opens com.guicedee.acceptance.mail to com.google.guice;

    provides com.guicedee.client.services.IGuiceDiscovery with
            com.guicedee.acceptance.mail.MailResetProbe.Index;
    provides com.guicedee.nativeimage.GuiceNativeConfiguration with
            com.guicedee.acceptance.mail.MailResetProbe.NativeConfiguration;
    provides com.guicedee.client.services.lifecycle.IGuicePreDestroy with
            com.guicedee.acceptance.mail.MailResetProbe.ClosureCheck;
}
