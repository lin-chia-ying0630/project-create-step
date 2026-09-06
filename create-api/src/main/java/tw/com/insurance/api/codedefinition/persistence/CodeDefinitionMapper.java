package tw.com.insurance.api.codedefinition.persistence;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import tw.com.insurance.api.codedefinition.dto.CodeDefinitionDto;
import tw.com.insurance.api.codedefinition.dto.CodeDefinitionTableDto;

/** 定義動態代碼設定表的查詢契約；SQL 統一放在 Mapper XML。 */
@Mapper
public interface CodeDefinitionMapper {

	/** 取得目前至少有一筆有效代碼的群組與欄位清單。 */
	List<CodeDefinitionTableDto> findActiveTables();

	/** 依代碼群組與欄位取得啟用中的選項。 */
	List<CodeDefinitionDto> findActiveOptions(@Param("codeGroup") String codeGroup,
			@Param("codeField") String codeField);

	/** 計算指定群組與欄位目前生效的代碼筆數。 */
	long countActiveOptions(@Param("codeGroup") String codeGroup, @Param("codeField") String codeField,
			@Param("query") String query);

	/** 只取得指定群組與欄位目前生效的一頁代碼。 */
	List<CodeDefinitionDto> findActiveOptionPage(@Param("codeGroup") String codeGroup,
			@Param("codeField") String codeField, @Param("offset") int offset, @Param("pageSize") int pageSize,
			@Param("query") String query);

	/** 檢查指定代碼是否為目前啟用的正式代碼。 */
	boolean existsActiveCode(@Param("codeGroup") String codeGroup, @Param("codeField") String codeField,
			@Param("code") String code);

	/** 判斷群組與欄位是否至少建立一筆設定；停用資料仍代表對照表已建立。 */
	boolean existsCodeField(@Param("codeGroup") String codeGroup, @Param("codeField") String codeField);
}
