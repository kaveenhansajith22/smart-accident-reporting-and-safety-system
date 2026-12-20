package com.accident.system.report;

import com.accident.system.entity.Accident;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Optional;

@Service
public class AccidentPhotoService {

    private static final int MAX_BYTES = 5 * 1024 * 1024;
    // A small compressed image can still take a lot of memory to decode.
    private static final long MAX_PIXELS = 20_000_000;

    private final AccidentRepository accidents;
    private final AccidentPhotoRepository photos;

    public AccidentPhotoService(AccidentRepository accidents, AccidentPhotoRepository photos) {
        this.accidents = accidents;
        this.photos = photos;
    }

    @Transactional
    public String upload(Long id, Long citizenId, MultipartFile photo) {
        Accident accident = requireOwner(accidents.findForUpdate(id), citizenId);
        if (photo == null || photo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a photo");
        }
        if (photo.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "Photo must be 5 MB or smaller");
        }

        try {
            byte[] data = photo.getBytes();
            validateImage(data, photo.getContentType());
            photos.save(new AccidentPhoto(id, photo.getContentType(), data));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read photo", e);
        }

        accident.setPhotoUrl("/api/accidents/" + id + "/photo");
        return accident.getPhotoUrl();
    }

    @Transactional(readOnly = true)
    public AccidentPhoto load(Long id, Long citizenId) {
        requireOwner(accidents.findById(id), citizenId);
        return photos.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Photo not found"));
    }

    private Accident requireOwner(Optional<Accident> result, Long citizenId) {
        Accident accident = result.orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Accident not found"));
        if (!citizenId.equals(accident.getReporterId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This report belongs to another citizen");
        }
        return accident;
    }

    private void validateImage(byte[] data, String type) throws IOException {
        if (!"image/jpeg".equals(type) && !"image/png".equals(type)) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Use JPEG or PNG");
        }

        // Read the actual file format and decode the image before storing it.
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image");
            }
            var reader = readers.next();
            try {
                if (!type.equalsIgnoreCase("image/" + reader.getFormatName())) {
                    throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Image type mismatch");
                }
                reader.setInput(input, true, true);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use a photo up to 20 megapixels");
                }
                reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }
}
