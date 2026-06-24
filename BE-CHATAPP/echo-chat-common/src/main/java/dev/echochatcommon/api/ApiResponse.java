package dev.echochatcommon.api;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        T data,
        ApiError error,
        Map<String,Object> metadata,
        Instant timestamp
) {

    //đơn giản trả ra succes code và data
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true,data,null,null, Instant.now());
    }
    //success code + data và metadata( phân trang )
    public static <T> ApiResponse<T> success(T data, Map<String,Object> metadata) {
        return new ApiResponse<>(true,data,null,metadata, Instant.now());
    }

    //global exception trả về lỗi
    public static <T> ApiResponse<T> failure(ApiError error) {
        return new ApiResponse<>(false, null, error, null, Instant.now());
    }
}
