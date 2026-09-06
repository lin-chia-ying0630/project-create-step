package tw.com.insurance.api.metadata.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import tw.com.insurance.api.metadata.dto.SqlFieldMetadataDto;
import tw.com.insurance.api.metadata.persistence.SqlFieldMetadataMapper;
import tw.com.insurance.api.metadata.persistence.SqlFieldMetadataRow;
import tw.com.insurance.api.metadata.service.SqlFieldMetadataService;

/** 以 MySQL 欄位 COMMENT 為唯一繁中名稱來源，並快取不可變 metadata。 */
@Service
public class SqlFieldMetadataServiceImpl implements SqlFieldMetadataService {
	private static final String ALIASES_RESOURCE = "metadata/sql-field-aliases.json";
	private static final Pattern CHINESE_CHARACTER = Pattern.compile("[\\u3400-\\u4dbf\\u4e00-\\u9fff]");

	private final SqlFieldMetadataMapper mapper;
	private final ObjectMapper objectMapper;
	private volatile MetadataSnapshot cachedSnapshot;

	public SqlFieldMetadataServiceImpl(SqlFieldMetadataMapper mapper, ObjectMapper objectMapper) {
		this.mapper = mapper;
		this.objectMapper = objectMapper;
	}

	/**
	 * 取得所有 SQL 實體欄位及 API 結構別名；繁中名稱一律沿用來源欄位 COMMENT。
	 *
	 * @return 不可變的欄位 metadata 清單
	 * @throws IllegalStateException
	 *             schema COMMENT 或結構別名契約不完整時拋出
	 */
	@Override
	public List<SqlFieldMetadataDto> findAll() {
		return snapshot().fields();
	}

	/**
	 * 依 API payload 欄位名稱取得來源 SQL 欄位的繁中 COMMENT。
	 *
	 * @param apiFieldName
	 *            API payload 欄位名稱
	 * @return 找到實體欄位或結構別名時回傳繁中名稱
	 */
	@Override
	public Optional<String> findDescriptionByApiField(String apiFieldName) {
		if (apiFieldName == null || apiFieldName.isBlank()) {
			return Optional.empty();
		}
		return Optional.ofNullable(snapshot().descriptionByApiField().get(apiFieldName));
	}

	/** 第一次使用時建立快照，避免每個覆核欄位都重複查詢資料庫。 */
	private MetadataSnapshot snapshot() {
		MetadataSnapshot current = cachedSnapshot;
		if (current != null) {
			return current;
		}
		synchronized (this) {
			if (cachedSnapshot == null) {
				cachedSnapshot = buildSnapshot(mapper.findAllColumns(), loadAliases());
			}
			return cachedSnapshot;
		}
	}

	/** 將實體欄位與不含中文文案的 API 結構別名組成執行期快照。 */
	private MetadataSnapshot buildSnapshot(List<SqlFieldMetadataRow> rows, Map<String, AliasConfiguration> aliases) {
		if (rows == null || rows.isEmpty()) {
			throw new IllegalStateException("查無可用的 SQL 欄位 metadata");
		}
		Map<String, SqlFieldMetadataRow> physicalColumns = new HashMap<>();
		Map<String, SqlFieldMetadataDto> fields = new LinkedHashMap<>();
		Map<String, String> descriptions = new HashMap<>();
		for (SqlFieldMetadataRow row : rows) {
			validatePhysicalRow(row, physicalColumns.keySet());
			physicalColumns.put(row.qualifiedColumnName(), row);
			putField(fields, descriptions, row, toLowerCamelCase(row.columnName()));
		}
		Set<String> aliasNames = new HashSet<>();
		for (Map.Entry<String, AliasConfiguration> entry : aliases.entrySet()) {
			SqlFieldMetadataRow source = physicalColumns.get(entry.getKey());
			if (source == null) {
				throw new IllegalStateException("API 欄位別名找不到 SQL 欄位：" + entry.getKey());
			}
			validateAliases(entry.getKey(), entry.getValue(), aliasNames);
			for (String alias : entry.getValue().aliases()) {
				putField(fields, descriptions, source, alias);
			}
		}
		return new MetadataSnapshot(List.copyOf(fields.values()), Map.copyOf(descriptions));
	}

	/** 從 classpath 讀取只包含 API field 與實體欄位關係的結構設定。 */
	private Map<String, AliasConfiguration> loadAliases() {
		try (InputStream input = new ClassPathResource(ALIASES_RESOURCE).getInputStream()) {
			Map<String, AliasConfiguration> aliases = objectMapper.readValue(input, new TypeReference<>() {
			});
			return aliases == null ? Map.of() : aliases;
		} catch (Exception exception) {
			throw new IllegalStateException("無法讀取 API 欄位別名設定：" + ALIASES_RESOURCE, exception);
		}
	}

	/** 驗證資料庫實體欄位識別與繁中 COMMENT。 */
	private void validatePhysicalRow(SqlFieldMetadataRow row, Set<String> physicalColumns) {
		if (row == null || isBlank(row.tableSchema()) || isBlank(row.tableName()) || isBlank(row.columnName())) {
			throw new IllegalStateException("SQL 欄位 metadata 缺少 schema、table 或 column");
		}
		if (physicalColumns.contains(row.qualifiedColumnName())) {
			throw new IllegalStateException("SQL 欄位 metadata 重複：" + row.qualifiedColumnName());
		}
		if (!hasChinese(row.description())) {
			throw new IllegalStateException("SQL 欄位缺少繁中 COMMENT：" + row.qualifiedColumnName());
		}
	}

	/** 驗證每個結構別名皆為非空且全域唯一的 API 欄位名稱。 */
	private void validateAliases(String qualifiedColumn, AliasConfiguration configuration, Set<String> aliasNames) {
		if (configuration == null || configuration.aliases() == null || configuration.aliases().isEmpty()) {
			throw new IllegalStateException("API 欄位別名設定不可為空：" + qualifiedColumn);
		}
		for (String alias : configuration.aliases()) {
			if (isBlank(alias)) {
				throw new IllegalStateException("API 欄位別名不可為空：" + qualifiedColumn);
			}
			if (!aliasNames.add(alias)) {
				throw new IllegalStateException("API 欄位別名重複：" + alias);
			}
		}
	}

	/** 新增欄位 metadata；結構別名沿用來源欄位的資料庫 COMMENT。 */
	private void putField(Map<String, SqlFieldMetadataDto> fields, Map<String, String> descriptions,
			SqlFieldMetadataRow row, String apiFieldName) {
		String key = row.qualifiedColumnName() + "|" + apiFieldName;
		fields.put(key,
				new SqlFieldMetadataDto(row.qualifiedTableName(), row.columnName(), apiFieldName, row.description()));
		descriptions.putIfAbsent(apiFieldName, row.description());
	}

	/** 將 SQL snake_case column 名稱轉換為 API lowerCamelCase。 */
	private String toLowerCamelCase(String columnName) {
		StringBuilder result = new StringBuilder();
		boolean uppercaseNext = false;
		for (char character : columnName.toCharArray()) {
			if (character == '_') {
				uppercaseNext = true;
			} else if (uppercaseNext) {
				result.append(Character.toUpperCase(character));
				uppercaseNext = false;
			} else {
				result.append(character);
			}
		}
		return result.toString();
	}

	/** 判斷文字是否包含繁中欄名所需的中文字元。 */
	private boolean hasChinese(String value) {
		return !isBlank(value) && CHINESE_CHARACTER.matcher(value).find();
	}

	/** 判斷必填字串是否缺漏。 */
	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private record AliasConfiguration(List<String> aliases) {
	}

	private record MetadataSnapshot(List<SqlFieldMetadataDto> fields, Map<String, String> descriptionByApiField) {
	}
}
