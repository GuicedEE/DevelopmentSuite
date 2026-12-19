// SPDX-License-Identifier: Apache-2.0
module com.guicedee.acceptance.excel {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.excelrepresentation;
    requires com.guicedee.jsonrepresentation;
    requires com.guicedee.nativeimage;
    requires org.apache.poi.poi;
    requires org.apache.poi.ooxml;

    opens com.guicedee.acceptance.excel to tools.jackson.databind;

    provides com.guicedee.nativeimage.GuiceNativeConfiguration with
            com.guicedee.acceptance.excel.ExcelResetProbe.NativeConfiguration;
}
