package com.food.expiring.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import java.util.stream.Collectors;

public class ImageJsonUtil {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> parseImages(String json) {
        if (json == null || json.isEmpty()) return new ArrayList<>();
        try {
            return MAPPER.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    public static String toImagesJson(List<Map<String, Object>> images) {
        try {
            return MAPPER.writeValueAsString(images);
        } catch (Exception e) {
            return "[]";
        }
    }

    public static String addImage(String currentJson, String imageUrl) {
        List<Map<String, Object>> images = parseImages(currentJson);
        int maxSort = images.stream()
            .mapToInt(i -> ((Number) i.getOrDefault("sortOrder", 0)).intValue())
            .max().orElse(0);
        Map<String, Object> newImg = new LinkedHashMap<>();
        newImg.put("imageUrl", imageUrl);
        newImg.put("sortOrder", maxSort + 1);
        images.add(newImg);
        return toImagesJson(images);
    }

    public static String removeImage(String currentJson, String imageUrl) {
        List<Map<String, Object>> images = parseImages(currentJson);
        images.removeIf(i -> imageUrl.equals(i.get("imageUrl")));
        return toImagesJson(images);
    }

    public static List<String> getImageUrls(String currentJson) {
        return parseImages(currentJson).stream()
            .map(i -> (String) i.get("imageUrl"))
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }

    public static boolean hasImage(String currentJson, String imageUrl) {
        return parseImages(currentJson).stream()
            .anyMatch(i -> imageUrl.equals(i.get("imageUrl")));
    }

    public static String getFirstImageUrl(String currentJson) {
        List<String> urls = getImageUrls(currentJson);
        return urls.isEmpty() ? null : urls.get(0);
    }
}
