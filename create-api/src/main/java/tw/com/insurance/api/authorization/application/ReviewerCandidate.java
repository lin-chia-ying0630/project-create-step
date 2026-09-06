package tw.com.insurance.api.authorization.application;

/** 提供跨功能使用的可指派覆核人員最小資料契約。 */
public record ReviewerCandidate(String userId, String userName) {
}
