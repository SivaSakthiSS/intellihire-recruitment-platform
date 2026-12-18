package com.intellihire;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Component
public class TestDatabaseCleaner {

    @PersistenceContext
    private EntityManager entityManager;

    private static final Set<String> PRESERVED_TABLES = Set.of("ROLES", "PLATFORM_SETTINGS");

    @Transactional
    @SuppressWarnings("unchecked")
    public void cleanAll() {
        entityManager.createNativeQuery("SET REFERENTIAL_INTEGRITY FALSE").executeUpdate();
        List<String> tableNames = entityManager.createNativeQuery(
                "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE LOWER(TABLE_SCHEMA) = 'public'"
        ).getResultList();
        for (String table : tableNames) {
            if (!PRESERVED_TABLES.contains(table.toUpperCase())) {
                entityManager.createNativeQuery("DELETE FROM " + table).executeUpdate();
            }
        }
        entityManager.createNativeQuery("SET REFERENTIAL_INTEGRITY TRUE").executeUpdate();
    }
}
