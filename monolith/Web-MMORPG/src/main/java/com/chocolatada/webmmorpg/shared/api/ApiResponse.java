package com.chocolatada.webmmorpg.shared.api;

public record ApiResponse<T>(T data, Message message) {
    public static <T> ApiResponse<T> success(T data, String text) {
        return new ApiResponse<>(data, new Message("success", text));
    }

    public static ApiResponse<Void> error(String text) {
        return new ApiResponse<>(null, new Message("error", text));
    }

    public record Message(String type, String text) {}
}
