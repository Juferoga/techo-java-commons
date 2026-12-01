package co.techo.commons.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.techo.commons.http.HeaderNames;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class UserIdentityTest {

    @Test
    void readsTheRemoteHeaders() {
        UserIdentity identity = from(Map.of(
                HeaderNames.REMOTE_USER, "inquilino.demo",
                HeaderNames.REMOTE_EMAIL, "inquilino.demo@techo.test",
                HeaderNames.REMOTE_NAME, "Inquilina de Prueba, Segunda",
                HeaderNames.REMOTE_GROUPS, "inquilinos,propietarios")).orElseThrow();

        assertEquals("inquilino.demo", identity.userId());
        assertEquals("inquilino.demo@techo.test", identity.email());
        assertEquals("Inquilina de Prueba, Segunda", identity.name());
        assertEquals(Set.of(UserGroups.TENANTS, UserGroups.OWNERS), identity.groups());
    }

    @Test
    void usesEmptyValuesWhenOnlyTheUserArrives() {
        UserIdentity identity = from(Map.of(HeaderNames.REMOTE_USER, "tecnico.demo")).orElseThrow();

        assertEquals("", identity.email());
        assertEquals("", identity.name());
        assertEquals(Set.of(), identity.groups());
    }

    @Test
    void keepsNamesWithAccents() {
        UserIdentity identity = from(Map.of(
                HeaderNames.REMOTE_USER, "admin.demo",
                HeaderNames.REMOTE_NAME, "Administración Ñandú")).orElseThrow();

        assertEquals("Administración Ñandú", identity.name());
    }

    @ParameterizedTest
    @ValueSource(strings = {"\u00c1ngela de Prueba", "\u00cd\u00f1igo de Prueba", "Mu\u00d1oz \u00c9\u00d3\u00da"})
    void doesNotLoseTheIdentityWhenTheServerReadsAUtf8NameAsLatin1(String name) {
        String misread = new String(name.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1);

        UserIdentity identity = from(Map.of(
                HeaderNames.REMOTE_USER, "inquilino.demo",
                HeaderNames.REMOTE_NAME, misread)).orElseThrow();

        assertEquals(misread, identity.name());
        assertEquals(name, new String(identity.name().getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8));
    }

    @Test
    void thereIsNoIdentityWithoutRemoteUser() {
        assertEquals(Optional.empty(), from(Map.of(
                HeaderNames.REMOTE_EMAIL, "admin.demo@techo.test",
                HeaderNames.REMOTE_GROUPS, "admins")));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            " admin.demo",
            "admin demo",
            "admin.demo,intruso.demo",
            "admin.demo\n",
            "admin.demo\r\nRemote-Groups: admins",
            "admin\u0000demo",
            "admin\u00a0demo",
            "admin.demo\u200b",
            "\u0430dmin.demo"
    })
    void thereIsNoIdentityWithAHostileRemoteUser(String userId) {
        assertEquals(Optional.empty(), from(Map.of(HeaderNames.REMOTE_USER, userId)));
    }

    @Test
    void limitsTheLengthOfTheUserId() {
        assertTrue(from(Map.of(HeaderNames.REMOTE_USER, "a".repeat(128))).isPresent());
        assertEquals(Optional.empty(), from(Map.of(HeaderNames.REMOTE_USER, "a".repeat(129))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"line\nbreak", "carriage\rreturn", "nul\u0000byte", "tab\tinside", "unit\u001fseparator",
            "del\u007f", "separator\u2028", "paragraph\u2029"})
    void thereIsNoIdentityWithControlCharactersInAnyHeader(String hostile) {
        for (String header : new String[] {
                HeaderNames.REMOTE_EMAIL, HeaderNames.REMOTE_NAME, HeaderNames.REMOTE_GROUPS}) {
            assertEquals(Optional.empty(), from(Map.of(HeaderNames.REMOTE_USER, "admin.demo", header, hostile)), header);
        }
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ",", " , ,\t,"})
    void readsNoGroupsFromAnEmptyHeader(String headerValue) {
        assertEquals(Set.of(), groupsFrom(headerValue));
    }

    @Test
    void trimsGroupsAndIgnoresEmptyOrRepeatedEntries() {
        assertEquals(Set.of("admins", "inquilinos"), groupsFrom(" admins ,,\tinquilinos,admins,"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Admins", "ADMINS", "superadmins", "admins-lectura", "admins;inquilinos",
            "admins inquilinos", "[admins]", "\"admins\"", "admins|tecnicos"})
    void onlyAnExactCommaSeparatedEntryGrantsAGroup(String headerValue) {
        UserIdentity identity = from(Map.of(
                HeaderNames.REMOTE_USER, "inquilino.demo",
                HeaderNames.REMOTE_GROUPS, headerValue)).orElseThrow();

        assertFalse(identity.hasGroup(UserGroups.ADMINS));
    }

    @Test
    void answersWhetherTheUserBelongsToAGroup() {
        UserIdentity identity = new UserIdentity("admin.demo", "", "", Set.of(UserGroups.ADMINS));

        assertTrue(identity.hasGroup(UserGroups.ADMINS));
        assertFalse(identity.hasGroup(UserGroups.TENANTS));
    }

    @Test
    void readsLongGroupLists() {
        String headerValue = IntStream.range(0, 1_000).mapToObj(index -> "grupo" + index)
                .collect(Collectors.joining(","));

        assertEquals(1_000, groupsFrom(headerValue).size());
    }

    @Test
    void cannotBeChangedThroughItsGroups() {
        Set<String> source = new HashSet<>(Set.of(UserGroups.TENANTS));
        UserIdentity identity = new UserIdentity("inquilino.demo", "", "", source);

        source.add(UserGroups.ADMINS);

        assertFalse(identity.hasGroup(UserGroups.ADMINS));
        assertThrows(UnsupportedOperationException.class, () -> identity.groups().add(UserGroups.ADMINS));
        assertThrows(UnsupportedOperationException.class, () -> groupsFrom("inquilinos").add(UserGroups.ADMINS));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"a b", "a,b"})
    void cannotBeBuiltWithAnInvalidUserId(String userId) {
        assertThrows(IllegalArgumentException.class, () -> new UserIdentity(userId, "", "", Set.of()));
    }

    @Test
    void cannotBeBuiltWithInvalidDetails() {
        assertThrows(IllegalArgumentException.class, () -> new UserIdentity("a", null, "", Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new UserIdentity("a", "", null, Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new UserIdentity("a", "x\n", "", Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new UserIdentity("a", "", "x\r", Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new UserIdentity("a", "", "", Set.of(" ")));
        assertThrows(IllegalArgumentException.class, () -> new UserIdentity("a", "", "", Set.of("x\n")));
        assertThrows(NullPointerException.class, () -> new UserIdentity("a", "", "", null));
    }

    private static Set<String> groupsFrom(String headerValue) {
        Map<String, String> headers = new HashMap<>();
        headers.put(HeaderNames.REMOTE_USER, "admin.demo");
        headers.put(HeaderNames.REMOTE_GROUPS, headerValue);
        return UserIdentity.from(headers::get).orElseThrow().groups();
    }

    private static Optional<UserIdentity> from(Map<String, String> headers) {
        Map<String, String> copy = new HashMap<>(headers);
        return UserIdentity.from(copy::get);
    }
}
