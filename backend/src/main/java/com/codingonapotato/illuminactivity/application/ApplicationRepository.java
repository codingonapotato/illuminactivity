package com.codingonapotato.illuminactivity.application;

import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.CrudRepository;

public interface ApplicationRepository extends CrudRepository<Application, UUID> {
    List<Application> findByTrackedIsTrue();

    /**
     * Determine whether an application with the given path exists
     * @param path path of the application
     * @return true if an application with the given path exists. Otherwise, false
     */
    boolean existsByPath(String path);
}
