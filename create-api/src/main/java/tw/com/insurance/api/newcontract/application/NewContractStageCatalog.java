package tw.com.insurance.api.newcontract.application;

/** 提供其他業務功能查詢新契約階段說明的 application contract。 */
public interface NewContractStageCatalog {
	/**
	 * 依正式新契約階段碼取得不可變說明。
	 *
	 * @param stageCode
	 *            新契約階段碼
	 * @return 階段及對應契約狀態
	 * @throws IllegalArgumentException
	 *             階段碼不存在時
	 */
	NewContractStageDescriptor findByCode(String stageCode);
}
