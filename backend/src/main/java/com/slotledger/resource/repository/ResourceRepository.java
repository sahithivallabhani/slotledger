package com.slotledger.resource.repository;

import com.slotledger.resource.domain.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ResourceRepository extends JpaRepository<Resource, Long> {

        Optional<Resource> findByCode(String code);

        boolean existsByCode(String code);

        List<Resource> findByActiveTrueOrderByNameAsc();

        @Query("""
                        SELECT r FROM Resource r
                        WHERE (:active IS NULL OR r.active = :active)
                          AND (:searchPattern IS NULL OR LOWER(r.name) LIKE :searchPattern OR LOWER(r.code) LIKE :searchPattern)
                        ORDER BY r.name ASC
                        """)
        Page<Resource> searchResources(
                        @Param("active") Boolean active,
                        @Param("searchPattern") String searchPattern,
                        Pageable pageable);
                
}