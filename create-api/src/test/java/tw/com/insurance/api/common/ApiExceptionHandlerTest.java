package tw.com.insurance.api.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import tw.com.insurance.api.authorization.domain.AuthorizationErrorCode;
import tw.com.insurance.api.common.error.ErrorCode;
import tw.com.insurance.api.customer.domain.CustomerErrorCode;
import tw.com.insurance.api.newcontract.domain.NewContractErrorCode;
import tw.com.insurance.api.review.domain.ReviewErrorCode;

class ApiExceptionHandlerTest {
	@ParameterizedTest
	@MethodSource("businessErrors")
	void usesTheHttpStatusDeclaredByTheErrorEnum(ErrorCode error, HttpStatus expectedStatus) {
		var response = new ApiExceptionHandler().handleBusiness(new BusinessException(error));

		assertThat(response.getStatusCode()).isEqualTo(expectedStatus);
		assertThat(response.getBody()).isNotNull();
		assertThat(response.getBody().errorCode()).isEqualTo(error.code());
	}

	/** 提供各 HTTP 分類的固定領域錯誤，防止 handler 回頭解析錯誤碼文字。 */
	private static Stream<Arguments> businessErrors() {
		return Stream.of(Arguments.of(CustomerErrorCode.INVALID_IDENTITY_NUMBER, HttpStatus.BAD_REQUEST),
				Arguments.of(AuthorizationErrorCode.FORBIDDEN, HttpStatus.FORBIDDEN),
				Arguments.of(AuthorizationErrorCode.SELF_REVIEWER_FORBIDDEN, HttpStatus.UNPROCESSABLE_ENTITY),
				Arguments.of(CustomerErrorCode.CUSTOMER_NOT_FOUND, HttpStatus.NOT_FOUND),
				Arguments.of(CustomerErrorCode.VERSION_CONFLICT, HttpStatus.CONFLICT),
				Arguments.of(ReviewErrorCode.MAKER_CANNOT_REVIEW, HttpStatus.UNPROCESSABLE_ENTITY),
				Arguments.of(NewContractErrorCode.INVESTMENT_SUITABILITY_REQUIRED, HttpStatus.UNPROCESSABLE_ENTITY));
	}
}
