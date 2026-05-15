package com.oosd.tracker.resource;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.oosd.tracker.domain.model.TrackerUser;

public interface TrackerUserResourceAccess extends JpaRepository<TrackerUser, Long> {

    Optional<TrackerUser> findByUsername(String username);
}
