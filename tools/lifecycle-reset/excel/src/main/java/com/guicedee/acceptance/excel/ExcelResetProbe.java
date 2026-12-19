// SPDX-License-Identifier: Apache-2.0
package com.guicedee.acceptance.excel;

import com.guicedee.client.IGuiceContext;
import com.guicedee.modules.services.excelrepresentation.ExcelReader;
import com.guicedee.modules.services.excelrepresentation.ExcelRenderingException;
import com.guicedee.modules.services.excelrepresentation.IExcelRepresentation;
import com.guicedee.modules.services.jsonrepresentation.IJsonRepresentation;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.module.SimpleModule;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

public final class ExcelResetProbe {
    private static final String SHEET = "Rows";
    private static final IExcelRepresentation EXCEL = new IExcelRepresentation() {};

    public static void main(String[] args) throws Exception {
        System.setProperty("GUICEDEE_DISCOVERY_MODE", args[0]);
        var context = IGuiceContext.instance();
        var baselineMapper = IJsonRepresentation.getObjectMapper();
        try (var borrowed = new XSSFWorkbook()) {
            var borrowedCell = borrowed.createSheet("Caller").createRow(0).createCell(0);
            borrowedCell.setCellValue("retained");

            var first = start(context, "A");
            var xlsx = new TrackedInput(sample(new XSSFWorkbook(), "xlsx-a", 13));
            eq(List.of(new WorkbookRow(new Marker("A:xlsx-a"), 13)), EXCEL.fromExcel(xlsx, WorkbookRow.class, SHEET));
            check(xlsx.closed, "XLSX input remained open after mapping");
            context.destroy();
            check(IJsonRepresentation.getObjectMapper() == baselineMapper, "Cycle A mapper was retained");
            eq("retained", borrowedCell.getStringCellValue());

            var corrupt = new TrackedInput("not an Excel workbook".getBytes(StandardCharsets.UTF_8));
            try {
                EXCEL.fromExcel(corrupt, WorkbookRow.class, SHEET);
                throw new AssertionError("Malformed workbook was accepted");
            } catch (ExcelRenderingException expected) {
                check(corrupt.closed, "Malformed XLSX input remained open after rejection");
            }

            var legacyBytes = sample(new HSSFWorkbook(), "xls-b", 29);
            var invalidSheet = new TrackedInput(legacyBytes);
            try (var ignored = new ExcelReader(invalidSheet, "xls", 4)) {
                throw new AssertionError("An invalid sheet index was accepted");
            } catch (IllegalArgumentException expected) {
                check(invalidSheet.closed, "Invalid XLS sheet left the input open");
            }

            var second = start(context, "B");
            check(first != second, "Excel cycles shared an injector");
            var xls = new TrackedInput(legacyBytes);
            try (var reader = new ExcelReader(xls, "xls")) {
                eq(List.of(new WorkbookRow(new Marker("B:xls-b"), 29)), reader.getRecords(SHEET, WorkbookRow.class));
                reader.writeRow(1, new Object[]{"xls-updated", 37});
                var output = new TrackedInput(reader.get());
                try (var reread = new ExcelReader(output, "xls")) {
                    eq("xls-updated", reread.getCell(1, 0).getStringCellValue());
                    eq(37.0, reread.getCell(1, 1).getNumericCellValue());
                    eq(List.of(new WorkbookRow(new Marker("B:xls-updated"), 37)),
                            reread.getRecords(SHEET, WorkbookRow.class));
                }
                check(output.closed, "Reopened XLS output remained open");
            }
            check(xls.closed, "XLS input remained open after reading and writing");
            context.destroy();
            check(IJsonRepresentation.getObjectMapper() == baselineMapper, "Cycle B mapper was retained");
            try (var bytes = new ByteArrayOutputStream()) {
                borrowed.write(bytes);
                try (var reopened = new XSSFWorkbook(new ByteArrayInputStream(bytes.toByteArray()))) {
                    eq("retained", reopened.getSheet("Caller").getRow(0).getCell(0).getStringCellValue());
                }
            }
            System.out.println("EXCEL_RESET_OK mode=" + args[0]
                    + " XLSX=A XLS=B mapper=restored outputCells=verified streamsClosed=5 borrowed=usable");
        } finally {
            context.destroy();
        }
    }

    private static com.google.inject.Injector start(IGuiceContext context, String marker) throws Exception {
        IGuiceContext.registerModule(ExcelResetProbe.class);
        var injector = context.inject();
        context.getLoadingFinished().toCompletionStage().toCompletableFuture().get(20, TimeUnit.SECONDS);
        var module = new SimpleModule("excel-reset-" + marker).addDeserializer(Marker.class,
                new ValueDeserializer<Marker>() {
                    @Override
                    public Marker deserialize(JsonParser parser, DeserializationContext context) {
                        return new Marker(marker + ":" + parser.getString());
                    }
                });
        IJsonRepresentation.registerModule(module);
        return injector;
    }

    private static byte[] sample(Workbook workbook, String marker, int amount) throws IOException {
        try (workbook; var bytes = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet(SHEET);
            var header = sheet.createRow(0);
            header.createCell(0).setCellValue("marker");
            header.createCell(1).setCellValue("amount");
            var row = sheet.createRow(1);
            row.createCell(0).setCellValue(marker);
            row.createCell(1).setCellValue(amount);
            workbook.write(bytes);
            return bytes.toByteArray();
        }
    }

    private static void eq(Object expected, Object actual) {
        check(Objects.equals(expected, actual), "Expected " + expected + " but got " + actual);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public record WorkbookRow(Marker marker, int amount) {}

    public record Marker(String value) {}

    public static class NativeConfiguration implements GuiceNativeConfiguration {
        @Override
        public void configure(GuiceNativeRegistration registration) {
            registration.reflect(WorkbookRow.class, Marker.class);
        }
    }

    private static final class TrackedInput extends ByteArrayInputStream {
        private boolean closed;

        private TrackedInput(byte[] data) {
            super(data);
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }
    }
}
