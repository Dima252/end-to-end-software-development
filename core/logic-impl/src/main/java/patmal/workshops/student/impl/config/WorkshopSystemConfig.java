package patmal.workshops.student.impl.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * Tells the Spring container how the workshop system is built. The scan covers only the two
 * packages that hold beans: the facade and the managers ({@code logic}) and the repository
 * ({@code repository}). The model classes are plain objects, not beans.
 */
@Configuration
@ComponentScan({"patmal.workshops.student.impl.logic", "patmal.workshops.student.impl.repository"})
public class WorkshopSystemConfig {
}
