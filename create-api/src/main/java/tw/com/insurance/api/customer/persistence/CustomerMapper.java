package tw.com.insurance.api.customer.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CustomerMapper {
	int insertCustomer(@Param("id") String id, @Param("customerType") String customerType, @Param("name") String name,
			@Param("gender") String gender, @Param("birthDate") LocalDate birthDate,
			@Param("nationality") String nationality, @Param("residency") String residency);

	int insertOrganizationProfile(@Param("customerId") String customerId,
			@Param("establishmentDate") LocalDate establishmentDate,
			@Param("responsiblePersonName") String responsiblePersonName, @Param("industryCode") String industryCode,
			@Param("organizationTypeCode") String organizationTypeCode);

	int insertIdentity(@Param("id") String id, @Param("customerId") String customerId, @Param("type") String type,
			@Param("hash") String hash, @Param("ciphertext") byte[] ciphertext, @Param("last4") String last4,
			@Param("country") String country);

	int insertContact(@Param("id") String id, @Param("customerId") String customerId, @Param("type") String type,
			@Param("ciphertext") byte[] ciphertext, @Param("hash") String hash, @Param("masked") String masked);

	int insertAddress(@Param("id") String id, @Param("customerId") String customerId, @Param("type") String type,
			@Param("region") String region, @Param("postalCode") String postalCode,
			@Param("ciphertext") byte[] ciphertext, @Param("masked") String masked);

	int insertKyc(@Param("id") String id, @Param("customerId") String customerId,
			@Param("occupation") String occupation, @Param("funds") String funds, @Param("purpose") String purpose);

	int insertConsent(@Param("id") String id, @Param("customerId") String customerId, @Param("version") String version);

	int insertAudit(@Param("id") String id, @Param("customerId") String customerId,
			@Param("requestId") String requestId);
	int markReviewed(@Param("customerId") String customerId, @Param("reviewerId") String reviewerId);
	long countCustomers(@Param("query") String query);
	List<Map<String, Object>> findCustomerPage(@Param("query") String query, @Param("offset") int offset,
			@Param("pageSize") int pageSize, @Param("sortField") String sortField,
			@Param("sortDirection") String sortDirection);
	List<Map<String, Object>> findCustomerCursor(@Param("query") String query, @Param("lastId") String lastId,
			@Param("limit") int limit, @Param("sortDirection") String sortDirection);
	Map<String, Object> findCustomerEditMaster(@Param("customerId") String customerId);
	Map<String, Object> lockCustomer(@Param("customerId") String customerId);
	List<Map<String, Object>> findActiveContacts(@Param("customerId") String customerId);
	List<Map<String, Object>> findActiveAddresses(@Param("customerId") String customerId);
	int updateNaturalPerson(@Param("customerId") String customerId, @Param("expectedVersion") long expectedVersion,
			@Param("name") String name, @Param("gender") String gender, @Param("birthDate") LocalDate birthDate,
			@Param("nationality") String nationality, @Param("residency") String residency,
			@Param("reviewerId") String reviewerId);
	int closeContacts(@Param("customerId") String customerId);
	int closeAddresses(@Param("customerId") String customerId);
	int updateKyc(@Param("customerId") String customerId, @Param("occupation") String occupation,
			@Param("funds") String funds, @Param("purpose") String purpose);
	int deactivateCustomer(@Param("customerId") String customerId, @Param("expectedVersion") long expectedVersion,
			@Param("reviewerId") String reviewerId);
	int insertUpdateAudit(@Param("id") String id, @Param("customerId") String customerId,
			@Param("operatorId") String operatorId, @Param("requestId") String requestId,
			@Param("operationType") String operationType);
}
