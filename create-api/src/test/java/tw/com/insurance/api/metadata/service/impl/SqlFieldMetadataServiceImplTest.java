package tw.com.insurance.api.metadata.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import tw.com.insurance.api.metadata.dto.SqlFieldMetadataDto;
import tw.com.insurance.api.metadata.persistence.SqlFieldMetadataMapper;
import tw.com.insurance.api.metadata.persistence.SqlFieldMetadataRow;

class SqlFieldMetadataServiceImplTest {
	@Test
	void queriesSchemaCommentsOnceAndExpandsCustomerPayloadAliases() {
		SqlFieldMetadataMapper mapper = mock(SqlFieldMetadataMapper.class);
		when(mapper.findAllColumns()).thenReturn(validRows());
		SqlFieldMetadataServiceImpl service = new SqlFieldMetadataServiceImpl(mapper, new ObjectMapper());

		Map<String, String> descriptions = service.findAll().stream().collect(Collectors
				.toMap(SqlFieldMetadataDto::apiFieldName, SqlFieldMetadataDto::description, (first, ignored) -> first));

		assertThat(descriptions).containsEntry("identityNo", "身分證件號碼密文").containsEntry("registeredPhone", "戶籍電話")
				.containsEntry("contactPhone", "通訊電話").containsEntry("companyPhone", "公司電話")
				.containsEntry("mobilePhone", "手機").containsEntry("email", "電子郵件")
				.containsEntry("registeredAddressRegionCode", "戶籍地址地區代碼").containsEntry("addressRegionCode", "通訊地址地區代碼")
				.containsEntry("companyAddressRegionCode", "公司地址地區代碼").containsEntry("registeredPostalCode", "戶籍地址郵遞區號")
				.containsEntry("postalCode", "通訊地址郵遞區號").containsEntry("companyPostalCode", "公司地址郵遞區號")
				.containsEntry("registeredAddress", "戶籍地址").containsEntry("contactAddress", "通訊地址")
				.containsEntry("companyAddress", "公司地址");
		assertThat(descriptions.keySet())
				.containsAll(List.of("addressCiphertext", "contactValueCiphertext", "identityNoCiphertext"));
		assertThat(service.findDescriptionByApiField("identityNo")).contains("身分證件號碼密文");
		verify(mapper).findAllColumns();
	}

	@Test
	void rejectsSchemaColumnWithoutChineseComment() {
		SqlFieldMetadataMapper mapper = mock(SqlFieldMetadataMapper.class);
		when(mapper.findAllColumns()).thenReturn(
				List.of(new SqlFieldMetadataRow("customer", "customer_master", "customer_id", "customer id")));
		SqlFieldMetadataServiceImpl service = new SqlFieldMetadataServiceImpl(mapper, new ObjectMapper());

		assertThatThrownBy(service::findAll).isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("缺少繁中 COMMENT");
	}

	/** 建立涵蓋全部 API alias 設定與虛擬欄位繁中 COMMENT 的最小 schema metadata。 */
	private List<SqlFieldMetadataRow> validRows() {
		return List.of(
				new SqlFieldMetadataRow("customer", "customer_address", "registered_address_region_code", "戶籍地址地區代碼"),
				new SqlFieldMetadataRow("customer", "customer_address", "contact_address_region_code", "通訊地址地區代碼"),
				new SqlFieldMetadataRow("customer", "customer_address", "company_address_region_code", "公司地址地區代碼"),
				new SqlFieldMetadataRow("customer", "customer_address", "registered_postal_code", "戶籍地址郵遞區號"),
				new SqlFieldMetadataRow("customer", "customer_address", "contact_postal_code", "通訊地址郵遞區號"),
				new SqlFieldMetadataRow("customer", "customer_address", "company_postal_code", "公司地址郵遞區號"),
				new SqlFieldMetadataRow("customer", "customer_address", "registered_address_ciphertext", "戶籍地址"),
				new SqlFieldMetadataRow("customer", "customer_address", "contact_address_ciphertext", "通訊地址"),
				new SqlFieldMetadataRow("customer", "customer_address", "company_address_ciphertext", "公司地址"),
				new SqlFieldMetadataRow("customer", "customer_address", "address_ciphertext", "資料欄位：地址密文"),
				new SqlFieldMetadataRow("customer", "customer_contact", "registered_phone_ciphertext", "戶籍電話"),
				new SqlFieldMetadataRow("customer", "customer_contact", "contact_phone_ciphertext", "通訊電話"),
				new SqlFieldMetadataRow("customer", "customer_contact", "company_phone_ciphertext", "公司電話"),
				new SqlFieldMetadataRow("customer", "customer_contact", "mobile_phone_ciphertext", "手機"),
				new SqlFieldMetadataRow("customer", "customer_contact", "email_ciphertext", "電子郵件"),
				new SqlFieldMetadataRow("customer", "customer_contact", "contact_value_ciphertext", "資料欄位：聯絡值密文"),
				new SqlFieldMetadataRow("customer", "customer_identity_document", "identity_no_ciphertext",
						"身分證件號碼密文"));
	}
}
