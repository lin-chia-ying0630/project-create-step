package tw.com.insurance.api.customer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class CustomerDtos {
	private CustomerDtos() {
	}
	public record CreateCustomerRequest(@Size(max = 20) String customerTypeCode, @NotBlank String identityTypeCode,
			@NotBlank @Size(max = 20) String identityNo, @NotBlank @Size(max = 100) String customerName,
			@Size(max = 16) String genderCode, LocalDate birthDate, LocalDate establishmentDate,
			@Size(max = 100) String responsiblePersonName, @Size(max = 32) String industryCode,
			@Size(max = 20) String organizationTypeCode, @NotBlank @Size(min = 2, max = 2) String nationalityCode,
			@NotBlank @Size(min = 2, max = 2) String residencyCountryCode, @Size(max = 30) String registeredPhone,
			@Size(max = 30) String contactPhone, @Size(max = 30) String companyPhone,
			@Size(max = 30) String mobilePhone, @NotBlank @Size(max = 254) @Email String email,
			@Size(max = 20) String registeredAddressRegionCode, @Size(max = 10) String registeredPostalCode,
			@Size(max = 300) String registeredAddress, @Size(max = 20) String addressRegionCode,
			@Size(max = 10) String postalCode, @Size(max = 300) String contactAddress,
			@Size(max = 20) String companyAddressRegionCode, @Size(max = 10) String companyPostalCode,
			@Size(max = 300) String companyAddress, @NotBlank @Size(max = 32) String occupationCode,
			@NotBlank @Size(max = 32) String sourceOfFundsCode, @NotBlank @Size(max = 32) String insurancePurposeCode,
			@NotBlank @Size(max = 32) String consentVersion) {
	}
	public record CustomerResult(String customerId, String customerTypeCode, String identityTypeCode,
			String maskedIdentityNo, String customerName, String genderCode, LocalDate birthDate,
			String maskedRegisteredPhone, String maskedContactPhone, String maskedCompanyPhone,
			String maskedMobilePhone, String maskedEmail, String recordStatus, long recordVersion) {
	}
	public record CustomerEditDetail(String customerId, long recordVersion, CreateCustomerRequest customer) {
	}
	public record UpdateCustomerRequest(@NotNull Long recordVersion, @NotNull @Valid CreateCustomerRequest customer) {
	}
	public record DeleteCustomerRequest(@NotNull Long recordVersion) {
	}
	/** 客戶建立覆核快照；建立前尚無正式資料，因此 before 固定為 null。 */
	public record CustomerCreateReviewPayload(CreateCustomerRequest before, CreateCustomerRequest after) {
	}
	public record CustomerUpdateReviewPayload(String customerId, long recordVersion, CreateCustomerRequest before,
			CreateCustomerRequest after) {
	}
	/** 客戶刪除採邏輯停用；覆核快照保存送審當下資料與版本。 */
	public record CustomerDeleteReviewPayload(String customerId, long recordVersion, CreateCustomerRequest before) {
	}
	public record CustomerDeletionResult(String customerId, String recordStatus, long recordVersion) {
	}
	public record CustomerSummary(String customerId, String customerTypeCode, String customerName,
			String nationalityCode, String recordStatus, String createdBy, LocalDateTime createdAt, String updatedBy,
			LocalDateTime updatedAt, String reviewerId, LocalDateTime reviewedAt) {
	}
	/** 同時支援既有 page 與選用 cursor 的客戶清單回應。 */
	public record CustomerPage(List<CustomerSummary> items, long totalItems, int page, int pageSize, int totalPages,
			String nextCursor, boolean hasNext) {
	}
}
