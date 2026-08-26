package tw.com.insurance.api.authorization.persistence;

/** 授權 Mapper 的強型別查詢結果，不作為 Controller API 契約。 */
public final class AuthorizationRows {
	private AuthorizationRows() {
	}

	/** 使用者授權主檔查詢列。 */
	public record UserRow(String userId, String userName, String activeFlag) {
	}

	/** 使用者可使用的畫面查詢列。 */
	public record ScreenRow(String screenCode, String screenNameZhTw, String routeName) {
	}

	/** 固定角色啟用狀態查詢列；顯示名稱只由 AuthorizationRole 提供。 */
	public record RoleRow(String roleCode, String activeFlag) {
	}

	/** 可選覆核人員查詢列。 */
	public record ReviewerRow(String userId, String userName) {
	}
}
