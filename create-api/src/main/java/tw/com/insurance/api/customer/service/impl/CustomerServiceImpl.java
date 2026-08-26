package tw.com.insurance.api.customer.service.impl;

import static tw.com.insurance.api.customer.dto.CustomerDtos.CreateCustomerRequest;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerResult;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerPage;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerSummary;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerEditDetail;
import static tw.com.insurance.api.customer.dto.CustomerDtos.UpdateCustomerRequest;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerUpdateReviewPayload;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerDeleteReviewPayload;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerDeletionResult;
import static tw.com.insurance.api.customer.dto.CustomerDtos.DeleteCustomerRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tw.com.insurance.api.common.BusinessException;
import tw.com.insurance.api.common.util.CursorPageRequest;
import tw.com.insurance.api.common.util.PageSortRequest;
import tw.com.insurance.api.customer.persistence.CustomerMapper;
import tw.com.insurance.api.customer.service.CustomerService;
import tw.com.insurance.api.customer.domain.CustomerAddressType;
import tw.com.insurance.api.customer.domain.CustomerErrorCode;
import tw.com.insurance.api.customer.domain.AddressRegion;
import tw.com.insurance.api.customer.domain.CustomerContactType;
import tw.com.insurance.api.customer.domain.CustomerIdentityNumberValidator;
import tw.com.insurance.api.customer.domain.CustomerIdentityType;
import tw.com.insurance.api.customer.domain.CustomerPhoneNumberValidator;
import tw.com.insurance.api.customer.domain.TaiwanAddressValidator;
import tw.com.insurance.api.newcontract.codedefinition.service.CodeDefinitionService;

@Service
public class CustomerServiceImpl implements CustomerService {
	private final CustomerMapper mapper;
	private final CodeDefinitionService codeDefinitionService;
	private final byte[] key;
	public CustomerServiceImpl(CustomerMapper mapper, CodeDefinitionService codeDefinitionService,
			@Value("${app.pii-encryption-key}") String keyText) {
		this.mapper = mapper;
		this.codeDefinitionService = codeDefinitionService;
		if (keyText == null || keyText.length() < 24)
			throw new IllegalStateException("PII_ENCRYPTION_KEY 長度至少需要 24 字元");
		this.key = sha256(keyText);
	}

	/**
	 * 在送審前執行與核准寫入相同的客戶規則，避免無效資料進入覆核佇列。
	 *
	 * @param request
	 *            客戶建立資料
	 */
	@Override
	@Transactional(readOnly = true)
	public void validateForSubmission(CreateCustomerRequest request) {
		validateRequest(request);
	}

	/** 核准覆核後再次驗證並建立正式客戶資料，避免送審後規則或動態代碼改變。 */
	@Override
	@Transactional
	public CustomerResult create(CreateCustomerRequest request, String requestId, String reviewerId) {
		ValidatedCustomerRequest validated = validateRequest(request);
		String identity = validated.identity();
		String customerType = validated.customerType();
		boolean organization = validated.organization();
		String genderCode = validated.genderCode();
		String id = UUID.randomUUID().toString();
		String email = request.email().trim().toLowerCase(Locale.ROOT);
		try {
			mapper.insertCustomer(id, customerType, request.customerName().trim(), genderCode,
					organization ? null : request.birthDate(), request.nationalityCode().toUpperCase(Locale.ROOT),
					request.residencyCountryCode().toUpperCase(Locale.ROOT));
			if (organization)
				mapper.insertOrganizationProfile(id, request.establishmentDate(),
						request.responsiblePersonName().trim(), request.industryCode().trim(),
						request.organizationTypeCode());
			mapper.insertIdentity(UUID.randomUUID().toString(), id, request.identityTypeCode(),
					HexFormat.of().formatHex(sha256(identity)), encrypt(identity),
					identity.substring(identity.length() - 4), request.nationalityCode().toUpperCase(Locale.ROOT));
			for (Map.Entry<CustomerContactType, String> phone : validated.phoneNumbers().entrySet())
				mapper.insertContact(UUID.randomUUID().toString(), id, phone.getKey().code(), encrypt(phone.getValue()),
						HexFormat.of().formatHex(sha256(phone.getValue())), maskPhone(phone.getValue()));
			mapper.insertContact(UUID.randomUUID().toString(), id, CustomerContactType.EMAIL.code(), encrypt(email),
					HexFormat.of().formatHex(sha256(email)), maskEmail(email));
			for (Map.Entry<CustomerAddressType, ValidatedAddress> address : validated.addresses().entrySet())
				mapper.insertAddress(UUID.randomUUID().toString(), id, address.getKey().code(),
						address.getValue().region().name(), address.getValue().postalCode(),
						encrypt(address.getValue().address()), "地址已加密");
			mapper.insertKyc(UUID.randomUUID().toString(), id, request.occupationCode(), request.sourceOfFundsCode(),
					request.insurancePurposeCode());
			mapper.insertConsent(UUID.randomUUID().toString(), id, request.consentVersion());
			mapper.insertAudit(UUID.randomUUID().toString(), id, requestId);
			mapper.markReviewed(id, reviewerId);
		} catch (DuplicateKeyException exception) {
			throw new BusinessException(CustomerErrorCode.DUPLICATE_IDENTITY);
		}
		return new CustomerResult(id, customerType, request.identityTypeCode(), mask(identity),
				request.customerName().trim(), genderCode, request.birthDate(),
				maskPhone(validated.phoneNumbers().get(CustomerContactType.REGISTERED_PHONE)),
				maskPhone(validated.phoneNumbers().get(CustomerContactType.CONTACT_PHONE)),
				maskPhone(validated.phoneNumbers().get(CustomerContactType.COMPANY_PHONE)),
				maskPhone(validated.phoneNumbers().get(CustomerContactType.MOBILE)), maskEmail(email), "ACTIVE", 0);
	}

	/** 集中驗證送審與核准共同規則，並回傳後續寫入使用的正規化欄位。 */
	private ValidatedCustomerRequest validateRequest(CreateCustomerRequest request) {
		String identity = normalize(request.identityNo());
		if (!codeDefinitionService.isActiveCode("customer-master", "identity_type_code",
				request.identityTypeCode()))
			throw new BusinessException(CustomerErrorCode.INVALID_IDENTITY_TYPE);
		CustomerIdentityType identityType = identityType(request.identityTypeCode());
		String customerType = request.customerTypeCode() == null || request.customerTypeCode().isBlank()
				? "1"
				: request.customerTypeCode();
		if (!codeDefinitionService.isActiveCode("customer-master", "customer_type_code", customerType))
			throw new BusinessException(CustomerErrorCode.INVALID_CUSTOMER_TYPE);
		boolean organization = "2".equals(customerType);
		if (!organization && !"1".equals(customerType))
			throw new BusinessException(CustomerErrorCode.INVALID_CUSTOMER_TYPE);
		if (organization && (request.responsiblePersonName() == null || request.responsiblePersonName().isBlank()
				|| request.industryCode() == null || request.industryCode().isBlank()
				|| request.organizationTypeCode() == null || request.organizationTypeCode().isBlank()))
			throw new BusinessException(CustomerErrorCode.ORGANIZATION_REQUIRED_FIELDS);
		validateIdentity(organization, identityType, identity);
		String genderCode = organization
				? null
				: CustomerIdentityNumberValidator.inferGenderCode(identityType, identity);
		if (!organization && (genderCode == null || genderCode.isBlank() || request.birthDate() == null))
			throw new BusinessException(CustomerErrorCode.PERSON_REQUIRED_FIELDS);
		Map<CustomerAddressType, ValidatedAddress> addresses = validateAddresses(organization, request);
		Map<CustomerContactType, String> phoneNumbers = validatePhoneNumbers(organization, addresses, request);
		validateKycCodes(request);
		return new ValidatedCustomerRequest(identity, customerType, organization, genderCode, phoneNumbers, addresses);
	}

	/** 公司行號只建立公司地址；自然人只建立戶籍或公司地址，並相容舊送審通訊地址。 */
	private Map<CustomerAddressType, ValidatedAddress> validateAddresses(boolean organization,
			CreateCustomerRequest request) {
		Map<CustomerAddressType, ValidatedAddress> addresses = new EnumMap<>(CustomerAddressType.class);
		if (organization) {
			boolean legacyContactAddress = isBlank(request.companyAddress()) && !isBlank(request.contactAddress());
			putAddress(addresses, CustomerAddressType.COMPANY,
					legacyContactAddress ? request.addressRegionCode() : request.companyAddressRegionCode(),
					legacyContactAddress ? request.postalCode() : request.companyPostalCode(),
					legacyContactAddress ? request.contactAddress() : request.companyAddress());
			if (addresses.isEmpty())
				throw new BusinessException(CustomerErrorCode.COMPANY_ADDRESS_REQUIRED);
			return Map.copyOf(addresses);
		}
		boolean legacyContactAddress = isBlank(request.registeredAddress()) && !isBlank(request.contactAddress());
		putAddress(addresses, CustomerAddressType.REGISTERED,
				legacyContactAddress ? request.addressRegionCode() : request.registeredAddressRegionCode(),
				legacyContactAddress ? request.postalCode() : request.registeredPostalCode(),
				legacyContactAddress ? request.contactAddress() : request.registeredAddress());
		putAddress(addresses, CustomerAddressType.COMPANY, request.companyAddressRegionCode(),
				request.companyPostalCode(), request.companyAddress());
		if (addresses.isEmpty())
			throw new BusinessException(CustomerErrorCode.ADDRESS_REQUIRED);
		return Map.copyOf(addresses);
	}

	/** 已填地址依各自地區驗證格式與臺灣郵遞區號，並正規化供寫入使用。 */
	private void putAddress(Map<CustomerAddressType, ValidatedAddress> addresses, CustomerAddressType type,
			String regionCode, String postalCode, String address) {
		if (isBlank(address))
			return;
		AddressRegion region = addressRegion(regionCode);
		if (!isValidAddress(region, postalCode, address))
			throw new BusinessException(CustomerErrorCode.INVALID_ADDRESS);
		if (region == AddressRegion.TAIWAN
				&& !codeDefinitionService.isActiveCode("customer-contact", "postal_code3", postalCode))
			throw new BusinessException(CustomerErrorCode.INVALID_CONTACT_CODE);
		String normalizedPostalCode = region == AddressRegion.TAIWAN
				? postalCode.trim()
				: postalCode == null ? "" : postalCode.trim();
		addresses.put(type, new ValidatedAddress(region, normalizedPostalCode, address.trim()));
	}

	/** 自然人戶籍電話或手機二選一；公司行號只接受公司電話，並相容舊送審通訊電話。 */
	private static Map<CustomerContactType, String> validatePhoneNumbers(boolean organization,
			Map<CustomerAddressType, ValidatedAddress> addresses, CreateCustomerRequest request) {
		Map<CustomerContactType, String> numbers = new EnumMap<>(CustomerContactType.class);
		ValidatedAddress companyAddress = addresses.get(CustomerAddressType.COMPANY);
		if (organization) {
			if (isBlank(request.companyPhone()))
				throw new BusinessException(CustomerErrorCode.PHONE_REQUIRED);
			putPhone(numbers, companyAddress.region(), CustomerContactType.COMPANY_PHONE, request.companyPhone());
			return Map.copyOf(numbers);
		}
		ValidatedAddress registeredAddress = addresses.get(CustomerAddressType.REGISTERED);
		String registeredPhone = isBlank(request.registeredPhone())
				? request.contactPhone()
				: request.registeredPhone();
		if (!isBlank(registeredPhone) && registeredAddress == null)
			throw new BusinessException(CustomerErrorCode.PHONE_ADDRESS_REQUIRED);
		if (registeredAddress != null)
			putPhone(numbers, registeredAddress.region(), CustomerContactType.REGISTERED_PHONE, registeredPhone);
		if (!isBlank(request.mobilePhone())) {
			AddressRegion mobileRegion = addresses.values().stream().anyMatch(
					address -> address.region() == AddressRegion.TAIWAN) ? AddressRegion.TAIWAN : AddressRegion.FOREIGN;
			putPhone(numbers, mobileRegion, CustomerContactType.MOBILE, request.mobilePhone());
		}
		if (numbers.isEmpty())
			throw new BusinessException(CustomerErrorCode.PHONE_REQUIRED);
		return Map.copyOf(numbers);
	}

	/** 已填電話必須符合地址地區規則；空白欄位不建立聯絡資料。 */
	private static void putPhone(Map<CustomerContactType, String> numbers, AddressRegion region,
			CustomerContactType type, String value) {
		if (value == null || value.isBlank())
			return;
		String normalized = CustomerPhoneNumberValidator.normalize(region, type, value)
				.orElseThrow(() -> new BusinessException(CustomerErrorCode.INVALID_PHONE_NUMBER));
		numbers.put(type, normalized);
	}

	/** 將地址地區代碼轉為固定領域值，未知值以地址業務錯誤拒絕。 */
	private static AddressRegion addressRegion(String code) {
		try {
			return AddressRegion.fromCode(code);
		} catch (IllegalArgumentException exception) {
			throw new BusinessException(CustomerErrorCode.INVALID_ADDRESS);
		}
	}

	/** 判斷可選字串是否沒有實際內容。 */
	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	/** 依地址地區選擇臺灣門牌或國外地址格式，避免混用兩套規則。 */
	private static boolean isValidAddress(AddressRegion region, String postalCode, String address) {
		if (region == AddressRegion.TAIWAN)
			return TaiwanAddressValidator.isValidPostalCodeFormat(postalCode)
					&& TaiwanAddressValidator.isValidAddress(address);
		return TaiwanAddressValidator.isValidForeignPostalCode(postalCode)
				&& TaiwanAddressValidator.isValidForeignAddress(address);
	}

	/** 將未知識別類型轉為固定業務錯誤，不回傳內部 enum 解析資訊。 */
	private static CustomerIdentityType identityType(String code) {
		try {
			return CustomerIdentityType.fromCode(code);
		} catch (IllegalArgumentException exception) {
			throw new BusinessException(CustomerErrorCode.INVALID_IDENTITY_TYPE);
		}
	}

	/** 依自然人或公司行號限制可用識別文件，並在寫入前完成格式及檢查碼驗證。 */
	private static void validateIdentity(boolean organization, CustomerIdentityType type, String identity) {
		if (organization) {
			if (type != CustomerIdentityType.BUSINESS_REGISTRATION_NO
					|| !CustomerIdentityNumberValidator.isValid(type, identity))
				throw new BusinessException(CustomerErrorCode.INVALID_BUSINESS_NO);
			return;
		}
		if (type == CustomerIdentityType.BUSINESS_REGISTRATION_NO)
			throw new BusinessException(CustomerErrorCode.INVALID_IDENTITY_TYPE);
		if (!CustomerIdentityNumberValidator.isValid(type, identity))
			throw new BusinessException(CustomerErrorCode.INVALID_IDENTITY_NUMBER);
	}

	/** 分頁列出不含證件號碼及聯絡資料的客戶主檔摘要。 */
	@Override
	@Transactional(readOnly = true)
	public CustomerPage findPage(String queryText, int page, int pageSize, String sort, String cursor) {
		if (cursor != null)
			return findCursorPage(queryText, pageSize, sort, cursor);
		PageSortRequest query = PageSortRequest.of(page, pageSize, sort,
				Set.of("customerId", "customerTypeCode", "customerName"), "customerId");
		String exactQuery = queryText == null ? "" : queryText.trim();
		long totalItems = mapper.countCustomers(exactQuery);
		if (totalItems == 0)
			return new CustomerPage(List.of(), 0, query.page(), query.pageSize(), 0, null, false);
		List<CustomerSummary> items = mapper
				.findCustomerPage(exactQuery, query.offset(), query.pageSize(), query.sortField(),
						query.sortDirection())
				.stream().map(CustomerServiceImpl::toSummary).toList();
		int totalPages = query.totalPages(totalItems);
		return new CustomerPage(items, totalItems, query.page(), query.pageSize(), totalPages, null,
				query.page() < totalPages);
	}

	/** 以 customer_id keyset 查詢 cursor 頁，額外取一筆判斷是否仍有下一頁。 */
	private CustomerPage findCursorPage(String queryText, int pageSize, String sort, String cursor) {
		String exactQuery = queryText == null ? "" : queryText.trim();
		CursorPageRequest cursorQuery = CursorPageRequest.of(cursor, pageSize, sort, "customerId", exactQuery);
		long totalItems = mapper.countCustomers(exactQuery);
		if (totalItems == 0)
			return new CustomerPage(List.of(), 0, cursorQuery.page(), cursorQuery.pageSize(), 0, null, false);
		List<Map<String, Object>> rows = mapper.findCustomerCursor(exactQuery, cursorQuery.lastId(),
				cursorQuery.pageSize() + 1, cursorQuery.sortDirection());
		boolean hasNext = rows.size() > cursorQuery.pageSize();
		List<CustomerSummary> items = rows.stream().limit(cursorQuery.pageSize()).map(CustomerServiceImpl::toSummary)
				.toList();
		String nextCursor = hasNext
				? cursorQuery.nextCursor(items.get(items.size() - 1).customerId())
				: null;
		int totalPages = (int) Math.ceil((double) totalItems / cursorQuery.pageSize());
		return new CustomerPage(items, totalItems, cursorQuery.page(), cursorQuery.pageSize(), totalPages, nextCursor,
				hasNext);
	}

	/** 將 persistence row 轉為不含敏感身分與聯絡資料的客戶摘要。 */
	private static CustomerSummary toSummary(Map<String, Object> row) {
		return new CustomerSummary(text(row, "customer_id"), text(row, "customer_type_code"),
				text(row, "customer_name"), text(row, "nationality_code"), text(row, "record_status"),
				text(row, "created_by"), time(row, "created_at"), text(row, "updated_by"), time(row, "updated_at"),
				text(row, "reviewer_id"), time(row, "reviewed_at"));
	}

	/** 授權後解密自然人或公司行號完整資料供共用查詢視窗呈現。 */
	@Override
	@Transactional
	public CustomerEditDetail findDetail(String customerId, String operatorId, String requestId) {
		return loadDetail(customerId, operatorId, requestId);
	}

	/** 授權後解密自然人目前有效資料供修改回填，並留下敏感資料查詢稽核。 */
	@Override
	@Transactional
	public CustomerEditDetail findEditDetail(String customerId, String operatorId, String requestId) {
		CustomerEditDetail detail = loadDetail(customerId, operatorId, requestId);
		if (!"1".equals(detail.customer().customerTypeCode()))
			throw new BusinessException(CustomerErrorCode.INVALID_CUSTOMER_TYPE);
		return detail;
	}

	/** 由主檔、證件、聯絡、地址、KYC 與同意資料組成單一完整快照。 */
	private CustomerEditDetail loadDetail(String customerId, String operatorId, String requestId) {
		Map<String, Object> master = mapper.findCustomerEditMaster(customerId);
		if (master == null)
			throw new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND);
		Map<String, String> contacts = new java.util.HashMap<>();
		for (Map<String, Object> row : mapper.findActiveContacts(customerId))
			contacts.put(text(row, "contact_type_code"), decrypt((byte[]) row.get("contact_value_ciphertext")));
		Map<String, EditAddress> addresses = new java.util.HashMap<>();
		for (Map<String, Object> row : mapper.findActiveAddresses(customerId))
			addresses.put(text(row, "address_type_code"), new EditAddress(text(row, "address_region_code"),
					text(row, "postal_code"), decrypt((byte[]) row.get("address_ciphertext"))));
		EditAddress registered = addresses.get(CustomerAddressType.REGISTERED.code());
		if (registered == null)
			registered = addresses.get(CustomerAddressType.CONTACT.code());
		EditAddress company = addresses.get(CustomerAddressType.COMPANY.code());
		String registeredPhone = contacts.get(CustomerContactType.REGISTERED_PHONE.code());
		if (isBlank(registeredPhone))
			registeredPhone = contacts.get(CustomerContactType.CONTACT_PHONE.code());
		boolean organization = "2".equals(text(master, "customer_type_code"));
		CreateCustomerRequest request = new CreateCustomerRequest(text(master, "customer_type_code"),
				text(master, "identity_type_code"),
				decrypt((byte[]) master.get("identity_no_ciphertext")), text(master, "customer_name"),
				text(master, "gender_code"), date(master, "birth_date"), date(master, "establishment_date"),
				text(master, "responsible_person_name"), text(master, "industry_code"),
				text(master, "organization_type_code"), text(master, "nationality_code"),
				text(master, "residency_country_code"), organization ? null : registeredPhone, null,
				contacts.get(CustomerContactType.COMPANY_PHONE.code()),
				contacts.get(CustomerContactType.MOBILE.code()), contacts.get(CustomerContactType.EMAIL.code()),
				organization ? null : region(registered), organization ? null : postal(registered),
				organization ? null : address(registered), null, null, null, region(company),
				postal(company), address(company), text(master, "occupation_code"),
				text(master, "source_of_funds_code"), text(master, "insurance_purpose_code"),
				text(master, "consent_version"));
		mapper.insertUpdateAudit(UUID.randomUUID().toString(), customerId, operatorId, requestId, "READ_SENSITIVE");
		return new CustomerEditDetail(customerId, longNumber(master, "record_version"), request);
	}

	/** 鎖定客戶版本並建立刪除前快照；送審階段不異動正式資料。 */
	@Override
	@Transactional
	public CustomerDeleteReviewPayload prepareDelete(String customerId, DeleteCustomerRequest request,
			String operatorId, String requestId) {
		Map<String, Object> current = mapper.lockCustomer(customerId);
		validateDeletionContract(current, request.recordVersion());
		CreateCustomerRequest before = loadDetail(customerId, operatorId, requestId).customer();
		return new CustomerDeleteReviewPayload(customerId, request.recordVersion(), before);
	}

	/** 覆核核准後以樂觀鎖將客戶邏輯停用，並在同一交易寫入成功稽核。 */
	@Override
	@Transactional
	public CustomerDeletionResult deactivate(CustomerDeleteReviewPayload payload, String requestId,
			String reviewerId) {
		Map<String, Object> current = mapper.lockCustomer(payload.customerId());
		validateDeletionContract(current, payload.recordVersion());
		if (mapper.deactivateCustomer(payload.customerId(), payload.recordVersion(), reviewerId) != 1)
			throw new BusinessException(CustomerErrorCode.VERSION_CONFLICT);
		mapper.insertUpdateAudit(UUID.randomUUID().toString(), payload.customerId(), reviewerId, requestId, "DELETE");
		return new CustomerDeletionResult(payload.customerId(), "INACTIVE", payload.recordVersion() + 1);
	}

	/** 驗證刪除目標存在、仍啟用且版本一致，避免重複或覆蓋較新異動。 */
	private static void validateDeletionContract(Map<String, Object> current, long expectedVersion) {
		if (current == null)
			throw new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND);
		if (!"ACTIVE".equals(text(current, "record_status")))
			throw new BusinessException(CustomerErrorCode.STATUS_CONFLICT);
		if (longNumber(current, "record_version") != expectedVersion)
			throw new BusinessException(CustomerErrorCode.VERSION_CONFLICT);
	}

	/** 送出修改覆核前檢查版本、不可變證件與所有客戶欄位規則。 */
	@Override
	@Transactional
	public CustomerUpdateReviewPayload prepareUpdate(String customerId, UpdateCustomerRequest request,
			String operatorId, String requestId) {
		Map<String, Object> current = mapper.lockCustomer(customerId);
		validateUpdateContract(current, request);
		validateRequest(request.customer());
		CreateCustomerRequest before = findEditDetail(customerId, operatorId, requestId).customer();
		return new CustomerUpdateReviewPayload(customerId, request.recordVersion(), before, request.customer());
	}

	/** 覆核核准後以樂觀鎖更新自然人正式資料、歷程與稽核。 */
	@Override
	@Transactional
	public CustomerResult update(CustomerUpdateReviewPayload payload, String requestId, String reviewerId) {
		String customerId = payload.customerId();
		UpdateCustomerRequest command = new UpdateCustomerRequest(payload.recordVersion(), payload.after());
		Map<String, Object> current = mapper.lockCustomer(customerId);
		validateUpdateContract(current, command);
		CreateCustomerRequest request = command.customer();
		ValidatedCustomerRequest validated = validateRequest(request);
		if (mapper.updateNaturalPerson(customerId, command.recordVersion(), request.customerName().trim(),
				validated.genderCode(), request.birthDate(), request.nationalityCode().toUpperCase(Locale.ROOT),
				request.residencyCountryCode().toUpperCase(Locale.ROOT), reviewerId) != 1)
			throw new BusinessException(CustomerErrorCode.VERSION_CONFLICT);
		mapper.closeContacts(customerId);
		for (Map.Entry<CustomerContactType, String> phone : validated.phoneNumbers().entrySet())
			mapper.insertContact(UUID.randomUUID().toString(), customerId, phone.getKey().code(),
					encrypt(phone.getValue()), HexFormat.of().formatHex(sha256(phone.getValue())),
					maskPhone(phone.getValue()));
		String email = request.email().trim().toLowerCase(Locale.ROOT);
		mapper.insertContact(UUID.randomUUID().toString(), customerId, CustomerContactType.EMAIL.code(), encrypt(email),
				HexFormat.of().formatHex(sha256(email)), maskEmail(email));
		mapper.closeAddresses(customerId);
		for (Map.Entry<CustomerAddressType, ValidatedAddress> entry : validated.addresses().entrySet())
			mapper.insertAddress(UUID.randomUUID().toString(), customerId, entry.getKey().code(),
					entry.getValue().region().name(), entry.getValue().postalCode(),
					encrypt(entry.getValue().address()), "地址已加密");
		mapper.updateKyc(customerId, request.occupationCode(), request.sourceOfFundsCode(),
				request.insurancePurposeCode());
		mapper.insertUpdateAudit(UUID.randomUUID().toString(), customerId, reviewerId, requestId, "UPDATE");
		return new CustomerResult(customerId, "1", request.identityTypeCode(), mask(normalize(request.identityNo())),
				request.customerName().trim(), validated.genderCode(), request.birthDate(),
				maskPhone(validated.phoneNumbers().get(CustomerContactType.REGISTERED_PHONE)), null, null,
				maskPhone(validated.phoneNumbers().get(CustomerContactType.MOBILE)), maskEmail(email), "ACTIVE",
				command.recordVersion() + 1);
	}

	/** 驗證修改目標存在、為自然人、版本一致，且證件識別未被竄改。 */
	private static void validateUpdateContract(Map<String, Object> current, UpdateCustomerRequest command) {
		if (current == null)
			throw new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND);
		if (!"1".equals(text(current, "customer_type_code")))
			throw new BusinessException(CustomerErrorCode.INVALID_CUSTOMER_TYPE);
		if (longNumber(current, "record_version") != command.recordVersion())
			throw new BusinessException(CustomerErrorCode.VERSION_CONFLICT);
		CreateCustomerRequest request = command.customer();
		String hash = HexFormat.of().formatHex(sha256(normalize(request.identityNo())));
		if (!request.identityTypeCode().equals(text(current, "identity_type_code"))
				|| !hash.equalsIgnoreCase(text(current, "identity_no_hash")))
			throw new BusinessException(CustomerErrorCode.IMMUTABLE_IDENTITY);
	}

	/** 將 MyBatis row 的空值安全轉為字串。 */
	private static String text(Map<String, Object> row, String key) {
		Object value = row.get(key);
		return value == null ? null : value.toString();
	}
	private static long longNumber(Map<String, Object> row, String key) {
		return ((Number) row.get(key)).longValue();
	}
	private static LocalDate date(Map<String, Object> row, String key) {
		Object value = row.get(key);
		if (value == null)
			return null;
		return value instanceof java.sql.Date sqlDate ? sqlDate.toLocalDate() : (LocalDate) value;
	}
	private static String region(EditAddress address) {
		return address == null ? null : address.region();
	}
	private static String postal(EditAddress address) {
		return address == null ? null : address.postalCode();
	}
	private static String address(EditAddress address) {
		return address == null ? null : address.address();
	}

	/** 將 MyBatis timestamp 轉為 API 使用的本地日期時間。 */
	private static java.time.LocalDateTime time(Map<String, Object> row, String key) {
		Object value = row.get(key);
		if (value == null)
			return null;
		return value instanceof java.sql.Timestamp timestamp
				? timestamp.toLocalDateTime()
				: (java.time.LocalDateTime) value;
	}
	/** 驗證 KYC 動態代碼均來自新契約自己的有效代碼設定。 */
	private void validateKycCodes(CreateCustomerRequest request) {
		boolean validOccupation = codeDefinitionService.isActiveCode("customer-kyc", "occupation_code",
				request.occupationCode());
		boolean validFunds = codeDefinitionService.isActiveCode("customer-kyc", "source_of_funds_code",
				request.sourceOfFundsCode());
		boolean validPurpose = codeDefinitionService.isActiveCode("customer-kyc", "insurance_purpose_code",
				request.insurancePurposeCode());
		if (!validOccupation || !validFunds || !validPurpose)
			throw new BusinessException(CustomerErrorCode.INVALID_KYC_CODE);
		boolean validNationality = codeDefinitionService.isActiveCode("common", "country_code",
				request.nationalityCode());
		boolean validResidence = codeDefinitionService.isActiveCode("common", "country_code",
				request.residencyCountryCode());
		if (!validNationality || !validResidence)
			throw new BusinessException(CustomerErrorCode.INVALID_CONTACT_CODE);
	}
	private byte[] encrypt(String value) {
		try {
			byte[] iv = new byte[12];
			new SecureRandom().nextBytes(iv);
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
			byte[] encrypted = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
			byte[] result = Arrays.copyOf(iv, iv.length + encrypted.length);
			System.arraycopy(encrypted, 0, result, iv.length, encrypted.length);
			return result;
		} catch (Exception e) {
			throw new IllegalStateException("個資加密失敗", e);
		}
	}
	private String decrypt(byte[] value) {
		try {
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
					new GCMParameterSpec(128, Arrays.copyOfRange(value, 0, 12)));
			return new String(cipher.doFinal(Arrays.copyOfRange(value, 12, value.length)), StandardCharsets.UTF_8);
		} catch (Exception exception) {
			throw new IllegalStateException("個資解密失敗", exception);
		}
	}
	private static byte[] sha256(String value) {
		try {
			return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}
	private static String normalize(String value) {
		return value.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
	}
	private static String mask(String value) {
		return value.length() < 4 ? "****" : "******" + value.substring(value.length() - 4);
	}
	private static String maskPhone(String value) {
		if (value == null)
			return null;
		return value.length() < 4 ? "****" : "******" + value.substring(value.length() - 4);
	}
	private static String maskEmail(String value) {
		int at = value.indexOf('@');
		return at <= 1 ? "***" : value.charAt(0) + "***" + value.substring(at);
	}

	/** 送審與核准共用的正規化客戶欄位。 */
	private record ValidatedCustomerRequest(String identity, String customerType, boolean organization,
			String genderCode, Map<CustomerContactType, String> phoneNumbers,
			Map<CustomerAddressType, ValidatedAddress> addresses) {
	}

	/** 已驗證並可安全寫入的單一地址。 */
	private record ValidatedAddress(AddressRegion region, String postalCode, String address) {
	}

	/** 修改畫面回填使用的已解密地址快照。 */
	private record EditAddress(String region, String postalCode, String address) {
	}
}
