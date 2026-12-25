package com.fiscalis.document;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/** Bytes of a generated PDF plus the file name the UI suggests in the save dialog. */
public class PdfFile {

    private final byte[] bytes;
    private final String suggestedName;

    public PdfFile(byte[] bytes, String suggestedName) {
        this.bytes = bytes;
        this.suggestedName = suggestedName;
    }

    public void writeTo(File file) throws IOException {
        Files.write(file.toPath(), bytes);
    }

    public byte[] getBytes() { return bytes; }
    public String getSuggestedName() { return suggestedName; }
}
