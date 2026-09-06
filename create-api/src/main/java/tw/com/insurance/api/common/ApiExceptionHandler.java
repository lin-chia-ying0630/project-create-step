package tw.com.insurance.api.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tw.com.insurance.api.common.error.CommonErrorCode;

@RestControllerAdvice
public class ApiExceptionHandler {
	@ExceptionHandler(BusinessException.class)
	ResponseEntity<ResponseBodyDto<Void>> handleBusiness(BusinessException exception) {
		return ResponseEntity.status(exception.error().httpStatus())
				.body(ResponseBodyDto.failure(exception.errorCode(), exception.getMessage()));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ResponseBodyDto<Void>> handleValidation(MethodArgumentNotValidException exception) {
		String message = exception.getBindingResult().getFieldErrors().stream().findFirst()
				.map(error -> error.getField() + " " + error.getDefaultMessage()).orElse("輸入資料格式錯誤");
		return ResponseEntity.badRequest()
				.body(ResponseBodyDto.failure(CommonErrorCode.INVALID_REQUEST.code(), message));
	}

	@ExceptionHandler(MissingRequestHeaderException.class)
	ResponseEntity<ResponseBodyDto<Void>> handleMissingHeader(MissingRequestHeaderException exception) {
		return ResponseEntity.badRequest().body(ResponseBodyDto.failure(CommonErrorCode.INVALID_REQUEST.code(),
				"缺少必要請求標頭: " + exception.getHeaderName()));
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ResponseBodyDto<Void>> handleUnexpected(Exception exception) {
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ResponseBodyDto
				.failure(CommonErrorCode.SYSTEM_FAILURE.code(), CommonErrorCode.SYSTEM_FAILURE.message()));
	}
}
