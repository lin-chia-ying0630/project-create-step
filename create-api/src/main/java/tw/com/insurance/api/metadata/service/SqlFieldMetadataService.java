package tw.com.insurance.api.metadata.service;

import java.util.List;
import tw.com.insurance.api.metadata.application.SqlFieldMetadataCatalog;
import tw.com.insurance.api.metadata.dto.SqlFieldMetadataDto;

public interface SqlFieldMetadataService extends SqlFieldMetadataCatalog {
	/** 取得所有 SQL 實體欄位的中文名稱契約。 */
	List<SqlFieldMetadataDto> findAll();
}
