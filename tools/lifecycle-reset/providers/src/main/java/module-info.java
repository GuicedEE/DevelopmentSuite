// SPDX-License-Identifier: Apache-2.0
module com.guicedee.acceptance.providers {
    requires com.guicedee.guicedinjection;
    requires org.hibernate.validator;
    requires org.hibernate.accessor;
    requires com.github.librepdf.openpdf;
    requires java.desktop;

    opens com.guicedee.acceptance.providers to org.hibernate.validator, org.hibernate.accessor;
}
