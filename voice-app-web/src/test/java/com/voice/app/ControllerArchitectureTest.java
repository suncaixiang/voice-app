package com.voice.app;

import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.voice.app.module.room.RequireRoomSession;
import com.voice.app.module.room.controller.RoomBackgroundController;
import com.voice.app.module.room.controller.RoomController;
import com.voice.app.module.room.controller.RoomFollowController;
import com.voice.app.module.room.controller.RoomSessionController;
import com.voice.room.enums.RoomRole;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.GenericArrayType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.HashSet;
import java.util.Set;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

/**
 * 检查控制器接口模型和房间会话约束。
 *
 * @author scx
 */
@AnalyzeClasses(packages = "com.voice.app", importOptions = ControllerArchitectureTest.MainClassesOnly.class)
class ControllerArchitectureTest {

    /** 房间外操作与会话生命周期显式列出，新增房间业务默认要求类级鉴权。 */
    @ArchTest
    static final ArchRule roomControllersRequireSession = methods()
            .that().areDeclaredInClassesThat().areAnnotatedWith(RestController.class)
            .and().areDeclaredInClassesThat().resideInAPackage("com.voice.app.module.room..")
            .and().arePublic()
            .should(new ArchCondition<>("房间内操作必须校验房间会话和权限") {
                @Override
                public void check(JavaMethod method, ConditionEvents events) {
                    // 我的房间只依据登录身份，不能接收房主参数或要求用户先进入某个房间。
                    if (method.getOwner().isEquivalentTo(RoomController.class) && "mine".equals(method.getName())) {
                        if (!method.getRawParameterTypes().isEmpty() || method.isAnnotatedWith(RequireRoomSession.class)
                                || method.getOwner().isAnnotatedWith(RequireRoomSession.class)) {
                            events.add(SimpleConditionEvent.violated(method, "我的房间只能按登录身份在房外查询"));
                        }
                        return;
                    }
                    // 房间管理与公开浏览共用入口，解散必须在方法上明确限制为非游客房主。
                    if (method.getOwner().isEquivalentTo(RoomController.class) && "dissolve".equals(method.getName())) {
                        var rule = method.reflect().getAnnotation(RequireRoomSession.class);
                        if (rule == null || rule.allowGuest() || rule.roles().length != 1
                                || rule.roles()[0] != com.voice.room.enums.RoomRole.OWNER) {
                            events.add(SimpleConditionEvent.violated(method, "解散房间必须限定为已在房的非游客房主"));
                        }
                        return;
                    }
                    // 图库可在房外查询，更换背景必须在方法上同时限定会话、角色及账号类型。
                    if (method.getOwner().isEquivalentTo(RoomBackgroundController.class) && "setBackground".equals(method.getName())) {
                        var rule = method.reflect().getAnnotation(RequireRoomSession.class);
                        if (rule == null || rule.allowGuest() || !Set.of(rule.roles()).equals(Set.of(RoomRole.OWNER, RoomRole.ADMIN))) {
                            events.add(SimpleConditionEvent.violated(method, "更换背景图仅允许已在房的非游客房主和管理员"));
                        }
                        return;
                    }
                    // 豁免精确到方法，避免在已有控制器新增接口时漏掉鉴权。
                    if (!outsideRoom(method) && !method.getOwner().isAnnotatedWith(RequireRoomSession.class)) {
                        events.add(SimpleConditionEvent.violated(method, method.getFullName() + " 缺少类级房间鉴权"));
                    }
                }
            });

    /** 进退房独立校验，创建、关注等操作允许在房外执行。 */
    private static boolean outsideRoom(JavaMethod method) {
        if (method.getOwner().isEquivalentTo(RoomSessionController.class)) {
            return Set.of("join", "confirm", "current", "leave").contains(method.getName());
        }
        if (method.getOwner().isEquivalentTo(RoomBackgroundController.class)) {
            return "backgrounds".equals(method.getName());
        }
        if (method.getOwner().isEquivalentTo(RoomFollowController.class)) {
            return Set.of("follow", "unfollow", "following", "followers").contains(method.getName());
        }
        return method.getOwner().isEquivalentTo(RoomController.class)
                && Set.of("create", "track", "detail", "list", "online").contains(method.getName());
    }

    /** 对外方法的参数和返回值，包括泛型参数，都不能是 dataobject。 */
    @ArchTest
    static final ArchRule controllersDoNotExposeDataObjects = methods()
            .that().areDeclaredInClassesThat().areAnnotatedWith(RestController.class)
            .and().arePublic()
            .should(notExposeDataObject());

    private static ArchCondition<JavaMethod> notExposeDataObject() {
        return new ArchCondition<>("不把 dataobject 当作对外模型") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                if (exposesDataObject(method)) {
                    events.add(SimpleConditionEvent.violated(method, method.getFullName() + " 把 dataobject 用作对外模型"));
                }
            }
        };
    }

    private static boolean exposesDataObject(JavaMethod method) {
        try {
            java.lang.reflect.Method reflected = method.reflect();
            if (reflected.isSynthetic() || reflected.isBridge()) {
                return false;
            }
            if (!reflected.getDeclaringClass().getName().equals(method.getOwner().getName())) {
                return false;
            }
            if (mentionsDataObject(reflected.getGenericReturnType(), new HashSet<>())) {
                return true;
            }
            for (Type type : reflected.getGenericParameterTypes()) {
                if (mentionsDataObject(type, new HashSet<>())) {
                    return true;
                }
            }
            return false;
        } catch (RuntimeException ex) {
            if (isDataObject(method.getRawReturnType().getPackageName())) {
                return true;
            }
            return method.getRawParameterTypes().stream().anyMatch(type -> isDataObject(type.getPackageName()));
        }
    }

    private static boolean mentionsDataObject(Type type, Set<Type> seen) {
        if (type == null || !seen.add(type)) {
            return false;
        }
        if (type instanceof Class<?> clazz) {
            if (clazz.isArray()) {
                return mentionsDataObject(clazz.getComponentType(), seen);
            }
            return isDataObject(clazz.getPackageName());
        }
        if (type instanceof ParameterizedType parameterized) {
            if (mentionsDataObject(parameterized.getRawType(), seen)) {
                return true;
            }
            for (Type argument : parameterized.getActualTypeArguments()) {
                if (mentionsDataObject(argument, seen)) {
                    return true;
                }
            }
            return false;
        }
        if (type instanceof GenericArrayType array) {
            return mentionsDataObject(array.getGenericComponentType(), seen);
        }
        if (type instanceof WildcardType wildcard) {
            for (Type bound : wildcard.getUpperBounds()) {
                if (mentionsDataObject(bound, seen)) {
                    return true;
                }
            }
            for (Type bound : wildcard.getLowerBounds()) {
                if (mentionsDataObject(bound, seen)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isDataObject(String packageName) {
        return "dataobject".equals(packageName)
                || packageName.endsWith(".dataobject")
                || packageName.contains(".dataobject.");
    }

    /**
     * 只分析当前模块编译出的主类。
     */
    public static final class MainClassesOnly implements ImportOption {
        @Override
        public boolean includes(Location location) {
            return location.asURI().toString().contains("/target/classes/");
        }
    }
}
