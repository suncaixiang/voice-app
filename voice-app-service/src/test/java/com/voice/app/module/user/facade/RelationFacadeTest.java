package com.voice.app.module.user.facade;

import com.voice.app.context.LoginContext;
import com.voice.app.module.user.model.request.FollowUserDTO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.service.UserRelationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * 关注自己用 8 位号在 Facade 拦截，不进 Core。
 *
 * @author scx
 */
class RelationFacadeTest {
    private final UserRelationService relations = mock(UserRelationService.class);
    private final RelationFacade facade = new RelationFacade();

    @BeforeEach
    void inject() {
        ReflectionTestUtils.setField(facade, "relations", relations);
    }

    @AfterEach
    void clearLogin() {
        LoginContext.clear();
    }

    @Test
    void followSelfRejectedWithoutCore() {
        UserAccountDO me = new UserAccountDO();
        me.setId(1L);
        me.setUserId("11111111");
        LoginContext.set(me);
        BizException ex = assertThrows(BizException.class, () -> facade.follow(new FollowUserDTO("11111111")));
        assertEquals(ErrorCode.CANNOT_FOLLOW_SELF, ex.errorCode());
        verify(relations, never()).follow(anyString(), anyString());
    }

    @Test
    void removeFollowerSelfRejectedWithoutCore() {
        UserAccountDO me = new UserAccountDO();
        me.setId(1L);
        me.setUserId("11111111");
        LoginContext.set(me);
        BizException ex = assertThrows(BizException.class, () -> facade.removeFollower(new FollowUserDTO("11111111")));
        assertEquals(ErrorCode.CANNOT_FOLLOW_SELF, ex.errorCode());
        verify(relations, never()).removeFollower(anyString(), anyString());
    }
}
