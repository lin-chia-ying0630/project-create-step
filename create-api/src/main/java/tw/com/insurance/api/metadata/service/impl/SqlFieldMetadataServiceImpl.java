package tw.com.insurance.api.metadata.service.impl;

import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import tw.com.insurance.api.metadata.domain.SqlFieldName;
import tw.com.insurance.api.metadata.dto.SqlFieldMetadataDto;
import tw.com.insurance.api.metadata.service.SqlFieldMetadataService;

/** 以編譯期 enum 作為欄位名稱唯一來源，避免前端與資料庫各自維護對照表。 */
@Service
public class SqlFieldMetadataServiceImpl implements SqlFieldMetadataService {
	@Override
	public List<SqlFieldMetadataDto> findAll() {
		return SqlFieldName.all().stream().flatMap(this::toMetadata).toList();
	}

	/** 將一個實體 SQL 欄位展開為原始欄位及前端表單使用的業務別名。 */
	private Stream<SqlFieldMetadataDto> toMetadata(SqlFieldName field) {
		SqlFieldMetadataDto canonical = new SqlFieldMetadataDto(field.tableName(), field.columnName(),
				field.apiFieldName(), field.description());
		Stream<SqlFieldMetadataDto> aliases = field.apiFieldAliases().entrySet().stream()
				.map(alias -> new SqlFieldMetadataDto(field.tableName(), field.columnName(), alias.getKey(),
						alias.getValue()));
		return Stream.concat(Stream.of(canonical), aliases);
	}
}
