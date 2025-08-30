package com.lite.ecotrack.tracking.repo;

import com.lite.ecotrack.tracking.domain.Activity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
class ActivityRepositoryTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void datasourceProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    }

    @Autowired
    private ActivityRepository activityRepository;

    @Test
    void findByUserId_returnsActivitiesForUser() {
        Activity a1 = new Activity();
        a1.setUserId(42L);
        a1.setActivityType("transport");
        a1.setCarbonFootprint(5.0);
        activityRepository.save(a1);

        Activity a2 = new Activity();
        a2.setUserId(42L);
        a2.setActivityType("energy");
        a2.setCarbonFootprint(12.0);
        activityRepository.save(a2);

        Activity other = new Activity();
        other.setUserId(7L);
        other.setActivityType("waste");
        other.setCarbonFootprint(1.0);
        activityRepository.save(other);

        List<Activity> results = activityRepository.findByUserId(42L);
        assertThat(results).hasSize(2);
        assertThat(results).extracting(Activity::getActivityType).containsExactlyInAnyOrder("transport","energy");
    }

    @Test
    void findByUserId_returnsEmptyForUnknownUser() {
        assertThat(activityRepository.findByUserId(999L)).isEmpty();
    }
}
