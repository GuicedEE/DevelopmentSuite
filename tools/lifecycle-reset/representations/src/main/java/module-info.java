// SPDX-License-Identifier: Apache-2.0
module com.guicedee.acceptance.representations {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.kotlin;
    requires com.guicedee.jsonrepresentation;
    requires com.guicedee.xmlrepresentation;
    requires com.guicedee.nativeimage;
    requires jakarta.xml.bind;

    opens com.guicedee.acceptance.representations to tools.jackson.databind, jakarta.xml.bind,
            org.glassfish.jaxb.runtime, com.guicedee.xmlrepresentation;

    provides com.guicedee.nativeimage.GuiceNativeConfiguration with
            com.guicedee.acceptance.representations.NativeRepresentationResetProbe.NativeConfiguration;
}
