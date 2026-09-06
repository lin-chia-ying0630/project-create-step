package tw.com.insurance.api.newcontract.service.impl;

import org.springframework.stereotype.Service;
import tw.com.insurance.api.newcontract.application.NewContractStageCatalog;
import tw.com.insurance.api.newcontract.application.NewContractStageDescriptor;
import tw.com.insurance.api.newcontract.domain.NewContractApplicationStatus;

/** 將新契約內部狀態 enum 轉為跨功能可讀的 application contract。 */
@Service
public class NewContractStageCatalogImpl implements NewContractStageCatalog {
	/** 解析正式階段碼，且不向呼叫端暴露新契約內部 domain enum。 */
	@Override
	public NewContractStageDescriptor findByCode(String stageCode) {
		NewContractApplicationStatus status = NewContractApplicationStatus.fromCode(stageCode);
		return new NewContractStageDescriptor(status.newContractStageCode(), status.newContractStageNameEn(),
				status.newContractStageDescriptionZhTw(), status.contractStatusCode(),
				status.contractStatusDescription());
	}
}
