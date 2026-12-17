package patmal.workshops.student.impl.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

/**
 * Tells the Spring container how the workshop system is built. The scan covers only the two
 * packages that hold beans: the facade and the managers ({@code logic}) and the repository
 * ({@code repository}). The model classes are plain objects, not beans.
 *
 * <p>The settings of the system come from {@code application.properties}. JVM system properties
 * ({@code -Dteam.max-students=2}) take precedence over the file.
 */
@Configuration
@ComponentScan({"patmal.workshops.student.impl.logic", "patmal.workshops.student.impl.repository"})
@PropertySource("classpath:application.properties")
public class WorkshopSystemConfig {
}
