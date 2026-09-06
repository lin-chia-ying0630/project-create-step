package tw.com.insurance.api.metadata.persistence;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** 定義 MySQL schema 欄位 COMMENT 的唯讀查詢契約。 */
@Mapper
public interface SqlFieldMetadataMapper {

	/**
	 * 取得應用程式帳號可見的所有業務 schema 欄位。
	 *
	 * @return 依 schema、table 與欄位順序排列的 metadata
	 */
	List<SqlFieldMetadataRow> findAllColumns();

}
