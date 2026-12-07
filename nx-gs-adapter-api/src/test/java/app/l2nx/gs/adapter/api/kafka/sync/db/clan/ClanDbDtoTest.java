package app.l2nx.gs.adapter.api.kafka.sync.db.clan;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.clan.ClanSubunitType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClanDbDtoTest {

    private static ClanMemberDbDto member(long characterId, ClanSubunitType subunit) {
        return ClanMemberDbDto.builder()
                .characterId(characterId)
                .characterName("Member" + characterId)
                .subunit(subunit)
                .build();
    }

    private static ClanDbDto.Builder complete() {
        return ClanDbDto.builder()
                .id(12345L)
                .name("Hellbound")
                .level(8)
                .leaderCharacterId(67890L)
                .allianceId(42L)
                .reputation(15_000)
                .skills(Collections.singletonList(
                        ClanSkillDbDto.builder().skillId(370).level(3).build()))
                .crest(new byte[] {1, 2, 3})
                .subunits(Collections.singletonList(ClanSubunitDbDto.builder()
                        .type(ClanSubunitType.ROYAL_GUARD_1)
                        .name("Guard")
                        .leaderCharacterId(67891L)
                        .build()))
                .members(Arrays.asList(
                        member(67890L, ClanSubunitType.MAIN), member(67891L, ClanSubunitType.ROYAL_GUARD_1)))
                .membersComplete(true);
    }

    @Test
    void builder_shouldMapEachFieldToConstructorPosition() {
        ClanDbDto clan = complete().build();

        assertEquals(12345L, clan.getId());
        assertEquals("Hellbound", clan.getName());
        assertEquals(8, clan.getLevel());
        assertEquals(Long.valueOf(67890L), clan.getLeaderCharacterId());
        assertEquals(Long.valueOf(42L), clan.getAllianceId());
        assertEquals(Integer.valueOf(15_000), clan.getReputation());
        assertEquals(370, clan.getSkills().get(0).getSkillId());
        assertEquals(3, clan.getSkills().get(0).getLevel());
        assertArrayEquals(new byte[] {1, 2, 3}, clan.getCrest());
        assertEquals(ClanSubunitType.ROYAL_GUARD_1, clan.getSubunits().get(0).getType());
        assertEquals(ClanSubunitType.ROYAL_GUARD_1, clan.getMembers().get(1).getSubunit());
        assertTrue(clan.isMembersComplete());
        assertNull(clan.getLeftCharacterIds());
        assertEquals(clan, clan.toBuilder().build());
    }

    @Test
    void optionalFields_shouldBeNull_whenTheSourceDoesNotSyncThem() {
        ClanDbDto clan = ClanDbDto.builder().id(1L).name("X").level(0).build();

        assertNull(clan.getLeaderCharacterId());
        assertNull(clan.getAllianceId());
        assertNull(clan.getReputation());
        assertNull(clan.getSkills());
        assertNull(clan.getCrest());
        assertNull(clan.getSubunits());
        assertNull(clan.getMembers());
        assertFalse(clan.isMembersComplete());
        assertNull(clan.getLeftCharacterIds());
    }

    @Test
    void build_shouldThrowNpe_whenNameIsNull() {
        ClanDbDto.Builder b = ClanDbDto.builder().id(1L);

        assertThrows(NullPointerException.class, b::build);
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {"", "  "})
    void build_shouldReject_whenNameIsBlank(String name) {
        ClanDbDto.Builder b = ClanDbDto.builder().id(1L).name(name).level(1);

        assertThrows(IllegalArgumentException.class, b::build);
    }

    @Test
    void lists_shouldBeUnmodifiableCopiesOfTheSource() {
        List<ClanMemberDbDto> members = new ArrayList<ClanMemberDbDto>();
        members.add(member(5L, ClanSubunitType.MAIN));
        List<Long> left = new ArrayList<Long>(Collections.singletonList(6L));
        ClanDbDto clan = ClanDbDto.builder()
                .id(1L)
                .name("X")
                .level(1)
                .members(members)
                .leftCharacterIds(left)
                .build();

        members.add(member(7L, ClanSubunitType.MAIN));
        left.add(8L);

        assertEquals(1, clan.getMembers().size());
        assertEquals(Collections.singletonList(6L), clan.getLeftCharacterIds());
        assertThrows(
                UnsupportedOperationException.class, () -> clan.getMembers().clear());
        assertThrows(
                UnsupportedOperationException.class,
                () -> clan.getLeftCharacterIds().clear());
    }

    @Nested
    class Composition {

        @Test
        void build_shouldReject_whenACompleteListCarriesDepartures() {
            ClanDbDto.Builder b = complete().leftCharacterIds(Collections.singletonList(6L));

            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        void build_shouldAcceptAnEmptyCompleteList_whenTheClanHasNoLeader() {
            ClanDbDto clan = ClanDbDto.builder()
                    .id(1L)
                    .name("X")
                    .level(1)
                    .members(Collections.<ClanMemberDbDto>emptyList())
                    .membersComplete(true)
                    .build();

            assertTrue(clan.getMembers().isEmpty());
        }

        @Test
        void build_shouldReject_whenMainIsListedAsASubunit() {
            ClanDbDto.Builder b = complete()
                    .subunits(Collections.singletonList(ClanSubunitDbDto.builder()
                            .type(ClanSubunitType.MAIN)
                            .build()));

            assertThrows(IllegalArgumentException.class, b::build);
        }
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(ClanDbDto.class).withNonnullFields("name").verify();
    }
}
