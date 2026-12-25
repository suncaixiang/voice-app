package com.voice.app.module.user.assembler;

import com.voice.app.module.auth.assembler.AuthAssembler;
import com.voice.app.module.auth.model.response.AccountVO;
import com.voice.app.module.user.model.response.RedDotVO;
import com.voice.app.module.user.model.response.RelationListVO;
import com.voice.app.module.user.model.response.UserStatisticsVO;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.enums.RedDotType;
import com.voice.user.model.RedDotSnapshot;
import com.voice.user.enums.UserRelationStatus;
import com.voice.user.model.RelationListResult;
import com.voice.user.model.RelationMember;
import com.voice.user.model.UserStatisticsView;
import com.voice.common.api.PageResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 自己的中心带上限和红点；别人主页只有数量和关系。
 *
 * @author scx
 */
class RelationAssemblerTest {
    @Test
    void versionsAreStringsAndOtherProfileOmitsLimits() {
        UserStatisticsView view = UserStatisticsView.counts(1, 2L, 3);
        view.setFollowingLimit(1000);
        view.setFriendLimit(500);
        UserStatisticsVO mine = RelationAssembler.statistics(view, true);
        assertEquals(1000, mine.followingLimit());
        UserStatisticsVO other = RelationAssembler.statistics(view, false);
        assertNull(other.followingLimit());
        assertNull(other.friendLimit());
        RedDotVO redDot = RelationAssembler.redDot(RedDotSnapshot.of(RedDotType.FOLLOWER, 4L, 1L));
        assertEquals("FOLLOWER", redDot.type());
        assertEquals("4", redDot.latestVersion());
        assertEquals("1", redDot.readVersion());
        assertEquals(3L, redDot.unreadCount());
        assertTrue(redDot.hasRedDot());
    }

    @Test
    void listDoesNotMarkReadAndSelfAccountHasRedDots() {
        RelationMember member = new RelationMember();
        member.setUserId("22222222");
        member.setNickname("Nora");
        member.setRelationStatus(UserRelationStatus.FOLLOWING);
        RelationListResult result = RelationListResult.of(
                new PageResult<>(List.of(member), "next"),
                RedDotSnapshot.of(RedDotType.FOLLOWING, 1L, 0L));
        RelationListVO page = RelationAssembler.list(result, Map.of("22222222", true), row -> "https://cdn/" + row.getAvatarKey());
        assertEquals(1, page.items().size());
        assertEquals("22222222", page.items().get(0).userId());
        assertEquals(true, page.items().get(0).online());
        assertEquals("next", page.nextCursor());
        assertEquals("FOLLOWING", page.redDot().type());
        UserAccountDO account = new UserAccountDO();
        account.setUserId("11111111");
        var images = new com.voice.user.model.ProfileImagePair(new com.voice.user.model.ProfileImageView("a", null, null),
                new com.voice.user.model.ProfileImageView("b", null, null));
        AccountVO self = AuthAssembler.account(account, images, key -> key, true,
                mineStats(), null, List.of(RelationAssembler.redDot(RedDotSnapshot.of(RedDotType.FRIEND, 1L, 0L))));
        assertEquals(1000, self.statistics().followingLimit());
        assertEquals(1, self.redDots().size());
        assertNull(self.relationStatus());
        AccountVO other = AuthAssembler.account(account, images, key -> key, false, otherStats(), 1, null);
        assertNull(other.redDots());
        assertNull(other.statistics().followingLimit());
        assertEquals(1, other.relationStatus());
    }

    private static UserStatisticsVO mineStats() {
        return new UserStatisticsVO(1, 2L, 0, 1000, 500);
    }

    private static UserStatisticsVO otherStats() {
        return new UserStatisticsVO(1, 2L, 0, null, null);
    }
}
