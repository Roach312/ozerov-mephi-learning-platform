package ru.mephi.ozerov.learningplatform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * Редко используемые данные пользователя, вынесенные из {@link User} (связь 1-1).
 *
 * <p>Связь однонаправленная: владеет ею профиль (уникальный {@code profiles.user_id}),
 * поэтому загрузка пользователей никогда не тянет за собой профили. Профиль удаляется
 * вместе с пользователем на уровне БД ({@code ON DELETE CASCADE}).
 */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "profiles")
public class Profile extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    @Column(length = 2000)
    private String bio;

    @Column(length = 500)
    private String avatarUrl;

    @Column(length = 30)
    private String phone;

    @Column(length = 100)
    private String city;

    public Profile(User user) {
        this.user = user;
    }
}
