package tw.com.insurance.api.common.logging;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** 驗證 SQL 記錄只輸出足以診斷且無法還原敏感內容的值。 */
class MaskedSqlLogInterceptorTest {
	@Test
	void masksCommonIdentifiersUsingPosCompatibleRules() {
		assertThat(MaskedSqlLogInterceptor.maskValue("policyNo", "P000000001")).isEqualTo("P00***001");
		assertThat(MaskedSqlLogInterceptor.maskValue("email", "policyholder@example.com"))
				.isEqualTo("p***@example.com");
		assertThat(MaskedSqlLogInterceptor.maskValue("mobile", "0912345678")).isEqualTo("091****678");
		assertThat(MaskedSqlLogInterceptor.maskValue("address", "臺北市中正區重慶南路一段100號")).isEqualTo("臺北市中正區***");
	}

	@Test
	void fullyRedactsInsuranceSensitiveFieldsRegardlessOfValueType() {
		assertThat(MaskedSqlLogInterceptor.maskValue("identityNo", "A123456789")).isEqualTo("[REDACTED]");
		assertThat(MaskedSqlLogInterceptor.maskValue("detail", "曾接受重大疾病治療")).isEqualTo("[REDACTED]");
		assertThat(MaskedSqlLogInterceptor.maskValue("paymentToken", "PAY-secret-token")).isEqualTo("[REDACTED]");
		assertThat(MaskedSqlLogInterceptor.maskValue("premiumAmount", new BigDecimal("12345.67")))
				.isEqualTo("[REDACTED]");
		assertThat(MaskedSqlLogInterceptor.maskValue("ciphertext", new byte[]{1, 2, 3})).isEqualTo("[REDACTED]");
	}

	@Test
	void keepsOperationalValuesAndNormalizesSqlWhitespace() {
		assertThat(MaskedSqlLogInterceptor.maskValue("pageSize", 20)).isEqualTo("20");
		assertThat(MaskedSqlLogInterceptor.normalizeSql("statement  with\n  parameter ?"))
				.isEqualTo("statement with parameter ?");
	}
}
