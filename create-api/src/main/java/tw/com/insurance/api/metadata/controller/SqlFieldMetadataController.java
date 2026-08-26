package tw.com.insurance.api.metadata.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tw.com.insurance.api.common.ResponseBodyDto;
import tw.com.insurance.api.common.ApiSuccessCode;
import tw.com.insurance.api.metadata.dto.SqlFieldMetadataDto;
import tw.com.insurance.api.metadata.service.SqlFieldMetadataService;

/** 提供資料字典欄位名稱；此 API 與營運代碼 code-definition API 分離。 */
@RestController
@RequestMapping("/api/v1/metadata/sql-fields")
public class SqlFieldMetadataController {
	private final SqlFieldMetadataService service;

	public SqlFieldMetadataController(SqlFieldMetadataService service) {
		this.service = service;
	}

	/** 回傳所有 SQL 實體欄位及其 API 欄位名、繁體中文名稱。 */
	@GetMapping
	ResponseBodyDto<List<SqlFieldMetadataDto>> findAll() {
		return ResponseBodyDto.success(ApiSuccessCode.SQL_FIELD_METADATA_QUERIED, service.findAll());
	}
}
