package com.group3.ems.services;

/**
 * @author group3
 */

import com.group3.ems.models.EventImage;
import com.group3.ems.repositories.EventImageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class EventImageService {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventImageService.class);
    private static final int MAX_IMAGE_SIZE = 10 * 1024 * 1024; // 10MB
    private final EventImageRepository repository;

    public EventImageService(EventImageRepository repository) {
        this.repository = repository;
    }

    public EventImage uploadImage(long eventId, byte[] imageData, String description, boolean setAsPrimary) {
        validateImage(imageData);
        
        EventImage image = new EventImage();
        image.setEventId(eventId);
        image.setImageData(imageData);
        image.setDescription(description);
        image.setUploadedAt(LocalDateTime.now());
        
        // Auto-set as primary if this is the first image for the event OR user explicitly wants it as primary
        List<EventImage> existingImages = repository.findByEventId(eventId);
        boolean isFirstImage = existingImages.isEmpty();
        
        if (isFirstImage || setAsPrimary) {
            image.setPrimary(true);
        } else {
            image.setPrimary(false);
        }
        
        EventImage saved = repository.save(image);
        
        // If set as primary and there are other images, unmark them (transaction handles this)
        if (saved.isPrimary() && !isFirstImage && setAsPrimary) {
            repository.setAsPrimary(saved.getId(), eventId);
        }
        
        return saved;
    }

    public Optional<EventImage> getPrimaryImage(long eventId) {
        Optional<EventImage> primary = repository.findPrimaryImage(eventId);
        if (primary.isPresent()) {
            return primary;
        }
        // Fallback to latest image if no primary
        return repository.findLatestImage(eventId);
    }

    public Optional<byte[]> getPrimaryImageData(long eventId) {
        return getPrimaryImage(eventId).map(EventImage::getImageData);
    }

    public List<EventImage> getAllImages(long eventId) {
        return repository.findByEventId(eventId);
    }

    public void setPrimaryImage(long imageId, long eventId) {
        repository.setAsPrimary(imageId, eventId);
    }

    public void deleteImage(long imageId) {
        repository.delete(imageId);
    }

    public void deleteAllEventImages(long eventId) {
        repository.deleteByEventId(eventId);
    }

    /**
     * Gets event image data with fallback to default image.
     * Returns the primary image if available, otherwise returns default image bytes.
     */
    public byte[] getEventImageOrDefault(long eventId) {
        Optional<byte[]> imageData = getPrimaryImageData(eventId);
        if (imageData.isPresent() && imageData.get().length > 0) {
            return imageData.get();
        }
        
        // Return default image
        return loadDefaultImage();
    }

    /**
     * Loads the default event image from resources.
     */
    private byte[] loadDefaultImage() {
        // Try multiple resource paths to ensure we can find the image
        String[] resourcePaths = {
            "/images/default-event.png",
            "images/default-event.png",
            "default-event.png"
        };
        
        for (String path : resourcePaths) {
            try (InputStream is = getClass().getResourceAsStream(path)) {
                if (is != null) {
                    byte[] imageBytes = is.readAllBytes();
                    if (imageBytes.length > 0) {
                        LOGGER.debug("Successfully loaded default event image from {}", path);
                        return imageBytes;
                    }
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to load default event image from path: {}", path, e);
            }
        }
        
        // Try with ClassLoader as fallback
        try (InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream("images/default-event.png")) {
            if (is != null) {
                byte[] imageBytes = is.readAllBytes();
                if (imageBytes.length > 0) {
                    LOGGER.debug("Successfully loaded default event image using ClassLoader");
                    return imageBytes;
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to load default event image using ClassLoader", e);
        }
        
        LOGGER.error("Could not load default event image from any path. Returning empty array.");
        return new byte[0];
    }

    private void validateImage(byte[] imageData) {
        if (imageData == null || imageData.length == 0) {
            throw new IllegalArgumentException("Image data is empty");
        }
        
        if (imageData.length > MAX_IMAGE_SIZE) {
            throw new IllegalArgumentException("Image too large (max 10MB)");
        }
    }
}

