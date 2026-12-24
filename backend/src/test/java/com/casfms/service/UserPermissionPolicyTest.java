package com.casfms.service;

import static com.casfms.domain.Role.ADMIN;
import static com.casfms.domain.Role.PILOT;
import static com.casfms.domain.Role.PLANNER;
import static com.casfms.domain.Role.SUPER_ADMIN;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.stream.Stream;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.casfms.domain.Role;
import com.casfms.exception.ForbiddenException;

/**
 * Unit test: yetki hiyerarşisi, daraltılmış karar tablosu (REQ-AUTH-05, REQ-USER-04).
 *
 * <pre>
 * | Kural | İşlemi yapan | Hedef kullanıcının rolü | Atanacak rol         | Sonuç                                     |
 * |-------|--------------|-------------------------|----------------------|-------------------------------------------|
 * | R1    | SUPER_ADMIN  | -                       | -                    | İzin var                                  |
 * | R2    | ADMIN        | PLANNER veya PILOT      | PLANNER veya PILOT   | İzin var                                  |
 * | R3    | ADMIN        | ADMIN veya SUPER_ADMIN  | -                    | 403 "Bu kullanıcı üzerinde yetkiniz yok"  |
 * | R4    | ADMIN        | PLANNER veya PILOT      | ADMIN veya SUPER_ADMIN | 403 "Bu rolü atama yetkiniz yok"        |
 * </pre>
 * "-": sonucu etkilemez. Her kural birden fazla somut örnekle çalıştırılır.
 */
class UserPermissionPolicyTest {

    private static final String NO_ACCESS_TO_USER = "Bu kullanıcı üzerinde yetkiniz yok";
    private static final String CANNOT_ASSIGN_ROLE = "Bu rolü atama yetkiniz yok";

    private final UserPermissionPolicy policy = new UserPermissionPolicy();

    /** kural, işlemi yapan, hedefin rolü, atanacak rol, beklenen 403 mesajı (null → izin var) */
    static Stream<Arguments> decisionTable() {
        return Stream.of(
            arguments("R1", SUPER_ADMIN, SUPER_ADMIN, ADMIN, null),
            arguments("R1", SUPER_ADMIN, ADMIN, SUPER_ADMIN, null),
            arguments("R1", SUPER_ADMIN, PLANNER, ADMIN, null),
            arguments("R1", SUPER_ADMIN, PILOT, PLANNER, null),

            arguments("R2", ADMIN, PLANNER, PLANNER, null),
            arguments("R2", ADMIN, PLANNER, PILOT, null),
            arguments("R2", ADMIN, PILOT, PLANNER, null),
            arguments("R2", ADMIN, PILOT, PILOT, null),

            arguments("R3", ADMIN, ADMIN, PLANNER, NO_ACCESS_TO_USER),
            arguments("R3", ADMIN, ADMIN, SUPER_ADMIN, NO_ACCESS_TO_USER),
            arguments("R3", ADMIN, SUPER_ADMIN, PILOT, NO_ACCESS_TO_USER),
            arguments("R3", ADMIN, SUPER_ADMIN, ADMIN, NO_ACCESS_TO_USER),

            arguments("R4", ADMIN, PLANNER, ADMIN, CANNOT_ASSIGN_ROLE),
            arguments("R4", ADMIN, PLANNER, SUPER_ADMIN, CANNOT_ASSIGN_ROLE),
            arguments("R4", ADMIN, PILOT, ADMIN, CANNOT_ASSIGN_ROLE),
            arguments("R4", ADMIN, PILOT, SUPER_ADMIN, CANNOT_ASSIGN_ROLE));
    }

    @ParameterizedTest(name = "{0}: {1}, hedef {2} → {3} = {4}")
    @MethodSource("decisionTable")
    @Tag("REQ-AUTH-05")
    @Tag("REQ-USER-04")
    @DisplayName("REQ-AUTH-05, REQ-USER-04: Yetki hiyerarşisi karar tablosu (null = izin var)")
    void roleChangeDecision(String rule, Role actor, Role target, Role newRole, String expectedMessage) {
        // Rol değişikliğindeki sıra (UserAdminService.changeRole): önce hedef kullanıcı, sonra atanacak rol
        ThrowingCallable roleChange = () -> {
            policy.checkCanManage(actor, target);
            policy.checkCanAssign(actor, newRole);
        };

        if (expectedMessage == null) {
            assertThatCode(roleChange).doesNotThrowAnyException();
        } else {
            assertThatThrownBy(roleChange).isInstanceOf(ForbiddenException.class).hasMessage(expectedMessage);
        }
    }
}
