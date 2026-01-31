package searchengine.web.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResult {
    private boolean result;
    private String error;

    public static ApiResult success() {
        return new ApiResult(true, null);
    }

    public static ApiResult error(String message) {
        return new ApiResult(false, message);
    }
}
