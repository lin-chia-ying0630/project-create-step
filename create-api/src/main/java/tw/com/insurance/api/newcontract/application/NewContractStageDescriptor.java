package tw.com.insurance.api.newcontract.application;

/** 新契約對外提供的唯讀階段與契約狀態說明。 */
public record NewContractStageDescriptor(String stageCode, String stageNameEn, String stageDescriptionZhTw,
		String contractStatusCode, String contractStatusDescription) {
}
