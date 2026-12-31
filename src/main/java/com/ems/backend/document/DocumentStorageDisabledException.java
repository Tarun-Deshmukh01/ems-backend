package com.ems.backend.document;

public class DocumentStorageDisabledException extends RuntimeException {

    public DocumentStorageDisabledException() {
        super("Document storage is disabled in this environment.");
    }
}
