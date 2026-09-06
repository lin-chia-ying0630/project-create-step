package tw.com.insurance.api.codedefinition.service.impl;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import tw.com.insurance.api.codedefinition.application.CodeDefinitionValue;
import tw.com.insurance.api.codedefinition.domain.CodeDefinitionErrorCode;
import tw.com.insurance.api.common.dto.PageResult;
import tw.com.insurance.api.common.util.PageSortRequest;
import tw.com.insurance.api.common.BusinessException;
import tw.com.insurance.api.codedefinition.dto.CodeDefinitionDto;
import tw.com.insurance.api.codedefinition.dto.CodeDefinitionTableDto;
import tw.com.insurance.api.codedefinition.persistence.CodeDefinitionMapper;
import tw.com.insurance.api.codedefinition.service.CodeDefinitionService;

/** 由資料庫代碼設定表提供唯一的代碼與繁中說明來源。 */
@Service
public class CodeDefinitionServiceImpl implements CodeDefinitionService {
	private final CodeDefinitionMapper mapper;

	public CodeDefinitionServiceImpl(CodeDefinitionMapper mapper) {
		this.mapper = mapper;
	}

	@Override
	public List<CodeDefinitionTableDto> findActiveTables() {
		return mapper.findActiveTables();
	}

	@Override
	public List<CodeDefinitionDto> findActiveOptions(String codeGroup, String codeField) {
		List<CodeDefinitionDto> options = mapper.findActiveOptions(codeGroup, codeField);
		if (options.isEmpty())
			requireCodeField(codeGroup, codeField);
		return options;
	}

	@Override
	public PageResult<CodeDefinitionDto> findActiveOptionPage(String codeGroup, String codeField, int page,
			int pageSize, String query) {
		PageSortRequest pageQuery = PageSortRequest.of(page, pageSize, "code,asc", java.util.Set.of("code"), "code");
		String normalizedQuery = query == null || query.isBlank() ? null : query.trim();
		long totalItems = mapper.countActiveOptions(codeGroup, codeField, normalizedQuery);
		if (totalItems == 0) {
			requireCodeField(codeGroup, codeField);
			return new PageResult<>(List.of(), 0, pageQuery.page(), pageQuery.pageSize(), 0);
		}
		List<CodeDefinitionDto> items = mapper.findActiveOptionPage(codeGroup, codeField, pageQuery.offset(),
				pageQuery.pageSize(), normalizedQuery);
		return new PageResult<>(items, totalItems, pageQuery.page(), pageQuery.pageSize(),
				pageQuery.totalPages(totalItems));
	}

	@Override
	public boolean isActiveCode(String codeGroup, String codeField, String code) {
		if (code != null && !code.isBlank() && mapper.existsActiveCode(codeGroup, codeField, code))
			return true;
		requireCodeField(codeGroup, codeField);
		return false;
	}

	@Override
	public void requireActiveCodes(CodeDefinitionValue... values) {
		for (CodeDefinitionValue value : values) {
			if (!isActiveCode(value.codeGroup(), value.codeField(), value.code()))
				throw new BusinessException(CodeDefinitionErrorCode.CODE_VALUE_INVALID, value.codeGroup(),
						value.codeField());
		}
	}

	/** 缺少整組欄位設定屬系統設定錯誤，與單一輸入值無效分開回報。 */
	private void requireCodeField(String codeGroup, String codeField) {
		if (!mapper.existsCodeField(codeGroup, codeField))
			throw new BusinessException(CodeDefinitionErrorCode.CODE_TABLE_NOT_FOUND, codeGroup, codeField);
	}

	/** 以資料庫回傳的動態代碼建立不可變繁中說明字典，供跨功能 application contract 使用。 */
	@Override
	public Map<String, String> findActiveDescriptions(String codeGroup, String codeField) {
		return findActiveOptions(codeGroup, codeField).stream()
				.collect(Collectors.toUnmodifiableMap(CodeDefinitionDto::code, CodeDefinitionDto::description));
	}
}
