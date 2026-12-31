package patmal.workshops.student.impl.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * Tells the Spring container how the workshop system is built. The scan covers only the two
 * packages that hold beans: the facade and the managers ({@code logic}) and the repository
 * ({@code repository}). The model classes are plain objects, not beans.
 *
 * <p>No settings file is loaded here. In the server, Spring Boot loads the {@code application.properties}
 * of {@code app}. A system from the bridge uses the defaults in the {@code @Value} expressions, and
 * JVM system properties ({@code -Dteam.max-students=2}) override them.
 */
@Configuration
@ComponentScan({"patmal.workshops.student.impl.logic", "patmal.workshops.student.impl.repository"})
public class WorkshopSystemConfig {
}
