package com.zmy.classbuddy.config;

import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.entity.ClassEntity;
import com.zmy.classbuddy.entity.ClassMemberEntity;
import com.zmy.classbuddy.entity.ClassRole;
import com.zmy.classbuddy.entity.StudentEntity;
import com.zmy.classbuddy.entity.UserEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.mapper.ClassMapper;
import com.zmy.classbuddy.mapper.ClassMemberMapper;
import com.zmy.classbuddy.mapper.StudentMapper;
import com.zmy.classbuddy.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 演示数据初始化：保证库里始终存在可登录的账号与一个可用的班级。
 * 全部操作幂等，重复启动不会产生重复数据。生产环境用 class-buddy.seed-demo-data=false 关闭。
 */
@Component
@ConditionalOnProperty(name = "class-buddy.seed-demo-data", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private static final String DEMO_CLASS_NAME = "三年级(2)班";
    private static final String DEMO_SCHOOL_NAME = "示范小学";

    private final UserMapper userMapper;
    private final ClassMapper classMapper;
    private final ClassMemberMapper classMemberMapper;
    private final StudentMapper studentMapper;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(UserMapper userMapper, ClassMapper classMapper,
                          ClassMemberMapper classMemberMapper, StudentMapper studentMapper,
                          PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.classMemberMapper = classMemberMapper;
        this.studentMapper = studentMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        UserEntity admin = ensureUser("admin", "admin", "管理员", UserRole.ADMIN);
        UserEntity teacher = ensureUser("teacher", "111111", "王老师", UserRole.TEACHER);
        UserEntity student = ensureUser("student", "111111", "小明", UserRole.STUDENT);

        ClassEntity clazz = ensureClass();
        ensureMember(clazz.getId(), admin.getId(), ClassRole.ADMIN);
        ensureMember(clazz.getId(), teacher.getId(), ClassRole.TEACHER);
        ensureMember(clazz.getId(), student.getId(), ClassRole.STUDENT);
        ensureStudentProfile(student.getId(), clazz.getId());

        log.info("演示数据就绪：admin/admin（管理员）、teacher/111111（老师）、student/111111（学生），班级 {}", DEMO_CLASS_NAME);
    }

    private UserEntity ensureUser(String username, String rawPassword, String displayName, UserRole role) {
        Optional<UserEntity> existing = userMapper.selectByUsername(username);
        if (existing.isPresent()) {
            return existing.get();
        }
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setDisplayName(displayName);
        user.setRole(role);
        user.setStatus(Status.ACTIVE);
        user.setCreatedAt(LocalDateTime.now());
        return userMapper.save(user);
    }

    private ClassEntity ensureClass() {
        Optional<ClassEntity> existing = classMapper.selectAll().stream()
                .filter(item -> DEMO_CLASS_NAME.equals(item.getName()))
                .findFirst();
        if (existing.isPresent()) {
            return existing.get();
        }
        ClassEntity clazz = new ClassEntity();
        clazz.setName(DEMO_CLASS_NAME);
        clazz.setSchoolName(DEMO_SCHOOL_NAME);
        clazz.setStatus(Status.ACTIVE);
        clazz.setCreatedAt(LocalDateTime.now());
        return classMapper.save(clazz);
    }

    private void ensureMember(Long classId, Long userId, ClassRole role) {
        if (classMemberMapper.findByClassAndUser(classId, userId).isPresent()) {
            return;
        }
        ClassMemberEntity member = new ClassMemberEntity();
        member.setClassId(classId);
        member.setUserId(userId);
        member.setRoleInClass(role.name());
        member.setStatus(Status.ACTIVE);
        classMemberMapper.save(member);
    }

    private void ensureStudentProfile(Long userId, Long classId) {
        if (studentMapper.findByUserId(userId).isPresent()) {
            return;
        }
        StudentEntity student = new StudentEntity();
        student.setUserId(userId);
        student.setClassId(classId);
        student.setStudentNo("2026001");
        student.setParentOpenids("[]");
        student.setStatus(Status.ACTIVE);
        studentMapper.save(student);
    }
}
