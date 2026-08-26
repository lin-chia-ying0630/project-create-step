package tw.com.insurance.api.authorization.persistence;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import tw.com.insurance.api.authorization.persistence.AuthorizationRows.ReviewerRow;
import tw.com.insurance.api.authorization.persistence.AuthorizationRows.RoleRow;
import tw.com.insurance.api.authorization.persistence.AuthorizationRows.ScreenRow;
import tw.com.insurance.api.authorization.persistence.AuthorizationRows.UserRow;

@Mapper
public interface AuthorizationMapper {
	UserRow findUser(@Param("userId") String userId);
	List<String> findRoleCodes(@Param("userId") String userId);
	List<ScreenRow> findScreensByUser(@Param("userId") String userId);
	List<String> findScreenCodesByRole(@Param("roleCode") String roleCode);
	List<UserRow> findUsers();
	List<RoleRow> findRoles();
	List<ScreenRow> findScreens();
	List<ReviewerRow> findReviewersExcluding(@Param("excludedUserId") String excludedUserId,
			@Param("roleCode") String roleCode, @Param("query") String query);
	int countUserRole(@Param("userId") String userId, @Param("roleCode") String roleCode);
	int countRole(@Param("roleCode") String roleCode);
	int countScreen(@Param("screenCode") String screenCode);
	int insertUser(@Param("userId") String userId, @Param("userName") String userName);
	int updateUserName(@Param("userId") String userId, @Param("userName") String userName);
	int deleteUserRoles(@Param("userId") String userId);
	int deleteUserRole(@Param("userId") String userId, @Param("roleCode") String roleCode);
	int insertUserRole(@Param("userId") String userId, @Param("roleCode") String roleCode);
	int deleteRoleScreens(@Param("roleCode") String roleCode);
	int insertRoleScreen(@Param("roleCode") String roleCode, @Param("screenCode") String screenCode);
	int insertAuditEvent(@Param("operatorId") String operatorId, @Param("targetType") String targetType,
			@Param("targetKey") String targetKey, @Param("actionType") String actionType,
			@Param("beforeValue") String beforeValue, @Param("afterValue") String afterValue);
}
