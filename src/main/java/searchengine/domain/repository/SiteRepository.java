package searchengine.domain.repository;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import searchengine.domain.model.SiteEntity;
import searchengine.domain.model.Status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SiteRepository extends JpaRepository<SiteEntity, Long> {

    Optional<SiteEntity> findByUrlAndStatus(String url, Status status);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("""
        update SiteEntity s
           set s.status = :newStatus,
               s.statusTime = :time,
               s.lastError = :error
         where s.url = :url
           and s.status = :expectedStatus
    """)
    void updateStatusByUrlIf(
            @Param("url") String url,
            @Param("expectedStatus") Status expectedStatus,
            @Param("newStatus") Status newStatus,
            @Param("time") LocalDateTime time,
            @Param("error") String error
    );

    Optional<SiteEntity> findByUrl(String url);

    boolean existsByStatus(Status status);

    List<SiteEntity> findAllByStatus(Status status);

    @Modifying
    @Transactional
    @Query("""
        update SiteEntity s
           set s.status = 'FAILED',
               s.statusTime = :time,
               s.lastError = :error
         where s.status = 'INDEXING'
    """)
    int markIndexingAsFailed(
            @Param("time") LocalDateTime time,
            @Param("error") String error
    );

    @Modifying
    @Transactional
    @Query("""
        update SiteEntity s
           set s.statusTime = :time
         where s.id = :id
    """)
    void touch(@Param("id") long id, @Param("time") LocalDateTime time);
}
