package com.yantuji.module.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BizException;
import com.yantuji.module.user.dto.UserDtos;
import com.yantuji.module.user.entity.SubjectEntity;
import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.mapper.SubjectMapper;
import com.yantuji.module.user.mapper.UserMapper;
import com.yantuji.security.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserService {

    private static final String DEFAULT_SUBJECTS = "政治,英语,数学,专业课";
    private static final List<String> PRESET_SUBJECTS = List.of("政治", "英语", "数学", "专业课");
    private static final String DEFAULT_THEME_COLOR = "#4F46E5";
    private static final Set<String> THEME_MODES = Set.of("light", "dark");

    private final UserMapper userMapper;
    private final SubjectMapper subjectMapper;
    private final JwtUtil jwt;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UserService(UserMapper userMapper, SubjectMapper subjectMapper, JwtUtil jwt) {
        this.userMapper = userMapper;
        this.subjectMapper = subjectMapper;
        this.jwt = jwt;
    }

    @Transactional
    public UserDtos.LoginResponse register(UserDtos.RegisterRequest request) {
        String username = request.username() == null ? "" : request.username().trim();
        if (username.length() < 3 || username.length() > 32) {
            throw new BizException("用户名长度需为 3-32 位");
        }
        validatePassword(request.password());
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getUsername, username)
                .eq(UserEntity::getDeleted, 0));
        if (exists != null && exists > 0) {
            throw new BizException("用户名已存在");
        }

        LocalDateTime now = LocalDateTime.now();
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPasswordHash(encoder.encode(request.password()));
        user.setNickname(request.nickname() == null || request.nickname().isBlank()
                ? username : request.nickname().trim());
        user.setRole("USER");
        user.setSubjects(DEFAULT_SUBJECTS);
        user.setDailyGoalMinutes(240);
        user.setCutoverHour(4);
        user.setPomodoroMinutes(25);
        user.setShortBreakMinutes(5);
        user.setLongBreakMinutes(15);
        user.setLongBreakCycle(4);
        user.setThemeMode("light");
        user.setThemeColor(DEFAULT_THEME_COLOR);
        user.setOnboardingDone(0);
        user.setTokenVersion(0);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        user.setDeleted(0);
        userMapper.insert(user);

        int order = 0;
        for (String name : PRESET_SUBJECTS) {
            SubjectEntity subject = new SubjectEntity();
            subject.setUserId(user.getId());
            subject.setName(name);
            subject.setSortOrder(order++);
            subject.setDeleted(0);
            subjectMapper.insert(subject);
        }
        return new UserDtos.LoginResponse(
                jwt.issue(user.getId(), user.getRole(), user.getTokenVersion()),
                user.getId(), user.getUsername(), user.getRole());
    }

    public UserDtos.LoginResponse login(UserDtos.LoginRequest request) {
        UserEntity user = findByUsername(request.username());
        if (user == null || !encoder.matches(request.password(), user.getPasswordHash())) {
            throw new BizException(401, "用户名或密码错误");
        }
        return new UserDtos.LoginResponse(
                jwt.issue(user.getId(), user.getRole(), user.getTokenVersion()),
                user.getId(), user.getUsername(), user.getRole());
    }

    @Transactional
    public void changePassword(String userId, UserDtos.PasswordRequest request) {
        validatePassword(request.newPassword());
        UserEntity user = userMapper.selectById(userId);
        if (user == null || user.getDeleted() == 1) {
            throw new BizException(401, "用户不存在");
        }
        if (!encoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new BizException("原密码不正确");
        }
        user.setPasswordHash(encoder.encode(request.newPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    public UserDtos.UserVO profile(String userId) {
        return toVO(requireUser(userId));
    }

    @Transactional
    public UserDtos.UserVO updateProfile(String userId, UserDtos.ProfileRequest request) {
        UserEntity user = requireUser(userId);
        if (request.nickname() != null) {
            user.setNickname(request.nickname().trim());
        }
        if (request.targetSchool() != null) {
            user.setTargetSchool(request.targetSchool().trim());
        }
        if (request.major() != null) {
            user.setMajor(request.major().trim());
        }
        if (request.subjects() != null) {
            List<String> names = request.subjects().stream()
                    .filter(s -> s != null && !s.isBlank())
                    .map(String::trim)
                    .distinct()
                    .collect(Collectors.toList());
            if (names.isEmpty()) {
                throw new BizException("初试科目至少保留一项");
            }
            user.setSubjects(String.join(",", names));
            syncSubjects(userId, names);
        }
        if (request.examDate() != null) {
            user.setExamDate(request.examDate());
        }
        if (request.dailyGoalMinutes() != null && request.dailyGoalMinutes() > 0) {
            user.setDailyGoalMinutes(request.dailyGoalMinutes());
        }
        if (request.cutoverHour() != null) {
            if (request.cutoverHour() < 0 || request.cutoverHour() > 23) {
                throw new BizException("日切时间必须为 0-23");
            }
            user.setCutoverHour(request.cutoverHour());
        }
        if (request.pomodoroMinutes() != null && request.pomodoroMinutes() > 0) {
            user.setPomodoroMinutes(request.pomodoroMinutes());
        }
        if (request.shortBreakMinutes() != null && request.shortBreakMinutes() > 0) {
            user.setShortBreakMinutes(request.shortBreakMinutes());
        }
        if (request.longBreakMinutes() != null && request.longBreakMinutes() > 0) {
            user.setLongBreakMinutes(request.longBreakMinutes());
        }
        if (request.longBreakCycle() != null && request.longBreakCycle() > 0) {
            user.setLongBreakCycle(request.longBreakCycle());
        }
        if (request.themeMode() != null) {
            String mode = request.themeMode().trim().toLowerCase(Locale.ROOT);
            if (!THEME_MODES.contains(mode)) {
                throw new BizException("主题模式只能是 light 或 dark");
            }
            user.setThemeMode(mode);
        }
        if (request.themeColor() != null) {
            String color = request.themeColor().trim().toUpperCase(Locale.ROOT);
            if (!color.matches("^#[0-9A-F]{6}$")) {
                throw new BizException("主题色必须为 #RRGGBB");
            }
            user.setThemeColor(color);
        }
        if (request.onboardingDone() != null) {
            user.setOnboardingDone(request.onboardingDone() ? 1 : 0);
        }
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return toVO(user);
    }

    public List<UserDtos.SubjectVO> subjects(String userId) {
        Set<String> names = new LinkedHashSet<>(PRESET_SUBJECTS);
        subjectMapper.selectList(new LambdaQueryWrapper<SubjectEntity>()
                        .eq(SubjectEntity::getUserId, userId)
                        .eq(SubjectEntity::getDeleted, 0)
                        .orderByAsc(SubjectEntity::getSortOrder))
                .forEach(s -> names.add(s.getName()));
        List<UserDtos.SubjectVO> result = new ArrayList<>();
        names.forEach(n -> result.add(new UserDtos.SubjectVO(null, n, PRESET_SUBJECTS.contains(n))));
        return result;
    }

    @Transactional
    public UserDtos.SubjectVO addSubject(String userId, UserDtos.SubjectRequest request) {
        String name = request.name() == null ? "" : request.name().trim();
        if (name.isEmpty() || name.length() > 32) {
            throw new BizException("科目名称长度需为 1-32 位");
        }
        Long count = subjectMapper.selectCount(new LambdaQueryWrapper<SubjectEntity>()
                .eq(SubjectEntity::getUserId, userId)
                .eq(SubjectEntity::getName, name)
                .eq(SubjectEntity::getDeleted, 0));
        if (count != null && count > 0 || PRESET_SUBJECTS.contains(name)) {
            throw new BizException("科目已存在");
        }
        SubjectEntity entity = new SubjectEntity();
        entity.setUserId(userId);
        entity.setName(name);
        entity.setSortOrder(100);
        entity.setDeleted(0);
        subjectMapper.insert(entity);
        return new UserDtos.SubjectVO(entity.getId(), name, false);
    }

    public void deleteSubject(String userId, Long subjectId) {
        SubjectEntity subject = subjectMapper.selectById(subjectId);
        if (subject == null || !userId.equals(subject.getUserId()) || subject.getDeleted() == 1) {
            throw new BizException("科目不存在");
        }
        subject.setDeleted(1);
        subjectMapper.updateById(subject);
    }

    public void save(UserEntity user) {
        userMapper.updateById(user);
    }

    public UserEntity requireUser(String userId) {
        UserEntity user = userMapper.selectById(userId);
        if (user == null || user.getDeleted() == 1) {
            throw new BizException(401, "用户不存在");
        }
        return user;
    }

    private void syncSubjects(String userId, List<String> names) {
        subjectMapper.selectList(new LambdaQueryWrapper<SubjectEntity>()
                        .eq(SubjectEntity::getUserId, userId)
                        .eq(SubjectEntity::getDeleted, 0))
                .forEach(s -> {
                    if (!names.contains(s.getName())) {
                        s.setDeleted(1);
                        subjectMapper.updateById(s);
                    }
                });
        for (String name : names) {
            Long count = subjectMapper.selectCount(new LambdaQueryWrapper<SubjectEntity>()
                    .eq(SubjectEntity::getUserId, userId)
                    .eq(SubjectEntity::getName, name)
                    .eq(SubjectEntity::getDeleted, 0));
            if (count == null || count == 0) {
                SubjectEntity entity = new SubjectEntity();
                entity.setUserId(userId);
                entity.setName(name);
                entity.setSortOrder(100);
                entity.setDeleted(0);
                subjectMapper.insert(entity);
            }
        }
    }

    private UserEntity findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        return userMapper.selectOne(new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getUsername, username.trim())
                .eq(UserEntity::getDeleted, 0)
                .last("limit 1"));
    }

    private static void validatePassword(String password) {
        if (password == null || password.length() < 8) {
            throw new BizException("密码长度至少 8 位");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new BizException("密码必须同时包含字母和数字");
        }
    }

    private static UserDtos.UserVO toVO(UserEntity user) {
        List<String> subjects = user.getSubjects() == null
                ? List.of()
                : Arrays.stream(user.getSubjects().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .collect(Collectors.toList());
        return new UserDtos.UserVO(
                user.getId(), user.getUsername(), user.getNickname(), user.getRole(),
                user.getTargetSchool(), user.getMajor(), subjects, user.getExamDate(),
                user.getDailyGoalMinutes(), user.getCutoverHour(),
                user.getPomodoroMinutes(), user.getShortBreakMinutes(),
                user.getLongBreakMinutes(), user.getLongBreakCycle(),
                user.getThemeMode(), user.getThemeColor(),
                user.getOnboardingDone() != null && user.getOnboardingDone() == 1);
    }
}
