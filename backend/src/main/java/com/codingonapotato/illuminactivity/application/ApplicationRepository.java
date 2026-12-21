package com.codingonapotato.illuminactivity.application;

import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.CrudRepository;

public interface ApplicationRepository extends CrudRepository<Application, UUID> {
    List<Application> findByTrackedIsTrue();
}
