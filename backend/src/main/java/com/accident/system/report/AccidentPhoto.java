package com.accident.system.report;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

// One private image per report. Map queries only load Accident, never these bytes.
@Entity
@Table(name = "accident_photos")
public class AccidentPhoto {

    @Id
    private Long accidentId;
    private String contentType;
    @Lob
    private byte[] data;

    protected AccidentPhoto() {
    }

    public AccidentPhoto(Long accidentId, String contentType, byte[] data) {
        this.accidentId = accidentId;
        this.contentType = contentType;
        this.data = data;
    }

    public String getContentType() {
        return contentType;
    }

    public byte[] getData() {
        return data;
    }
}
