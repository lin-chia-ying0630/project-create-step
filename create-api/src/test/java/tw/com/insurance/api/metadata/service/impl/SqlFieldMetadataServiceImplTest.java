package tw.com.insurance.api.metadata.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import tw.com.insurance.api.metadata.dto.SqlFieldMetadataDto;

class SqlFieldMetadataServiceImplTest {
	private final SqlFieldMetadataServiceImpl service = new SqlFieldMetadataServiceImpl();

	@Test
	void includesCustomerPayloadAliasesForMetadataDrivenForms() {
		Map<String, String> descriptions = service.findAll().stream().collect(Collectors.toMap(
				SqlFieldMetadataDto::apiFieldName, SqlFieldMetadataDto::description, (first, ignored) -> first));

		assertThat(descriptions).containsEntry("identityNo", "證件號碼")
				.containsEntry("registeredPhone", "戶籍電話").containsEntry("mobilePhone", "手機")
				.containsEntry("registeredAddressRegionCode", "戶籍地址地區")
				.containsEntry("registeredPostalCode", "戶籍地址郵遞區號")
				.containsEntry("registeredAddress", "戶籍地址")
				.containsEntry("companyAddress", "公司地址");
		assertThat(descriptions.keySet()).containsAll(List.of("customerTypeCode", "identityTypeCode",
				"identityNo", "customerName", "genderCode", "birthDate", "organizationTypeCode",
				"responsiblePersonName", "establishmentDate", "industryCode", "nationalityCode",
				"residencyCountryCode", "email", "registeredAddressRegionCode", "registeredPostalCode",
				"registeredAddress", "companyAddressRegionCode", "companyPostalCode", "companyAddress",
				"registeredPhone", "mobilePhone", "companyPhone", "occupationCode", "sourceOfFundsCode",
				"insurancePurposeCode", "consentVersion"));
	}
}
