package tw.com.insurance.api.customer.service.impl.review;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import tw.com.insurance.api.codedefinition.application.CodeDefinitionCatalog;

/** 提供客戶覆核 payload 內動態代碼的繁體中文顯示對照。 */
@Component
public class CustomerReviewFieldValueLabels {
	private final ObjectMapper objectMapper;
	private final CodeDefinitionCatalog codeDefinitionCatalog;

	public CustomerReviewFieldValueLabels(ObjectMapper objectMapper, CodeDefinitionCatalog codeDefinitionCatalog) {
		this.objectMapper = objectMapper;
		this.codeDefinitionCatalog = codeDefinitionCatalog;
	}

	/** 只在 payload 包含身分別欄位時查詢目前生效的資料庫代碼，避免前端維護第二份對照。 */
	public Map<String, Map<String, String>> resolve(byte[] payload) throws Exception {
		JsonNode node = objectMapper.readTree(payload);
		if (!containsField(node, "identityTypeCode")) {
			return Map.of();
		}
		Map<String, String> identityTypes = new LinkedHashMap<>(
				codeDefinitionCatalog.findActiveDescriptions("customer-master", "identity_type_code"));
		return identityTypes.isEmpty() ? Map.of() : Map.of("identityTypeCode", Map.copyOf(identityTypes));
	}

	/** 遞迴判斷 before／after 快照是否包含指定欄位。 */
	private static boolean containsField(JsonNode node, String fieldName) {
		if (!node.isObject()) {
			return false;
		}
		if (node.has(fieldName)) {
			return true;
		}
		var fields = node.fields();
		while (fields.hasNext()) {
			if (containsField(fields.next().getValue(), fieldName)) {
				return true;
			}
		}
		return false;
	}
}
