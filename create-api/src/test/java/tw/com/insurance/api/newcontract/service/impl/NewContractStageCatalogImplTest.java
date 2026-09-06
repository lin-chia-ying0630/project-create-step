package tw.com.insurance.api.newcontract.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** 驗證新契約內部狀態只透過唯讀 descriptor 對外提供。 */
class NewContractStageCatalogImplTest {
	private final NewContractStageCatalogImpl catalog = new NewContractStageCatalogImpl();

	/** 查詢正式階段碼時回傳完整中英文及契約狀態。 */
	@Test
	void shouldDescribeNewContractStageWithoutExposingDomainEnum() {
		var descriptor = catalog.findByCode("AS");

		assertThat(descriptor.stageCode()).isEqualTo("AS");
		assertThat(descriptor.stageDescriptionZhTw()).isEqualTo("承保完成／結案");
		assertThat(descriptor.contractStatusCode()).isEqualTo("01");
	}
}
