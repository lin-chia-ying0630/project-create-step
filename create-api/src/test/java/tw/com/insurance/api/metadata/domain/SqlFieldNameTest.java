package tw.com.insurance.api.metadata.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class SqlFieldNameTest {
	@Test
	void containsUniqueTableColumnAndApiFieldContracts() {
		assertThat(SqlFieldName.all()).hasSizeGreaterThan(500);
		assertThat(SqlFieldName.all().stream().map(field -> field.tableName() + "." + field.columnName())
				.collect(Collectors.toSet())).hasSameSizeAs(SqlFieldName.all());
		assertThat(SqlFieldName.all()).anyMatch(field -> field.tableName().equals("customer.customer_master")
				&& field.columnName().equals("customer_type_code") && field.description().equals("客戶類型代碼"));
		assertThat(SqlFieldName.all().stream().map(SqlFieldName::apiFieldName).collect(Collectors.toSet()))
				.isNotEmpty();
	}

	@Test
	void resolvesCustomerCreatePayloadAliasesFromSqlFieldEnum() {
		assertThat(SqlFieldName.findDescriptionByApiField("identityNo")).contains("證件號碼");
		assertThat(SqlFieldName.findDescriptionByApiField("registeredPhone")).contains("戶籍電話");
		assertThat(SqlFieldName.findDescriptionByApiField("contactPhone")).contains("通訊電話");
		assertThat(SqlFieldName.findDescriptionByApiField("companyPhone")).contains("公司電話");
		assertThat(SqlFieldName.findDescriptionByApiField("mobilePhone")).contains("手機");
		assertThat(SqlFieldName.findDescriptionByApiField("email")).contains("電子郵件");
		assertThat(SqlFieldName.findDescriptionByApiField("registeredAddress")).contains("戶籍地址");
		assertThat(SqlFieldName.findDescriptionByApiField("contactAddress")).contains("通訊地址");
		assertThat(SqlFieldName.findDescriptionByApiField("companyAddress")).contains("公司地址");
	}
}
