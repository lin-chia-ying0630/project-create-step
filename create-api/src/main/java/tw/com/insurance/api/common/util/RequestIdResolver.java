package tw.com.insurance.api.common.util;

import java.util.UUID;

/** 提供 HTTP 請求追蹤編號的共用正規化規則。 */
public final class RequestIdResolver {
	private RequestIdResolver() {
	}

	/** 沿用非空白追蹤編號；未提供時產生 UUID。 */
	public static String resolve(String requestId) {
		return requestId == null || requestId.isBlank() ? UUID.randomUUID().toString() : requestId;
	}
}
