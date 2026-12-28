package org.example.teamplan.repository;

import java.util.ArrayList;
import java.util.List;

import org.example.teamplan.entity.User;
import org.springframework.stereotype.Repository;

/** 임시 저장소: 서버 메모리의 ArrayList에 가상 회원을 둔다. DB 연동 단계에서 JpaRepository로 바꾼다. */
@Repository
public class UserRepository {

    private final List<User> users = new ArrayList<>();

    public UserRepository() {
        // 1번이 서버가 정한 개발용 사용자(TaskController.DEV_USER_ID)다.
        users.add(new User(1L, "김지우", "jiwoo@example.com"));
        users.add(new User(2L, "이서연", "seoyeon@example.com"));
        users.add(new User(3L, "박민준", "minjun@example.com"));
        users.add(new User(4L, "최하늘", "haneul@example.com"));
        users.add(new User(5L, "정다은", "daeun@example.com"));
        users.add(new User(6L, "한도윤", "doyun@example.com"));
    }

    /** 회원이 없으면 null을 반환한다. */
    public User findById(Long userId) {
        for (User user : users) {
            if (user.getId().equals(userId)) {
                return user;
            }
        }
        return null;
    }
}
