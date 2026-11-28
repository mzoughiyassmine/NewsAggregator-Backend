
package com.example.news_agg_backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "app.jwt.secret=dGVzdC1zZWNyZXQtZGUtMzItb2N0ZXRzLW1pbmltdW0tMDEyMzQ1Njc4OQ==",
        "app.admin.password=mot-de-passe-de-test",

        // Identifiants fictifs pour les tests
        "MAIL_USERNAME=test@example.com",
        "MAIL_PASSWORD=test-password",
        "app.mail.from=test@example.com",

        // Base MySQL réservée aux tests
        "spring.datasource.url=jdbc:mysql://localhost:3306/newsly_test?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true",
        "spring.datasource.username=root",
        "spring.datasource.password=",

        // Création et suppression du schéma de test
        "spring.jpa.hibernate.ddl-auto=create-drop",

        // Retarder la collecte automatique
        "app.collector.initial-delay-ms=3600000"
})
class NewsAggBackendApplicationTests {

    @Test
    void contextLoads() {
    }
}
