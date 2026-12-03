package com.tufu.movie.client.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tufu.movie.client.entity.Client;

import jakarta.persistence.LockModeType;

public interface ClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    /** Row lock for balance changes, so concurrent purchases can't overspend. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Client c where c.id = :id")
    Optional<Client> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select c from Client c
            where c.deletedAt is null
              and (:q is null or lower(c.username) like :q escape '\\' or lower(c.email) like :q escape '\\')
            """)
    Page<Client> search(@Param("q") String likePattern, Pageable pageable);

    long countByDeletedAtIsNull();
}
