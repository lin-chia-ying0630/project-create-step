package tw.com.insurance.api.common;

public record ResponseBodyDto<T>(boolean success, String successCode, String message, String errorCode,
		String errorMessage, T data) {
	/** 以集中管理的成功代碼建立成功回應。 */
	public static <T> ResponseBodyDto<T> success(ApiSuccessCode successCode, T data) {
		return new ResponseBodyDto<>(true, successCode.code(), successCode.message(), null, null, data);
	}

	public static <T> ResponseBodyDto<T> failure(String errorCode, String errorMessage) {
		return new ResponseBodyDto<>(false, null, null, errorCode, errorMessage, null);
	}
}
