package co.techo.commons.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class UserGroupsTest {

    @Test
    void usesTheGroupNamesOfTheIdentityContract() {
        assertEquals(
                List.of("admins", "propietarios", "inquilinos", "tecnicos"),
                List.of(UserGroups.ADMINS, UserGroups.OWNERS, UserGroups.TENANTS, UserGroups.TECHNICIANS));
    }
}
