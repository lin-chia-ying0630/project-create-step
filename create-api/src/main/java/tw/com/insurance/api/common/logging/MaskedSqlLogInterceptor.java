package tw.com.insurance.api.common.logging;

import java.time.temporal.TemporalAccessor;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;
import org.apache.ibatis.cache.CacheKey;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** 統一輸出已遮蔽的 MyBatis statement 與參數；不得輸出原始敏感資料。 */
@Component
@Intercepts({@Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class}),
		@Signature(type = Executor.class, method = "query", args = {MappedStatement.class, Object.class,
				RowBounds.class, ResultHandler.class}),
		@Signature(type = Executor.class, method = "query", args = {MappedStatement.class, Object.class,
				RowBounds.class, ResultHandler.class, CacheKey.class, BoundSql.class})})
public class MaskedSqlLogInterceptor implements Interceptor {
	private static final Logger LOGGER = LoggerFactory.getLogger(MaskedSqlLogInterceptor.class);
	private static final String REDACTED = "[REDACTED]";

	/** 在執行 Mapper 前輸出遮蔽資訊；記錄失敗不得中斷正式資料庫操作。 */
	@Override
	public Object intercept(Invocation invocation) throws Throwable {
		if (LOGGER.isDebugEnabled()) {
			try {
				logStatement(invocation);
			} catch (RuntimeException exception) {
				LOGGER.warn("無法建立遮蔽 SQL log，已略過本次記錄；errorType={}", exception.getClass().getSimpleName());
			}
		}
		return invocation.proceed();
	}

	/** 只輸出 statement ID、保留參數佔位符的 SQL 及遮蔽後參數。 */
	private void logStatement(Invocation invocation) {
		Object[] arguments = invocation.getArgs();
		MappedStatement statement = (MappedStatement) arguments[0];
		Object parameterObject = arguments.length > 1 ? arguments[1] : null;
		BoundSql boundSql = arguments.length >= 6 ? (BoundSql) arguments[5] : statement.getBoundSql(parameterObject);
		LOGGER.debug("MyBatis statementId={}", statement.getId());
		LOGGER.debug("MyBatis sql={}", normalizeSql(boundSql.getSql()));
		LOGGER.debug("MyBatis maskedParameters={}", maskedParameters(statement, boundSql, parameterObject));
	}

	/** 依 MyBatis parameter mapping 取得值後逐一遮蔽，避免序列化整個 Request DTO。 */
	private String maskedParameters(MappedStatement statement, BoundSql boundSql, Object parameterObject) {
		List<ParameterMapping> mappings = boundSql.getParameterMappings();
		if (mappings == null || mappings.isEmpty())
			return "[]";
		StringJoiner result = new StringJoiner(", ", "[", "]");
		MetaObject metaObject = parameterObject == null
				? null
				: statement.getConfiguration().newMetaObject(parameterObject);
		for (ParameterMapping mapping : mappings) {
			String propertyName = mapping.getProperty();
			Object value = parameterValue(boundSql, metaObject, parameterObject, propertyName);
			result.add(propertyName + "=" + maskValue(propertyName, value));
		}
		return result.toString();
	}

	/** 支援 MyBatis foreach 額外參數、Bean/Map property 與單一簡單型別。 */
	private Object parameterValue(BoundSql boundSql, MetaObject metaObject, Object parameterObject,
			String propertyName) {
		if (boundSql.hasAdditionalParameter(propertyName))
			return boundSql.getAdditionalParameter(propertyName);
		if (metaObject != null && metaObject.hasGetter(propertyName))
			return metaObject.getValue(propertyName);
		return isSimpleValue(parameterObject) ? parameterObject : null;
	}

	/** 判斷可安全直接視為單一參數的 Java 基本值類型。 */
	private boolean isSimpleValue(Object value) {
		return value == null || value instanceof CharSequence || value instanceof Number || value instanceof Boolean
				|| value instanceof Enum<?> || value instanceof TemporalAccessor;
	}

	/** 將多行與連續空白整理為單行，SQL 仍保留問號參數佔位符。 */
	static String normalizeSql(String sql) {
		return sql == null ? "" : sql.replaceAll("\\s+", " ").trim();
	}

	/** 依欄位責任選擇完整移除、專用遮蔽或一般文字遮蔽。 */
	static String maskValue(String propertyName, Object value) {
		if (value == null)
			return "null";
		String field = normalizePropertyName(propertyName);
		if (isFullyRedactedField(field) || value instanceof byte[])
			return REDACTED;
		if (value instanceof Number || value instanceof Boolean || value instanceof Enum<?>
				|| value instanceof TemporalAccessor)
			return String.valueOf(value);
		String source = String.valueOf(value).trim();
		if (source.isEmpty())
			return "";
		if (isAddressField(field))
			return maskAddress(source);
		if (isPhoneField(field))
			return maskPhone(source);
		if (source.contains("@"))
			return maskEmail(source);
		String digits = source.replaceAll("\\D", "");
		if (digits.length() >= 7 && source.matches("[\\d\\s()+\\-]+"))
			return maskPhone(source);
		return maskText(source);
	}

	/** 供無欄位名稱的簡單值測試與安全重用。 */
	static String maskValue(Object value) {
		return maskValue(null, value);
	}

	/** 統一欄位命名差異，支援 camelCase、snake_case 與 MyBatis 內部名稱。 */
	private static String normalizePropertyName(String propertyName) {
		return propertyName == null ? "" : propertyName.replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
	}

	/** 高敏感或內容過大的欄位不保留任何原始片段。 */
	private static boolean isFullyRedactedField(String field) {
		return containsAny(field, "identityno", "ciphertext", "token", "password", "secret", "hash", "payload",
				"snapshot", "beforejson", "afterjson", "resultjson", "detail", "evidence", "documentno",
				"filereference", "recordingreference", "birthdate", "amount", "premium", "sumassured", "difference",
				"riskscore", "allocation");
	}

	/** 地址只保留行政區辨識所需的前段文字。 */
	private static boolean isAddressField(String field) {
		return field.endsWith("address") || field.equals("add") || field.equals("addr");
	}

	/** 電話與手機依欄位名稱使用專用遮蔽。 */
	private static boolean isPhoneField(String field) {
		return containsAny(field, "tel", "phone", "mobile", "cell");
	}

	/** 判斷正規化欄位名稱是否包含任一敏感語意。 */
	private static boolean containsAny(String source, String... candidates) {
		for (String candidate : candidates) {
			if (source.contains(candidate))
				return true;
		}
		return false;
	}

	/** Email 僅保留帳號首字元及網域。 */
	private static String maskEmail(String email) {
		int atIndex = email.indexOf('@');
		return atIndex <= 0 ? maskText(email) : email.charAt(0) + "***" + email.substring(atIndex);
	}

	/** 電話保留前三碼與末三碼並維持原分隔符號。 */
	private static String maskPhone(String phone) {
		String digits = phone.replaceAll("\\D", "");
		if (digits.length() <= 6)
			return "*".repeat(phone.length());
		String maskedDigits = digits.substring(0, 3) + "*".repeat(digits.length() - 6)
				+ digits.substring(digits.length() - 3);
		StringBuilder result = new StringBuilder();
		int digitIndex = 0;
		for (int index = 0; index < phone.length(); index++) {
			char current = phone.charAt(index);
			if (Character.isDigit(current))
				result.append(maskedDigits.charAt(digitIndex++));
			else
				result.append(current);
		}
		return result.toString();
	}

	/** 地址保留前六個字元供營運辨識行政區，其餘完整遮蔽。 */
	private static String maskAddress(String address) {
		return address.length() <= 6 ? "*".repeat(address.length()) : address.substring(0, 6) + "***";
	}

	/** 一般識別值保留少量前後字元，避免 log 可還原完整業務鍵。 */
	private static String maskText(String text) {
		if (text.length() <= 2)
			return "*".repeat(text.length());
		if (text.length() <= 6)
			return text.charAt(0) + "***" + text.charAt(text.length() - 1);
		return text.substring(0, 3) + "***" + text.substring(text.length() - 3);
	}
}
