// SPDX-License-Identifier: Apache-2.0
package com.guicedee.acceptance.providers;

import com.guicedee.client.IGuiceContext;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.Future;
import org.hibernate.accessor.AccessorFactory;
import org.hibernate.validator.HibernateValidatorConfiguration;
import org.hibernate.validator.HibernateValidatorFactory;
import org.openpdf.text.Document;
import org.openpdf.text.Paragraph;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.PdfWriter;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.TimeUnit;

public final class ProviderResetProbe {
    public record Item(@Future Instant due) {}

    public static void main(String[] args) throws Exception {
        System.setProperty("GUICEDEE_DISCOVERY_MODE", args[0]);
        var context = IGuiceContext.instance();
        var item = new Item(Instant.parse("2030-01-02T00:00:00Z"));
        byte[] borrowedPdf = writePdf("caller-owned");
        try (var borrowedFactory = validator("2029-12-31T00:00:00Z")) {
            var first = cycle(context, item, "A", "2030-01-01T00:00:00Z", true);
            var second = cycle(context, item, "B", "2030-01-03T00:00:00Z", false);
            require(first != second, "B reused the A injector");
            require(borrowedFactory.getValidator().validate(item).isEmpty(), "Caller factory stopped working");
            require(readPdf(borrowedPdf).equals("caller-owned"), "Caller PDF lost its contents");
        } finally {
            context.destroy();
        }
        System.out.println("SERVICE_PROVIDERS_RESET_OK mode=" + args[0]
                + " validator=A:accept,B:reject PDF=A,B borrowed=usable");
    }

    private static com.google.inject.Injector cycle(IGuiceContext context, Item item, String marker,
                                                   String date, boolean valid) throws Exception {
        IGuiceContext.registerModule(ProviderResetProbe.class);
        var injector = context.inject();
        context.getLoadingFinished().toCompletionStage().toCompletableFuture().get(15, TimeUnit.SECONDS);
        try (var factory = validator(date)) {
            var errors = factory.getValidator().validate(item);
            require(valid ? errors.isEmpty() : errors.size() == 1
                    && errors.iterator().next().getPropertyPath().toString().equals("due"),
                    "Wrong validation result for " + marker + ": " + errors);
            require(readPdf(writePdf("generation-" + marker)).equals("generation-" + marker),
                    "Wrong PDF text for " + marker);
        } finally {
            context.destroy();
        }
        return injector;
    }

    private static ValidatorFactory validator(String date) {
        var clock = Clock.fixed(Instant.parse(date), ZoneOffset.UTC);
        var configuration = (HibernateValidatorConfiguration) Validation.byDefaultProvider().configure();
        var factory = configuration.accessorFactory(AccessorFactory.reflection())
                .clockProvider(() -> clock).buildValidatorFactory();
        factory.unwrap(HibernateValidatorFactory.class);
        return factory;
    }

    private static byte[] writePdf(String text) throws Exception {
        var bytes = new ByteArrayOutputStream();
        var document = new Document();
        PdfWriter.getInstance(document, bytes);
        document.open();
        try {
            document.add(new Paragraph(text));
        } finally {
            document.close();
        }
        return bytes.toByteArray();
    }

    private static String readPdf(byte[] pdf) throws Exception {
        try (var reader = new PdfReader(pdf)) {
            require(reader.getNumberOfPages() == 1, "Unexpected PDF page count");
            return new PdfTextExtractor(reader).getTextFromPage(1).strip();
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
